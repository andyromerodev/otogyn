# Arquitectura de las apps nativas (Android e iOS)

## Intención

Dos apps nativas de OtoGyn para la doctora y sus asistentes: Android con Jetpack Compose e iOS con SwiftUI. Quien lea una debe poder leer la otra: mismas carpetas, mismos nombres y mismo flujo. Solo cambia la sintaxis.

**Objetivos**

- Clean Architecture, SOLID y MVI en ambas apps.
- Inyección de dependencias por constructor, sin librerías de terceros.
- Reutilizar la API `/api/*` y los permisos del servidor.

**Fuera de alcance**

- Reserva pública y formularios públicos: siguen en la web.
- Registro de cuentas: producción lo tiene cerrado; las cuentas las crea la doctora.
- Modo sin conexión: la v1 no guarda datos de pacientes en el teléfono.
- Código compartido entre plataformas (KMP).

**Sería un fracaso** que las dos apps evolucionen con estructuras distintas, o que una clase busque sus dependencias en el container.

## Decisiones

| Decisión | Alternativa descartada | Motivo |
|---|---|---|
| Mismo repo, en `mobile/` | Repositorios separados | API y apps cambian juntas |
| Container con inyección por constructor | ServiceLocator | Dependencias visibles y tests con fakes |
| Token con el plugin `bearer` de Better Auth | Cookies en la app | Contrato explícito, sin depender de `Origin` |
| Un módulo por app, separado por carpetas | Un módulo por feature | Menos configuración; se puede dividir después |

Decididas al redactar este documento (corregibles):

- Identificador `com.tamayoclinic.otogyn` en ambas apps, por el dominio de producción. **No se puede cambiar tras publicar.**
- Android mínimo: API 26. iOS mínimo: 17.0.
- Textos de interfaz en español, iguales a los de la web.

## Flujo

```txt
Screen → Intent → ViewModel → UseCase → Repository → RemoteDataSource → ApiClient
Screen ← State / Effect ← ViewModel
```

- **State:** único e inmutable; describe toda la pantalla.
- **Intent:** todo lo que el usuario o la pantalla pueden pedir. Entra por `onIntent`.
- **Effect:** evento de una sola vez, como navegar.

## Estructura

```txt
mobile/
├─ android/app/src/main/java/com/tamayoclinic/otogyn/
│  ├─ app/        AppContainer, AppNavigation, MainActivity
│  ├─ core/       mvi, network, session, error, designsystem
│  └─ features/<feature>/{di,domain,data,presentation}
└─ ios/OtoGyn/
   ├─ App/        AppContainer, AppNavigation, OtoGynApp
   ├─ Core/       Mvi, Network, Session, Error, DesignSystem
   └─ Features/<Feature>/{DI,Domain,Data,Presentation}
```

Dentro de una feature:

| Carpeta | Contenido |
|---|---|
| `domain/model` | Modelos puros |
| `domain/repository` | `XRepository` (interfaz o protocolo) |
| `domain/usecase` | Un caso de uso por archivo |
| `data/dto`, `data/mapper` | Formato de la API y su conversión a dominio |
| `data/remote` | `XRemoteDataSource` y `XRemoteDataSourceImpl` |
| `data/repository` | `XRepositoryImpl` |
| `presentation/<pantalla>` | `XContract` (State, Intent, Effect), `XViewModel`, `XScreen` |
| `di` | `XContainer` |

## Reglas

1. `domain` no importa Compose, SwiftUI, Android, OkHttp ni URLSession.
2. `presentation` y `data` dependen de `domain`, nunca una de la otra.
3. Solo `app/` y los `XContainer` construyen dependencias. Ningún ViewModel, UseCase o Repository recibe un container.
4. El `init` de un ViewModel no hace trabajo. La pantalla envía el Intent de carga.
5. Un archivo de Android tiene su par en iOS con el mismo nombre. Las excepciones están en la tabla siguiente.
6. Un cambio de comportamiento se hace en ambas apps en el mismo PR.

## Equivalencias

| Concepto | Android | iOS |
|---|---|---|
| Estado observable | `StateFlow` | `@Observable` |
| Effects | `Channel` leído como `Flow` | Cola observable consumida por la pantalla |
| Invocar un caso de uso | `suspend operator fun invoke` | `func callAsFunction() async throws` |
| Interfaz | `interface` | `protocol` |
| Red | OkHttp + kotlinx.serialization | URLSession + Codable |
| Token | Cifrado con clave de Android Keystore | Keychain |
| Errores | `sealed class AppError : Exception` | `enum AppError: Error` |
| Vida del ViewModel | `viewModel { }` | `@State` en la pantalla |

En iOS los Effects no usan `AsyncStream`: al cancelarse el `.task` de una pantalla el stream termina, y al volver a ella los eventos se perderían.

## Inyección de dependencias

- `AppContainer` vive lo que vive la app y crea `ApiClient`, `TokenStorage`, `SessionManager` y los containers de cada feature.
- `XContainer` crea los objetos de su feature y expone fábricas de ViewModels.
- La navegación pide el ViewModel al container y se lo pasa a la pantalla.

## Contrato con la API

- Producción: `https://otogyn.tamayoclinic.com`. En desarrollo: `http://10.0.2.2:3000` (emulador Android) y `http://localhost:3000` (simulador iOS).
- El HTTP sin cifrar solo se permite en compilaciones de desarrollo.
- El login (`POST /api/auth/sign-in/email`) devuelve el header `set-auth-token`. Se guarda tal cual y se envía como `Authorization: Bearer <token>`.
- **Las apps no guardan ni envían cookies.** Better Auth rechaza una petición con cookie y sin `Origin`; URLSession las guarda por defecto y hay que desactivarlo.
- El rol sale de `GET /api/auth/session-context`. La app lo usa para mostrar u ocultar; el permiso lo decide el servidor.
- `PATCH /api/patients/:id` reemplaza todos los campos: omitir `isUrgent` lo deja en `false`, y omitir los demás opcionales los borra. Siempre se envía el formulario completo.
- Las fechas de nacimiento viajan como `YYYY-MM-DD`, sin zona horaria.

### Errores

El mensaje sale de `statusMessage` y, si falta, de `message`.

| Respuesta | `AppError` |
|---|---|
| 401 | `Unauthorized` |
| 403 | `Forbidden` |
| 404 | `NotFound` |
| Otro 4xx | `Validation(message)` |
| 5xx o JSON inválido | `Server` |
| Sin conexión o tiempo agotado | `Network` |

## Seguridad

- El token nunca va a `SharedPreferences` sin cifrar, a `UserDefaults` ni a los logs.
- Keychain con `kSecAttrAccessibleWhenUnlockedThisDeviceOnly`. Android con `allowBackup="false"`.
- No se registran cuerpos de peticiones ni respuestas.
- No hay caché HTTP en disco.
- Un 401 borra el token y vuelve al login. Un fallo de red **no** cierra la sesión.

## Fases

0. Backend: token para apps.
1. Base: proyectos, `core`, containers, tema e integración continua.
2. Login y sesión.
3. Pacientes, como plantilla del resto.
4. Dashboard, citas y calendario.
5. Consultas y formularios.
6. Administración.
7. Publicación: accesibilidad, seguridad (incluida la protección de capturas de pantalla), TestFlight y Play Console.

Las tareas de las fases 0 a 3 están en [PLAN_MOBILE_PHASES_0_3.md](./PLAN_MOBILE_PHASES_0_3.md). Las demás se detallan cuando la fase 3 esté revisada.
