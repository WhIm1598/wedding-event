import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Kanban, List, Plus } from 'lucide-react';
import { contractsApi } from '@/api/contracts.api';
import { crmApi } from '@/api/crm.api';
import { staffApi } from '@/api/staff.api';
import { errorMessage } from '@/api/http';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { useAuth } from '@/contexts/AuthContext';
import { useLayout } from '@/components/layout/AppLayout';
import { Button } from '@/components/ui/Button';
import { Select } from '@/components/ui/Form';
import { PageHeader } from '@/components/ui/PageHeader';
import { ErrorState, Spinner } from '@/components/ui/States';
import { cn } from '@/lib/cn';
import { addDays, isWithin, todayISO } from '@/lib/date';
import { ContractDetailPanel } from '@/features/contracts/ContractDetailPanel';
import { ContractExportModal } from '@/features/contracts/ContractExportModal';
import type { Contract, LeadStage } from '@/types';
import { LeadKanban } from './components/LeadKanban';
import { ContractTable } from './components/ContractTable';
import { CreateLeadModal } from './components/CreateLeadModal';
import { CustomerDetailPanel } from './components/CustomerDetailPanel';

type ViewType = 'kanban' | 'table';

export function CustomersPage() {
  const { contractsVersion, openCreateContract } = useLayout();
  const { can, user } = useAuth();
  const showToast = useToast();
  const [params, setParams] = useSearchParams();
  const viewType: ViewType = params.get('view') === 'kanban' ? 'kanban' : 'table';
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [weddingSoon, setWeddingSoon] = useState(false);
  const [exporting, setExporting] = useState<Contract | null>(null);

  const [showLost, setShowLost] = useState(false);
  const [openId, setOpenId] = useState<string | null>(null);
  const [openLeadId, setOpenLeadId] = useState<string | null>(null);
  // '' = everyone, 'mine', 'none' (not handed to anyone) or a staff id (CR-25)
  const [owner, setOwner] = useState('');
  const { data: staff = [] } = useAsync(() => staffApi.list());
  const leads = useAsync(() => crmApi.getPipeline(showLost), [contractsVersion, showLost]);
  const contracts = useAsync(() => contractsApi.list(), [contractsVersion]);

  const moveLead = async (leadId: string, stage: LeadStage) => {
    leads.setData((prev) => prev?.map((l) => (l.id === leadId ? { ...l, stage } : l)));
    try {
      await crmApi.updateStage(leadId, stage);
    } catch (err) {
      showToast(errorMessage(err), 'error');
      leads.reload(); // revert the optimistic move
    }
  };

  /** Shows the saved contract without reloading the table; its customer's stage or wedding date may have changed too */
  const replace = (updated: Contract) => {
    contracts.setData((prev) => prev?.map((c) => (c.id === updated.id ? updated : c)));
    leads.reload();
  };

  const [deliveringId, setDeliveringId] = useState<string>();
  const deliver = async (contract: Contract) => {
    if (!window.confirm(`Xác nhận đã bàn giao toàn bộ sản phẩm của hợp đồng ${contract.contractNumber}?`)) return;
    setDeliveringId(contract.id);
    try {
      const updated = await contractsApi.deliver(contract);
      replace(updated);
      showToast(updated.status === 'COMPLETED' ? 'Hợp đồng đã bàn giao và hoàn thành' : 'Đã bàn giao — hợp đồng vẫn còn công nợ');
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setDeliveringId(undefined);
    }
  };

  const shownContracts = (contracts.data ?? []).filter(
    (c) => !weddingSoon || (c.status !== 'CANCELLED' && c.eventDate && isWithin(c.eventDate, [todayISO(), addDays(todayISO(), 30)])),
  );

  const mine = user?.staffId ?? null;
  const shownLeads = (leads.data ?? []).filter((l) =>
    owner === '' ? true : owner === 'none' ? !l.assigneeId : l.assigneeId === (owner === 'mine' ? mine : owner),
  );

  const active = viewType === 'kanban' ? leads : contracts;
  const firstLoad = active.loading && !active.data;

  return (
    <div className="space-y-6 h-full flex flex-col">
      <PageHeader
        title="Khách Hàng (CRM)"
        description="Quản lý Lead (Khách tiềm năng) & Hợp đồng đang chạy."
        actions={
          <>
            <div className="bg-slate-100 p-1 rounded-lg flex text-sm font-medium">
              <button
                onClick={() => setParams({ view: 'kanban' })}
                className={cn('px-3 py-1.5 rounded-md transition-colors flex items-center', viewType === 'kanban' ? 'bg-white shadow-sm text-slate-900' : 'text-slate-500')}
              >
                <Kanban size={16} className="mr-1.5" /> Pipeline Lead
              </button>
              <button
                onClick={() => setParams({ view: 'table' })}
                className={cn('px-3 py-1.5 rounded-md transition-colors flex items-center', viewType === 'table' ? 'bg-white shadow-sm text-slate-900' : 'text-slate-500')}
              >
                <List size={16} className="mr-1.5" /> Hợp Đồng
              </button>
            </div>
            {can('CUSTOMER_MANAGE') && (
              <Button onClick={() => setIsCreateOpen(true)} className="shadow-rose-200">
                <Plus size={18} className="mr-2" /> Thêm Mới
              </Button>
            )}
          </>
        }
      />

      {/* A reload keeps the board on screen; the spinner only covers the first load */}
      {firstLoad && <Spinner />}
      {active.error && <ErrorState error={active.error} onRetry={active.reload} />}

      {!firstLoad &&
        !active.error &&
        (viewType === 'kanban' ? (
          <>
            <div className="flex flex-wrap items-center gap-4">
              <Select aria-label="Người phụ trách" value={owner} onChange={(e) => setOwner(e.target.value)} className="w-56 text-sm">
                <option value="">Tất cả khách</option>
                {mine && <option value="mine">Khách của tôi</option>}
                <option value="none">Chưa giao</option>
                {staff.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </Select>
              <label className="flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
                <input type="checkbox" checked={showLost} onChange={(e) => setShowLost(e.target.checked)} className="accent-rose-600" />
                Hiện khách đã mất
              </label>
            </div>
            <LeadKanban
              leads={shownLeads}
              showLost={showLost}
              onMove={can('CUSTOMER_MANAGE') ? moveLead : undefined}
              canMove={(l) => !l.assigneeId || l.assigneeId === user?.staffId || can('CUSTOMER_ASSIGN')}
              onOpen={(l) => setOpenLeadId(l.id)}
              onOpenContract={setOpenId}
            />
          </>
        ) : (
          <>
            <label className="self-start flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
              <input type="checkbox" checked={weddingSoon} onChange={(e) => setWeddingSoon(e.target.checked)} className="accent-rose-600" />
              Cưới trong 30 ngày tới
            </label>
            <ContractTable
              contracts={shownContracts}
              emptyText={weddingSoon ? 'Không có đám cưới nào trong 30 ngày tới.' : 'Chưa có hợp đồng nào.'}
              onOpen={(c) => setOpenId(c.id)}
              onExport={setExporting}
              onDeliver={can('CONTRACT_DELIVER') ? deliver : undefined}
              deliveringId={deliveringId}
            />
          </>
        ))}

      <CreateLeadModal
        isOpen={isCreateOpen}
        onClose={() => setIsCreateOpen(false)}
        onCreated={() => {
          leads.reload();
          setParams({ view: 'kanban' });
        }}
      />
      {openLeadId && (
        <CustomerDetailPanel
          key={openLeadId + contractsVersion}
          leadId={openLeadId}
          onClose={() => setOpenLeadId(null)}
          onChanged={leads.reload}
          onOpenContract={setOpenId}
          onCreateContract={openCreateContract}
        />
      )}
      {openId && <ContractDetailPanel contractId={openId} onClose={() => setOpenId(null)} onChanged={replace} />}
      <ContractExportModal contract={exporting} onClose={() => setExporting(null)} />
    </div>
  );
}
