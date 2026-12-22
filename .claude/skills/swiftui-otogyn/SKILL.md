---
name: swiftui-otogyn
description: Build, review, or refactor SwiftUI code in the OtoGyn iOS app (mobile/ios). Use when touching screens, ViewModels, contracts, use cases, repositories, data sources, DI containers, navigation, accessibility, or tests for OtoGyn on iOS 17+.
---

# SwiftUI in OtoGyn (iOS)

Project-specific guidance for the native OtoGyn iOS app. Read `docs/MOBILE_ARCHITECTURE.md`, `docs/SECURITY_AND_PRIVACY.md`, and the closest existing feature (Patients is the template) before changing code. The Android app in `mobile/android` mirrors the same folders, file names, and MVI flow; a behavior change ships in both apps in the same PR.

## Project facts that override generic SwiftUI advice

- Deployment target is **iOS 17.0**. The Xcode project uses `SWIFT_VERSION = 5.0`; the code is written concurrency-correct with `Sendable`, `@MainActor`, and `async`/`await`.
- No third-party dependencies. Do not add packages, DI libraries, networking libraries, or UI kits without explicit approval.
- UI strings are in **Spanish** and match the web/Android wording. Code, identifiers, and comments are in **English**.
- Do not apply iOS 18+, iOS 26+, or iOS 27-only APIs unless they are behind `#available` with a working fallback. This includes Liquid Glass, `@State` macro migration behavior, item-bound `alert(_:item:)` / `confirmationDialog(_:item:)`, `reorderable()`, `sidebarAdaptable`, and `@ContentBuilder`. Keep the deployment target unchanged.
- Files under `mobile/ios/OtoGyn/Core` and `Features` must keep their Android counterparts' file names. `scripts/check-mobile-parity.mjs` enforces this; do not add iOS-only files there without the paired Android change or a deliberate exception in that script.
- No offline mode. Patient data is never stored on the device; see "Privacy of patient data".

## Architecture by feature (Clean Architecture + MVI)

```
OtoGynApp (composition root owner)
  └─ AppContainer ── AuthContainer / AccountContainer / PatientsContainer
        └─ makeXViewModel(...) factories passed through AppNavigation

Screen → ViewModel → UseCase → Repository (protocol)
                                   ▲
                            RepositoryImpl → RemoteDataSource → ApiClient
```

Folder contract inside `Features/<Feature>/`:

| Folder | Contents |
|---|---|
| `Domain/Model` | Pure value types (`Patient`, `BirthDate`, `UserSession`). `Equatable`, `Sendable`, `Identifiable` where useful. |
| `Domain/Repository` | Protocol (`PatientRepository: Sendable`). |
| `Domain/UseCase` | One use case per file, a `Sendable` struct with `func callAsFunction(...) async throws`. Validation and normalization live here (`ListPatientsUseCase`, `PatientInputValidator`). |
| `Data/Dto` | `Codable`, `Sendable` request/response DTOs. Wire shapes only. |
| `Data/Mapper` | Explicit DTO ↔ domain conversion (`PatientMapper`). Throw `AppError.server` on a broken contract. |
| `Data/Remote` | `XRemoteDataSource` protocol plus `XRemoteDataSourceImpl` calling `ApiClient`. |
| `Data/Repository` | `XRepositoryImpl` that maps DTOs to domain; no UI strings, no business rules. |
| `Presentation/<Screen>` | `XContract.swift` (State, Intent, Effect), `XViewModel.swift`, `XScreen.swift`. |
| `DI` | `XContainer` that builds the feature's object graph and exposes `makeXViewModel` factories. |

Rules:

- `Domain` imports at most `Foundation`. It never imports SwiftUI, UIKit, Observation, URLSession, or `Network` types.
- `Presentation` depends on `Domain` (use cases and models) only; it never imports `Data` types. `Data` depends on `Domain`; never on `Presentation`.
- Only `App/` and the `XContainer` types construct concrete objects. A ViewModel, UseCase, or Repository never receives a container, never looks up a container, and never references `AppContainer`.
- Use constructor injection everywhere, including closures for use cases (for example `AccountContainer(signOut: auth.signOut)`). Swapping fakes must only require a different composition in tests or at the root.
- Shared cross-feature infrastructure belongs in `Core/` (`Mvi`, `Network`, `Session`, `Error`, `DesignSystem`), not duplicated inside a feature.
- Server owns permissions and validation. The app uses the role only to show or hide UI; never re-implement a server rule in `Domain` or the UI.

### Composition root and DI containers

- `App/OtoGynApp.swift` creates the single `AppContainer` with `baseUrl` from Info.plist, `KeychainTokenStorage()`, and `UserDefaults.standard`, then seeds `@State private var viewModel: AppRootViewModel` with `container.makeAppRootViewModel()`.
- `App/AppContainer.swift` is `@MainActor final class`, owns `SessionManager`, `ApiClient`, and the feature containers, and exposes `makeAppRootViewModel()`.
- Feature containers are `@MainActor struct`s that build `RepositoryImpl(remoteDataSource: ...)`, build use cases once, keep them as `let` properties, and expose `makeXViewModel(...)` factories. Factories are passed down from `OtoGynApp` into `AppNavigation` and then into screens; Navigation asks the container for the ViewModel and gives it to the screen.
- Tests bypass containers: construct the ViewModel with the real use case plus a fake repository.

## MVI as implemented in `Core/Mvi/MviViewModel.swift`

The base class is `@MainActor @Observable class MviViewModel<State, Intent, Effect>` with:

- `private(set) var state: State`
- `private(set) var pendingEffects: [Effect]`
- `func onIntent(_ intent: Intent)` (subclasses override; base calls `preconditionFailure`)
- `func setState(_ reduce: (inout State) -> Void)`
- `func sendEffect(_ effect: Effect)`
- `@discardableResult func consumeEffects() -> [Effect]`

Contract conventions (`XContract.swift`):

- `XState: Equatable` — one immutable struct or enum that describes the whole screen, including loading flags, raw field values, and the user-facing error message.
- `XIntent` — every user or screen action (`load`, `refresh`, `searchChanged(String)`, `save`, `patientClicked(String)`, …). It is the only input from the screen.
- `XEffect: Equatable` — one-shot commands such as navigation or a saved result. Use `Never` when a screen has no effects (see `AppRootContract`).

ViewModel conventions (`XViewModel.swift`):

- `@MainActor final class XViewModel: MviViewModel<XState, XIntent, XEffect>`.
- Dependencies are `private let` use cases injected through `init`. `init` only stores dependencies and calls `super.init(initialState:)`; it must not start loading. The screen sends the load intent from `.task` (or `.start` for the app root).
- Handle every intent in a single `switch` inside `onIntent`; ignore duplicate or stale actions with guards (for example, do nothing when `isBusy`, when the search/filter is unchanged, or while `isSaving`).
- Mutate state only through `setState`. Keep the previous content on screen during refresh/reload when the project already does so (`PatientListViewModel`, `PatientDetailViewModel`).
- Map `AppError` to Spanish copy in the presentation layer (`PatientErrorMessage.of`, `LoginViewModel.message(for:)`), not in use cases or repositories. Validation errors show the server message; other failures use the fixed project messages.
- Keep tasks in `private(set) var loadTask: Task<Void, Never>?` (and `saveTask`/`submitTask` where relevant) so tests and `.refreshable` can await them.
- Expose small computed helpers on State when they are pure presentation rules (`canSubmit`, `hasUnsavedChanges` reads `original` in the ViewModel). Do not put business rules here.
- Keep `State` and `Effect` `Equatable` so tests can compare them and Observation can skip equal writes.

Screen conventions (`XScreen.swift`):

- `struct XScreen: View` with `@State private var viewModel: XViewModel`, seeded in `init` with `_viewModel = State(initialValue: viewModel)`.
- Read-only inputs from the parent are `let` values or closures; local ephemeral UI state (`path`, `isEditing`, `isCreating`, `isConfirmingDiscard`, `pickedDate`, focus) is private `@State`. Never copy parent-owned changing data into `@State`.
- Load with `.task { viewModel.onIntent(.load) }`.
- Consume effects exactly this way: `.onChange(of: viewModel.pendingEffects.count, initial: true) { for effect in viewModel.consumeEffects() { ... } }`. The queue survives screen re-creation because it lives in the ViewModel. Do **not** replace UI effects with `AsyncStream`/`AsyncSequence`: cancelling `.task` ends the stream and loses events. (`SessionManager` is the only `AsyncStream`, used for global session-expiry notices, not for UI effects.)
- Screens only render state and forward events. No sorting, filtering, validation, error mapping, navigation decisions, or network calls in `body`. Extract subviews when a body grows.
- Prevent double navigation from quick taps the way `PatientListScreen.push(_:onto:)` does.
- On error changes, post a VoiceOver announcement: `.onChange(of: viewModel.state.error) { _, error in if let error { AccessibilityNotification.Announcement(error).post() } }`.
- For form fields the project deliberately forwards edits through `Binding(get:set:)` to an intent (`binding(_:_:)` in `PatientFormScreen`). Keep that pattern so state stays the single source of truth and the ViewModel receives every change; do not let fields mutate the ViewModel's state directly. Local-only picker bindings (like `pickerSelection`) may stay in `@State`.

SwiftUI state rules for iOS 17+:

- Use `@Observable` with `@State` (ownership) and `@Bindable` (injected observable needing bindings). Do not add `ObservableObject`, `@Published`, `@StateObject`, `@ObservedObject`, or `@EnvironmentObject`.
- Mark `@State`, `@StateObject`, and `@FocusState` properties `private`.
- Never put `@AppStorage`, `@SceneStorage`, or `@Query` inside an `@Observable` class. Keep `UserDefaults` access inside `Core/Session` abstractions; patient data never goes there.
- Pass subviews only the data they read; use stable `Identifiable` ids (never indices or offsets) in `ForEach`.
- Private computed `some View` properties and private `@ViewBuilder` helpers (properties or methods) are the project's convention for a screen's own layout sections (for example `PatientListScreen.filters`, `PatientDetailScreen.details(of:)`, `PatientFormScreen.form`); keep them `private` and free of business logic. Extract a standalone `View` struct when the view is reusable or has its own inputs and state (for example `FormField`, `PrimaryButton`, `ErrorView`, `LoadingView`). Keep the contract file as the single place holding State/Intent/Effect, as the project does.

## Concurrency

- `async`/`await` only. No GCD (`DispatchQueue`), no completion handlers, no `Task.detached` unless justified. Use `Task.sleep(for:)`, not nanoseconds.
- ViewModels, containers, and UI tests are `@MainActor`. Domain models, use cases, repository protocols, remote data source protocols, and DTOs are `Sendable`. Keep `@Sendable` closures where the existing code uses them (for example injected `Sleep`).
- Every request task uses cancellation correctly:
  - Cancel the previous task before starting a new load (`loadTask?.cancel()`).
  - After each `await`, check `guard !Task.isCancelled else { return }` before touching state.
  - Do not show an error for cancellation (`error is CancellationError`).
  - Capture `[weak self, useCase]` so signing out releases the ViewModel and the patient data it holds, even with a request in flight.
- Debounce through an injected sleep closure (`typealias Sleep = @Sendable (Duration) async throws -> Void`) so tests control timing instead of waiting real time (the patient search uses 300 ms).
- `ApiClient` returns `AppError` or throws `CancellationError`; it never logs bodies and never retries automatically. A 401 on an authenticated request clears the token only when it still matches the token that was sent.
- `.refreshable` calls `viewModel.onIntent(.refresh)` then `await viewModel.loadTask?.value`.
- Do not keep long-lived tasks in `init` that retain `self`; the root's session-expiry listener uses `[weak self]`.
- `Image`/SwiftUI work that uses closures called off the main thread (shapes, `visualEffect`, layouts) must capture plain values rather than read `@MainActor` state.

## Navigation and presentation

- App root: `AppNavigation` switches over `AppRootState` (`loading`, `signedOut(message:)`, `signedIn(session)`, `failed(message:)`). The signed-in branch is a `TabView` with `Patients` and `Account`, tagged with `.id(session.userId)` so a different user or sign-out rebuilds the tabs, stacks, and ViewModels. Leaving `signedIn` deliberately drops all tabs, stacks, and patient data.
- Screen-level navigation uses `NavigationStack(path: $path)` with a typed, `Hashable` route enum (`PatientRoute`) and one `.navigationDestination(for:)` per type per stack. Never mix it with `NavigationLink(destination:)` and never use `NavigationView`.
- Navigation and one-shot actions come from the ViewModel as Effects (`openDetail`, `openCreate`, `openEdit`, `signedIn`, `signedOut`, `saved`). The screen translates Effects into path changes, `fullScreenCover`, dismissals, or callbacks.
- Forms are presented with `fullScreenCover`, keep Cancel/confirm-discard behavior in the screen, disable interaction while saving, and report success through an Effect so the presenter can refresh.
- Small pickers use `.sheet` with `.presentationDetents`; destructive confirmations use `.alert` with `role: .destructive` and `.cancel`. Use `.sheet(item:)` for optional-item sheets when adding new ones.
- Use `Button` (with `action:` parameter or `role:`) for tappable elements. Keep Spanish navigation titles and toolbar labels; give icon-only controls an accessibility label.
- Prefer `.foregroundStyle(...)` over deprecated `foregroundColor(...)`, `.animation(_:value:)` always with `value`, and avoid `AnyView`. Keep `@ViewBuilder` and computed `some View` helpers private to the screen when they are layout helpers only.
- Avoid iOS 18+/26+/27+ APIs; for example do not adopt `Tab`/`sidebarAdaptable`, Liquid Glass modifiers, or `alert(item:)` without a deployment-target plan.

## Accessibility

Follow the patterns already used in the app:

- Touch targets are at least 44 pt (`minHeight: 44`) on buttons, rows, fields, filter chips, and picker actions.
- Use `Button` for actions. `FormField` uses `onTapGesture` only to focus the text field and compensates with an explicit `accessibilityLabel`; do not copy `onTapGesture` for ordinary controls.
- `FormField` hides the visual label from accessibility and composes the label plus the error message into `accessibilityLabel`; keep this behavior when reusing it.
- Group related label/value pairs with `.accessibilityElement(children: .combine)` (`PatientDetailScreen.field`, `LoadingView`).
- Add state traits (`.accessibilityAddTraits(.isSelected)`, `.isHeader`) and provide labels/values for custom controls (the birth-date picker button has `accessibilityLabel` and `accessibilityValue`).
- Announce errors when they appear with `AccessibilityNotification.Announcement(error).post()`. Announce messages, never patient data.
- Use system text styles (`.headline`, `.body`, `.footnote`, …) so Dynamic Type works; do not fix font sizes. Use `@ScaledMetric` only when a fixed metric must scale.
- Hide decorative images from accessibility; give informational images a label. Do not use color as the only differentiator (urgent also has text).
- Respect Reduce Motion if you add motion; prefer opacity or non-motion feedback when `accessibilityReduceMotion` is true.
- All visible copy is Spanish, consistent with the existing screens and the web app.

## Testing

- Tests live in `mobile/ios/OtoGynTests/{Core,App,Features/<Feature>}` and mirror the source folder. Use Swift Testing: `import Testing`, `@testable import OtoGyn`, `@Suite`, `@Test`, `#expect`, `#require`.
- Mark ViewModel test suites `@MainActor` (`struct LoginViewModelTest`). Prefer `struct` suites; use `@Suite(.serialized)` only when a shared stub (like `StubURLProtocol`) requires it.
- Test doubles:
  - Fakes implement the domain protocol and record what was asked (`FakePatientRepository`, `FakeAuthRepository`). They return preset `Result`s and can hold a request open with `CheckedContinuation` for ordering tests.
  - Debounce tests inject a controlled sleeper instead of sleeping.
  - `ApiClient` tests use `ApiClient.defaultConfiguration()` with `StubURLProtocol`; no real network.
- Cover what the behavior promises: intent → state/effects, stale/cancelled responses ignored, debounce and duplicate taps, retry behavior, error message mapping, save sends the complete `PatientInput`, sign-out releases ViewModel data (`weak let released`), mapper null/invalid-date handling, and use case validation.
- **Never use real patient data** in tests, fixtures, previews, or screenshots. Use invented values such as `"Paciente Ficticio"`, phone `900000000`, `ficticio@example.com`, `@otogyn.test`, document `00000000`. Do not add live-service or network-dependent tests or previews.
- Behavior changes are test-first: observe the failing test (RED) before implementation, implement to GREEN, then refactor while green. For existing behavior sharing changed code, add a regression test and run a before/after differential check where practical.
- Verification command (from `docs/PLAN_MOBILE_PHASES_0_3.md` and `.github/workflows/mobile-ios.yml`):

  ```bash
  xcodebuild test \
    -project mobile/ios/OtoGyn.xcodeproj \
    -scheme OtoGyn \
    -destination 'platform=iOS Simulator,name=<available simulator>'
  ```

  CI also runs `node --test scripts/check-mobile-parity.test.node.mjs` and `node scripts/check-mobile-parity.mjs`. Do not run integration tests, do not call any real server, and report honestly if a command could not run.

## Privacy of patient data

Security and privacy rules from `docs/SECURITY_AND_PRIVACY.md` apply to every SwiftUI change:

- Store only the minimal administrative patient data the API already returns. No clinical history, diagnoses, or attachments exist in this app.
- **No on-device persistence for patient data.** Do not add `UserDefaults`, files, `URLCache`, SwiftData, Core Data, or Keychain records for patients. `ApiClient.defaultConfiguration()` uses an ephemeral `URLSession`, disables cookies (`httpShouldSetCookies = false`, `.never`, cookie storage `nil`), clears `urlCache`, and sets 20 s request/resource timeouts. Do not weaken those settings.
- Tokens live only through `TokenStorage`/`KeychainTokenStorage` (`kSecAttrAccessibleWhenUnlockedThisDeviceOnly`). Never write tokens to `UserDefaults`, logs, `print`, or accessibility strings. `FirstLaunchTokenCleanup` clears a Keychain token left from a previous install.
- Never log request or response bodies, patient names, phones, emails, birth dates, document ids, or notes. If logging is ever added, keep only technical ids; prefer not logging at all. `ApiClient` currently logs nothing.
- Errors shown in UI are sanitized Spanish messages from `PatientErrorMessage`/the ViewModels. Do not surface raw server payloads, `localizedDescription`, or `Error` dumps to the user or logs.
- Sign-out must release patient data: keep `[weak self]` in request tasks, cancel in-flight tasks, and never cache patients in a singleton, static property, `AppContainer`, or `SessionManager`. The `AppNavigation` identity reset drops the tabs and their ViewModels.
- Permission checks belong to the server. The client only uses the session role to show or hide UI (for example, Account shows the role name); never treat a hidden control as an authorization boundary.
- Previews, tests, and fixtures use invented data only. No network in previews.
- Do not add screenshot protection claims or implementations from other phases; that work is tracked separately in the mobile plan.

## Design system and UI conventions

- Reuse `OtoGynTheme` tokens (primary, primarySoft, background, textPrimary, textSecondary, error) and the `.otoGynTheme()` root modifier. The app is light appearance only via the theme modifier.
- Reuse `PrimaryButton`, `FormField`, `LoadingView`, `ErrorView` before creating new controls. Match the existing spacing (16 pt padding), 44 pt minimum touch height, and Spanish copy.
- Screens use `VStack`/`List`/`ScrollView` + `.listStyle(.plain)`, `.scrollContentBackground(.hidden)`, `.refreshable`, and `safeAreaInset` for pinned primary actions as `PatientListScreen` does.
- Keep the design tokens; do not hardcode new colors outside `Core/DesignSystem`. `Color.white` is used only for text/badge contrast on tinted backgrounds.

## New feature checklist

1. Read `docs/MOBILE_ARCHITECTURE.md`, the sibling `Patients` feature, and the Android counterpart.
2. Add `Domain`: pure model, `Repository` protocol, one `UseCase` per operation (plus validator if needed).
3. Add `Data`: DTOs, mapper, `RemoteDataSource` protocol + Impl using `ApiClient`, `RepositoryImpl`.
4. Add `Presentation`: `XContract`, `XViewModel`, `XScreen`. Map errors to Spanish, consume effects with `onChange`, send load from `.task`.
5. Add `DI/XContainer` with `makeXViewModel`, then wire it in `AppContainer`, `OtoGynApp`, and `AppNavigation`.
6. Add tests with Swift Testing and invented data; cover state/effects, errors, cancellation, and release on sign-out where relevant.
7. Check accessibility: labels, traits, 44 pt targets, error announcements, Dynamic Type.
8. Verify: unit tests with `xcodebuild`, `node scripts/check-mobile-parity.mjs`, parity with Android, and privacy checklist (no logs, no disk cache, no real data).

## Review checklist (SOLID and Clean Architecture quick pass)

- Domain imports only `Foundation`; no SwiftUI/UIKit/Observation/URLSession there.
- Presentation never imports `Data` types; Data never imports SwiftUI/Presentation.
- No ViewModel, UseCase, or Repository receives or looks up a container; only `App/` and `XContainer` construct dependencies.
- One reason to change per type; one use case per file; repository implementations stay small and delegate mapping to mappers.
- ViewModels only expose intents, state, and effects; no network or persistence code inside them.
- `@MainActor` + `@Observable` ViewModels, private `@State`, no `ObservableObject` wrappers.
- Tasks are cancelled and `[weak self]` is preserved; no GCD; no `Task.detached`.
- No `print`/logging of patient data; no patient cache; no broken session/401 behavior.
- Tests use Swift Testing, fakes, and invented data; behavior changes were observed RED before GREEN.

## Sources and credits

This skill is original prose adapted to OtoGyn's conventions from the following sources. No text was copied wholesale.

- **SwiftUI Agent Skill ("SwiftUI Pro")** by Paul Hudson — https://github.com/twostraws/SwiftUI-Agent-Skill — MIT License. Used for SwiftUI review rules on state, navigation, accessibility, performance, and Swift hygiene.
- **SwiftUI Expert Skill** by Antoine van der Lee and Omar Elsayed — https://github.com/AvdLee/SwiftUI-Agent-Skill — MIT License. Used for `@Observable` state ownership, dependency granularity, accessibility patterns, and performance guidance.
- **compose-skill** (local skill, MIT License) — used as the MVI event/state/effect reference and for the "respect the project's existing conventions" policy.
- Project sources: `docs/MOBILE_ARCHITECTURE.md`, `docs/SECURITY_AND_PRIVACY.md`, `docs/PLAN_MOBILE_PHASES_0_3.md`, and the existing implementation under `mobile/ios/OtoGyn` and `mobile/ios/OtoGynTests`.

Ranked research and license details for the compared skills live in `docs/SWIFTUI_SKILLS_RESEARCH.md`.
