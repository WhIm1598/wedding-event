import { env } from '@/config/env';
import { todayISO } from '@/lib/date';
import { formatVND } from '@/lib/format';
import { authApi } from './auth.api';
import { ApiError, http } from './http';
import { addContractEvent, applyMockPayment, db, delay, nextId } from './mock/db';
import type { CreateTransactionRequest, FinancialSummary, Transaction } from '@/types';

export const financialsApi = {
  /** GET /admin/financials/transactions */
  listTransactions(): Promise<Transaction[]> {
    if (!env.useMock) return http.get('/admin/financials/transactions');
    const supplierName = (id?: string | null) => db.suppliers.find((s) => s.id === id)?.name ?? null;
    return delay([...db.transactions].sort((a, b) => b.transactionDate.localeCompare(a.transactionDate))
      .map((t) => ({ ...t, supplierName: supplierName(t.supplierId) })));
  },

  /** GET /admin/financials/summary */
  getSummary(): Promise<FinancialSummary> {
    if (!env.useMock) return http.get('/admin/financials/summary');
    const totalIncome = 245_000_000;
    const totalExpense = 82_500_000;
    return delay({ periodLabel: `Tháng ${new Date().getMonth() + 1}`, totalIncome, totalExpense, netProfit: totalIncome - totalExpense });
  },

  /** POST /admin/financials/transactions (FN-ADM-FIN-01) — INCOME with contractId reduces contract debt and moves the customer */
  async create(req: CreateTransactionRequest): Promise<Transaction> {
    if (!env.useMock) return http.post('/admin/financials/transactions', req);
    if (req.transactionDate > todayISO()) throw new ApiError(400, 'BAD_REQUEST', 'Ngày giao dịch không được sau ngày hôm nay');

    if (req.supplierId && req.type !== 'EXPENSE') throw new ApiError(400, 'BAD_REQUEST', 'Chỉ phiếu chi mới gắn nhà cung cấp');
    const supplier = req.supplierId ? db.suppliers.find((s) => s.id === req.supplierId) : undefined;
    if (req.supplierId && !supplier) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy nhà cung cấp');
    const contract = req.contractId ? db.contracts.find((c) => c.id === req.contractId) : undefined;
    if (contract && req.type === 'INCOME') {
      if (contract.status === 'COMPLETED' || contract.status === 'CANCELLED') {
        const state = contract.status === 'CANCELLED' ? 'đã hủy' : 'đã hoàn tất';
        throw new ApiError(409, 'CONTRACT_NOT_PAYABLE', `Hợp đồng ${contract.contractNumber} ${state}, không thể ghi thêm khoản thu`);
      }
      if (req.amount > contract.remainingAmount) {
        throw new ApiError(400, 'PAYMENT_EXCEEDS_REMAINING', 'Số tiền thu vượt quá công nợ còn lại của hợp đồng');
      }
    }
    const id = nextId('trx');
    const trx: Transaction = { ...req, id, code: id.toUpperCase(), supplierName: supplier?.name ?? null };
    const actor = (await authApi.me())?.name ?? null;
    db.transactions.push({ ...trx, recordedBy: actor });

    if (contract && req.type === 'INCOME') {
      applyMockPayment(contract, req.amount);
      addContractEvent(contract.id, `Thu ${formatVND(req.amount)}: ${req.description}`, actor);
    }
    return delay(trx);
  },
};
