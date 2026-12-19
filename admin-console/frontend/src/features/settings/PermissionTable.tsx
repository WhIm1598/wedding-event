import { Fragment, useEffect, useRef } from 'react';
import { CheckCircle2, Minus } from 'lucide-react';
import { PERMISSION_GROUPS } from '@/constants/permissions';
import type { Permission } from '@/types';

type Props =
  /** Read-only: one icon column per entry (the Phân Quyền tab) */
  | { columns: Array<{ label: string; granted: (p: Permission) => boolean }> }
  /** Editable: one checkbox column for one account (Tài Khoản → Sửa) */
  | { value: Permission[]; onChange: (next: Permission[]) => void };

const CHECKBOX = 'w-4 h-4 rounded accent-rose-600 cursor-pointer';

/** The permissions of spec §1.5 as one table, grouped like PERMISSION_GROUPS (CR-22) */
export function PermissionTable(props: Props) {
  const editable = 'value' in props;
  const heads = editable ? ['Cho phép'] : props.columns.map((c) => c.label);

  return (
    <div className="rounded-lg border border-slate-200 overflow-hidden">
      <table className="w-full text-sm">
        <thead className="bg-slate-50 text-xs font-bold uppercase tracking-wider text-slate-500">
          <tr>
            <th className="px-3 py-2.5 text-left">Quyền</th>
            {heads.map((h) => (
              <th key={h} className="px-2 py-2.5 text-center w-20">
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {PERMISSION_GROUPS.map((g) => {
            const ids = g.items.map((p) => p.id);
            return (
              <Fragment key={g.label}>
                <tr className="bg-slate-50/60">
                  <th scope="rowgroup" className="px-3 py-2 text-left text-xs font-bold uppercase tracking-wider text-slate-500">
                    {g.label}
                  </th>
                  {editable ? (
                    <td className="px-2 py-2 text-center">
                      <GroupCheckbox ids={ids} label={g.label} value={props.value} onChange={props.onChange} />
                    </td>
                  ) : (
                    heads.map((h) => <td key={h} />)
                  )}
                </tr>
                {g.items.map((p) =>
                  editable ? (
                    <tr key={p.id} className="hover:bg-slate-50">
                      <td colSpan={2} className="p-0">
                        {/* the whole row toggles */}
                        <label className="flex items-center justify-between gap-3 px-3 py-2 cursor-pointer text-slate-700">
                          <span>{p.label}</span>
                          <span className="w-20 shrink-0 -mr-3 flex justify-center">
                            <input
                              type="checkbox"
                              className={CHECKBOX}
                              checked={props.value.includes(p.id)}
                              onChange={(e) =>
                                props.onChange(e.target.checked ? [...props.value, p.id] : props.value.filter((x) => x !== p.id))
                              }
                            />
                          </span>
                        </label>
                      </td>
                    </tr>
                  ) : (
                    <tr key={p.id} className="hover:bg-slate-50">
                      <td className="px-3 py-2 text-slate-700">{p.label}</td>
                      {props.columns.map((c) => (
                        <td key={c.label} className="px-2 py-2">
                          {c.granted(p.id) ? (
                            <CheckCircle2 size={18} className="mx-auto text-emerald-500" aria-label="Có" />
                          ) : (
                            <Minus size={18} className="mx-auto text-slate-300" aria-label="Không" />
                          )}
                        </td>
                      ))}
                    </tr>
                  ),
                )}
              </Fragment>
            );
          })}
        </tbody>
      </table>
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
