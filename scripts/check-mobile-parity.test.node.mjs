import assert from 'node:assert/strict'
import { mkdtempSync, mkdirSync, rmSync, writeFileSync } from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'
import { test } from 'node:test'

const scriptPath = fileURLToPath(new URL('./check-mobile-parity.mjs', import.meta.url))
const androidBase = 'mobile/android/app/src/main/java/com/tamayoclinic/otogyn'
const iosBase = 'mobile/ios/OtoGyn'

function createFixture(files) {
  const root = mkdtempSync(path.join(os.tmpdir(), 'mobile-parity-'))
  for (const relativePath of files) {
    const fullPath = path.join(root, relativePath)
    mkdirSync(path.dirname(fullPath), { recursive: true })
    writeFileSync(fullPath, '// fixture\n')
  }
  return root
}

function runParity(root) {
  return spawnSync(process.execPath, [scriptPath, root], { encoding: 'utf8' })
}

test('passes when both apps have matching names, ignoring case and extension, with allowed exceptions', (t) => {
  const root = createFixture([
    `${androidBase}/core/designsystem/Theme.kt`,
    `${androidBase}/core/session/KeystoreTokenStorage.kt`,
    `${androidBase}/features/patients/domain/model/Patient.kt`,
    `${iosBase}/Core/DesignSystem/theme.swift`,
    `${iosBase}/Core/Session/KeychainTokenStorage.swift`,
    `${iosBase}/Features/Patients/Domain/Model/patient.swift`,
    `${iosBase}/Features/Patients/Domain/Model/BirthDate.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 0, result.stderr)
})

test('passes when the iOS-only FirstLaunchTokenCleanup is at its real relative path', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/features/auth/LoginScreen.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Core/Session/FirstLaunchTokenCleanup.swift`,
    `${iosBase}/Features/Auth/LoginScreen.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 0, result.stderr)
})

test('still fails for an unrelated iOS-only file next to the allowed exception', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/features/auth/LoginScreen.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Core/Session/FirstLaunchTokenCleanup.swift`,
    `${iosBase}/Core/Session/UnrelatedCleanup.swift`,
    `${iosBase}/Features/Auth/LoginScreen.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing Android counterpart.*UnrelatedCleanup\.swift/)
})

test('does not allow FirstLaunchTokenCleanup outside its exact iOS relative path', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/features/auth/LoginScreen.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Core/Other/FirstLaunchTokenCleanup.swift`,
    `${iosBase}/Features/Auth/LoginScreen.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing Android counterpart.*FirstLaunchTokenCleanup\.swift/)
})

test('does not allow FirstLaunchTokenCleanup on Android', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/core/session/FirstLaunchTokenCleanup.kt`,
    `${androidBase}/features/auth/LoginScreen.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Features/Auth/LoginScreen.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing iOS counterpart.*FirstLaunchTokenCleanup\.kt/)
})

test('fails with exit code 1 when an Android file has no iOS pair', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/features/patients/Common.kt`,
    `${androidBase}/features/patients/ExtraFile.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Features/Patients/Common.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing iOS counterpart.*ExtraFile\.kt/)
})

test('fails with exit code 1 when matching file names live in different relative paths', (t) => {
  const root = createFixture([
    `${androidBase}/core/a/Validator.kt`,
    `${androidBase}/core/b/Validator.kt`,
    `${androidBase}/features/Common.kt`,
    `${iosBase}/Core/A/Validator.swift`,
    `${iosBase}/Features/Common.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing iOS counterpart.*b\/Validator\.kt/)
})

test('fails with exit code 1 when an iOS file has no Android pair', (t) => {
  const root = createFixture([
    `${androidBase}/core/error/AppError.kt`,
    `${androidBase}/features/auth/LoginScreen.kt`,
    `${iosBase}/Core/Error/AppError.swift`,
    `${iosBase}/Core/Session/OnlyIos.swift`,
    `${iosBase}/Features/Auth/LoginScreen.swift`,
  ])
  t.after(() => rmSync(root, { recursive: true, force: true }))

  const result = runParity(root)

  assert.equal(result.status, 1)
  assert.match(result.stderr, /Missing Android counterpart.*OnlyIos\.swift/)
})
