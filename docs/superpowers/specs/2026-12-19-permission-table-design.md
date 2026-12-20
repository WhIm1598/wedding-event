# Permission table — design (approved 2026-12-19)

## Why
The owner finds the permission toggles hard to read: in *Cài đặt → Tài Khoản → Sửa* the checkboxes sit in two ragged columns,
and *Cài đặt → Phân Quyền* shows green ✅ emoji that don't match the app's look. Goal: both read as one clean table in the app's
own style. Anti-goal: any change to what is saved or who may do what.

## Approaches
- **A. A table inside "Sửa tài khoản"**, one row per permission, one checkbox column — **picked** by the owner.
- B. An editable matrix of every staff account on the Phân Quyền tab — not picked: a new screen, cramped with many staff or on phones.

## Design
- One shared component used in both places: read-only for the Phân Quyền tab (columns Quản lý / Leader / Nhân viên), editable for one
  account (column "Cho phép").
- Header row like the contract table (`bg-slate-50`, xs uppercase bold slate-500); rounded bordered box like the import preview.
- Group rows ("HỢP ĐỒNG", …): xs uppercase bold slate-500 on a lighter background. Editable: a group checkbox switches the whole
  group (indeterminate when part of it is on).
- Read-only cells: `CheckCircle2` emerald (as the package features list) for granted, a light slate dash for not. No emoji.
- Editable cells: the app's rose checkbox (`accent-rose-600`); the whole row is the label, so clicking anywhere on it toggles.
- Row hover `bg-slate-50`; long labels wrap, the check column stays narrow and aligned (phones too).
- Unchanged: permission list, templates, saving, backend.

## Also in this change
`admin-console/frontend/nginx.conf`: `try_files $uri /index.html` (drop `$uri/`). Today reloading `/assets` (the Kho page) hits the
build's `assets/` folder and nginx answers 403.

## Update 2026-12-20: permissions are edited on the Phân Quyền page (owner picked option 1)
Why: inside the account popup the table meant scrolling up and down, and short chip labels were hard to understand.
- Approaches: (1) Phân Quyền edits one account's permissions, full labels: **picked**; (2) studio-defined roles that accounts
  follow: not picked, it needs new tables and loses per-person tuning (CR-22 "không làm").
- Account popup: only "Vai trò" (Quản lý / Leader / Nhân viên, Tùy chỉnh when customized) + a hint pointing to Phân Quyền.
- Account list: a shield button per staff account opens Phân Quyền with that account selected.
- Phân Quyền: account picker, "Áp mẫu" buttons, the editable table, a sticky save bar (Hủy thay đổi / Lưu quyền, disabled until
  something changes); switching account with unsaved changes asks first; the template comparison sits in a collapsed "Xem các mẫu quyền".
- Saving reuses PATCH /admin/users/{id} with the account's other fields unchanged. No backend change.
- Follow-up 2026-12-20 (owner approved): the editable list is one card per group in two CSS columns from tablet width
  (`md:columns-2`, cards never split), checkbox before the full label; the Phân Quyền tab widens to `max-w-6xl` with a 1/4 menu.
  Desktop list height ~1,200 px → ~660 px; phones keep one column.
