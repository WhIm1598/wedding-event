import { useState, type DragEvent } from 'react';
import { Phone, UserRound } from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Card } from '@/components/ui/Card';
import { LEAD_STAGES, LOST_STAGE } from '@/constants/labels';
import { formatDate, weddingCountdown } from '@/lib/format';
import { cn } from '@/lib/cn';
import type { Lead, LeadStage } from '@/types';
import { paidLabel } from './CustomerDetailPanel';

interface Props {
  leads: Lead[];
  showLost: boolean;
  onMove?: (leadId: string, stage: LeadStage) => void;
  /** CR-35: someone else's customer stays put; every card moves when left out */
  canMove?: (lead: Lead) => boolean;
  onOpen: (lead: Lead) => void;
  onOpenContract: (contractId: string) => void;
}

/** 5-column CRM pipeline with HTML5 drag & drop (FN-ADM-CRM-01); read-only without onMove; showLost adds the "Đã mất" column */
export function LeadKanban({ leads, showLost, onMove, canMove = () => true, onOpen, onOpenContract }: Props) {
  const [dragOver, setDragOver] = useState<LeadStage | null>(null);

  const handleDrop = (e: DragEvent, stage: LeadStage) => {
    e.preventDefault();
    setDragOver(null);
    if (!onMove) return;
    const leadId = e.dataTransfer.getData('text/plain');
    const lead = leads.find((l) => l.id === leadId);
    if (lead && lead.stage !== stage && canMove(lead)) onMove(leadId, stage);
  };

  return (
    <div className="flex-1 overflow-x-auto pb-4">
      <div className="flex gap-6 h-full min-w-max">
        {(showLost ? [...LEAD_STAGES, LOST_STAGE] : LEAD_STAGES).map((stage) => {
          const items = leads.filter((l) => l.stage === stage.id);
          return (
            <div
              key={stage.id}
              onDragOver={(e) => {
                if (!onMove) return;
                e.preventDefault();
                setDragOver(stage.id);
              }}
              onDragLeave={() => setDragOver(null)}
              onDrop={(e) => handleDrop(e, stage.id)}
              className={cn('w-72 bg-slate-100/80 rounded-xl flex flex-col p-4 transition-colors', dragOver === stage.id && 'bg-rose-50 ring-2 ring-rose-200')}
            >
              <h4 className="font-bold text-slate-700 mb-4 flex items-center justify-between">
                {stage.label}
                <span className="bg-white text-slate-500 text-xs px-2 py-0.5 rounded-full shadow-sm">{items.length}</span>
              </h4>
              <div className="flex-1 overflow-y-auto space-y-3">
                {items.length === 0 ? (
                  <div className="text-center py-6 border-2 border-dashed border-slate-200 rounded-lg text-slate-400 text-sm">{onMove ? 'Kéo thả lead vào đây' : 'Chưa có lead'}</div>
                ) : (
                  items.map((lead) => (
                    <Card
                      key={lead.id}
                      draggable={!!onMove && canMove(lead)}
                      onDragStart={(e) => e.dataTransfer.setData('text/plain', lead.id)}
                      onClick={() => onOpen(lead)}
                      title={onMove && !canMove(lead) ? `Khách này do ${lead.assigneeName ?? 'người khác'} phụ trách` : undefined}
                      className={cn('p-4 hover:border-rose-300 hover:shadow-md transition-all group cursor-pointer', onMove && canMove(lead) && 'active:cursor-grabbing')}
                    >
                      <div className="flex justify-between items-start mb-2 gap-2">
                        <p className="font-bold text-sm text-slate-900 group-hover:text-rose-600 transition-colors">{lead.name}</p>
                        <span className="text-[10px] text-slate-400 whitespace-nowrap">{formatDate(lead.createdAt)}</span>
                      </div>
                      <p className="text-xs text-slate-500 flex items-center">
                        <Phone size={12} className="mr-1" /> {lead.phone}
                        {lead.hasZalo && <span className="ml-2 bg-blue-100 text-blue-700 text-[10px] px-1.5 rounded font-bold">ZALO</span>}
                      </p>
                      {lead.contract && (
                        <p className="text-xs text-slate-500 mt-1">
                          <button
                            className="font-medium text-rose-600 hover:underline"
                            onClick={(e) => {
                              e.stopPropagation();
                              onOpenContract(lead.contract!.id);
                            }}
                          >
                            {lead.contract.contractNumber}
                          </button>
                          {lead.contractCount > 1 && ` +${lead.contractCount - 1}`} • {paidLabel(lead.contract)}
                        </p>
                      )}
                      {lead.eventDate && (
                        <p className="text-xs text-slate-500 mt-1">
                          Cưới {formatDate(lead.eventDate)} • <span className="font-medium text-rose-600">{weddingCountdown(lead.eventDate)}</span>
                        </p>
                      )}
                      <div className="mt-3 pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
                        {lead.interest ? <Badge>{lead.interest}</Badge> : <span />}
                        <span className={cn('text-xs flex items-center gap-1 truncate', lead.assigneeName ? 'text-slate-600' : 'text-slate-400 italic')}>
                          <UserRound size={12} className="shrink-0" /> {lead.assigneeName ?? 'Chưa giao'}
                        </span>
                      </div>
                    </Card>
                  ))
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
