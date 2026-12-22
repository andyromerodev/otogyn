import { readdirSync } from 'node:fs'
import path from 'node:path'
import process from 'node:process'
import { fileURLToPath } from 'node:url'

const scriptDir = path.dirname(fileURLToPath(import.meta.url))
const defaultRoot = path.resolve(scriptDir, '..')

const areas = [
  {
    name: 'core',
    android: 'mobile/android/app/src/main/java/com/tamayoclinic/otogyn/core',
    ios: 'mobile/ios/OtoGyn/Core',
  },
  {
    name: 'features',
    android: 'mobile/android/app/src/main/java/com/tamayoclinic/otogyn/features',
    ios: 'mobile/ios/OtoGyn/Features',
  },
]

// Explicit exceptions allowed by the mobile template parity rule.
const renamed = new Map([['keystoretokenstorage', 'keychaintokenstorage']])
const allowedUnpaired = new Set(['birthdate'])

function collectNames(rootDir) {
  const names = new Map()

  function walk(dir) {
    for (const entry of readdirSync(dir, { withFileTypes: true })) {
      if (entry.name.startsWith('.')) continue
      const fullPath = path.join(dir, entry.name)
      if (entry.isDirectory()) {
        walk(fullPath)
      } else if (entry.isFile()) {
        const original = path.basename(entry.name, path.extname(entry.name))
        const normalized = original.toLowerCase()
        const canonical = renamed.get(normalized) ?? normalized
        if (allowedUnpaired.has(canonical)) continue
        if (!names.has(canonical)) {
          names.set(canonical, path.relative(rootDir, fullPath))
        }
      }
    }
  }

  walk(rootDir)
  return names
}

function checkParity(root) {
  const mismatches = []

  for (const area of areas) {
    const androidNames = collectNames(path.join(root, area.android))
    const iosNames = collectNames(path.join(root, area.ios))

    for (const [name, file] of androidNames) {
      if (!iosNames.has(name)) {
        mismatches.push(
          `[${area.name}] Missing iOS counterpart for Android file: ${file}`,
        )
      }
    }
    for (const [name, file] of iosNames) {
      if (!androidNames.has(name)) {
        mismatches.push(
          `[${area.name}] Missing Android counterpart for iOS file: ${file}`,
        )
      }
    }
  }

  return mismatches
}

const root = process.argv[2] ? path.resolve(process.argv[2]) : defaultRoot

let mismatches
try {
  mismatches = checkParity(root)
} catch (error) {
  console.error(`Mobile parity check failed: ${error.message}`)
  process.exit(1)
}

if (mismatches.length > 0) {
  for (const mismatch of mismatches) {
    console.error(mismatch)
  }
  console.error(`Mobile parity check failed: ${mismatches.length} missing pair(s).`)
  process.exit(1)
}

console.log('Mobile parity check passed.')
