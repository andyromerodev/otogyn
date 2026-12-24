import { readdirSync, readFileSync } from 'node:fs'
import { join } from 'node:path'

import { describe, expect, it } from 'vitest'

const sourceFiles = (dir: string) =>
  readdirSync(dir, { recursive: true, encoding: 'utf8' })
    .filter((file) => file.endsWith('.ts') && !file.endsWith('.test.ts'))
    .map((file) => join(dir, file))

const importsFrom = (file: string, layer: string) =>
  new RegExp(`from ['"][^'"]*/${layer}/`).test(readFileSync(file, 'utf8'))

describe('layer dependencies', () => {
  it.each(['src/domain', 'src/application'])('%s does not import infrastructure', (dir) => {
    expect(sourceFiles(dir).filter((file) => importsFrom(file, 'infrastructure'))).toEqual([])
  })
})
