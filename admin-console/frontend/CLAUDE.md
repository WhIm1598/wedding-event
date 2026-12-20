# admin-console/frontend — Lumière Studios admin web

React 18 · TypeScript strict (`noUnusedLocals/Parameters`) · Vite 5 · Tailwind 3 · React Router 6 · lucide-react.
No state library, no form library, no test runner. Import alias `@/` = `src/`. UI text is Vietnamese.

## Where things go
| Path | Contents |
|---|---|
| `src/types/index.ts` | All domain types, mirroring the detailed spec JSON (enums = string unions, money = `number` VND, dates = ISO strings) |
| `src/api/http.ts` | `http.get/post/put/patch/delete/download`, envelope unwrapping, Bearer token + single-flight refresh, `ApiError`, `errorMessage(err)` |
| `src/api/<module>.api.ts` | One object per spec module (`bookingsApi`, `crmApi`, `contractsApi`, …; notifications/search/settings in `system.api.ts`) |
| `src/api/assets.api.ts` | Also the mock of the lock rules (`lockedUntil`, `blocking`, derived asset status): `mockAssets()` for the mock dashboard, `releaseMockReservations(pred)` when a booking or contract is cancelled (CR-27); the mock import (CR-19) reads CSV only |
| `src/api/mock/db.ts` | In-memory demo data (`db`), `delay()`, `nextId()`; dates relative to today. Shared mock rules: `applyMockPayment()` (contract payment, §1.6) , `syncCustomerStage()` (FN-ADM-CRM-03), `addContractEvent()` (contract history, CR-21), `moveMockLead()` / `addLeadActivity()` (customer timeline, CR-25; `db.leads` holds `MockLead`, the rest of `Lead` is derived in `crm.api.ts`), `checkMockLogo()` (studio logo rule) and `mockNotify()` (shared or per-account notification) |
| `src/features/<module>/` | `XxxPage.tsx` + `components/` (modals, tables, slide-overs) for that screen. `features/assets/components/ReservationsSection` is the "Trang phục & thiết bị" block reused by the booking card and the contract panel; `features/customers/components/CustomerDetailPanel` is the customer's profile (CR-25); `features/settings/PermissionTable` holds `PermissionTable` (read-only comparison table, `columns`) and `PermissionCards` (editable, one card per group, two columns from `md`); `PermissionsSection` (Cài đặt → Phân Quyền) is where one staff account's permissions are edited, the account popup only picks the role |
| `src/features/platform/` | `PlatformPage` (`/platform`, ROLE_PLATFORM_ADMIN only, own header, no `AppLayout`; `RequireAuth` sends this role there) — `platformApi` |
| `src/features/public/` | Pages without login, outside `AppLayout`: `PublicContractPage` (`/c/:token`, the Zalo link; mock link `/c/demo`) |
| `src/components/ui/` | `Badge`, `Button`, `Card`, `Field/Input/Select/Textarea` (Form.tsx), `Modal`/`SlideOver` (Escape closes only the one on top, so dialogs may open over each other), `PageHeader`, `Spinner/ErrorState/EmptyState`, `LogoInput` (studio logo picker → data URL) |
| `src/components/layout/` | `AppLayout` (+ `useLayout()` outlet context), `Sidebar`, `Header`, `GlobalSearch` (Ctrl+K), `NotificationBell` |
| `src/app/router.tsx` | Routes; restricted pages go through `guarded(path, el)`, which applies the rule of that path in `navigation.ts` |
| `src/app/navigation.ts` | Sidebar menu + who may open each entry (`NAVIGATION`: `anyOf` permissions, `adminOnly`, or everyone; `canOpen`) |
| `src/constants/labels.ts` | Enum → Vietnamese label + Badge variant maps, dropdown option lists |
| `src/constants/permissions.ts` | The permission toggles (CR-22, spec §1.5): groups + labels, the Leader / Nhân viên templates, `accessLabel(account)` |
| `src/contexts/` | `useAuth()` (user, `can(permission)`, `isAdmin` only for accounts and settings, login/logout — logout revokes the refresh token; `setUser` after a password change), `useToast()` |
| `src/features/auth/` | `LoginPage`, `ChangePasswordModal` (opened from the sidebar; `forced` when `user.mustChangePassword` — `AppLayout` then renders only that modal) |
| `src/hooks/useAsync.ts` | `useAsync(fn, deps)` → `{ data, error, loading, reload, setData }` |
| `src/lib/` | `format.ts` (`formatVND`, `formatDate`, `parseMoney`, …), `date.ts` (`todayISO`, `weekRange`, …), `cn.ts`, `image.ts` (`resizeToDataUrl`: shrink to 256 px PNG/JPEG ≤ 200 KB with a canvas) |
| `src/config/env.ts` | `env.useMock` (`VITE_USE_MOCK`), API base; `.env.api` switches to the real backend |

## Recipe: new screen or endpoint
1. Add/extend types in `src/types/index.ts` with the spec's exact field names.
2. Add the function to `src/api/<module>.api.ts` with **both** branches, and a JSDoc line naming the endpoint:
   ```ts
   /** POST /admin/bookings (FN-ADM-CAL-02) */
   create(req: CreateBookingRequest): Promise<Booking> {
     if (!env.useMock) return http.post('/admin/bookings', req);
     // mock: validate like the backend, throw new ApiError(409, 'STAFF_SCHEDULE_CONFLICT', '...'), mutate db, return delay(x)
   }
   ```
   Mock branches must enforce the same business rules and error codes as the spec, so demo mode behaves like production.
   Add seed data to `mock/db.ts` for new entities.
3. Build the UI in `src/features/<module>/` from the shared `ui/` components; load data with `useAsync`, read form values
   with `FormData`, report with `showToast(msg)` / `showToast(errorMessage(err), 'error')`, disable buttons while saving (`loading`).
4. New page: entry in `navigation.ts` with the permissions that open it **and** route in `router.tsx` (`guarded` if restricted). Hide buttons with `can(...)`.
5. New enum: labels + badge colours in `constants/labels.ts`.

## Rules
- Access is enforced by the backend; the UI only hides what the account's permissions don't cover (see spec §1.5).
- Never call `fetch` directly or put URLs in components — always go through `src/api`.
- Optimistic updates must revert on error (see `CustomersPage.moveLead`).
- Check: `npm run build` (runs `tsc --noEmit` + Vite build) must pass.
