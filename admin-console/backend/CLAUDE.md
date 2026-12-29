# admin-console/backend — Lumière Studios admin API

Spring Boot 4.1 · Java 21 · Spring Security 7 (stateless JWT HS256) · Spring Data JPA / Hibernate 7 · Flyway · PostgreSQL 16.
Port 8082. Every route is under `/api/v1/admin/**` (nginx forwards only that prefix here, plus `/api/v1/platform/**` and `/api/v1/public/**`).
Entities, enums, repositories and migrations live in **backend-common**, not here.

## Layout (`src/main/java/com/weddingevent/admin/`)
One package per spec module: `auth`, `dashboard`, `booking`, `packages`, `asset`, `staff`, `crm`, `contract`, `finance`,
`notification`, `search`, `settings` (+ `ZaloOaSettingsController`), `supplier` (CR-17 supplier book, CRUD in the controller), `user` (FN-ADM-USER-01 login accounts), `platform` (FN-PLT-01..03, `/api/v1/platform/**`, ROLE_PLATFORM_ADMIN). Shared code:
| Package | Contents |
|---|---|
| `security/` | `SecurityConfig` (URL rules, JWT encoder/decoder), `TokenService` (refresh tokens are `refresh_tokens` rows keyed by `jti`, rotated in `AuthService.refresh`), `ConsoleAuthenticationConverter` (reloads the account on every request: locked / role or staff link changed → 401; a temporary password grants only `PASSWORD_CHANGE_REQUIRED`, so routes not opened with `.authenticated()` answer 403 `PASSWORD_CHANGE_REQUIRED`), `CurrentUser.from(jwt)` (`id`, `role`, `staffMemberId`), `CurrentUser.can(Permission.X)` (the account's permissions, loaded as authorities on every request), `SecurityErrorHandler` |
| `config/` | `AppProperties` (`app.*`: zone, jwt, cors, demo-data, `public-base-url` for customer links, `zalo` endpoint URLs), `TimeConfig` (`Clock` in Asia/Ho_Chi_Minh) |
| `zalo/` | `ZaloOaClient` (OAuth v4 token refresh + ZNS send; Zalo answers 200 with `error ≠ 0`), `ZaloOaTokens.accessToken()` (the studio's OA token, refreshed in a `REQUIRES_NEW` transaction under the settings row lock — the refresh token is single-use). Tests fake Zalo with `ZaloStub` (`IntegrationTest.ZALO`) |
| `contract/ContractHistory` | `add(contract, text)` — call it in the transaction of every change to a contract (CR-21); `caller()` is the signed-in account, null on the public page |
| `finance/FinanceService` | The only writer of the cash book: `record(...)`, `refund(contract, amount, text)` (lowers the paid amount) |
| `contract/ContractShareService` + `PublicContractController` | Zalo sharing and the public `/api/v1/public/contracts/{token}` page (only the token's SHA-256 is stored) |
| `settings/StudioLogo` | `apply(settings, dataUrl)` / `dataUrl(settings)`: the studio logo as a PNG/JPEG data URL ≤ 200 KB and ≤ 1024 px per side (header read with ImageIO) (`null`/`""` clears); used by settings, platform studios, the contract PDF and the public page |
| `support/` | `DateRange` (day / Monday-based week / month, instant bounds) |
| `notification/` | `NotificationService.notify(title, description)` — events the whole team should see; `notifyUsers(userIds, actorId, title, description)` — only those accounts, except whoever did it; a description over 500 characters (the column) is cut with "…" |
| `asset/ReservationService` | Reservations of items (CR-27): reserve/approve/cancel/pickup/return; `releaseBooking(id)` / `releaseContract(id)` free what a cancelled booking or contract held. The lock rule itself is `AssetService.blocking(...)` / `lockedUntil(...)` |
| `asset/AssetImportService` + `SpreadsheetRows` | Wardrobe import (CR-19): `SpreadsheetRows.read(fileName, bytes, sheets, limit)` turns a .csv (our own RFC 4180 reader) or the chosen / template-like sheets of an .xlsx (`fastexcel-reader`) into text rows; the service checks them with the same rules as `AssetService.create` |
| `crm/CustomerStageSync` | `contractChanged(contract)` — call after any contract status change (payment, edit, delivery, cancellation) so the customer's stage follows (FN-ADM-CRM-03) |
| `crm/LeadTimeline` | `add(lead, channel, text)` / `moveTo(lead, stage, why)` — the customer's timeline (CR-25); change a customer's stage only through `moveTo` so it is written down. `crm/CustomerService` holds the pipeline, profile and hand-over |
| `demo/` | `DemoDataSeeder` — seeds the empty dev/test database (profile flag `app.demo-data.enabled`). There is no default profile: run with `--spring.profiles.active=dev` |
| `auth/AdminBootstrap` | Production's platform admin from env `ADMIN_EMAIL`/`ADMIN_PASSWORD` while no `ROLE_PLATFORM_ADMIN` exists; with `ADMIN_RESET_PASSWORD=true` it overwrites that platform admin's forgotten password instead (deploy: `deploy/README.md`) |

Inside a module package: `XxxController` + `XxxService` holding the request/response **records** as nested types
(e.g. `BookingService.CreateBookingRequest`, `BookingService.BookingDto` with a static `of(entity)`).
Tiny CRUD modules (packages, settings, supplier) may use repositories directly from the controller.

## Recipe: new endpoint (test-first)
0. **Tests first (TDD, JUnit 5):** turn every rule of the spec function into a named test — see step 6 for what to cover —
   run them and see them fail, then do steps 1–5 until they pass. Pure domain logic gets plain JUnit unit tests
   (`@ParameterizedTest` for boundary tables).
1. Schema change? → entity in backend-common + new Flyway migration (see backend-common/CLAUDE.md).
2. Request record with Jakarta Validation matching the spec (`@NotBlank @Size(max=…)`, `@Pattern(regexp = StaffService.VN_PHONE)`, …).
   Response record whose field names equal the spec / `src/types/index.ts` in the frontend.
3. Service method `@Transactional` (`readOnly = true` for reads). Use the injected `Clock` for "today" (`LocalDate.now(clock)`),
   never `LocalDate.now()`. Business errors: `throw AppException.badRequest|conflict|forbidden(CODE, "Vietnamese message")`,
   missing rows: `new ResourceNotFoundException("khách hàng", id)`. Codes come from the spec's §1.3 table.
4. Controller returns `ApiResponse.ok(data[, "message"])`; `@ResponseStatus(HttpStatus.CREATED)` on creates;
   `@Valid @RequestBody`; caller via `@AuthenticationPrincipal Jwt jwt` → `CurrentUser.from(jwt)`.
5. Authorization (spec §1.5) in **two** places: a URL rule in `SecurityConfig.apiSecurity` (`hasAuthority(Permission.X.name())`, so a
   caller without it gets 403 before body validation) **and** `@PreAuthorize("hasAuthority('X')")` on the method. A new function
   that staff may be given = a new `Permission` (enum, spec table, `constants/permissions.ts` in the web, a case in
   `PermissionApiTest`), off for existing accounts. Accounts, studio settings and Zalo OA stay `SecurityConfig.ADMIN`. Staff "own data" filtering uses
   `CurrentUser.staffMemberId()` in the service.
6. Integration test in `src/test/java/com/weddingevent/admin/` extending `IntegrationTest`: success, 400 field errors,
   403 for `staffToken()` on admin-only routes, each business error code. Use `uniqueFutureDate()` / `uniquePhone()` so tests
   don't collide (the DB is shared across tests); `json("{'a':1}")` swaps quotes.

## Many studios (ADR-0001) — read before touching data
- Studio-only entities extend `StudioOwnedEntity` (`@TenantId studioId`): Hibernate filters every query and fills
  `studio_id` on insert from `StudioTenantResolver` (`config/StudioTenantConfig`): explicit `StudioTenant.callAs/runAs`,
  else the JWT claim `studioId`, else `StudioTenant.NONE` (sees nothing). The studio is read when the session opens,
  so set it **outside** `@Transactional` (see `PublicContractController.inStudioOf`, `DemoDataSeeder.run`).
- Shared tables (`users`, `service_packages`, `notifications`, `studio_settings`) are filtered **by hand** with
  `CurrentStudio.require()` (e.g. `findByIdAndStudioId`). A new query on them must take the studio.
- Codes: `codes.next(Code.X, CurrentStudio.require())` (per-studio `studio_counters`).
- A new studio feature needs a case in `StudioIsolationApiTest` (studio B gets 404 / empty for A's rows).
- Tests calling tenant repositories directly wrap them in `inDemoStudio(() -> ...)`; the platform demo login is
  `platform@lumiere.vn / Platform@123`.

## Rules
- Concurrency-sensitive writes lock the row first (`AssetRepository.findByIdForUpdate`) or rely on `@Version` (Contract → 409 `CONCURRENT_MODIFICATION`).
- Escape user text in HTML (`HtmlUtils.htmlEscape`) — see `ContractDocumentRenderer`.
- Escape `%`/`_` in LIKE searches (see `SearchController`).
- Don't log phone numbers, tokens or passwords.
- Check: `./gradlew :admin-console:backend:build` (tests need Docker or `TEST_DATABASE_URL`). The build fails below
  **85% line coverage** (JaCoCo, measured over this module + backend-common; report:
  `build/reports/jacoco/test/html/index.html`). Never lower the gate or add exclusions to pass it — add tests.
