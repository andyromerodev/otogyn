# OtoGyn Mobile

Apps nativas de OtoGyn para Android e iOS. Ambas comparten estructura de Clean Architecture con MVI y consumen la misma API `/api/*`.

## Estructura

```text
mobile/
├─ android/                      Proyecto Gradle (módulo app)
└─ ios/OtoGyn.xcodeproj          Proyecto Xcode con esquema compartido OtoGyn
```

## Android

Requisitos: JDK 21 y Android SDK con la plataforma 36 (`compileSdk` y `targetSdk` 36, `minSdk` 26).

1. Define la ruta del SDK local en `mobile/android/local.properties` (archivo ignorado por git):

   ```properties
   sdk.dir=/ruta/a/Android/sdk
   ```

2. Abre el proyecto en Android Studio apuntando a `mobile/android`, o usa el wrapper incluido desde la terminal.

3. Compila la app de desarrollo:

   ```bash
   cd mobile/android
   ./gradlew assembleDebug
   ```

4. Ejecuta las pruebas unitarias, la compilación de debug y lint:

   ```bash
   cd mobile/android
   ./gradlew testDebugUnitTest assembleDebug lintDebug
   ```

5. Instala la app en un emulador o dispositivo conectado:

   ```bash
   cd mobile/android
   ./gradlew installDebug
   ```

- En compilaciones `debug`, `BuildConfig.API_BASE_URL` apunta a `http://10.0.2.2:3000` (el host desde el emulador Android) y se permite tráfico HTTP sin cifrar solo en debug mediante el manifiesto de debug.
- En compilaciones `release`, `BuildConfig.API_BASE_URL` apunta a `https://otogyn.tamayoclinic.com` y el tráfico sin cifrar queda deshabilitado.
- La app usa `allowBackup="false"`.

## iOS

Requisitos: Xcode 26 o compatible, con un simulador de iOS 17 o superior instalado.

1. Abre el proyecto y selecciona el esquema compartido `OtoGyn`:

   ```bash
   open mobile/ios/OtoGyn.xcodeproj
   ```

2. Ejecuta la app en un simulador con el botón Run de Xcode.

3. Compila desde la terminal:

   ```bash
   xcodebuild build \
     -project mobile/ios/OtoGyn.xcodeproj \
     -scheme OtoGyn \
     -destination 'platform=iOS Simulator,name=iPhone 17 Pro'
   ```

4. Ejecuta las pruebas desde la terminal (reemplaza el destino por un simulador disponible en tu equipo):

   ```bash
   xcodebuild test \
     -project mobile/ios/OtoGyn.xcodeproj \
     -scheme OtoGyn \
     -destination 'platform=iOS Simulator,name=iPhone 17 Pro'
   ```

- El proyecto usa carpetas sincronizadas de Xcode: los archivos nuevos dentro de `mobile/ios/OtoGyn/` y `mobile/ios/OtoGynTests/` se agregan solos al target correspondiente.
- En `Debug`, la clave `API_BASE_URL` del `Info.plist` vale `http://localhost:3000` y `NSAllowsLocalNetworking` está activo.
- En `Release`, `API_BASE_URL` vale `https://otogyn.tamayoclinic.com` y `NSAllowsLocalNetworking` no se incluye.

## Integración continua

- `.github/workflows/mobile-android.yml`: se dispara con cambios en `mobile/android/**` y ejecuta `./gradlew testDebugUnitTest assembleDebug lintDebug` con JDK 21 y Android SDK 36.
- `.github/workflows/mobile-ios.yml`: se dispara con cambios en `mobile/ios/**`, elige un simulador iPhone disponible en el runner macOS y ejecuta `xcodebuild test`.

No subas `local.properties`, `.env` ni credenciales al repositorio.
