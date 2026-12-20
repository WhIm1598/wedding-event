# Permission Table Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show permissions as one clean table in the app's style, read-only on *Cài đặt → Phân Quyền* and editable in *Tài Khoản → Sửa*; fix the 403 when reloading the Kho page.

**Architecture:** One component `PermissionTable` renders `PERMISSION_GROUPS` as a table with group rows. It runs in two modes: `columns` gives read-only icon cells, while `value` + `onChange` gives one checkbox column. `RolesMatrix` and the account form both use it. The nginx fix is one line.

**Tech Stack:** React 18 + TS strict, Tailwind 3, lucide-react (`CheckCircle2`, `Minus`). No new dependency.

**Spec:** `docs/superpowers/specs/2026-12-19-permission-table-design.md`

## Global Constraints
- UI text Vietnamese. No change to `constants/permissions.ts` data, saving, or the backend.
- No test runner in the web app: check = `npm run build` + a browser check of the demo (`npm run dev`, mock).

## Review Focus
- Group checkbox on a partly-on group: shows indeterminate; one click turns the whole group on; the next click turns it off.
- `BOOKING_APPROVE`'s long label wraps on a 390 px phone without pushing the checkbox column out of line.
- The Quản lý role in the form still shows no table (managers have everything).
- Picking a template after hand-editing still replaces the ticks, and the "Tùy chỉnh" label still appears after a manual change.
- Reload of `/assets`, `/bookings`, `/c/demo` on the built nginx image serves the app; `/assets/<file>.js` still serves the file with the cache header.

---

### Task 1: `PermissionTable` in both places

**Files:**
- Create: `admin-console/frontend/src/features/settings/PermissionTable.tsx`
- Modify: `admin-console/frontend/src/features/settings/SettingsPage.tsx` (`RolesMatrix` table)
- Modify: `admin-console/frontend/src/features/settings/AccountsSection.tsx:178-192` (checkbox grid)

**Interfaces:**
- Produces:
  ```ts
  type Props =
    | { columns: Array<{ label: string; granted: (p: Permission) => boolean }> }   // read-only
    | { value: Permission[]; onChange: (next: Permission[]) => void };             // editable, column "Cho phép"
  export function PermissionTable(props: Props): JSX.Element
  ```
- `RolesMatrix` passes `columns` = Quản lý (always true), then each `TEMPLATE_IDS` template.
- `AccountsSection` passes `value={permissions} onChange={setPermissions}`; the local `toggle` goes away.

- [ ] **Step 1:** Write `PermissionTable` per the spec. Use a rounded `border-slate-200` box with `overflow-hidden`. The header row is `bg-slate-50 text-xs font-bold uppercase text-slate-500`. Group rows are `bg-slate-50/60` uppercase. Permission rows are `hover:bg-slate-50`. Read-only cells use `CheckCircle2 text-emerald-500` or `Minus text-slate-300`, each with an `aria-label` "Có" / "Không". In the editable version the whole row is a `<label>` with an `accent-rose-600` checkbox. The group checkbox sets `indeterminate` through a ref.
- [ ] **Step 2:** Replace the old markup in `RolesMatrix` and `AccountsSection`.
- [ ] **Step 3:** Run `cd admin-console/frontend && npm run build`. Expected: `✓ built`, no TS errors (`noUnusedLocals` catches a leftover `toggle`).
- [ ] **Step 4:** Browser check on the mock at 1366 px and 390 px, covering every Review Focus line except the nginx one: Phân Quyền tab; edit `staff@lumiere.vn`; tick a single permission, tick a group, pick a template, switch to Quản lý.

### Task 2: nginx reload fix

**Files:** Modify `admin-console/frontend/nginx.conf` (`location /`).

- [ ] **Step 1:** Change it to `try_files $uri /index.html;`.
- [ ] **Step 2:** Build the image and run it with `docker build -t perm-check admin-console/frontend && docker run --rm -d -p 8099:80 perm-check`. Then check with curl: `/assets` → 200 HTML, `/bookings` → 200, and the first `/assets/*.js` named in `index.html` → 200 with the `Cache-Control: public, immutable` header. Stop the container afterwards.

### Task 3: Finish
- [ ] Update `admin-console/frontend/CLAUDE.md` (the settings `PermissionTable` row).
- [ ] Run `ponytail:ponytail-review`, fix every Must fix and Should fix, run the checks again, then ask the owner before committing on `feat/permission-table` (base `feat/cr19-asset-import`).
