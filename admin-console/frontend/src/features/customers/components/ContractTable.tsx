import { HeartHandshake, MessageCircle, PackageCheck, Phone, Printer } from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Card } from '@/components/ui/Card';
import { CONTRACT_STATUS } from '@/constants/labels';
import { formatDate, formatVND, weddingCountdown } from '@/lib/format';
import type { Contract } from '@/types';

const HEADERS = ['Thông tin Khách', 'Gói Dịch Vụ', 'Thanh Toán', 'Trạng Thái'];

interface Props {
  contracts: Contract[];
  emptyText: string;
  /** Opens the detail (CR-21) */
  onOpen: (c: Contract) => void;
  onExport: (c: Contract) => void;
  /** "Xác nhận bàn giao" (FN-ADM-CONTR-02); omitted without CONTRACT_DELIVER */
  onDeliver?: (c: Contract) => void;
  deliveringId?: string;
}

export function ContractTable({ contracts, emptyText, onOpen, onExport, onDeliver, deliveringId }: Props) {
  return (
    <Card className="overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="bg-slate-50 border-b border-slate-200">
              {HEADERS.map((h) => (
                <th key={h} className="py-4 px-6 text-xs font-bold text-slate-500 uppercase tracking-wider">
                  {h}
                </th>
              ))}
              <th className="py-4 px-6 text-xs font-bold text-slate-500 uppercase tracking-wider text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {contracts.length === 0 ? (
              <tr>
                <td colSpan={5} className="py-12 text-center text-slate-400">
                  <HeartHandshake size={48} className="mx-auto mb-3 text-slate-200" />
                  {emptyText}
                </td>
              </tr>
            ) : (
              contracts.map((c) => (
                <tr key={c.id} onClick={() => onOpen(c)} className="hover:bg-slate-50/50 transition-colors cursor-pointer">
                  <td className="py-4 px-6">
                    <div className="text-sm font-bold text-slate-900 flex items-center">
                      {/* The row is a mouse shortcut; the button is what the keyboard and screen readers use */}
                      <button type="button" className="font-bold text-left hover:text-rose-600" aria-label={`Xem chi tiết hợp đồng ${c.contractNumber} của ${c.customerName}`}>
                        {c.customerName}
                      </button>
                      {c.hasZalo && <span className="ml-2 bg-blue-100 text-blue-700 text-[10px] px-1.5 py-0.5 rounded font-bold uppercase tracking-wide">Zalo</span>}
                    </div>
                    <div className="text-xs text-slate-500 mt-1 flex items-center">
                      <Phone size={12} className="mr-1" /> {c.phone}
                    </div>
                    {c.eventDate && c.status !== 'CANCELLED' && (
                      <div className="text-xs text-slate-500 mt-1 whitespace-nowrap">
                        Cưới {formatDate(c.eventDate)} • <span className="font-medium text-rose-600">{weddingCountdown(c.eventDate)}</span>
                      </div>
                    )}
                  </td>
                  <td className="py-4 px-6">
                    <div className="text-sm font-medium text-slate-700" title={c.items.map((i) => i.packageName).join(', ')}>
                      {c.items[0]?.packageName}
                      {c.items.length > 1 && <span className="ml-1 whitespace-nowrap text-rose-600">+{c.items.length - 1} gói</span>}
                    </div>
                    <div className="text-xs text-slate-400 mt-1 font-mono">{c.contractNumber}</div>
                  </td>
                  <td className="py-4 px-6">
                    <div className="text-sm font-bold text-slate-900">{formatVND(c.totalAmount)}</div>
                    {c.status === 'CANCELLED' ? (
                      <div className="text-xs text-slate-500 mt-1">Studio giữ lại: {formatVND(c.paidAmount)}</div>
                    ) : c.remainingAmount === 0 ? (
                      <div className="text-xs text-emerald-600 mt-1 font-medium">Đã thanh toán đủ</div>
                    ) : (
                      <div className="text-xs text-rose-600 mt-1 font-medium">Còn nợ: {formatVND(c.remainingAmount)}</div>
                    )}
                  </td>
                  <td className="py-4 px-6">
                    <Badge variant={CONTRACT_STATUS[c.status].variant}>{CONTRACT_STATUS[c.status].label}</Badge>
                    {c.deliveredAt && c.remainingAmount > 0 && (
                      <div className="text-xs text-amber-700 mt-1 font-medium">Đã giao nhưng còn nợ {formatVND(c.remainingAmount)}</div>
                    )}
                  </td>
                  <td className="py-4 px-6" onClick={(e) => e.stopPropagation()}>
                    <div className="flex justify-end gap-2">
                      {onDeliver && (c.status === 'DEPOSITED' || c.status === 'IN_PROGRESS') && !c.deliveredAt && (
                        <button
                          onClick={() => onDeliver(c)}
                          disabled={deliveringId === c.id}
                          className="p-2 bg-emerald-50 text-emerald-700 rounded-lg hover:bg-emerald-100 transition-colors disabled:opacity-60"
                          title="Xác nhận bàn giao"
                          aria-label={`Xác nhận bàn giao hợp đồng ${c.contractNumber}`}
                        >
                          <PackageCheck size={16} />
                        </button>
                      )}
                      <button onClick={() => onExport(c)} className="p-2 bg-rose-50 text-rose-600 rounded-lg hover:bg-rose-100 transition-colors" title="Xuất hợp đồng">
                        <Printer size={16} />
                      </button>
                      {c.hasZalo && (
                        <a
                          href={`https://zalo.me/${c.phone}`}
                          target="_blank"
                          rel="noreferrer"
                          className="p-2 bg-blue-50 text-blue-600 rounded-lg hover:bg-blue-100 transition-colors"
                          title="Nhắn tin Zalo"
                        >
                          <MessageCircle size={16} />
                        </a>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </Card>
  );
}
