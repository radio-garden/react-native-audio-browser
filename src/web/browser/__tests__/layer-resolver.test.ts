import { afterEach, describe, it, expect, vi } from 'vitest'
import type { TransformableRequestConfig } from '../../../types'
import type { HttpClient } from '../../http/HttpClient'
import { BrowserManager } from '../BrowserManager'
import { FavoriteManager } from '../FavoriteManager'
import { NavigationErrorManager } from '../NavigationErrorManager'

/**
 * Builds a BrowserManager wired to an HttpClient stub that always rejects.
 * Resolver invocation happens BEFORE the request fires, so call-count
 * assertions hold without any live network.
 */
function makeManager(errors = new NavigationErrorManager()): BrowserManager {
  const httpClient = {
    executeRequest: vi.fn().mockRejectedValue(new Error('no network in test'))
  } as unknown as HttpClient
  return new BrowserManager(httpClient, new FavoriteManager(), errors)
}

describe('BrowserManager layer resolver', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  /** @canon spec-a-resolver-is-reused-within-a-generation */
  it('invokes a resolver once per generation and reuses it across requests', async () => {
    let calls = 0
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: async () => {
        calls += 1
        return { baseUrl: 'https://api.example.com' }
      }
    }
    await manager.navigatePath('/a')
    await manager.navigatePath('/b')
    expect(calls).toBe(1)
  })

  /** @canon spec-a-new-generation-runs-the-resolver-again */
  it('re-invokes the resolver after invalidateAllContent', async () => {
    let calls = 0
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: async () => {
        calls += 1
        return { baseUrl: 'https://api.example.com' }
      }
    }
    await manager.navigatePath('/a')
    expect(calls).toBe(1)
    manager.invalidateAllContent()
    await manager.navigatePath('/a')
    expect(calls).toBe(2)
  })

  it('supports an async resolver and invokes it exactly once', async () => {
    let calls = 0
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: async () => {
        calls += 1
        return { baseUrl: 'https://api.example.com' }
      }
    }
    await expect(manager.navigatePath('/a')).resolves.not.toThrow()
    expect(calls).toBe(1)
  })

  /**
   * The media and artwork paths sit outside browse and so must reach the
   * request layer through this accessor. Reading `configuration.request`
   * instead hands a resolver-only config no baseUrl and no headers — on
   * exactly the requests that carry a credential. Android's
   * `resolvedRequestConfig()` exists for the same reason.
   */
  it('exposes the resolver result to consumers outside the browse path', async () => {
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: async () => ({
        baseUrl: 'https://api.example.com',
        headers: { Authorization: 'Bearer token' }
      })
    }

    expect(await manager.resolvedRequestConfig()).toEqual({
      baseUrl: 'https://api.example.com',
      headers: { Authorization: 'Bearer token' }
    })
  })

  it('falls back to the static request config when no resolver is set', async () => {
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      request: { baseUrl: 'https://static.example.com' }
    }

    expect(await manager.resolvedRequestConfig()).toEqual({
      baseUrl: 'https://static.example.com'
    })
  })

  /** @canon spec-requests-during-a-run-share-it */
  it('shares one run between requests that arrive while it runs', async () => {
    let calls = 0
    let answer: (config: { baseUrl: string }) => void = () => {}
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: () => {
        calls += 1
        return new Promise((resolve) => (answer = resolve))
      }
    }

    const first = manager.resolvedRequestConfig()
    const second = manager.resolvedRequestConfig()
    await new Promise((resolve) => setTimeout(resolve, 0))
    answer({ baseUrl: 'https://api.example.com' })

    expect(await first).toEqual({ baseUrl: 'https://api.example.com' })
    expect(await second).toEqual({ baseUrl: 'https://api.example.com' })
    expect(calls).toBe(1)
  })

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  it('fails the request 10 s after a silent requestResolver was called', async () => {
    vi.useFakeTimers()
    const manager = makeManager()
    manager.configuration = {
      path: '/',
      requestResolver: () => new Promise<never>(() => {})
    }
    let settled = false
    const pending = manager.resolvedRequestConfig()
    const caught = pending.then(
      () => {
        settled = true
        return undefined
      },
      (err: unknown) => {
        settled = true
        return err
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

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  it('fails the browse with callback-error 10 s after a silent browseResolver was called', async () => {
    vi.useFakeTimers()
    const errors = new NavigationErrorManager()
    const manager = makeManager(errors)
    manager.configuration = {
      path: '/',
      request: { baseUrl: 'https://api.example.com' },
      browseResolver: () => new Promise<never>(() => {})
    }
    let settled = false
    const nav = manager.navigatePath('/a').finally(() => {
      settled = true
    })

    await vi.advanceTimersByTimeAsync(9_999)
    expect(settled).toBe(false)
    await vi.advanceTimersByTimeAsync(1)

    expect(settled).toBe(true)
    await nav
    expect(errors.getNavigationError()).toMatchObject({
      code: 'callback-error',
      message: 'JS callback outran 10s'
    })
  })

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  it('falls back to the artwork layer 10 s after a silent requestResolver was called', async () => {
    vi.useFakeTimers()
    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})
    try {
      const manager = makeManager()
      manager.configuration = {
        path: '/',
        request: {
          baseUrl: 'https://api.example.com',
          headers: { 'X-Req': '1' }
        },
        requestResolver: () => new Promise<never>(() => {}),
        artwork: {
          baseUrl: 'https://img.example.com',
          headers: { 'X-Art': '1' }
        }
      }
      let settled = false
      const source = manager
        .resolveArtworkSource({
          title: 'One',
          artwork: '/art/1.png'
        })
        .finally(() => {
          settled = true
        })

      await vi.advanceTimersByTimeAsync(9_999)
      expect(settled).toBe(false)
      await vi.advanceTimersByTimeAsync(1)

      expect(settled).toBe(true)
      expect(await source).toMatchObject({
        uri: 'https://img.example.com/art/1.png',
        headers: { 'X-Art': '1' }
      })
    } finally {
      errorSpy.mockRestore()
    }
  })

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  it('does not keep a timed-out resolver, so the next request retries', async () => {
    vi.useFakeTimers()
    const manager = makeManager()
    let calls = 0
    manager.configuration = {
      path: '/',
      requestResolver: () => {
        calls += 1
        if (calls === 1) return new Promise<never>(() => {})
        return Promise.resolve({ baseUrl: 'https://recovered.example.com' })
      }
    }
    const first = manager.resolvedRequestConfig().catch((err: unknown) => err)

    await vi.advanceTimersByTimeAsync(10_000)

    expect(await first).toMatchObject({
      code: 'callback-error',
      message: 'JS callback outran 10s'
    })
    expect(await manager.resolvedRequestConfig()).toEqual({
      baseUrl: 'https://recovered.example.com'
    })
    expect(calls).toBe(2)
  })

  it('never hands a request the layer of a configuration it replaced', async () => {
    const answers: Array<(config: TransformableRequestConfig) => void> = []
    const requestResolver = () =>
      new Promise<TransformableRequestConfig>((resolve) =>
        answers.push(resolve)
      )
    const manager = makeManager()
    manager.configuration = { path: '/', requestResolver }
    const pending = manager.resolvedRequestConfig()
    await new Promise((resolve) => setTimeout(resolve, 0))
    manager.configuration = { path: '/', requestResolver }
    await new Promise((resolve) => setTimeout(resolve, 0))
    answers[0]!({ baseUrl: 'https://old.example.com' })
    await new Promise((resolve) => setTimeout(resolve, 0))
    answers[1]!({ baseUrl: 'https://new.example.com' })
    expect(await pending).toEqual({ baseUrl: 'https://new.example.com' })
  })
})
