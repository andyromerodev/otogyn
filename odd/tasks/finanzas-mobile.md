# Finanzas in the native apps (Android Compose + iOS SwiftUI)

Branch `mobile/finances` (base `feature/mvp-appointments-platform` @ 334b17e). Local merge, no PR.
Runners: Android `./gradlew testDebugUnitTest lintDebug assembleDebug`; iOS `xcodebuild test -scheme OtoGyn`.
No backend changes. Design: OpenPencil frame "Finanzas — Android (M3 Expressive)".

## Specs

- S1 Entry: in Cuenta, a "Finanzas" button (tonal, same shape as "Cerrar sesión", placed above it), shown only to the admin doctor role. It pushes the Finanzas screen with a back arrow and title "Finanzas".
- S2 Month chips: current month and the two previous ones (Spanish month names, e.g. "Diciembre", "Noviembre", "Octubre"), newest first, current selected.
- S3 Hero card "Balance del mes": balance "S/ 3,530.00"; below, "+ S/ 410.00 vs noviembre" (or "- S/ ...") against the month before the selected one. Primary background, white text, large corners with bottom-left 12, decorative soft-star shape top right (reuse the existing hero style of Cuenta/Inicio).
- S4 Two tiles: "Ingresos" (primary soft) and "Gastos" (urgent soft) with amounts.
- S5 "Movimientos" with "Ver todos": the latest 4 movements of the selected month, payments and expenses merged, newest first, in a grouped list.
  - Payment row: down arrow on primary-soft tile; title patient name, subtitle "<concepto> · <Método>"; amount "+ S/ 150.00" in primary. Without patient: title concept, subtitle "<Método> · 1 dic".
  - Expense row: up arrow on urgent-soft tile; title description, subtitle "Gasto · 1 dic"; amount "- S/ 900.00" in error red.
  - Method labels: "Efectivo", "Tarjeta", "Transferencia".
  - Empty: "No hay movimientos en este mes."
- S6 "Ver todos": screen titled "Movimientos" with every movement of the selected month, same rows.
- S7 Extended FAB "Registrar pago" opens a form (same style as the existing forms): Concepto (required, max 255), Monto (required, > 0, max 99999999.99, decimal keyboard, accept "," or "."), Método (Efectivo/Tarjeta/Transferencia, default Efectivo), Fecha de pago (default today in Lima), Paciente (optional, reuse the existing patient picker/search if the appointment form has one), Notas (optional, max 2000). Submit button "Guardar pago". On success return to Finanzas and reload. Server errors are shown with the server's message.
- S8 Loading uses a skeleton (new `LoadingSkeleton` variant `Finances`, also when changing month); errors show the existing error view with retry; pull to refresh.
- S9 Money is formatted "S/ 1,234.50" (comma thousands, dot decimals) regardless of device locale. Dates are Lima time (UTC-5), 24h.

Out of scope (web only): registering expenses, editing, deleting, export, categories.

## API (existing, admin only; 403 for assistants)

- `GET /api/finances/summary` → `{ monthKey:"2026-12", monthLabel, previousMonthKey, income, expenses, balance, ..., series:[{ monthKey, monthLabel, monthShortLabel, income, expenses, balance }] }` (12 months, newest last). The chips, hero and tiles all come from `series`.
- `GET /api/payments?paidAtFrom=&paidAtTo=&page=&pageSize=50` → `{ items:[{ id, patientName|null, amount, method:"efectivo"|"tarjeta"|"transferencia", concept, paidAt, ... }], total, page, pageSize, totalPages }`.
- `GET /api/expenses?expenseDateFrom=&expenseDateTo=&page=&pageSize=50` → `{ items:[{ id, amount, description, expenseDate, categoryName, ... }], total, page, pageSize, totalPages }`.
- Month bounds (inclusive on the server): from `YYYY-MM-01T05:00:00.000Z` to next month's `01T04:59:59.999Z`. Fetch every page of the month.
- `POST /api/payments` `{ concept, amount:number, method, paidAt:ISO, patientId?, notes? }`; `paidAt` for a chosen day is that day at `05:00:00.000Z` (Lima midnight, same as the web).

## Architecture and file names (identical on both platforms; parity script)

Feature `finances`/`Finances`, clean architecture + MVI like the `appointments` feature; composition in the feature's container, wired from the app container.

- data/dto/FinanceDtos, data/mapper/FinanceMapper, data/remote/FinanceRemoteDataSource, data/repository/FinanceRepositoryImpl
- domain/model/FinanceSummary, domain/model/Movement, domain/model/PaymentDraft, domain/model/PaymentMethod
- domain/repository/FinanceRepository
- domain/usecase/GetFinanceSummaryUseCase, GetMonthMovementsUseCase (merges and sorts), RegisterPaymentUseCase (validates)
- di/FinancesContainer
- presentation/FinanceFormatting
- presentation/overview/FinanceOverviewScreen, FinanceOverviewViewModel, FinanceOverviewState, FinanceOverviewIntent, FinanceOverviewEffect
- presentation/movements/MovementListScreen, presentation/movements/MovementRow
- presentation/payment/PaymentFormScreen, PaymentFormViewModel, PaymentFormState, PaymentFormIntent, PaymentFormEffect

The movements screen reads the movements already loaded by the overview (no extra view model). Follow how the appointments feature splits or groups state/intent/effect files; if it groups them inside the view model file, do the same on BOTH platforms using that convention and report the exact file names.

Tests first: formatting, mapper, movements merge/order and month bounds, use case validation, view model state transitions.

## Tasks

- T1 Android implementation — delegated (writer, `mobile/android/**`) — S1-S9
- T2 iOS implementation — delegated (writer, `mobile/ios/**`) — S1-S9
- T3 Parity, visual check against the design on both platforms, fixes — inline

## Log

- L1 2026-12-26 User: "sí, empieza con Finanzas"
- L2 2026-12-26 Scope proposed (Cuenta entry admin-only; month summary and chips; movements and "Ver todos"; "Registrar pago"; expenses/edit/delete/export stay web). User: "Hazlo tu mismo com sonnet 5.6 en medium y de ser necesario usa subagentes para implementación en paralelo pero siempre con sonnet 5.6"
