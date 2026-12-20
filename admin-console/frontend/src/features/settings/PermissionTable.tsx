import { Fragment, useEffect, useRef } from 'react';
import { CheckCircle2, Minus } from 'lucide-react';
import { PERMISSION_GROUPS } from '@/constants/permissions';
import type { Permission } from '@/types';

const CHECKBOX = 'w-4 h-4 rounded accent-rose-600 cursor-pointer';

/** Read-only comparison: one icon column per entry, grouped like PERMISSION_GROUPS (CR-22) */
export function PermissionTable({ columns }: { columns: Array<{ label: string; granted: (p: Permission) => boolean }> }) {
  return (
    <div className="rounded-lg border border-slate-200 overflow-hidden">
      <table className="w-full text-sm">
        <thead className="bg-slate-50 text-xs font-bold uppercase tracking-wider text-slate-500">
          <tr>
            <th className="px-3 py-2.5 text-left">Quyền</th>
            {columns.map((c) => (
              <th key={c.label} className="px-2 py-2.5 text-center w-20">
                {c.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {PERMISSION_GROUPS.map((g) => (
            <Fragment key={g.label}>
              <tr className="bg-slate-50/60">
                <th scope="rowgroup" colSpan={columns.length + 1} className="px-3 py-2 text-left text-xs font-bold uppercase tracking-wider text-slate-500">
                  {g.label}
                </th>
              </tr>
              {g.items.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50">
                  <td className="px-3 py-2 text-slate-700">{p.label}</td>
                  {columns.map((c) => (
                    <td key={c.label} className="px-2 py-2">
                      {c.granted(p.id) ? (
                        <CheckCircle2 size={18} className="mx-auto text-emerald-500" aria-label="Có" />
                      ) : (
                        <Minus size={18} className="mx-auto text-slate-300" aria-label="Không" />
                      )}
                    </td>
                  ))}
                </tr>
              ))}
            </Fragment>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Editable: one card per group, two columns from tablet width up, so the page stays short (Phân Quyền) */
export function PermissionCards({ value, onChange }: { value: Permission[]; onChange: (next: Permission[]) => void }) {
  return (
    <div className="md:columns-2 gap-4">
      {PERMISSION_GROUPS.map((g) => (
        <section key={g.label} className="break-inside-avoid mb-4 rounded-lg border border-slate-200 overflow-hidden">
          <label className="flex items-center justify-between gap-3 px-3 py-2 bg-slate-50 text-xs font-bold uppercase tracking-wider text-slate-500 cursor-pointer">
            {g.label}
            <GroupCheckbox ids={g.items.map((p) => p.id)} label={g.label} value={value} onChange={onChange} />
          </label>
          <div className="divide-y divide-slate-100 border-t border-slate-100">
            {g.items.map((p) => (
              <label key={p.id} className="flex items-start gap-2.5 px-3 py-2 text-sm text-slate-700 hover:bg-slate-50 cursor-pointer">
                <input
                  type="checkbox"
                  className={CHECKBOX + ' mt-0.5 shrink-0'}
                  checked={value.includes(p.id)}
                  onChange={(e) => onChange(e.target.checked ? [...value, p.id] : value.filter((x) => x !== p.id))}
                />
                {p.label}
              </label>
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}

/** On when the whole group is on, half when part of it is; a click turns the group fully on, then fully off */
function GroupCheckbox({ ids, label, value, onChange }: { ids: Permission[]; label: string; value: Permission[]; onChange: (next: Permission[]) => void }) {
  const on = ids.filter((id) => value.includes(id)).length;
  const ref = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (ref.current) ref.current.indeterminate = on > 0 && on < ids.length;
  }, [on, ids.length]);
  return (
    <input
      ref={ref}
      type="checkbox"
      className={CHECKBOX}
      aria-label={`Cả nhóm ${label}`}
      checked={on === ids.length}
      onChange={() => onChange(on === ids.length ? value.filter((p) => !ids.includes(p)) : [...value.filter((p) => !ids.includes(p)), ...ids])}
    />
  );
}
