import { env } from '@/config/env';
import { todayISO } from '@/lib/date';
import { ApiError, http } from './http';
import { db, delay, nextId } from './mock/db';
import type { CreateLeadRequest, Lead, LeadStage } from '@/types';

/** Mock contracts link to customers by phone */
const nextWedding = (phone: string): string | null => {
  const dates = db.contracts.flatMap((c) => (c.phone === phone && c.status !== 'CANCELLED' && c.eventDate ? [c.eventDate] : [])).sort();
  return dates.find((d) => d >= todayISO()) ?? dates[dates.length - 1] ?? null;
};

export const crmApi = {
  /** GET /admin/crm/pipeline?includeLost (FN-ADM-CRM-01) */
  getPipeline(includeLost = false): Promise<Lead[]> {
    if (!env.useMock) return http.get('/admin/crm/pipeline', { includeLost });
    return delay(db.leads.filter((l) => includeLost || l.stage !== 'LOST').map((l) => ({ ...l, eventDate: nextWedding(l.phone) })));
  },

  /** POST /admin/crm/customers */
  createLead(req: CreateLeadRequest): Promise<Lead> {
    if (!env.useMock) return http.post('/admin/crm/customers', req);
    const lead: Lead = { ...req, id: nextId('ld'), stage: 'NEW_LEAD', createdAt: todayISO() };
    db.leads.push(lead);
    return delay(lead);
  },

  /** PATCH /admin/crm/customers/{id}/stage */
  updateStage(id: string, stage: LeadStage): Promise<Lead> {
    if (!env.useMock) return http.patch(`/admin/crm/customers/${id}/stage`, { stage });
    const lead = db.leads.find((l) => l.id === id)!;
    // "In progress" / "Completed" only once the customer has a contract (§1.6); mock contracts link by phone
    const contractStage = stage === 'IN_PROGRESS' || stage === 'COMPLETED';
    if (contractStage && stage !== lead.stage && !db.contracts.some((c) => c.phone === lead.phone && c.status !== 'CANCELLED')) {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Khách hàng chưa có hợp đồng, hãy tạo hợp đồng trước khi chuyển sang giai đoạn này');
    }
    lead.stage = stage;
    return delay(lead, 100);
  },
};
