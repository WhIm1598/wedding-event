import { useEffect, useState } from 'react';
import { errorMessage } from '@/api/http';
import { usersApi } from '@/api/users.api';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Field, Select } from '@/components/ui/Form';
import { ErrorState, Spinner } from '@/components/ui/States';
import { accessLabel, PERMISSION_TEMPLATES, TEMPLATE_IDS } from '@/constants/permissions';
import type { Permission } from '@/types';
import { PermissionCards, PermissionTable } from './PermissionTable';

export const UNSAVED = 'Quyền vừa chỉnh chưa được lưu. Bỏ các thay đổi này?';

const same = (a: Permission[], b: Permission[]) => a.length === b.length && a.every((p) => b.includes(p));

/** Cài đặt → Phân Quyền: one staff account's permissions, full labels (CR-22); the account popup only picks the role */
export function PermissionsSection({
  accountId,
  onAccountChange,
  onDirtyChange,
}: {
  accountId?: string;
  onAccountChange: (id: string) => void;
  /** so the settings menu can ask before leaving with unsaved ticks */
  onDirtyChange: (dirty: boolean) => void;
}) {
  const showToast = useToast();
  // shortcut: one page of 100 accounts, like the account list
  const { data, loading, error, reload } = useAsync(() => usersApi.list({ size: 100 }));
  const staff = (data?.items ?? []).filter((u) => u.role === 'ROLE_STAFF');
  const account = staff.find((u) => u.id === accountId) ?? staff[0];
  const [draft, setDraft] = useState<Permission[]>([]);
  const [saving, setSaving] = useState(false);
  useEffect(() => setDraft(account?.permissions ?? []), [account]);
  const dirty = !!account && !same(draft, account.permissions);
  useEffect(() => onDirtyChange(dirty), [dirty, onDirtyChange]);

  const pick = (id: string) => {
    if (dirty && !window.confirm(UNSAVED)) return;
    onAccountChange(id);
  };

  const save = async () => {
    if (!account) return;
    setSaving(true);
    try {
      const { name, role, isActive, staffId } = account;
      await usersApi.update(account.id, { name, role, isActive, staffId, permissions: draft });
      showToast(`Đã lưu quyền của ${account.name}`);
      reload();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <h3 className="text-lg font-bold text-slate-900 mb-2 border-b border-slate-100 pb-2">Phân Quyền</h3>
      <p className="text-sm text-slate-600 mb-4">
        Chọn một tài khoản nhân viên rồi bật/tắt từng quyền. Quản lý luôn có mọi quyền; chỉ Quản lý được quản lý tài khoản, cài đặt studio và
        Zalo OA.
      </p>

      {loading && !data && <Spinner />}
      {error && <ErrorState error={error} onRetry={reload} />}
      {data && !account && <p className="text-sm text-slate-500 mb-4">Chưa có tài khoản nhân viên. Thêm ở mục Tài Khoản.</p>}

      {account && (
        <div className="space-y-4">
          <Field label="Tài khoản">
            <Select value={account.id} onChange={(e) => pick(e.target.value)} aria-label="Tài khoản">
              {staff.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.name} — {accessLabel(u).label}
                  {u.isActive ? '' : ' (đã khóa)'}
                </option>
              ))}
            </Select>
          </Field>
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-sm text-slate-500 mr-1">Áp nhanh mẫu:</span>
            {TEMPLATE_IDS.map((id) => (
              <Button key={id} type="button" variant="outline" className="py-1.5 text-sm" onClick={() => setDraft(PERMISSION_TEMPLATES[id].permissions)}>
                {PERMISSION_TEMPLATES[id].label}
              </Button>
            ))}
          </div>
          <p className="text-sm text-slate-500 flex items-center gap-2 flex-wrap">
            Đang chỉnh: <b className="text-slate-800">{account.name}</b>
            <Badge variant={accessLabel({ role: 'ROLE_STAFF', permissions: draft }).variant}>
              {accessLabel({ role: 'ROLE_STAFF', permissions: draft }).label}
            </Badge>
            <span>· {draft.length} quyền</span>
          </p>

          <PermissionCards value={draft} onChange={setDraft} />

          {/* stays at the bottom of the screen on long lists, so phones don't scroll down to save */}
          <div className="sticky bottom-0 -mx-6 px-6 py-3 bg-white/95 backdrop-blur border-t border-slate-100 flex items-center justify-end gap-3">
            {dirty && <span className="mr-auto text-xs text-amber-700 whitespace-nowrap">Chưa lưu</span>}
            <Button type="button" variant="ghost" className="whitespace-nowrap" disabled={!dirty || saving} onClick={() => setDraft(account.permissions)}>
              Hủy<span className="hidden xl:inline">&nbsp;thay đổi</span>
            </Button>
            <Button type="button" className="whitespace-nowrap" disabled={!dirty} loading={saving} onClick={save}>
              Lưu quyền
            </Button>
          </div>
        </div>
      )}

      <details className="mt-6 group">
        <summary className="cursor-pointer text-sm font-medium text-rose-600 hover:text-rose-700">Xem các mẫu quyền (Quản lý, Leader, Nhân viên)</summary>
        <div className="mt-3">
          <PermissionTable
            columns={[
              { label: 'Quản lý', granted: () => true },
              ...TEMPLATE_IDS.map((id) => ({ label: PERMISSION_TEMPLATES[id].label, granted: (p: Permission) => PERMISSION_TEMPLATES[id].permissions.includes(p) })),
            ]}
          />
        </div>
      </details>
    </div>
  );
}
