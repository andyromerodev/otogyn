# Entorno de staging (pruebas de desarrollo)

Staging es **siempre** el entorno para todas las pruebas de desarrollo. Ninguna prueba se hace contra producción.

## Recursos

| Recurso | Staging | Producción (no usar para pruebas) |
|---|---|---|
| Worker de Cloudflare | `otogyn-staging` (`workers.dev`) | `otogyn` (`otogyn.tamayoclinic.com`) |
| Hyperdrive | `otogyn-db-staging` | `otogyn-db-production` |
| Base de datos Neon | rama `test`, base `otogyn_staging` | rama `production` |
| Bucket R2 | `otogyn-attachments-staging` | `otogyn-attachments` |

Perfil de Wrangler: `otogyn`.

## Reglas

- Solo datos ficticios (seed). No copiar datos reales de pacientes a staging.
- No configurar claves de correo (`RESEND_API_KEY`, `CLINIC_NOTIFICATION_EMAIL`) para no enviar mensajes a nadie.
- Las contraseñas y cadenas de conexión no se guardan en el repositorio.
- `STAGING_DATABASE_URL` va en el `.env` local (no se versiona).

## Comandos

`pnpm db:migrate` usa `DATABASE_URL`, que en el `.env` local apunta a **producción**. Para migrar staging hay que indicar la base explícitamente:

```bash
DATABASE_URL="$(grep '^STAGING_DATABASE_URL=' .env | cut -d= -f2- | tr -d '"')" pnpm db:migrate
```

Cargar datos de ejemplo (necesita una cuenta creada antes):

```bash
DATABASE_URL="$(grep '^STAGING_DATABASE_URL=' .env | cut -d= -f2- | tr -d '"')" pnpm db:seed
```

Desplegar:

```bash
pnpm build:cf && pnpm exec wrangler deploy --env staging
```
