import { afterEach, describe, expect, it, vi } from 'vitest'
import { BetterAuthRemoteDataSource } from './better-auth-remote-data-source'
import type { BetterAuthClient } from '../client/better-auth-client'

describe('BetterAuthRemoteDataSource.getAccessStatus over HTTP/2', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('recognizes a deactivated account from the response body', async () => {
    vi.stubGlobal('$fetch', () => Promise.reject({
      statusCode: 403,
      statusMessage: '',
      data: { statusMessage: 'User account is deactivated.', message: 'User account is deactivated.' },
    }))
    const dataSource = new BetterAuthRemoteDataSource({} as BetterAuthClient)

    await expect(dataSource.getAccessStatus()).resolves.toEqual({ allowed: false, reason: 'deactivated' })
  })
})
