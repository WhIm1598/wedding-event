import { daysUntil } from './date';

const vndFormatter = new Intl.NumberFormat('vi-VN');

/** 25000000 -> "25.000.000đ" */
export const formatVND = (amount: number): string => `${vndFormatter.format(amount)}đ`;

/** CR-29: what a contract line costs after its whole-percent discount, rounded to the đồng like the backend */
export const lineAmount = (unitPrice: number, discountPercent = 0): number => Math.round((unitPrice * (100 - discountPercent)) / 100);

/** "10.000.000đ", or "10.000.000đ −15% = 8.500.000đ" for a discounted line (same text as the backend's print and history) */
export const formatLinePrice = (item: { unitPrice: number; discountPercent?: number; amount?: number }): string =>
  item.discountPercent
    ? `${formatVND(item.unitPrice)} −${item.discountPercent}% = ${formatVND(item.amount ?? lineAmount(item.unitPrice, item.discountPercent))}`
    : formatVND(item.unitPrice);

/** 25000000 -> "25tr" (compact, for charts) */
export const formatMillions = (amount: number): string => `${Math.round(amount / 1_000_000)} Triệu`;

/** "2026-06-28" -> "28/06/2026" */
export const formatDate = (iso: string | null | undefined): string => {
  if (!iso) return '—';
  const [y, m, d] = iso.slice(0, 10).split('-');
  return `${d}/${m}/${y}`;
};

/** ISO timestamp -> "14:30 28/6/26" in the browser's time zone */
export const formatDateTime = (iso: string): string => new Date(iso).toLocaleString('vi-VN', { dateStyle: 'short', timeStyle: 'short' });

/** Wedding date -> "Còn 23 ngày" / "Hôm nay" / "Đã cưới" (CR-01) */
export const weddingCountdown = (iso: string): string => {
  const days = daysUntil(iso);
  return days > 0 ? `Còn ${days} ngày` : days === 0 ? 'Hôm nay' : 'Đã cưới';
};

/** "14:30" -> { time: "02:30", period: "PM" } */
export const splitTime12h = (hhmm: string): { time: string; period: string } => {
  const [h, m] = hhmm.split(':').map(Number);
  const period = h >= 12 ? 'PM' : 'AM';
  const hour12 = h % 12 === 0 ? 12 : h % 12;
  return { time: `${String(hour12).padStart(2, '0')}:${String(m).padStart(2, '0')}`, period };
};

/** Relative time in Vietnamese, e.g. "10 phút trước" */
export const timeAgo = (iso: string): string => {
  const diffMin = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 60000));
  if (diffMin < 60) return `${diffMin} phút trước`;
  const diffHour = Math.round(diffMin / 60);
  if (diffHour < 24) return `${diffHour} giờ trước`;
  return `${Math.round(diffHour / 24)} ngày trước`;
};

/** Parses user-typed money like "25.000.000đ" or "25000000" */
export const parseMoney = (raw: FormDataEntryValue | null): number =>
  Number(String(raw ?? '').replace(/[^\d]/g, '')) || 0;
