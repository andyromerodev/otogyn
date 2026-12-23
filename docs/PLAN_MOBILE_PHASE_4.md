# Mobile Phase 4: dashboard, appointments and calendar

**Goal:** Android and iOS users can see today's work, manage appointments and browse the calendar.

**Architecture:** Same template as patients (phase 3): `features/<feature>/{domain,data,presentation,di}`, MVI, manual DI through one container per feature, mirrored file and test names on both platforms. Screens never call HTTP.

**Spec:** `docs/MOBILE_ARCHITECTURE.md`; execution rules of `docs/PLAN_MOBILE_PHASES_0_3.md`.

## Global constraints

- No third-party DI libraries. No new dependencies without asking Andy.
- Test first. Tests with the same names on both platforms; `scripts/check-mobile-parity.mjs` passes.
- Skills: clean-architecture, solid-review, compose-skill, `.claude/skills/swiftui-otogyn`.
- Times are shown in `America/Lima`, never in the device time zone. Use `timeLabel` and `statusLabel` from the API when present.
- `startAt` is sent as `yyyy-MM-dd'T'HH:mm` (Lima local time).
- `PATCH /api/appointments/:id` replaces the whole record: always send `patientId`, `serviceId`, `agreedPrice`, `professionalId`, `startAt`, `isUrgent`, `reason`, `notes`, keeping the values the form does not show. An omitted `agreedPrice` arrives as `null` and erases it.
- The server decides schedule rules (availability, blocked slots, overlaps, permissions on completed appointments). Apps show its message; they do not copy those rules.
- Skeletons while loading, same rules as patients. No patient data or tokens in logs.
- No attribution lines in commits. No push.

## Scope (assumptions Andy must confirm)

- In: "Inicio" tab, appointment list/detail/create/edit/status/cancel, calendar with month grid and day agenda.
- Out: week view, statistics screen, payments from an appointment (admin, phase 6), consultations (phase 5), availability management.
- Tabs: Inicio, Citas, Calendario, Pacientes, Cuenta.

## Review focus

1. Editing only the notes of an appointment keeps price and professional.
2. A device in another time zone shows and sends Lima times.
3. Saving a slot that someone else just took shows the server message and keeps the form.
4. Double tap on a status or cancel button sends one request.
5. A slow response for a previously selected date never replaces the current one.

## Tasks

Order: 12 → (13, 14) → 15 → 16 → 17. Task 12 is backend; 13 to 17 run Android and iOS in parallel.

### Task 12: Backend, check the organization before changing an appointment

Today `UpdateAppointmentUseCase`, `ChangeAppointmentStatusUseCase` and `CancelAppointmentUseCase` load by id only; `GetAppointmentDetailUseCase` does check `organizationId`.

**Files:** `src/application/use-cases/{update-appointment,change-appointment-status,cancel-appointment,schedule-appointment}.ts`, `server/api/appointments/[id].patch.ts`, `[id]/status.post.ts`, `[id]/cancel.post.ts`, their tests.

**Produces:** the three inputs gain `organizationId: string`, taken from the session.

- [ ] Failing tests: another organization's appointment gives `BusinessRuleError('Cita no encontrada.')` and nothing is saved (one per use case); a patient or service of another organization is rejected on create and update.
- [ ] Implement, then `pnpm test`, `pnpm lint`, `pnpm typecheck` (9 base errors).
- [ ] Commit `fix(api): scope appointment changes to the organization`.

### Task 13: "Inicio" tab

**Files:** `features/dashboard/`: `DashboardSummary`, `TodayAppointment`, `DashboardRepository`, `GetDashboardUseCase`, DTOs, mapper, remote data source, `Dashboard{Contract,ViewModel,Screen}`, `DashboardContainer`; app tabs.

**Consumes:** `GET /api/dashboard/summary` → `totalToday, completedToday, pendingToday, urgentToday, activeConsultationLabel`; `GET /api/appointments/today` → `id, patientName, serviceName, timeLabel, status, statusLabel, isUrgent`.

**Produces:** `DashboardRepository.load(): DashboardData(summary, appointments)`.

- [ ] Failing tests: `loadsSummaryAndTodayAppointments`, `showsSkeletonOnFirstLoadOnly`, `keepsContentWhenRefreshFails`, `unauthorizedEndsSession`, `tappingAppointmentEmitsOpenDetail`.
- [ ] Implement screen: four counters, active consultation if any, today's list, pull to refresh, empty state "No hay citas para hoy".
- [ ] Verify and commit `feat(mobile): add dashboard`.

### Task 14: Appointment list and detail

**Files:** `features/appointments/`: `Appointment`, `AppointmentDetail`, `AppointmentStatus`, `AppointmentFilter`, `AppointmentRepository`, use cases `ListAppointments`, `GetAppointment`, `ChangeAppointmentStatus`, `CancelAppointment`, data layer, `list/`, `detail/`, `AppointmentsContainer`.

**Consumes:** `GET /api/appointments?search&filter&page&pageSize` (`filter`: `all|today|current_week|last_week|current_month|last_month`; returns `items, total, allTotal, page, pageSize, totalPages`); `GET /api/appointments/:id`; `POST /api/appointments/:id/status {status}` (never `cancelled`); `POST /api/appointments/:id/cancel`.

**Produces:**
- `AppointmentRepository.list(query: AppointmentQuery): AppointmentPage`
- `AppointmentRepository.get(id): AppointmentDetail`
- `AppointmentRepository.changeStatus(id, status)`, `.cancel(id)`
- `AppointmentStatus`: `scheduled, confirmed, checked_in, in_progress, completed, cancelled, no_show`; unknown values map to a safe `unknown`.

- [ ] Failing tests: `filterChangeRestartsAtPageOne`, `loadsNextPage`, `staleSearchResultIsIgnored`, `statusChangeReloadsDetail`, `cancelAsksForConfirmationFirst`, `secondTapWhileSavingSendsNothing`, `serverRejectionShowsItsMessage`, `unknownStatusDoesNotCrash`.
- [ ] Implement list (chips Todas, Hoy, Esta semana, Semana pasada, Este mes, Mes pasado; search; urgent badge) and detail (status picker, cancel with confirmation; hidden for cancelled appointments).
- [ ] Verify and commit `feat(mobile): add appointment list and detail`.

### Task 15: Create and edit an appointment

**Files:** `features/appointments/`: `AppointmentDraft`, `Service`, `Slot`, use cases `SaveAppointment`, `ListServices`, `GetAvailableSlots`, `form/`.

**Consumes:** Task 14; `GET /api/appointments/patients?search`; `GET /api/services`; `GET /api/appointments/available-slots?serviceId&date&excludeAppointmentId` → `[{startsAt, endsAt, durationMinutes}]`; `POST /api/appointments`; `PATCH /api/appointments/:id`.

**Produces:** `AppointmentRepository.create(draft)`, `.update(id, draft)`, `.availableSlots(serviceId, date, excludeId?)`.

Appointments must not import the patients feature: it defines its own `PatientOption` in `domain`.

- [ ] Failing tests: `requiresPatientServiceAndStart`, `changingServiceOrDateReloadsSlotsAndClearsSelection`, `editKeepsPriceAndProfessional`, `editExcludesItselfFromSlots`, `priceMustBePositive`, `conflictKeepsFormAndShowsMessage`, `startIsSentInLimaTime`.
- [ ] Implement form: patient search, service (price defaults to the service's), date, slot grid, urgent, reason (max 255), notes (max 2000).
- [ ] Verify and commit `feat(mobile): add appointment form`.

### Task 16: Calendar

**Files:** `features/calendar/`: `CalendarMonth`, `CalendarDay`, `CalendarRepository`, `GetCalendarMonth`, `GetCalendarDay`, data layer, `Calendar{Contract,ViewModel,Screen}`, `CalendarContainer`.

**Consumes:** `GET /api/calendar/month?date=YYYY-MM-DD` → `selectedDate, days[{date, dayOfMonth, isCurrentMonth, isToday, hasAppointments, appointmentsCount}]`; `GET /api/calendar/day?date=` → `isWorkday, availabilityWindows, appointments, blockedSlots, freeSlots`.

**Produces:** tapping an appointment opens Task 14's detail through app navigation, not a feature import.

- [ ] Failing tests: `opensOnToday`, `selectingDayLoadsItsAgenda`, `changingMonthKeepsDaySelectionValid`, `staleDayResponseIsIgnored`, `nonWorkdayShowsItsMessage`.
- [ ] Implement month grid with counts, day agenda with appointments and blocked slots, previous/next month. Days have accessibility labels with date and count.
- [ ] Verify and commit `feat(mobile): add calendar`.

### Task 17: Closing

- [ ] CI and parity pass on both platforms.
- [ ] Walkthrough against the test copy: create, reschedule, change status, cancel; offline; large text; TalkBack and VoiceOver.
- [ ] Log check on server and both apps.
- [ ] Update `docs/TASKS_AND_ISSUES.md`; commit `docs(mobile): record phase 4 status`.
- [ ] Andy reviews both apps.
