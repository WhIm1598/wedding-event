import { useState, type FormEvent } from 'react';
import { Copy, KeyRound, Pencil, Plus } from 'lucide-react';
import { errorMessage } from '@/api/http';
import { staffApi } from '@/api/staff.api';
import { usersApi } from '@/api/users.api';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Field, Input, Select } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { ErrorState, Spinner } from '@/components/ui/States';
import { accessLabel, PERMISSION_GROUPS, PERMISSION_TEMPLATES, TEMPLATE_IDS, templateOf } from '@/constants/permissions';
import type { CreatedAccount, Permission, StudioRole, UserAccount } from '@/types';

const formatLogin = (iso: string | null) => (iso ? new Date(iso).toLocaleString('vi-VN', { dateStyle: 'short', timeStyle: 'short' }) : 'Chưa đăng nhập');

/** FN-ADM-USER-01: Cài đặt → Tài khoản */
export function AccountsSection() {
  const showToast = useToast();
  // shortcut: one page of 100 accounts, add paging when a studio has more
  const { data, loading, error, reload } = useAsync(() => usersApi.list({ size: 100 }));
  const [editing, setEditing] = useState<UserAccount | 'new' | null>(null);
  const [issued, setIssued] = useState<CreatedAccount | null>(null);
  // Accounts from before CR-24 may still lack a profile; locked ones don't need one
  const unlinked = (data?.items ?? []).filter((u) => u.isActive && u.role === 'ROLE_STAFF' && !u.staffId);

  const resetPassword = async (u: UserAccount) => {
    if (!window.confirm(`Đặt lại mật khẩu cho ${u.name}? Mọi phiên đăng nhập của tài khoản sẽ kết thúc.`)) return;
    try {
      setIssued(await usersApi.resetPassword(u.id));
    } catch (err) {
      showToast(errorMessage(err), 'error');
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between mb-4 border-b border-slate-100 pb-2">
        <h3 className="text-lg font-bold text-slate-900">Tài khoản đăng nhập</h3>
        <Button onClick={() => setEditing('new')}>
          <Plus size={16} className="mr-1" /> Thêm
        </Button>
      </div>

      {unlinked.length > 0 && (
        <div className="mb-3 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          Các tài khoản nhân viên sau chưa gắn hồ sơ nhân sự nên không thấy lịch được phân công: <b>{unlinked.map((u) => u.name).join(', ')}</b>. Bấm sửa để gắn.
        </div>
      )}

      {loading && <Spinner />}
      {error && <ErrorState error={error} onRetry={reload} />}

      <ul className="divide-y divide-slate-100">
        {data?.items.map((u) => (
          <li key={u.id} className="py-3 flex items-center gap-3">
            <div className="flex-1 min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <span className="font-medium text-slate-900">{u.name}</span>
                <Badge variant={accessLabel(u).variant}>{accessLabel(u).label}</Badge>
                {!u.isActive && <Badge variant="danger">Đã khóa</Badge>}
              </div>
              <p className="text-sm text-slate-500 truncate">
                {u.email}
                {u.staffCode && ` · ${u.staffCode} ${u.staffName}`}
                {u.staffPosition && ` (${u.staffPosition})`}
              </p>
              <p className="text-xs text-slate-400">Đăng nhập gần nhất: {formatLogin(u.lastLoginAt)}</p>
            </div>
            <button onClick={() => setEditing(u)} className="p-2 text-slate-400 hover:text-slate-700" title="Sửa" aria-label={`Sửa ${u.name}`}>
              <Pencil size={16} />
            </button>
            <button onClick={() => resetPassword(u)} className="p-2 text-slate-400 hover:text-slate-700" title="Đặt lại mật khẩu" aria-label={`Đặt lại mật khẩu ${u.name}`}>
              <KeyRound size={16} />
            </button>
          </li>
        ))}
      </ul>

      {editing && (
        <AccountFormModal
          account={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(created) => {
            setEditing(null);
            if (created) setIssued(created);
            else showToast('Đã cập nhật tài khoản');
            reload();
          }}
        />
      )}
      {issued && <TemporaryPasswordModal issued={issued} onClose={() => setIssued(null)} />}
    </div>
  );
}

/** Also opened from a staff card ("Cấp tài khoản") with the profile preset (CR-24) */
export function AccountFormModal({
  account,
  preset,
  onClose,
  onSaved,
}: {
  account: UserAccount | null;
  preset?: { name: string; staffId: string };
  onClose: () => void;
  onSaved: (created?: CreatedAccount) => void;
}) {
  const showToast = useToast();
  const [saving, setSaving] = useState(false);
  const { data: staff = [] } = useAsync(() => staffApi.list());
  const [role, setRole] = useState<StudioRole>(account?.role ?? 'ROLE_STAFF');
  // A manager demoted here starts from the staff template, not from every permission
  const [permissions, setPermissions] = useState<Permission[]>(
    account?.role === 'ROLE_STAFF' ? account.permissions : PERMISSION_TEMPLATES.STAFF.permissions,
  );
  const access = role === 'ROLE_ADMIN' ? 'ADMIN' : (templateOf(permissions) ?? 'CUSTOM');
  const pickAccess = (value: string) => {
    setRole(value === 'ADMIN' ? 'ROLE_ADMIN' : 'ROLE_STAFF');
    const template = TEMPLATE_IDS.find((id) => id === value);
    if (template) setPermissions(PERMISSION_TEMPLATES[template].permissions);
  };
  const toggle = (id: Permission) => setPermissions((prev) => (prev.includes(id) ? prev.filter((p) => p !== id) : [...prev, id]));
  const [isActive, setIsActive] = useState(account?.isActive ?? true);
  const [staffId, setStaffId] = useState(account?.staffId ?? preset?.staffId ?? '');
  // A new staff account without a profile gets one, which needs a phone
  const needsPhone = !account && role === 'ROLE_STAFF' && !staffId;

  // An old account without a profile can still be locked, e.g. when someone leaves
  const needsProfile = !!account && role === 'ROLE_STAFF' && (isActive || !!account.staffId);

  const submit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    const common = {
      name: String(fd.get('name')).trim(),
      role,
      staffId: staffId || null,
      permissions: role === 'ROLE_STAFF' ? permissions : [],
    };
    setSaving(true);
    try {
      if (account) {
        await usersApi.update(account.id, { ...common, isActive });
        onSaved();
      } else {
        onSaved(await usersApi.create({ ...common, email: String(fd.get('email')).trim(), phone: needsPhone ? String(fd.get('phone')) : null }));
      }
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={account ? 'Sửa tài khoản' : 'Thêm tài khoản'}>
      <form onSubmit={submit} className="space-y-4">
        <Field label="Email đăng nhập" required>
          <Input name="email" type="email" defaultValue={account?.email} disabled={!!account} required={!account} maxLength={255} />
        </Field>
        <Field label="Họ tên" required>
          <Input name="name" defaultValue={account?.name ?? preset?.name} required maxLength={100} />
        </Field>
        <Field label="Quyền" required>
          <Select value={access} onChange={(e) => pickAccess(e.target.value)} aria-label="Quyền">
            <option value="ADMIN">Quản lý (toàn quyền)</option>
            {TEMPLATE_IDS.map((id) => (
              <option key={id} value={id}>
                {PERMISSION_TEMPLATES[id].label} (mẫu)
              </option>
            ))}
            {access === 'CUSTOM' && <option value="CUSTOM">Tùy chỉnh</option>}
          </Select>
        </Field>
        {role === 'ROLE_STAFF' && (
          <div className="rounded-lg border border-slate-200 p-3 grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-3">
            {PERMISSION_GROUPS.map((g) => (
              <fieldset key={g.label}>
                <legend className="text-xs font-bold text-slate-500 uppercase mb-1">{g.label}</legend>
                {g.items.map((p) => (
                  <label key={p.id} className="flex items-center gap-2 py-1 text-sm text-slate-700">
                    <input type="checkbox" checked={permissions.includes(p.id)} onChange={() => toggle(p.id)} className="rounded accent-rose-600" />
                    {p.label}
                  </label>
                ))}
              </fieldset>
            ))}
          </div>
        )}
        <Field label="Hồ sơ nhân sự (để nhân viên chỉ thấy lịch của mình)" required={needsProfile}>
          <Select name="staffId" value={staffId} onChange={(e) => setStaffId(e.target.value)} required={needsProfile}>
            <option value="">{role === 'ROLE_STAFF' ? (account ? '— Chọn hồ sơ —' : '— Tạo hồ sơ mới —') : '— Không gắn —'}</option>
            {staff.map((s) => (
              <option key={s.id} value={s.id}>
                {s.code} · {s.name}
              </option>
            ))}
          </Select>
        </Field>
        {needsPhone && (
          <Field label="Số điện thoại (cho hồ sơ nhân sự mới)" required>
            <Input name="phone" type="tel" pattern="0[35789][0-9]{8}" placeholder="09xxxxxxxx" required />
          </Field>
        )}
        {account && (
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} className="rounded" />
            Đang hoạt động (bỏ chọn để khóa tài khoản và đăng xuất mọi thiết bị)
          </label>
        )}
        <div className="flex justify-end gap-3 pt-2">
          <Button type="button" variant="ghost" onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={saving}>
            {account ? 'Lưu' : 'Tạo tài khoản'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

/** One account, or every manager of a new studio (FN-PLT-01); passwords are shown only here */
export function TemporaryPasswordModal({ issued, onClose }: { issued: CreatedAccount | CreatedAccount[]; onClose: () => void }) {
  const showToast = useToast();
  const accounts = Array.isArray(issued) ? issued : [issued];
  const copy = (password: string) =>
    navigator.clipboard.writeText(password).then(
      () => showToast('Đã sao chép mật khẩu tạm'),
      () => showToast('Không sao chép được, hãy chép tay', 'error'),
    );

  return (
    <Modal isOpen onClose={onClose} title={accounts.length > 1 ? 'Mật khẩu tạm của các quản lý' : 'Mật khẩu tạm'}>
      <div className="space-y-4 text-sm text-slate-600">
        <p>
          Mật khẩu <b>chỉ hiện một lần</b>; người dùng phải đổi khi đăng nhập lần đầu.
        </p>
        {accounts.map((a) => (
          <div key={a.user.id}>
            <p className="mb-1">
              Gửi cho <b>{a.user.name}</b> ({a.user.email})
            </p>
            <div className="flex items-center gap-2">
              <code className="flex-1 px-4 py-3 bg-slate-100 rounded-lg text-lg font-mono text-slate-900 select-all">{a.temporaryPassword}</code>
              <Button type="button" variant="ghost" onClick={() => copy(a.temporaryPassword)} aria-label={`Sao chép mật khẩu tạm của ${a.user.email}`}>
                <Copy size={18} />
              </Button>
            </div>
          </div>
        ))}
        <div className="flex justify-end">
          <Button onClick={onClose}>Đã lưu lại</Button>
        </div>
      </div>
    </Modal>
  );
}
