# Plan de implementación: apps nativas, fases 0 a 3

> **Para agentes:** usar superpowers:subagent-driven-development o superpowers:executing-plans, tarea por tarea. Los pasos usan casillas (`- [ ]`).

**Objetivo:** que la doctora y sus asistentes puedan iniciar sesión y gestionar pacientes desde apps nativas de Android e iOS con la misma estructura.

**Arquitectura:** Clean Architecture con MVI y containers manuales. Las apps consumen la API actual con un token Bearer. Cada tarea móvil se hace en Android y en iOS, con los mismos nombres y los mismos casos de prueba.

**Stack:** Kotlin, Compose, Coroutines, OkHttp y kotlinx.serialization; Swift, SwiftUI y URLSession; Better Auth 1.6.20.

**Especificación:** [MOBILE_ARCHITECTURE.md](./MOBILE_ARCHITECTURE.md). Leerla antes de empezar.

## Restricciones globales

- Rama base: `feat/cloudflare-workers`.
- Identificador: `com.tamayoclinic.otogyn`. Android `minSdk 26`; iOS 17.0.
- Sin librerías de inyección de dependencias (ni Hilt, ni Koin, ni Swinject).
- iOS sin dependencias de terceros. Android solo AndroidX, Kotlin/KotlinX y OkHttp.
- `domain` sin imports de framework. Ninguna clase recibe un container.
- Ninguna app guarda cookies, caché HTTP ni datos de pacientes en disco.
- Textos en español. Tokens y datos personales nunca en logs.
- Rutas abreviadas: `A/` = `mobile/android/app/src/main/java/com/tamayoclinic/otogyn/`, `AT/` = la misma ruta en `src/test`, `I/` = `mobile/ios/OtoGyn/`, `IT/` = `mobile/ios/OtoGynTests/`.
- Comandos de verificación móvil:
  - Android: `cd mobile/android && ./gradlew testDebugUnitTest assembleDebug lintDebug` → `BUILD SUCCESSFUL`.
  - iOS: `xcodebuild test -project mobile/ios/OtoGyn.xcodeproj -scheme OtoGyn -destination 'platform=iOS Simulator,name=<simulador disponible>'` → `** TEST SUCCEEDED **`.
- El entorno en la nube actual no puede compilar ninguna: no tiene Xcode y su red bloquea `dl.google.com`. Hay que usar la CI de la tarea 2 o una máquina local. No marcar una tarea móvil como terminada sin una de esas dos evidencias.

## Foco de revisión

1. **Llega un 401 de una petición vieja tras volver a entrar:** no debe borrar el token nuevo. (Tarea 4)
2. **La app se abre sin conexión con sesión guardada:** ofrece reintentar, no cierra la sesión. (Tarea 6)
3. **Se busca rápido y las respuestas llegan desordenadas:** se muestra solo la última búsqueda. (Tarea 8)
4. **Se edita un paciente urgente cambiando solo el teléfono:** sigue siendo urgente y conserva sus notas. (Tarea 9)
5. **La fecha de nacimiento se edita en Lima (UTC-5):** no se desplaza un día. (Tarea 9)

---

## Fase 0: backend

### Tarea 1: token Bearer en Better Auth

**Archivos**

- Modificar: `src/infrastructure/auth/better-auth.ts`
- Crear: `server/api/auth/bearer.integration.test.ts`
- Modificar: `docs/SECURITY_AND_PRIVACY.md`

**Produce:** header `set-auth-token` en el login; todos los endpoints aceptan `Authorization: Bearer <token>`.

- [ ] **Paso 1: escribir el test.** Mismo `setup`, alta y limpieza que `login.integration.test.ts`, con puerto `3016` y correo `test-bearer-<uuid>@otogyn.test`. Casos:

```ts
it('entrega un token firmado al iniciar sesion', () => {
  expect(signIn.headers.get('set-auth-token')).toContain('.')
})
it('acepta el token sin cookies', async () => {
  const session = await $fetch('/api/auth/session-context', { headers: { authorization: `Bearer ${token}` } })
  expect(session).toMatchObject({ email: TEST_EMAIL })
})
it('rechaza un token manipulado', () => expect(tampered.status).toBe(401))
it('rechaza un token sin firma', () => expect(unsigned.status).toBe(401)) // token.split('.')[0]
it('invalida el token al cerrar sesion', () => {
  // POST /api/auth/sign-out con el Bearer y sin cookie
  expect(signOut.status).toBe(200)
  expect(afterSignOut.status).toBe(401)
})
```

- [ ] **Paso 2: comprobar que falla.** `pnpm test:integration server/api/auth/bearer.integration.test.ts` → falla porque `set-auth-token` es `null`. Requiere `TEST_DATABASE_URL` y `AUTH_SECRET`.
- [ ] **Paso 3: activar el plugin.** `import { bearer } from 'better-auth/plugins'` y `plugins: [bearer({ requireSignature: true })]`. La firma es obligatoria: sin ella, el identificador de sesión guardado en la base de datos serviría como credencial.
- [ ] **Paso 4: comprobar que pasa**, junto con `login.integration.test.ts` (la web sigue usando cookies), `pnpm test`, `pnpm lint` y `pnpm build:cf`.
- [ ] **Paso 5: documentar** en `SECURITY_AND_PRIVACY.md` que las apps usan Bearer firmado, con la misma caducidad de 7 días que la web y renovación con el uso.
- [ ] **Paso 6: commit.** `feat(auth): accept signed bearer tokens for native apps`

---

## Fase 1: base

### Tarea 2: proyectos e integración continua

**Archivos**

- Crear Android: `mobile/android/{settings.gradle.kts,build.gradle.kts,gradle.properties,gradle/libs.versions.toml,gradlew}`, `app/build.gradle.kts`, `AndroidManifest.xml`, `A/app/MainActivity.kt`
- Crear iOS: `mobile/ios/OtoGyn.xcodeproj` (con esquema compartido), `I/App/OtoGynApp.swift`
- Crear: `.github/workflows/mobile-android.yml`, `.github/workflows/mobile-ios.yml`, `mobile/README.md`
- Modificar: `.gitignore`, `eslint.config.mjs`

**Produce:** dos apps que abren mostrando "OtoGyn"; valor `API_BASE_URL` por tipo de compilación.

- [ ] **Paso 1: fijar versiones** en `libs.versions.toml`. Verificadas el 2026-12-22 en Maven Central: Kotlin 2.5.0, Coroutines 1.11.0, Serialization 1.13.0, OkHttp 5.5.1. Para AGP, Compose BOM, Navigation, Lifecycle y Activity, usar la última estable de Google Maven compatible con ese Kotlin, y la versión de Gradle que pida AGP.
- [ ] **Paso 2: crear el proyecto Android.** `allowBackup="false"`; permiso `INTERNET`; `usesCleartextTraffic` activo solo en `debug`. `BuildConfig.API_BASE_URL`: `http://10.0.2.2:3000` en debug y `https://otogyn.tamayoclinic.com` en release.
- [ ] **Paso 3: crear el proyecto iOS** con carpetas sincronizadas de Xcode 16, para no registrar cada archivo. `API_BASE_URL` por configuración: `http://localhost:3000` en Debug y `https://otogyn.tamayoclinic.com` en Release. `NSAllowsLocalNetworking` solo en Debug.
- [ ] **Paso 4: crear los workflows**, con filtro de rutas (`mobile/android/**`, `mobile/ios/**`) y los comandos de las restricciones globales. iOS usa un runner de macOS, que consume más minutos de GitHub Actions en repos privados.
- [ ] **Paso 5: aislar la web.** Añadir `mobile/**` a los `ignores` de ESLint. En `.gitignore`: `mobile/android/.gradle`, `mobile/android/**/build`, `mobile/android/local.properties`, `mobile/ios/**/xcuserdata`. `pnpm lint` debe seguir pasando.
- [ ] **Paso 6: documentar** en `mobile/README.md` cómo abrir, ejecutar y probar cada app.
- [ ] **Paso 7: verificar** ambos comandos y hacer commit. `build(mobile): scaffold android and ios apps with ci`

### Tarea 3: base MVI y tema

**Archivos**

- Crear: `A/core/mvi/MviViewModel.kt`, `I/Core/Mvi/MviViewModel.swift`
- Crear: `A/core/designsystem/{OtoGynTheme,PrimaryButton,FormField,ErrorView,LoadingView}.kt` y sus pares en `I/Core/DesignSystem/`
- Tests: `AT/core/mvi/MviViewModelTest.kt`, `IT/Core/Mvi/MviViewModelTests.swift`

**Produce**

```kotlin
abstract class MviViewModel<S, I, E>(initialState: S) : ViewModel() {
  val state: StateFlow<S>
  val effects: Flow<E>
  abstract fun onIntent(intent: I)
  protected fun setState(reduce: S.() -> S)
  protected fun sendEffect(effect: E)
}
```
```swift
@MainActor @Observable
class MviViewModel<State, Intent, Effect> {
  private(set) var state: State
  private(set) var pendingEffects: [Effect]
  init(initialState: State)
  func onIntent(_ intent: Intent)          // la subclase debe sobrescribirlo
  func setState(_ reduce: (inout State) -> Void)
  func sendEffect(_ effect: Effect)
  func consumeEffects() -> [Effect]        // devuelve la cola y la vacía
}
```

- [ ] **Paso 1: escribir los tests** en ambas plataformas:
  - `onIntent_updatesState`: un contador en 0 recibe `Increment` y queda en 1.
  - `effect_isDeliveredOnce`: se lee una vez y la segunda lectura no lo repite.
  - `effect_sentBeforeObserving_isNotLost`: se envía antes de observar y llega.
- [ ] **Paso 2: comprobar que fallan** e implementar las firmas.
- [ ] **Paso 3: crear el tema.** Primario `#0F766E`, primario suave `#D7F4EF`, fondo `#F5FCFB`, texto `#103B39`, texto secundario `#5B7775`. Solo tema claro, como la web. Los componentes respetan el tamaño de letra del sistema y miden al menos 48 dp / 44 pt si se tocan.
- [ ] **Paso 4: verificar y commit.** `feat(mobile): add mvi base and design system`

### Tarea 4: red, errores y token

**Archivos**

- Crear: `A/core/error/AppError.kt`, `A/core/network/ApiClient.kt`, `A/core/session/{TokenStorage,KeystoreTokenStorage}.kt`
- Crear: `I/Core/Error/AppError.swift`, `I/Core/Network/ApiClient.swift`, `I/Core/Session/{TokenStorage,KeychainTokenStorage}.swift`
- Tests: `ApiClientTest` en ambas (MockWebServer en Android, `URLProtocol` en iOS)

**Produce**

```kotlin
sealed class AppError : Exception() {
  data object Unauthorized; data object Forbidden; data object NotFound
  data class Validation(override val message: String)
  data object Server; data object Network
}
interface TokenStorage { fun read(): String?; fun save(token: String); fun clear() }

class ApiClient(baseUrl: String, tokenStorage: TokenStorage, onSessionExpired: () -> Unit) {
  suspend fun send(request: ApiRequest): ApiResponse      // lanza AppError
}
data class ApiRequest(val method: HttpMethod, val path: String,
  val query: Map<String, String> = emptyMap(), val body: String? = null, val requiresAuth: Boolean = true)
data class ApiResponse(val body: String, val headers: Map<String, String>)   // claves en minúscula
```

Swift usa los mismos nombres, con `throws` y `body: Data`. El JSON se codifica en cada `RemoteDataSourceImpl`.

- [ ] **Paso 1: escribir los tests** en ambas plataformas:
  - `sendsBearerToken_whenRequiresAuth` y `omitsToken_whenAuthNotRequired`.
  - `mapsStatusCodes`: 401, 403, 404, 400, 422 y 500 según la tabla de errores.
  - `validationMessage_usesStatusMessage_thenMessage`: `{"statusMessage":"phone: Too short"}` → `phone: Too short`; `{"message":"Invalid email or password"}` → ese texto.
  - `noConnection_mapsToNetwork`.
  - `cancellation_isNotMappedToNetwork`: cancelar propaga la cancelación.
  - `unauthorized_clearsTokenAndNotifies`.
  - `unauthorized_fromOldToken_keepsNewToken`: se envía con `t1`, se guarda `t2` antes del 401; queda `t2` y no se llama a `onSessionExpired`.
  - `doesNotSendCookies`: una respuesta con `Set-Cookie` seguida de otra petición sin header `Cookie`.
- [ ] **Paso 2: comprobar que fallan** e implementar `ApiClient`. Tiempo límite: 20 s. En Android, sin `CookieJar` ni `Cache`. En iOS, `URLSessionConfiguration.ephemeral` con `httpShouldSetCookies = false`, `httpCookieAcceptPolicy = .never` y `urlCache = nil`.
- [ ] **Paso 3: implementar el almacenamiento.** Android: AES-GCM con clave no exportable en `AndroidKeyStore`; si no se puede descifrar, se borra y devuelve `null`. iOS: Keychain con `kSecAttrAccessibleWhenUnlockedThisDeviceOnly`. Probar guardar, leer, reemplazar y borrar en un dispositivo o simulador.
- [ ] **Paso 4: verificar y commit.** `feat(mobile): add api client, errors and secure token storage`

---

## Fase 2: login y sesión

### Tarea 5: feature de autenticación y pantalla de login

**Archivos** (pares en `I/Features/Auth/`)

- Crear en `A/features/auth/`: `domain/model/{UserSession,UserRole}.kt`, `domain/repository/AuthRepository.kt`, `domain/usecase/{SignInUseCase,SignOutUseCase,GetCurrentSessionUseCase}.kt`, `data/dto/AuthDtos.kt`, `data/mapper/SessionMapper.kt`, `data/remote/AuthRemoteDataSource.kt`, `data/repository/AuthRepositoryImpl.kt`, `presentation/login/{LoginContract,LoginViewModel,LoginScreen}.kt`, `di/AuthContainer.kt`
- Tests: `AuthRepositoryImplTest`, `LoginViewModelTest`

**Consume:** `ApiClient`, `TokenStorage`, `AppError`, `MviViewModel`.

**Produce**

```kotlin
enum class UserRole { AdminDoctor, Assistant }        // "admin_doctor", "assistant"
data class UserSession(val userId: String, val name: String, val email: String, val role: UserRole)
interface AuthRepository {
  suspend fun signIn(email: String, password: String): UserSession
  suspend fun signOut()
  suspend fun currentSession(): UserSession?          // null si no hay token
}
data class LoginState(val email: String = "", val password: String = "",
  val isLoading: Boolean = false, val error: String? = null)
sealed interface LoginIntent { EmailChanged(value); PasswordChanged(value); Submit }
sealed interface LoginEffect { SignedIn(session: UserSession) }
```

- [ ] **Paso 1: tests del repositorio:**
  - `signIn_savesTokenAndReturnsSession`: guarda `set-auth-token` sin modificarlo y luego lee `session-context`.
  - `signIn_withoutTokenHeader_throwsServer`.
  - `signIn_whenSessionContextFails_clearsToken`: por ejemplo, un 403 de usuario desactivado.
  - `signOut_clearsToken_evenWhenServerFails`.
  - `currentSession_withoutToken_returnsNull_withoutCallingServer`.
- [ ] **Paso 2: tests del ViewModel:**
  - `submit_success_emitsSignedIn`, enviando el correo sin espacios alrededor.
  - `submit_wrongCredentials_showsMessage`: `Correo o contraseña incorrectos.`
  - `submit_deactivatedUser_showsMessage`: `Tu usuario fue desactivado. Contacta a la doctora administradora.`
  - `submit_offline_showsMessage`: `Sin conexión. Revisa tu internet e inténtalo de nuevo.`
  - `submit_twice_callsUseCaseOnce` mientras carga.
- [ ] **Paso 3: comprobar que fallan e implementar.** `POST /api/auth/sign-in/email` con `{email, password, rememberMe: true}` y `requiresAuth = false`, para que una contraseña errónea no se trate como sesión vencida.
- [ ] **Paso 4: crear `LoginScreen`:** correo, contraseña y botón "Entrar". Autocompletado del gestor de contraseñas, teclado de correo y error visible bajo el formulario.
- [ ] **Paso 5: verificar y commit.** `feat(mobile): add login`

### Tarea 6: arranque, sesión vencida y menú por rol

**Archivos** (pares en iOS)

- Crear: `A/core/session/SessionManager.kt`, `A/app/{AppContainer,AppNavigation,AppRootContract,AppRootViewModel}.kt`, `A/features/account/presentation/{AccountContract,AccountViewModel,AccountScreen}.kt`, `A/features/account/di/AccountContainer.kt`
- Tests: `AppRootViewModelTest`, `AccountViewModelTest`

**Consume:** los casos de uso de la tarea 5.

**Produce**

```kotlin
class SessionManager { val expired: Flow<Unit>; fun notifyExpired() }
sealed interface AppRootState { Loading; SignedOut(message: String?); SignedIn(session: UserSession); Failed(message: String) }
sealed interface AppRootIntent { Start; Retry; SignedIn(session: UserSession); SignedOut }
class AppContainer { val auth: AuthContainer; val account: AccountContainer }
```

- [ ] **Paso 1: tests de `AppRootViewModel`:**
  - `start_withoutToken_isSignedOut`, `start_withValidToken_isSignedIn`.
  - `start_offlineWithToken_isFailed_andRetryWorks`: el token no se borra.
  - `start_unauthorized_isSignedOut`.
  - `sessionExpired_showsMessage`: `Tu sesión venció. Vuelve a entrar.`
- [ ] **Paso 2: tests de `AccountViewModel`:** cerrar sesión emite `SignedOut` incluso si falla el servidor.
- [ ] **Paso 3: comprobar que fallan e implementar.** `AppContainer` conecta `ApiClient.onSessionExpired` con `SessionManager.notifyExpired`.
- [ ] **Paso 4: crear la navegación** con barra inferior: "Pacientes" y "Cuenta". Al cerrar sesión se descarta todo el historial de navegación y los ViewModels, para que otra persona no vea datos anteriores.
- [ ] **Paso 5: crear `AccountScreen`:** nombre, correo, rol ("Doctora administradora" o "Asistente") y "Cerrar sesión". Los módulos por rol se añaden en la fase 6 a partir de `session.role`.
- [ ] **Paso 6: verificar contra el backend local** con una cuenta de cada rol y hacer commit. `feat(mobile): add session handling and navigation`

---

## Fase 3: pacientes

### Tarea 7: dominio y datos de pacientes

**Archivos** (pares en `I/Features/Patients/`)

- Crear en `A/features/patients/`: `domain/model/{Patient,PatientPage,PatientFilter,PatientInput}.kt`, `domain/repository/PatientRepository.kt`, `domain/usecase/{ListPatientsUseCase,GetPatientDetailUseCase,CreatePatientUseCase,UpdatePatientUseCase}.kt`, `data/dto/PatientDtos.kt`, `data/mapper/PatientMapper.kt`, `data/remote/PatientRemoteDataSource.kt`, `data/repository/PatientRepositoryImpl.kt`, `di/PatientsContainer.kt`
- Tests: `PatientRemoteDataSourceTest`, `PatientMapperTest`, `CreatePatientUseCaseTest`

**Produce**

```kotlin
data class Patient(val id: String, val fullName: String, val phone: String, val email: String?,
  val birthDate: LocalDate?, val documentId: String?, val administrativeNotes: String?,
  val isUrgent: Boolean, val hasUrgentAppointment: Boolean)
data class PatientPage(val items: List<Patient>, val total: Int, val allTotal: Int, val page: Int, val totalPages: Int)
enum class PatientFilter { All, Today, Urgent, FollowUp }     // all, today, urgent, follow_up
data class PatientInput(val fullName: String, val phone: String, val email: String?,
  val birthDate: LocalDate?, val documentId: String?, val administrativeNotes: String?, val isUrgent: Boolean)
interface PatientRepository {
  suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPage
  suspend fun detail(id: String): Patient
  suspend fun create(input: PatientInput): Patient
  suspend fun update(id: String, input: PatientInput): Patient
}
```

En iOS, `birthDate` es un `BirthDate` propio (`year`, `month`, `day`) y no `Date`, para no depender de la zona horaria.

- [ ] **Paso 1: escribir los tests:**
  - `list_sendsQuery`: `search`, `filter=follow_up`, `page=2`, `pageSize=20`, con tildes y `&` codificados.
  - `mapper_handlesNulls`, y `hasUrgentAppointment` ausente (el detalle no lo devuelve) → `false`.
  - `birthDate_roundTrips`: `1990-03-01` se lee y se envía igual.
  - `update_sendsEveryField`, incluidos `isUrgent` y los opcionales.
  - `create_trimsAndConvertsBlankToNull`: correo, documento y notas en blanco → `null`.
  - `create_rejectsInvalidInput` sin llamar al servidor, con las reglas de la API: nombre 3–180, teléfono 7–40, documento hasta 40, notas hasta 1000 y correo con formato válido.
- [ ] **Paso 2: comprobar que fallan e implementar.** La validación común vive en `domain/usecase/PatientInputValidator` y lanza `AppError.Validation`. Mensajes:
  - `El nombre debe tener entre 3 y 180 caracteres.`
  - `El teléfono debe tener entre 7 y 40 caracteres.`
  - `El correo no es válido.`
  - `El documento admite hasta 40 caracteres.`
  - `Las notas admiten hasta 1000 caracteres.`
- [ ] **Paso 3: añadir** `val patients: PatientsContainer` a `AppContainer`, verificar y hacer commit. `feat(mobile): add patients domain and data`

### Tarea 8: listado y búsqueda

**Archivos** (pares en iOS): `A/features/patients/presentation/list/{PatientListContract,PatientListViewModel,PatientListScreen}.kt`; test `PatientListViewModelTest`

**Produce**

```kotlin
data class PatientListState(val patients: List<Patient> = emptyList(), val search: String = "",
  val filter: PatientFilter = All, val allTotal: Int = 0, val isLoading: Boolean = false,
  val isLoadingMore: Boolean = false, val canLoadMore: Boolean = false, val error: String? = null)
sealed interface PatientListIntent { Load; Refresh; SearchChanged(value); FilterSelected(filter); LoadMore; PatientClicked(id); CreateClicked }
sealed interface PatientListEffect { OpenDetail(id); OpenCreate }
```

- [ ] **Paso 1: escribir los tests:**
  - `load_showsFirstPage` y `load_failure_showsErrorAndRetryWorks`.
  - `search_waits300ms_andSendsOnlyLastQuery`.
  - `search_ignoresStaleResponse`: "an" responde después de "ana" y se mantiene el resultado de "ana".
  - `filterSelected_resetsToFirstPage`.
  - `loadMore_appendsWithoutDuplicates` por `id`, y `loadMore_atLastPage_doesNothing`.
  - `refresh_failure_keepsCurrentList`.
- [ ] **Paso 2: comprobar que fallan e implementar.** Cada carga nueva cancela la anterior.
- [ ] **Paso 3: crear la pantalla:** buscador ("Nombre o seguimiento..."), filtros "Todos (N)", "Hoy", "Urgentes" y "Seguimiento", distintivo "Urgente" si `isUrgent || hasUrgentAppointment`, deslizar para actualizar, botón "Registrar paciente" y estado vacío "No hay pacientes para mostrar.". Al volver de crear o editar se envía `Refresh`.
- [ ] **Paso 4: verificar y commit.** `feat(mobile): add patient list`

### Tarea 9: detalle, alta y edición

**Archivos** (pares en iOS): `presentation/detail/PatientDetail{Contract,ViewModel,Screen}.kt`, `presentation/form/PatientForm{Contract,ViewModel,Screen}.kt`; tests de ambos ViewModels

**Produce**

```kotlin
data class PatientDetailState(val patient: Patient? = null, val isLoading: Boolean = false, val error: String? = null)
sealed interface PatientDetailIntent { Load; EditClicked }
sealed interface PatientDetailEffect { OpenEdit(id) }

data class PatientFormState(val patientId: String? = null, val fullName: String = "", val phone: String = "",
  val email: String = "", val birthDate: LocalDate? = null, val documentId: String = "", val administrativeNotes: String = "",
  val isUrgent: Boolean = false, val isLoading: Boolean = false, val isSaving: Boolean = false,
  val isReady: Boolean = false, val error: String? = null)
sealed interface PatientFormIntent { Load; FullNameChanged(value); PhoneChanged(value); EmailChanged(value); BirthDateChanged(value);
  DocumentIdChanged(value); NotesChanged(value); UrgentChanged(value); Save }
sealed interface PatientFormEffect { Saved(id) }
```

`PatientFormViewModel` sirve para alta (`patientId = null`) y edición.

- [ ] **Paso 1: escribir los tests:**
  - `detail_load_showsPatient` y `detail_failure_showsError`.
  - `form_create_callsCreate_andEmitsSaved`; `form_edit_callsUpdate_andEmitsSaved`.
  - `form_edit_changingPhone_keepsOtherFields`: paciente urgente con notas; se guarda con ambas intactas.
  - `form_edit_loadFailure_blocksSave`: `isReady` es `false` y `Save` no llama al servidor, para no borrar datos.
  - `form_save_twice_savesOnce` y `form_save_failure_keepsTypedValues`.
  - `form_birthDate_inLima_doesNotShift`: con zona `America/Lima`, elegir el 1 de marzo de 1990 envía `1990-03-01`.
- [ ] **Paso 2: comprobar que fallan e implementar.** El selector de fecha de Material devuelve milisegundos UTC: convertir con `ZoneOffset.UTC`. En iOS, leer día, mes y año con el mismo calendario y zona que usa el `DatePicker`. La fecha se puede borrar.
- [ ] **Paso 3: crear las pantallas** con las etiquetas de la web: "Nombre completo", "Teléfono", "Email", "Fecha de nacimiento", "Documento", "Notas administrativas" y "Marcar paciente como urgente". Botón: "Registrar paciente" o "Guardar cambios"; mientras guarda, "Guardando...". Al salir con cambios sin guardar se pide confirmación.
- [ ] **Paso 4: verificar y commit.** `feat(mobile): add patient detail and form`

### Tarea 10: revisión de la plantilla

- [ ] **Paso 1: comparar la estructura.** Crear `scripts/check-mobile-parity.mjs`: compara los nombres de archivo en `core` y `features` de ambas apps sin distinguir mayúsculas ni extensión, admite solo una lista explícita de excepciones (`KeystoreTokenStorage`/`KeychainTokenStorage`, `BirthDate`) y termina con código 1 si falta un par. Ejecutarlo en ambos workflows.
- [ ] **Paso 2: recorrido completo** en Android e iOS, con el backend local y datos ficticios: entrar, buscar, filtrar, crear, editar, cerrar sesión, sin conexión, sesión vencida y letra grande. Guardar capturas.
- [ ] **Paso 3: comprobar en el servidor** que ni los logs de las apps ni los del backend contienen tokens o datos de pacientes.
- [ ] **Paso 4: actualizar** `docs/TASKS_AND_ISSUES.md` y hacer commit. `docs(mobile): record phase 3 status`
- [ ] **Paso 5: revisión de Andy.** Leer la feature de pacientes en ambos lenguajes. La fase 4 no se detalla hasta aprobar esta plantilla.
