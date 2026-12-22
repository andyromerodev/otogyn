# Security And Privacy

## Principios

- Minimizar datos desde el MVP.
- Proteger el acceso por rol en servidor.
- No confiar en el cliente para permisos.
- Diseñar logs y backups como si ya existieran datos sensibles.

## Reglas para proteger datos de pacientes

- Guardar solo datos administrativos minimos.
- No almacenar historia clinica completa.
- No almacenar diagnosticos sensibles.
- No incluir datos personales en logs ni errores serializados.
- Evitar exportaciones amplias sin control de permisos.

## Permisos por rol

### admin_doctor

- Gestiona asistentes, servicios, disponibilidad y configuraciones criticas.
- Puede editar citas completadas.
- Administra insumos, proveedores y ajustes criticos de inventario.

### assistant

- Puede crear y modificar pacientes y citas.
- No puede gestionar asistentes ni configuraciones criticas.
- Puede leer inventario y registrar entradas o consumos, pero no ajustes administrativos.

### patient_future

- Reservado para una fase posterior con acceso restringido a su propia informacion.

## Datos que no deben guardarse en el MVP

- Historia clinica completa.
- Diagnosticos detallados.
- Resultados de laboratorio.
- Imagenes medicas.
- Documentos adjuntos sensibles.

## Logs seguros

- Registrar ids tecnicos, no payloads completos.
- Redactar o eliminar campos sensibles.
- No imprimir `DATABASE_URL`, `AUTH_SECRET` ni cookies de sesion.

## Autenticacion de apps nativas (Bearer)

- Las apps nativas usan el plugin `bearer` de Better Auth con `requireSignature: true`: solo se aceptan tokens firmados con `AUTH_SECRET`; un token sin firma o manipulado se rechaza con 401.
- El login (`POST /api/auth/sign-in/email`) devuelve el token firmado en `set-auth-token` a las apps nativas. La app lo envia como `Authorization: Bearer <token>` y no guarda ni envia cookies.
- El servidor elimina `set-auth-token` y su entrada en `Access-Control-Expose-Headers` de toda respuesta de Better Auth cuando la peticion trae `Cookie`, `Origin` o alguna cabecera `Sec-Fetch-*` (navegador). El plugin `bearer` agrega esas cabeceras al iniciar sesion y al refrescar la sesion; el filtro se aplica en el handler de `/api/auth/*`. Las apps nativas no envian esas cabeceras, por lo que el login sin `Origin` se acepta y recibe el token. `requireSignature: true` y la sesion por cookie se mantienen sin cambios.
- La sesion mantiene la misma caducidad de 7 dias que la web y se renueva con el uso (`updateAge` de 24 horas).
- Cerrar sesion: la app envia `POST /api/auth/sign-out` con `Authorization: Bearer <token>`, `Content-Type: application/json` y cuerpo `{}` (sin cookies). Better Auth exige `Content-Type: application/json` en los POST; si falta responde 415, y si el cuerpo esta vacio o no es un JSON valido responde 400. Al completarse, invalida la sesion en el servidor.

## Variables de entorno

- `.env` solo local o en plataforma segura.
- `.env.example` sin secretos.
- Rotar `AUTH_SECRET` antes de cualquier entorno compartido.

## Backups

- Nunca guardar backups en repositorios publicos.
- Restringir acceso a archivos de respaldo.
- Tratar los backups como datos sensibles.

## Riesgos medicos y administrativos

- Una mala asignacion de permisos puede exponer agenda y datos personales.
- Una reserva publica sin controles puede filtrar disponibilidad sensible.
- Errores de estado de cita pueden impactar operacion diaria.

## Que no debe incluir el MVP

- Historia clinica completa.
- Integraciones de mensajeria automatica con datos sensibles.
- Acceso del paciente a informacion de terceros.

## Rutas server-side

- Validar sesion.
- Validar rol.
- Validar organizacion.
- Responder errores sanitizados.
- Aplicar matrices explicitas por endpoint.
  - `POST /api/patients`: `admin_doctor`, `assistant`
  - `POST /api/services`: solo `admin_doctor`

## Matriz de permisos por accion

Fuente de verdad: `src/application/use-cases/auth/authorize-server-action.ts`

| Accion             | admin_doctor | assistant | Endpoints que la requieren |
|--------------------|:---:|:---:|---|
| `session:read`     | ✅ | ✅ | `GET /api/auth/session-context` |
| `dashboard:read`   | ✅ | ✅ | `GET /api/dashboard/summary` |
| `patients:read`    | ✅ | ✅ | `GET /api/patients`, `GET /api/patients/:id` |
| `patients:write`   | ✅ | ✅ | `POST /api/patients`, `PATCH /api/patients/:id` |
| `appointments:read`   | ✅ | ✅ | `GET /api/appointments/today` |
| `appointments:create` | ✅ | ✅ | `POST /api/appointments` |
| `appointments:update` | ✅ | ✅ | `PATCH /api/appointments/:id` |
| `appointments:cancel` | ✅ | ✅ | `POST /api/appointments/:id/cancel` |
| `appointments:status` | ✅ | ✅ | `POST /api/appointments/:id/status` |
| `services:read`    | ✅ | ✅ | `GET /api/services` |
| `services:write`   | ✅ | ❌ | `POST /api/services`, `PATCH /api/services/:id` |
| `assistants:read`  | ✅ | ❌ | `GET /api/assistants` |
| `assistants:write` | ✅ | ❌ | `POST /api/assistants`, `PATCH /api/assistants/:id`, `DELETE /api/assistants/:id`, `/deactivate`, `/reactivate` |
| `availability:read`  | ✅ | ✅ | `GET /api/availability` |
| `availability:write` | ✅ | ❌ | `POST /api/availability`, `PATCH /api/availability/:id`, `POST .../toggle`, `POST .../blocked`, `DELETE .../blocked/:id` |
| `calendar:read`    | ✅ | ✅ | `GET /api/calendar/day`, `GET /api/calendar/week` |
| `inventory:read`   | ✅ | ✅ | `GET /api/inventory/*` |
| `inventory:operate`| ✅ | ✅ | `POST /api/inventory/movements` para entradas y consumos |
| `inventory:manage` | ✅ | ❌ | Catálogo, proveedores y ajustes de inventario |

Los movimientos de inventario solo guardan ids tecnicos y notas administrativas breves. El historial no serializa datos clinicos ni payloads de pacientes en logs.

Los endpoints `/api/public/*` no requieren sesion ni rol (flujo de reserva publica).

## Ficha prequirurgica (excepcion deliberada a "no guardar historia clinica")

La doctora recibe antecedentes prequirurgicos de sus pacientes (enfermedades, medicamentos, alergias, anestesia, sustancias). Son datos de salud sensibles (Ley 29733).

- Tabla `presurgical_forms`; las secciones 2 a 9 van en la columna jsonb `answers`.
- Envio publico desde `tamayoclinic.com`: `GET /api/public/security-token?action=presurgical` y `POST /api/public/presurgical-form`, con token firmado, honeypot y limite de 5 envios cada 10 minutos por IP. Limite equivalente en `netlify/edge-functions/public-post-rate-limit.js`.
- CORS solo para esos dos paths y solo para los origenes de `PUBLIC_FORM_ALLOWED_ORIGINS` (coma-separados; por defecto `tamayoclinic.com`, `www.tamayoclinic.com` y `erislaine.pages.dev`). Ver `server/middleware/public-cors.ts`.
- Lectura y revision solo con sesion: `pre_evaluation_forms:read` y `pre_evaluation_forms:write` (`GET /api/presurgical-forms`, `GET /api/presurgical-forms/:id`, `POST /api/presurgical-forms/:id/review`).
- No hay firma: el consentimiento queda como `consentAcceptedAt` y `consentTextVersion` (`PRESURGICAL_CONSENT_TEXT_VERSION`). Si cambia el texto de la declaracion en el sitio, subir esa version.
- Vinculacion automatica al paciente solo por telefono y correo exactos; el DNI escrito por el paciente no se usa para vincular.
- No se guardan en logs. Pendiente: cifrado a nivel de campo y politica de retencion.
