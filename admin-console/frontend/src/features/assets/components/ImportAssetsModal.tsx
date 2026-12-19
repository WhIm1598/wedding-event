import { useState } from 'react';
import { Download, Upload } from 'lucide-react';
import { assetsApi } from '@/api/assets.api';
import { errorMessage } from '@/api/http';
import { useToast } from '@/contexts/ToastContext';
import { Badge, type BadgeVariant } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Modal } from '@/components/ui/Modal';
import { ASSET_CATEGORY } from '@/constants/labels';
import type { AssetImportResult, AssetImportStatus } from '@/types';

const STATUS: Record<AssetImportStatus, { label: string; variant: BadgeVariant }> = {
  NEW: { label: 'Mới', variant: 'success' },
  UPDATE: { label: 'Cập nhật', variant: 'info' },
  SKIP: { label: 'Bỏ qua (trùng mã)', variant: 'default' },
  ERROR: { label: 'Lỗi', variant: 'danger' },
};

/** The template's columns, in the order the import reads them (FN-ADM-ASSET-05) */
const TEMPLATE = '\uFEFFMã,Tên,Loại,Size,Số ngày giặt hấp\nVAY-101,Váy cưới đuôi cá ren Pháp,Váy,M,3\nVST-101,Vest xanh navy,Vest,48,1\nTB-101,Đèn flash Godox V1,Thiết bị,,0\n';

function downloadTemplate() {
  const url = URL.createObjectURL(new Blob([TEMPLATE], { type: 'text/csv;charset=utf-8' }));
  const a = Object.assign(document.createElement('a'), { href: url, download: 'mau-nhap-kho.csv' });
  a.click();
  URL.revokeObjectURL(url);
}

/** "data:...;base64,XXXX" → "XXXX" */
const toBase64 = (file: File) =>
  new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result).split(',')[1] ?? '');
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });

/** CR-19: pick a CSV / Excel file, preview what each row would do, then import the valid rows */
export function ImportAssetsModal({ onClose, onImported }: { onClose: () => void; onImported: () => void }) {
  const showToast = useToast();
  const [file, setFile] = useState<{ name: string; content: string }>();
  const [updateExisting, setUpdateExisting] = useState(false);
  const [preview, setPreview] = useState<AssetImportResult>();
  const [busy, setBusy] = useState(false);

  /** sheets undefined = let the backend pick the sheets laid out like the template */
  const check = async (next: { name: string; content: string }, update: boolean, sheets?: string[]) => {
    // the old preview stays on screen (greyed by busy) until the new one arrives, so the sheet list doesn't jump
    setBusy(true);
    try {
      setPreview(await assetsApi.importFile({ fileName: next.name, content: next.content, apply: false, updateExisting: update, sheets }));
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const pick = async (picked: File | undefined) => {
    if (!picked) return;
    if (picked.size > 2 * 1024 * 1024) {
      showToast('File tối đa 2 MB', 'error');
      return;
    }
    const next = { name: picked.name, content: await toBase64(picked) };
    setFile(next);
    setPreview(undefined); // another file: the old preview no longer applies
    check(next, updateExisting);
  };

  const apply = async () => {
    if (!file) return;
    setBusy(true);
    try {
      const done = await assetsApi.importFile({ fileName: file.name, content: file.content, apply: true, updateExisting, sheets: chosen });
      showToast(`Đã thêm ${done.created}, cập nhật ${done.updated}, bỏ qua ${done.skipped + done.errors} dòng`);
      onImported();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error'); // e.g. 409 when someone added the same code meanwhile
      check(file, updateExisting, chosen);
    } finally {
      setBusy(false);
    }
  };

  const toWrite = preview ? preview.created + preview.updated : 0;
  const many = (preview?.sheets.length ?? 0) > 1;
  // the sheets read by the last preview; sent again so applying reads exactly what was shown
  const chosen = many ? preview!.sheets.filter((s) => s.selected).map((s) => s.name!) : undefined;
  const toggle = (name: string, on: boolean) => {
    if (!file || !chosen) return;
    const next = on ? [...chosen, name] : chosen.filter((n) => n !== name);
    // keep the file's order
    check(file, updateExisting, preview!.sheets.map((s) => s.name!).filter((n) => next.includes(n)));
  };

  return (
    <Modal isOpen onClose={onClose} title="Nhập kho từ file">
      <div className="space-y-4">
        <p className="text-sm text-slate-600">
          File <b>.csv</b> hoặc <b>.xlsx</b>, dòng đầu là tiêu đề, các cột theo thứ tự: Mã, Tên, Loại (Váy / Vest / Thiết bị), Size, Số ngày giặt hấp. Tối đa 1.000 dòng.
        </p>
        <div className="flex flex-wrap gap-2">
          <Button type="button" variant="secondary" onClick={downloadTemplate}>
            <Download size={16} className="mr-2" /> Tải file mẫu
          </Button>
          <label className="inline-flex items-center px-4 py-2 rounded-lg border border-slate-200 text-sm font-medium text-slate-700 cursor-pointer hover:border-rose-300 focus-within:ring-2 focus-within:ring-rose-500">
            <Upload size={16} className="mr-2" /> {file ? file.name : 'Chọn file'}
            <input type="file" accept=".csv,.xlsx" className="sr-only" onChange={(e) => pick(e.target.files?.[0])} />
          </label>
        </div>
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input
            type="checkbox"
            checked={updateExisting}
            onChange={(e) => {
              setUpdateExisting(e.target.checked);
              if (file) check(file, e.target.checked, chosen);
            }}
            className="accent-rose-600 w-4 h-4"
          />
          Cập nhật tên, size, số ngày giặt hấp của món trùng mã (không chọn thì bỏ qua)
        </label>

        {busy && !preview && <p className="text-sm text-slate-500">Đang đọc file…</p>}
        {preview && many && (
          <fieldset className="border border-slate-200 rounded-lg p-3">
            <legend className="px-1 text-xs font-medium text-slate-500">Sheet cần nhập</legend>
            <div className="space-y-1.5">
              {preview.sheets.map((s) => (
                <label key={s.name} className="flex items-center gap-2 text-sm text-slate-700">
                  <input type="checkbox" checked={s.selected} disabled={busy} onChange={(e) => toggle(s.name!, e.target.checked)} className="accent-rose-600 w-4 h-4" />
                  <span className="font-medium">{s.name}</span>
                  <span className="text-xs text-slate-500">
                    · {s.rows > 1000 ? 'hơn 1.000' : s.rows} dòng · {s.matches ? 'đúng mẫu' : 'khác mẫu'}
                  </span>
                </label>
              ))}
            </div>
          </fieldset>
        )}
        {preview?.tooManyRows && (
          <p className="text-sm text-rose-600">
            {many ? 'Các sheet đã chọn có hơn 1.000 dòng, hãy bỏ bớt sheet.' : 'File có hơn 1.000 dòng, hãy chia thành nhiều file.'}
          </p>
        )}
        {preview && !preview.tooManyRows && (
          <>
            <p className="text-sm text-slate-700">
              Mới <b>{preview.created}</b> · Cập nhật <b>{preview.updated}</b> · Bỏ qua <b>{preview.skipped}</b> · Lỗi <b className="text-rose-600">{preview.errors}</b>
            </p>
            <div className="max-h-72 overflow-auto border border-slate-200 rounded-lg">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs text-slate-500 sticky top-0">
                  <tr>
                    <th className="px-3 py-2">Dòng</th>
                    <th className="px-3 py-2">Mã / Tên</th>
                    <th className="px-3 py-2">Kết quả</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {preview.rows.map((r) => (
                    <tr key={`${r.sheet}:${r.row}`}>
                      <td className="px-3 py-2 text-slate-400 align-top whitespace-nowrap">
                        {many && <span className="block text-xs">{r.sheet}</span>}
                        {r.row}
                      </td>
                      <td className="px-3 py-2 align-top">
                        <p className="font-medium text-slate-900">{r.code || '—'}</p>
                        <p className="text-xs text-slate-500">
                          {[r.name, r.category && ASSET_CATEGORY[r.category], r.size, r.maintenanceBufferDays != null && `${r.maintenanceBufferDays} ngày giặt`]
                            .filter(Boolean)
                            .join(' · ')}
                        </p>
                      </td>
                      <td className="px-3 py-2 align-top">
                        <Badge variant={STATUS[r.status].variant}>{STATUS[r.status].label}</Badge>
                        {r.error && <p className="text-xs text-rose-600 mt-1">{r.error}</p>}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}

        <Button type="button" className="w-full" disabled={!toWrite} loading={busy && !!preview} onClick={apply}>
          {toWrite ? `Nhập ${toWrite} dòng` : 'Chưa có dòng nào để nhập'}
        </Button>
      </div>
    </Modal>
  );
}
