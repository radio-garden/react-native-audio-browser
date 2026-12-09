import { afterEach, describe, it, expect, vi } from 'vitest'
import type { NativeBrowserConfiguration } from '../../types/browser-native'
import type { HttpClient } from '../http/HttpClient'
import { BrowserManager } from './BrowserManager'
import { FavoriteManager } from './FavoriteManager'
import { NavigationErrorManager } from './NavigationErrorManager'
import { SearchManager } from './SearchManager'

/**
 * Builds a SearchManager over a BrowserManager whose HTTP client answers every
 * request with `respond` — a resolved body or a rejection.
 */
function makeSearchManager(
  respond: () => Promise<unknown>,
  route: NonNullable<NativeBrowserConfiguration['routes']>[number] = {
    path: '__search__',
    searchConfig: { baseUrl: 'https://api.example.com' }
  }
): SearchManager {
  const httpClient = {
    executeRequest: vi.fn(
      async (_config: unknown, decode: (body: unknown) => unknown) =>
        decode(await respond())
    )
  } as unknown as HttpClient
  const browserManager = new BrowserManager(
    httpClient,
    new FavoriteManager(),
    new NavigationErrorManager()
  )
  browserManager.configuration = { routes: [route] }
  return new SearchManager(browserManager)
}

const httpError = (): Error => {
  const error = new Error('HTTP 500: Internal Server Error') as Error & {
    code: string
    statusCode: number
  }
  error.code = 'http-error'
  error.statusCode = 500
  return error
}

describe('SearchManager', () => {
  afterEach(() => vi.useRealTimers())

  it('rejects when the search request fails', async () => {
    const manager = makeSearchManager(() => Promise.reject(httpError()))
    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).rejects.toThrow('HTTP 500: Internal Server Error')
  })

  it('resolves [] when the search found nothing', async () => {
    const manager = makeSearchManager(() => Promise.resolve({ children: [] }))
    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).resolves.toEqual([])
  })

  it('resolves the matching tracks', async () => {
    const manager = makeSearchManager(() =>
      Promise.resolve({ children: [{ title: 'Jazz FM', src: 'https://s/1' }] })
    )
    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).resolves.toEqual([{ title: 'Jazz FM', src: 'https://s/1' }])
  })

  it('propagates a rejecting search callback with callback-error', async () => {
    const manager = makeSearchManager(() => Promise.resolve([]), {
      path: '__search__',
      searchCallback: () => Promise.reject(new Error('callback exploded'))
    })
    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).rejects.toMatchObject({
      code: 'callback-error',
      message: 'callback exploded'
    })
  })

  it('normalizes a rejecting search callback with its own code to callback-error', async () => {
    const manager = makeSearchManager(() => Promise.resolve([]), {
      path: '__search__',
      searchCallback: () =>
        Promise.reject(
          Object.assign(new Error('upstream failed'), { code: 'http-error' })
        )
    })
    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).rejects.toMatchObject({
      code: 'callback-error',
      message: 'upstream failed'
    })
  })

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  it('fails with callback-error once a search callback outruns 10 s', async () => {
    vi.useFakeTimers()
    const manager = makeSearchManager(() => Promise.resolve([]), {
      path: '__search__',
      searchCallback: () => new Promise(() => {})
    })
    let settled = false
    const caught = manager.search({ query: 'jazz', reference: 'unknown' }).then(
      () => {
        settled = true
        return undefined
      },
      (error: unknown) => {
        settled = true
        return error
      }
    )

    await vi.advanceTimersByTimeAsync(9_999)
    expect(settled).toBe(false)
    await vi.advanceTimersByTimeAsync(1)

    expect(settled).toBe(true)
    expect(await caught).toMatchObject({
      code: 'callback-error',
      message: 'JS callback outran 10s'
    })
  })

  it('drops a search callback answer arriving after 10 s and retries on the next search', async () => {
    vi.useFakeTimers()
    let calls = 0
    let resolveLate!: (tracks: { title: string; src: string }[]) => void
    const manager = makeSearchManager(() => Promise.resolve([]), {
      path: '__search__',
      searchCallback: () => {
        calls += 1
        return calls === 1
          ? new Promise((resolve) => {
              resolveLate = resolve
            })
          : Promise.resolve([{ title: 'Recovered', src: 'https://s/1' }])
      }
    })
    const first = expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).rejects.toMatchObject({
      code: 'callback-error',
      message: 'JS callback outran 10s'
    })
    await vi.advanceTimersByTimeAsync(10_000)
    await first

    resolveLate([{ title: 'Stale', src: 'https://s/stale' }])
    await vi.advanceTimersByTimeAsync(0)

    await expect(
      manager.search({ query: 'jazz', reference: 'unknown' })
    ).resolves.toEqual([{ title: 'Recovered', src: 'https://s/1' }])
    expect(calls).toBe(2)
  })
})
