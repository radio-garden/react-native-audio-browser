import { afterEach, describe, it, expect, vi } from 'vitest'
import type { NativeBrowserConfiguration } from '../../../types/browser-native'
import type { HttpClient } from '../../http/HttpClient'
import { BrowserManager } from '../BrowserManager'
import { FavoriteManager } from '../FavoriteManager'
import { NavigationErrorManager } from '../NavigationErrorManager'

function navigationErrorOf(
  configuration: NativeBrowserConfiguration,
  path: string
): Promise<ReturnType<NavigationErrorManager['getNavigationError']>> {
  const httpClient = {
    executeRequest: vi.fn().mockRejectedValue(new Error('no network in test'))
  } as unknown as HttpClient
  const errors = new NavigationErrorManager()
  const manager = new BrowserManager(httpClient, new FavoriteManager(), errors)
  manager.configuration = configuration
  return manager.navigatePath(path).then(() => errors.getNavigationError())
}

describe('a JS callback that fails', () => {
  afterEach(() => vi.restoreAllMocks())

  it('fails the navigation with callback-error when a browse callback rejects', async () => {
    const error = await navigationErrorOf(
      {
        routes: [
          {
            path: '/a',
            browseCallback: () =>
              Promise.reject(new Error('Simulated thrown error'))
          }
        ]
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'Simulated thrown error'
    })
  })

  it('fails the navigation with callback-error when a browse callback throws', async () => {
    const error = await navigationErrorOf(
      {
        routes: [
          {
            path: '/a',
            browseCallback: () => {
              throw new TypeError('token expired')
            }
          }
        ]
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'token expired'
    })
  })

  it('fails the navigation with callback-error when a search callback rejects', async () => {
    const error = await navigationErrorOf(
      {
        routes: [
          {
            path: '__search__',
            searchCallback: () => Promise.reject(new Error('search is down'))
          }
        ]
      },
      '/__search?q=jazz'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'search is down'
    })
  })

  /** @canon spec-a-throwing-browse-transform-fails-the-browse-with-callback-error */
  it('fails the navigation with callback-error when a route transform throws', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const error = await navigationErrorOf(
      {
        routes: [
          {
            path: '/a',
            browseConfig: {
              transform: () => {
                throw new Error('token expired')
              }
            }
          }
        ]
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'token expired'
    })
  })

  /** @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error */
  it('fails the navigation with callback-error when a request resolver rejects', async () => {
    const error = await navigationErrorOf(
      {
        requestResolver: () => Promise.reject(new Error('signed out'))
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'signed out'
    })
  })

  it('fails the navigation with callback-error when a request resolver throws synchronously', async () => {
    const error = await navigationErrorOf(
      {
        requestResolver: () => {
          throw new Error('sync signed out')
        }
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'sync signed out'
    })
  })

  it('fails the navigation with callback-error when a browse resolver throws a non-Error', async () => {
    const error = await navigationErrorOf(
      {
        browseResolver: () => {
          throw 'signed out'
        }
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'signed out'
    })
  })

  it('fails the navigation with callback-error when a browse transform throws', async () => {
    const error = await navigationErrorOf(
      {
        request: { baseUrl: 'https://api.example.com' },
        browse: {
          transform: () => Promise.reject(new Error('token expired'))
        }
      },
      '/a'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'token expired'
    })
  })

  it('fails the navigation with callback-error when a search transform throws', async () => {
    const error = await navigationErrorOf(
      {
        request: { baseUrl: 'https://api.example.com' },
        routes: [
          {
            path: '__search__',
            searchConfig: {
              path: '/search',
              transformSync: () => {
                throw new Error('search signer failed')
              }
            }
          }
        ]
      },
      '/__search?q=jazz'
    )

    expect(error).toMatchObject({
      code: 'callback-error',
      message: 'search signer failed'
    })
  })

  it('keeps a static page and its artwork config when the request resolver rejects', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const errors = new NavigationErrorManager()
    const manager = new BrowserManager(
      { executeRequest: vi.fn() } as unknown as HttpClient,
      new FavoriteManager(),
      errors
    )
    manager.configuration = {
      requestResolver: () => Promise.reject(new Error('signed out')),
      artwork: { baseUrl: 'https://img.example.com' },
      routes: [
        {
          path: '/b',
          browseStatic: {
            path: '/b',
            title: 'B',
            children: [
              {
                title: 'T',
                src: 'https://cdn.example.com/a.mp3',
                artwork: '/a.png'
              }
            ]
          }
        }
      ]
    }

    await manager.navigatePath('/b')

    expect(errors.getNavigationError()).toBeUndefined()
    expect(
      manager.content?.sections?.[0]?.children[0]?.artworkSource?.uri
    ).toBe('https://img.example.com/a.png')
  })

  it('keeps loaded page content and prior tabs when a tabs callback errors or browseConfig fails', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const errors = new NavigationErrorManager()
    const manager = new BrowserManager(
      {
        executeRequest: vi.fn().mockRejectedValue(new Error('tabs HTTP 500'))
      } as unknown as HttpClient,
      new FavoriteManager(),
      errors
    )
    const pageA = {
      path: '/a',
      browseStatic: { path: '/a', title: 'A', children: [] }
    }
    manager.configuration = {
      path: '/a',
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseStatic: {
            path: '__tabs__',
            title: 'Tabs',
            children: [{ title: 'Home', path: '/a' }]
          }
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])

    manager.configuration = {
      path: '/a',
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseCallback: () => ({ error: 'tabs down' })
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.content?.title).toBe('A')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])
    expect(errors.getNavigationError()).toBeUndefined()

    manager.configuration = {
      path: '/a',
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseConfig: { baseUrl: 'https://api.example.com', path: '/tabs' }
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.content?.title).toBe('A')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])
    expect(errors.getNavigationError()).toBeUndefined()

    manager.configuration = {
      path: '/a',
      routes: [pageA, { path: '__tabs__' }]
    }
    await manager.navigatePath('/a')
    expect(manager.content?.title).toBe('A')
    expect(manager.tabs).toEqual([])
    expect(errors.getNavigationError()).toBeUndefined()
  })

  it('keeps loaded page content and prior tabs when a tabs callback throws or layer resolver rejects', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const errors = new NavigationErrorManager()
    const manager = new BrowserManager(
      { executeRequest: vi.fn() } as unknown as HttpClient,
      new FavoriteManager(),
      errors
    )
    const pageA = {
      path: '/a',
      browseStatic: { path: '/a', title: 'A', children: [] }
    }
    manager.configuration = {
      path: '/a',
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseStatic: {
            path: '__tabs__',
            title: 'Tabs',
            children: [{ title: 'Home', path: '/a' }]
          }
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])

    manager.configuration = {
      path: '/a',
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseCallback: () => {
            throw new Error('tabs blew up')
          }
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.content?.title).toBe('A')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])
    expect(errors.getNavigationError()).toBeUndefined()

    manager.configuration = {
      path: '/a',
      requestResolver: () => Promise.reject(new Error('auth failed')),
      routes: [
        pageA,
        {
          path: '__tabs__',
          browseConfig: { baseUrl: 'https://api.example.com', path: '/tabs' }
        }
      ]
    }
    await manager.navigatePath('/a')
    expect(manager.content?.title).toBe('A')
    expect(manager.tabs?.map((t) => t.title)).toEqual(['Home'])
    expect(errors.getNavigationError()).toBeUndefined()
  })

  it('fails the navigation with content-not-found when a matched route has no source', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const errors = new NavigationErrorManager()
    const manager = new BrowserManager(
      { executeRequest: vi.fn() } as unknown as HttpClient,
      new FavoriteManager(),
      errors
    )
    manager.configuration = {
      routes: [{ path: '/empty' }, { path: '__default__' }]
    }

    await manager.navigatePath('/empty')
    expect(manager.content).toBeUndefined()
    expect(errors.getNavigationError()).toMatchObject({
      code: 'content-not-found',
      message: 'Content not found'
    })

    await manager.navigatePath('/unmatched')
    expect(manager.content).toBeUndefined()
    expect(errors.getNavigationError()).toMatchObject({
      code: 'content-not-found',
      message: 'Content not found'
    })
  })

  describe('that never settles', () => {
    afterEach(() => {
      vi.useRealTimers()
      vi.restoreAllMocks()
    })

    it('fails the navigation with callback-error once a browse transform outruns 10 s', async () => {
      vi.useFakeTimers()
      const error = navigationErrorOf(
        {
          request: { baseUrl: 'https://api.example.com' },
          browse: { transform: () => new Promise(() => {}) }
        },
        '/a'
      )

      await vi.advanceTimersByTimeAsync(10_000)

      await expect(error).resolves.toMatchObject({
        code: 'callback-error',
        message: 'JS callback outran 10s'
      })
    })

    it('fails the navigation with callback-error once a search transform outruns 10 s', async () => {
      vi.useFakeTimers()
      const error = navigationErrorOf(
        {
          request: { baseUrl: 'https://api.example.com' },
          routes: [
            {
              path: '__search__',
              searchConfig: {
                path: '/search',
                transform: () => new Promise(() => {})
              }
            }
          ]
        },
        '/__search?q=jazz'
      )

      await vi.advanceTimersByTimeAsync(10_000)

      await expect(error).resolves.toMatchObject({
        code: 'callback-error',
        message: 'JS callback outran 10s'
      })
    })

    const slowOnly = {
      transform: (request: { path?: string }) =>
        request.path === '/slow'
          ? new Promise<never>(() => {})
          : Promise.resolve(request)
    }
    const pageB = {
      path: '/b',
      browseStatic: { path: '/b', title: 'B', children: [] }
    }

    async function errorAfterLeaving(
      configuration: NativeBrowserConfiguration
    ) {
      vi.useFakeTimers()
      vi.spyOn(console, 'error').mockImplementation(() => {})
      const errors = new NavigationErrorManager()
      const manager = new BrowserManager(
        {
          executeRequest: vi.fn().mockRejectedValue(new Error('unused'))
        } as unknown as HttpClient,
        new FavoriteManager(),
        errors
      )
      manager.configuration = configuration
      const leaving = manager.navigatePath('/slow')
      await vi.advanceTimersByTimeAsync(1)
      await manager.navigatePath('/b')

      await vi.advanceTimersByTimeAsync(10_000)
      await leaving

      return errors.getNavigationError()
    }

    /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
    it('fails the navigation with callback-error once a browse callback outruns 10 s', async () => {
      vi.useFakeTimers()
      let settled = false
      const error = navigationErrorOf(
        {
          routes: [
            {
              path: '/a',
              browseCallback: () => new Promise(() => {})
            }
          ]
        },
        '/a'
      ).finally(() => {
        settled = true
      })

      await vi.advanceTimersByTimeAsync(9_999)
      expect(settled).toBe(false)
      await vi.advanceTimersByTimeAsync(1)

      expect(settled).toBe(true)
      await expect(error).resolves.toMatchObject({
        code: 'callback-error',
        message: 'JS callback outran 10s'
      })
    })

    /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
    it('fails the navigation with callback-error once a search callback outruns 10 s', async () => {
      vi.useFakeTimers()
      let settled = false
      const error = navigationErrorOf(
        {
          routes: [
            {
              path: '__search__',
              searchCallback: () => new Promise(() => {})
            }
          ]
        },
        '/__search?q=jazz'
      ).finally(() => {
        settled = true
      })

      await vi.advanceTimersByTimeAsync(9_999)
      expect(settled).toBe(false)
      await vi.advanceTimersByTimeAsync(1)

      expect(settled).toBe(true)
      await expect(error).resolves.toMatchObject({
        code: 'callback-error',
        message: 'JS callback outran 10s'
      })
    })

    it('leaves the page the user moved to when the left route’s browse callback outruns 10 s', async () => {
      const error = await errorAfterLeaving({
        routes: [
          {
            path: '/slow',
            browseCallback: () => new Promise(() => {})
          },
          pageB
        ]
      })

      expect(error).toBeUndefined()
    })

    it('keeps loaded page content when a tabs browse callback outruns 10 s', async () => {
      vi.useFakeTimers()
      vi.spyOn(console, 'error').mockImplementation(() => {})
      const errors = new NavigationErrorManager()
      const manager = new BrowserManager(
        { executeRequest: vi.fn() } as unknown as HttpClient,
        new FavoriteManager(),
        errors
      )
      manager.configuration = {
        path: '/a',
        routes: [
          {
            path: '/a',
            browseStatic: { path: '/a', title: 'A', children: [] }
          },
          {
            path: '__tabs__',
            browseCallback: () => new Promise(() => {})
          }
        ]
      }

      await vi.advanceTimersByTimeAsync(1)
      expect(manager.content?.title).toBe('A')

      await vi.advanceTimersByTimeAsync(10_000)

      expect(manager.content?.title).toBe('A')
      expect(errors.getNavigationError()).toBeUndefined()
    })

    it('drops a browse callback answer that arrives after 10 s and caches nothing', async () => {
      vi.useFakeTimers()
      vi.spyOn(console, 'error').mockImplementation(() => {})
      let calls = 0
      let resolveLate!: (page: {
        path: string
        title: string
        children: []
      }) => void
      const errors = new NavigationErrorManager()
      const manager = new BrowserManager(
        { executeRequest: vi.fn() } as unknown as HttpClient,
        new FavoriteManager(),
        errors
      )
      manager.configuration = {
        routes: [
          {
            path: '/a',
            browseCallback: () => {
              calls += 1
              return calls === 1
                ? new Promise((resolve) => {
                    resolveLate = resolve
                  })
                : Promise.resolve({
                    path: '/a',
                    title: 'Recovered',
                    children: []
                  })
            }
          }
        ]
      }
      const first = manager.navigatePath('/a')
      await vi.advanceTimersByTimeAsync(10_000)
      await first
      expect(errors.getNavigationError()?.code).toBe('callback-error')

      resolveLate({ path: '/a', title: 'Stale', children: [] })
      await vi.advanceTimersByTimeAsync(0)
      expect(manager.content).toBeUndefined()
      expect(errors.getNavigationError()?.code).toBe('callback-error')

      await manager.navigatePath('/a')

      expect(errors.getNavigationError()).toBeUndefined()
      expect(manager.content?.title).toBe('Recovered')
      expect(calls).toBe(2)
    })

    it('drops a search callback answer that arrives after 10 s and caches nothing', async () => {
      vi.useFakeTimers()
      vi.spyOn(console, 'error').mockImplementation(() => {})
      let calls = 0
      let resolveLate!: (tracks: { title: string; src: string }[]) => void
      const errors = new NavigationErrorManager()
      const manager = new BrowserManager(
        { executeRequest: vi.fn() } as unknown as HttpClient,
        new FavoriteManager(),
        errors
      )
      manager.configuration = {
        routes: [
          {
            path: '__search__',
            searchCallback: () => {
              calls += 1
              return calls === 1
                ? new Promise((resolve) => {
                    resolveLate = resolve
                  })
                : Promise.resolve([{ title: 'Fresh', src: 'https://s/fresh' }])
            }
          }
        ]
      }
      const first = manager.navigatePath('/__search?q=jazz')
      await vi.advanceTimersByTimeAsync(10_000)
      await first
      expect(errors.getNavigationError()?.code).toBe('callback-error')

      resolveLate([{ title: 'Stale', src: 'https://s/stale' }])
      await vi.advanceTimersByTimeAsync(0)
      expect(manager.content).toBeUndefined()
      expect(errors.getNavigationError()?.code).toBe('callback-error')

      await manager.navigatePath('/__search?q=jazz')

      expect(errors.getNavigationError()).toBeUndefined()
      expect(
        manager.content?.sections?.[0]?.children.map((t) => t.title)
      ).toEqual(['Fresh'])
      expect(calls).toBe(2)
    })

    it('leaves the page the user moved to when the left page’s browse transform outruns 10 s', async () => {
      const error = await errorAfterLeaving({
        request: { baseUrl: 'https://api.example.com' },
        browse: slowOnly,
        routes: [pageB]
      })

      expect(error).toBeUndefined()
    })

    it('leaves the page the user moved to when the left route’s browse callback errors late', async () => {
      const error = await errorAfterLeaving({
        routes: [
          {
            path: '/slow',
            browseCallback: () =>
              new Promise((resolve) =>
                setTimeout(() => resolve({ error: 'too late' }), 5_000)
              )
          },
          pageB
        ]
      })

      expect(error).toBeUndefined()
    })

    it('leaves the page the user moved to when the left route’s transform outruns 10 s', async () => {
      const error = await errorAfterLeaving({
        request: { baseUrl: 'https://api.example.com' },
        routes: [{ path: '/slow', browseConfig: slowOnly }, pageB]
      })

      expect(error).toBeUndefined()
    })
  })
})
