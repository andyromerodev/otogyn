# Deploy en Cloudflare Workers

La app se publica solo en Cloudflare Workers. El despliegue es manual: fusionar en GitHub no publica nada.

| Entorno | Worker | URL |
| --- | --- | --- |
| Produccion | `otogyn` | https://otogyn.tamayoclinic.com |
| Staging | `otogyn-staging` | ver `docs/STAGING.md` |

La configuracion (Hyperdrive, R2, limites) esta en `wrangler.jsonc`.

## Antes de desplegar

- Desplegar desde un checkout limpio de la rama base.
- Si hay migraciones nuevas, confirmar que estan aplicadas en la base del entorno destino.
- Probar primero en staging. Produccion requiere confirmacion explicita.
- Anotar la version actual para poder volver atras: `pnpm wrangler deployments list`.

## Desplegar

```bash
pnpm build:cf
pnpm wrangler deploy --env=""        # produccion
pnpm wrangler deploy --env staging   # staging
```

## Secretos

Se gestionan con `wrangler secret put <NOMBRE>` (agregar `--env staging` para staging). No van en el repositorio:

- `AUTH_SECRET`
- `AUTH_URL`
- `NUXT_PUBLIC_AUTH_ENABLED`
- `NUXT_WHO_ICD_CLIENT_ID` y `NUXT_WHO_ICD_CLIENT_SECRET`

`DATABASE_URL` no es un secreto del worker: la conexion va por Hyperdrive.

## Verificar

- `/login` carga.
- `/api/public/services` responde 200.
- `/api/patients` responde 401 sin sesion.

## Volver atras

```bash
pnpm wrangler rollback <version-id>
```
