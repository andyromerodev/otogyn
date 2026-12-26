# Formularios in the native apps
Branch mobile/forms, local merge, not merged without the user's ok. Writers: Sonnet 5.6. Tests: Gradle unit/lint; xcodebuild test.

## Specs
- S1 "Cuenta" has a "Formularios" button next to "Finanzas", visible to every role that has pre_evaluation_forms:read (see src/application/use-cases/auth/authorize-server-action.ts; admin doctor and assistant). It opens "Formularios" with two tabs: "Pre-evaluaciones" and "Prequirúrgicas".
- S2 Pre-evaluaciones list: filters "Todas", "Pendientes", "Revisadas" and search, paged like the other app lists, skeleton, empty, error with retry, pull to refresh. Behaviour, row content and copy as in app/pages/pre-evaluacion-forms/index.vue and its view model.
- S3 Pre-evaluación detail: every section, field and label of app/pages/pre-evaluacion-forms/[id].vue, verbatim; empty values as the web shows them.
- S4 Attachments: open each one from the detail (images and PDF) through GET /api/pre-evaluation-forms/:id/attachments/:key with the app session. Files stay in app-private temporary storage, removed when no longer shown; never in gallery, Downloads or logs.
- S5 "Vincular a paciente existente" (patient picker, POST :id/link {patientId}), "Crear paciente desde este formulario" (confirmation as in the web, POST :id/create-patient), linked state "Vinculado a", and "Eliminar pre-evaluación" (web confirmation title and message verbatim, DELETE :id). After any change the list reloads and never shows stale rows. Busy state blocks double submits; errors keep the screen with the server message.
- S6 Prequirúrgicas list: behaviour, row content and copy as in app/pages/presurgical-forms/index.vue, including "Copiar enlace" and "Enviar por WhatsApp" with the URL and message of src/presentation/presurgical-form-labels.ts.
- S7 Prequirúrgica detail: every section, field and label of app/pages/presurgical-forms/[id].vue and the labels file, verbatim, and the web's action to mark it reviewed (POST :id/review).
- S8 Medical data: no logging of form contents, no persistence on device, fake data only in tests and previews. No backend changes. Follow the current app design system; no new visual language (there is no OpenPencil design).

## Tasks
- T1 Android — delegated (parallel writer, mobile/android/**) — S1-S8
- T2 iOS — delegated (parallel writer, mobile/ios/**) — S1-S8
- T3 Parity, checks, emulator check, independent verify (personal medical data, deletes stored data) — S1-S8

## Log
- L1 2026-12-26 user: "agrega las pre-evaluaciones y prequirúrgicas en las apps de Android e iOS"; approved the proposed scope with "sí, impleméntalo así completo en Android e iOS".
- 2026-12-26 T1-T3: independent verify found no blockers; minor findings (reload after failed writes, patient refresh, patient link, picker error, page size, Lima dates) fixed. Android list/detail/review checked on emulator against staging with a fake record; link, create, delete and attachments not exercised on a device; iOS screens not seen.
