import { env } from '@/config/env';
import { todayISO } from '@/lib/date';
import { authApi } from './auth.api';
import { visibleMockBookings } from './bookings.api';
import { ApiError, http } from './http';
import { addLeadActivity, db, delay, mockNotify, moveMockLead, nextId, type MockLead } from './mock/db';
import type { ContactChannel, Contract, ContractRef, CreateLeadRequest, CustomerProfile, Lead, LeadActivity, LeadStage } from '@/types';

const ref = (c: Contract): ContractRef => ({
  id: c.id, contractNumber: c.contractNumber, status: c.status, totalAmount: c.totalAmount, paidAmount: c.paidAmount, eventDate: c.eventDate ?? null,
});

/** Mock contracts link to customers by phone; newest first */
const contractsOf = (lead: MockLead) => db.contracts.filter((c) => c.phone === lead.phone).reverse();

/** Like CustomerService.toDto: the main contract gives the wedding date (next one, else latest past, else the newest contract) */
function toLead(l: MockLead): Lead {
  const live = contractsOf(l).filter((c) => c.status !== 'CANCELLED');
  const dated = live.filter((c) => c.eventDate).sort((a, b) => a.eventDate!.localeCompare(b.eventDate!));
  const main = dated.find((c) => c.eventDate! >= todayISO()) ?? dated[dated.length - 1] ?? live[0];
  const assignee = db.staff.find((s) => s.id === l.assigneeId);
  return {
    ...l,
    eventDate: main?.eventDate ?? null,
    assigneeName: assignee?.name ?? null,
    contract: main ? ref(main) : null,
    contractCount: live.length,
  };
}

const find = (id: string): MockLead => {
  const lead = db.leads.find((l) => l.id === id);
  if (!lead) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy khách hàng');
  return lead;
};

const fill = (lead: MockLead, req: CreateLeadRequest) => Object.assign(lead, { name: req.name.trim(), phone: req.phone, hasZalo: req.hasZalo, interest: req.interest?.trim() ?? '' });

export const crmApi = {
  /** GET /admin/crm/pipeline?includeLost (FN-ADM-CRM-01) */
  getPipeline(includeLost = false): Promise<Lead[]> {
    if (!env.useMock) return http.get('/admin/crm/pipeline', { includeLost });
    return delay(db.leads.filter((l) => includeLost || l.stage !== 'LOST').map(toLead));
  },

  /** GET /admin/crm/customers/{id} (FN-ADM-CRM-02) */
  async getCustomer(id: string): Promise<CustomerProfile> {
    if (!env.useMock) return http.get(`/admin/crm/customers/${id}`);
    const lead = find(id);
    const theirs = contractsOf(lead);
    return delay({
      ...toLead(lead),
      contracts: theirs.map(ref),
      bookings: (await visibleMockBookings()).filter((b) => b.phone === lead.phone || theirs.some((c) => c.id === b.contractId)),
      activities: db.leadActivities.filter((a) => a.leadId === id).reverse(),
    });
  },

  /** POST /admin/crm/customers — whoever creates the customer looks after them (CR-25) */
  async createLead(req: CreateLeadRequest): Promise<Lead> {
    if (!env.useMock) return http.post('/admin/crm/customers', req);
    const me = await authApi.me();
    const lead = fill({ id: nextId('ld'), stage: 'NEW_LEAD', createdAt: todayISO(), assigneeId: me?.staffId ?? null } as MockLead, req);
    db.leads.unshift(lead);
    addLeadActivity(lead.id, 'SYSTEM', 'Tạo khách' + (lead.interest ? `, nhu cầu: ${lead.interest}` : ''), me?.name ?? null);
    return delay(toLead(lead));
  },

  /** PUT /admin/crm/customers/{id} */
  updateCustomer(id: string, req: CreateLeadRequest): Promise<Lead> {
    if (!env.useMock) return http.put(`/admin/crm/customers/${id}`, req);
    return delay(toLead(fill(find(id), req)));
  },

  /** PATCH /admin/crm/customers/{id}/stage */
  async updateStage(id: string, stage: LeadStage): Promise<Lead> {
    if (!env.useMock) return http.patch(`/admin/crm/customers/${id}/stage`, { stage });
    const lead = find(id);
    const me = await authApi.me();
    // CR-35: someone else's customer, unless the caller hands customers over; nothing goes back before a paid deposit
    if (lead.assigneeId && lead.assigneeId !== me?.staffId && !me?.permissions.includes('CUSTOMER_ASSIGN')) {
      throw new ApiError(403, 'FORBIDDEN', `Khách này do ${db.staff.find((s) => s.id === lead.assigneeId)?.name ?? 'người khác'} phụ trách`);
    }
    const paid = db.contracts.some((c) => c.phone === lead.phone && ['DEPOSITED', 'IN_PROGRESS', 'COMPLETED'].includes(c.status));
    if (paid && stage !== lead.stage && ['NEW_LEAD', 'IN_CONSULTATION', 'AWAITING_DEPOSIT'].includes(stage)) {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Khách đã đặt cọc, không chuyển về giai đoạn trước khi cọc được');
    }
    // "In progress" / "Completed" only once the customer has a contract (§1.6); mock contracts link by phone
    const contractStage = stage === 'IN_PROGRESS' || stage === 'COMPLETED';
    if (contractStage && stage !== lead.stage && !db.contracts.some((c) => c.phone === lead.phone && c.status !== 'CANCELLED')) {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Khách hàng chưa có hợp đồng, hãy tạo hợp đồng trước khi chuyển sang giai đoạn này');
    }
    moveMockLead(lead, stage, null, me?.name ?? null);
    return delay(toLead(lead), 100);
  },

  /** PATCH /admin/crm/customers/{id}/assignee (CUSTOMER_ASSIGN) — the new assignee is told what the customer wants */
  async assign(id: string, assigneeId: string | null): Promise<Lead> {
    if (!env.useMock) return http.patch(`/admin/crm/customers/${id}/assignee`, { assigneeId });
    const lead = find(id);
    const next = assigneeId ? db.staff.find((s) => s.id === assigneeId) : null;
    if (next === undefined) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy nhân sự');
    if (lead.assigneeId !== assigneeId) {
      const me = await authApi.me();
      lead.assigneeId = assigneeId;
      addLeadActivity(id, 'SYSTEM', next ? `Giao cho ${next.name}` : 'Bỏ người phụ trách', me?.name ?? null);
      if (next) {
        const dto = toLead(lead);
        const details = [`${lead.name} · ${lead.phone}`, lead.interest && `nhu cầu: ${lead.interest}`, dto.eventDate && `ngày cưới ${dto.eventDate}`].filter(Boolean).join(' · ');
        mockNotify('Bạn được giao khách 👤', details, { userIds: db.users.filter((u) => u.staffId === next.id).map((u) => u.id), actorId: me?.id });
      }
    }
    return delay(toLead(lead));
  },

  /** POST /admin/crm/customers/{id}/activities */
  async addActivity(id: string, channel: ContactChannel, content: string): Promise<LeadActivity> {
    if (!env.useMock) return http.post(`/admin/crm/customers/${id}/activities`, { channel, content });
    find(id);
    if (!content.trim()) throw new ApiError(400, 'BAD_REQUEST', 'Nội dung ghi chú không được để trống');
    addLeadActivity(id, channel, content.trim(), (await authApi.me())?.name ?? null);
    return delay(db.leadActivities[db.leadActivities.length - 1]);
  },
};
