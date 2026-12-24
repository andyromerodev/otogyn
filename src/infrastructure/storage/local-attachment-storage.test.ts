import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { LocalAttachmentStorage } from './local-attachment-storage'

describe('LocalAttachmentStorage', () => {
  let root: string

  beforeEach(() => {
    root = mkdtempSync(join(tmpdir(), 'otogyn-attachments-'))
  })

  afterEach(() => {
    rmSync(root, { recursive: true, force: true })
  })

  it('returns what was stored', async () => {
    const storage = new LocalAttachmentStorage('store-a', root)

    await storage.store('file-1', Buffer.from('hello'), 'text/plain')

    expect(await storage.get('file-1')).toEqual({
      data: Buffer.from('hello'),
      contentType: 'text/plain',
    })
  })

  it('returns null for a missing key or another store', async () => {
    await new LocalAttachmentStorage('store-a', root).store('file-1', Buffer.from('x'), 'text/plain')

    expect(await new LocalAttachmentStorage('store-a', root).get('missing')).toBeNull()
    expect(await new LocalAttachmentStorage('store-b', root).get('file-1')).toBeNull()
  })

  it('fails when the file cannot be written', async () => {
    const storage = new LocalAttachmentStorage('store-a', '/dev/null')

    await expect(storage.store('file-1', Buffer.from('x'), 'text/plain')).rejects.toThrow()
  })
})
