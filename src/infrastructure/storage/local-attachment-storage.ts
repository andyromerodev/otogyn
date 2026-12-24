import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import type { AttachmentStoragePort } from '../../application/ports/attachment-storage'
import { logSafeError } from '../logging/safe-error-log'

// Development and tests only: Workers store attachments in R2.
export class LocalAttachmentStorage implements AttachmentStoragePort {
  private readonly localDir: string

  constructor(
    storeName: string = 'pre-evaluation-attachments',
    rootDir: string = join(process.cwd(), '.data', 'blobs'),
  ) {
    this.localDir = join(rootDir, storeName)
  }

  async store(key: string, data: Buffer, contentType: string): Promise<void> {
    mkdirSync(this.localDir, { recursive: true })
    writeFileSync(
      this.pathFor(key),
      JSON.stringify({ contentType, data: data.toString('base64') }),
    )
  }

  async get(key: string): Promise<{ data: Buffer; contentType: string } | null> {
    const filePath = this.pathFor(key)
    if (!existsSync(filePath)) return null

    try {
      const content = JSON.parse(readFileSync(filePath, 'utf-8'))
      return { data: Buffer.from(content.data, 'base64'), contentType: content.contentType }
    } catch (err) {
      logSafeError(err, {
        level: 'warn',
        scope: 'LocalAttachmentStorage',
        event: 'Failed to read attachment locally',
      })
      return null
    }
  }

  private pathFor(key: string): string {
    return join(this.localDir, `${key}.json`)
  }
}
