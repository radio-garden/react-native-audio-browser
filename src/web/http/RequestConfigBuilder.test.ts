import { afterEach, beforeEach, describe, it, expect, vi } from 'vitest'
import type {
  RequestConfig,
  Track,
  TransformableRequestConfig
} from '../../types'
import { RequestConfigBuilder } from './RequestConfigBuilder'

/**
 * Composition tests for the sync/async `transform` split. These lock down the
 * run-both pipeline (async first, then sync) so a regression in the layering
 * logic is caught. NOTE: they do NOT exercise the JS↔native Nitro bridge — the
 * original "async returns an empty config" bug lived there and is structurally
 * invisible to a pure-JS test. See the codegen regression guard for that.
 */
describe('RequestConfigBuilder.applyLayer — sync/async transform composition', () => {
  const base: RequestConfig = { baseUrl: 'https://api.example.com', path: '/p' }

  it('applies an async transform', async () => {
    const layer: TransformableRequestConfig = {
      transform: async (req) => ({ ...req, headers: { a: '1' } })
    }
    const out = await RequestConfigBuilder.applyLayer(base, layer)
    expect(out.headers).toEqual({ a: '1' })
    expect(out.baseUrl).toBe('https://api.example.com')
  })

  it('applies a sync transform', async () => {
    const layer: TransformableRequestConfig = {
      transformSync: (req) => ({ ...req, headers: { b: '2' } })
    }
    const out = await RequestConfigBuilder.applyLayer(base, layer)
    expect(out.headers).toEqual({ b: '2' })
  })

  /** @canon spec-an-async-transform-runs-before-transformsync */
  it('runs both as a pipeline: async first, then sync sees the async output', async () => {
    const order: string[] = []
    const layer: TransformableRequestConfig = {
      transform: async (req) => {
        order.push('async')
        return { ...req, query: { stage: 'async' } }
      },
      transformSync: (req) => {
        order.push('sync')
        // The sync stage must receive the async stage's output.
        expect(req.query).toEqual({ stage: 'async' })
        return { ...req, query: { ...req.query, stage: 'sync' } }
      }
    }
    const out = await RequestConfigBuilder.applyLayer(base, layer)
    expect(order).toEqual(['async', 'sync'])
    expect(out.query).toEqual({ stage: 'sync' })
  })

  it('falls back to the base when a transform throws', async () => {
    const layer: TransformableRequestConfig = {
      transform: async () => {
        throw new Error('boom')
      }
    }
    const out = await RequestConfigBuilder.applyLayerOrBase(base, layer)
    expect(out).toEqual(base)
  })

  it('falls back to the base when the sync stage throws after the async one', async () => {
    const layer: TransformableRequestConfig = {
      transform: async (req) => ({ ...req, headers: { a: '1' } }),
      transformSync: () => {
        throw new Error('boom')
      }
    }
    const out = await RequestConfigBuilder.applyLayerOrBase(base, layer)
    // the layer's input, not the half-applied config — matches native's single
    // catch around the pair
    expect(out).toEqual(base)
  })

  /** @canon spec-an-overrides-field-wins-and-a-missing-one-keeps-the-base */
  it('falls back to a static field merge when no transform is set', async () => {
    const layer: TransformableRequestConfig = {
      baseUrl: 'https://override.example.com'
    }
    const out = await RequestConfigBuilder.applyLayer(base, layer)
    expect(out.baseUrl).toBe('https://override.example.com')
    expect(out.path).toBe('/p')
  })
})

describe('RequestConfigBuilder.resolveArtworkSourceAsync — no path left', () => {
  it('gives no artwork when a transform drops the path', async () => {
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      { title: 'T', artwork: '/art/7.jpg' } as Track,
      undefined,
      { transform: () => Promise.resolve({ baseUrl: 'https://x.example.com' }) }
    )

    expect(out).toBeUndefined()
  })

  it('gives no artwork for a track without artwork under a baseUrl-only config', async () => {
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      { title: 'T' } as Track,
      undefined,
      { baseUrl: 'https://img.example.com' }
    )

    expect(out).toBeUndefined()
  })
})

describe('RequestConfigBuilder.transformTrackArtwork', () => {
  it("appends the request and artwork layers' query", () => {
    const track = { title: 'T', artwork: '/art/7.jpg' } as Track
    const out = RequestConfigBuilder.transformTrackArtwork(
      track,
      { baseUrl: 'https://img.example.com', query: { key: 'k' } },
      { query: { v: '2' } }
    )

    expect(out.artworkSource?.uri).toBe(
      'https://img.example.com/art/7.jpg?key=k&v=2'
    )
  })

  it('leaves the artwork as it is without an artwork config', () => {
    const track = { title: 'T', artwork: 'https://cdn.example.com/a.jpg' }
    const out = RequestConfigBuilder.transformTrackArtwork(
      track as Track,
      { baseUrl: 'https://api.example.com', query: { key: 'k' } },
      undefined
    )

    expect(out.artworkSource?.uri).toBe('https://cdn.example.com/a.jpg')
  })
})

describe('RequestConfigBuilder — {id} in an artwork config', () => {
  const track = { id: 'abc', title: 'T', artwork: '/art.jpg' } as Track

  it("fills {id} with the track's id in the path, query and headers", async () => {
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      track,
      { baseUrl: 'https://img.example.com' },
      {
        path: '/artwork/{id}',
        query: { track: '{id}' },
        headers: { 'x-track': '{id}' }
      }
    )

    expect(out?.uri).toBe('https://img.example.com/artwork/abc?track=abc')
    expect(out?.headers).toEqual({ 'x-track': 'abc' })
  })

  it('fills {id} a transform puts in', async () => {
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      track,
      undefined,
      {
        transform: ({ request }) =>
          Promise.resolve({ ...request, path: '/{id}.png' })
      }
    )

    expect(out?.uri).toBe('/abc.png')
  })

  it('leaves {id} in place, and warns, for a track without an id', async () => {
    using warn = vi.spyOn(console, 'warn').mockImplementation(() => {})
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      { ...track, id: undefined },
      undefined,
      { baseUrl: 'https://img.example.com', path: '/artwork/{id}' }
    )

    expect(out?.uri).toBe('https://img.example.com/artwork/{id}')
    expect(warn).toHaveBeenCalledOnce()
  })

  it("resolves a queued track's artwork from the config's path when the track has none", () => {
    const out = RequestConfigBuilder.transformTrackArtwork(
      { id: 'abc', title: 'T' } as Track,
      undefined,
      { baseUrl: 'https://img.example.com', path: '/artwork/{id}' }
    )

    expect(out.artworkSource?.uri).toBe('https://img.example.com/artwork/abc')
  })

  it("fills {id} in a queued track's artworkSource", () => {
    const out = RequestConfigBuilder.transformTrackArtwork(track, undefined, {
      baseUrl: 'https://img.example.com',
      path: '/artwork/{id}'
    })

    expect(out.artworkSource?.uri).toBe('https://img.example.com/artwork/abc')
  })
})

describe('RequestConfigBuilder — data: and blob: URLs', () => {
  const dataUrl = 'data:image/png;base64,iVBORw0KGgo='
  const blobUrl = 'blob:https://app.example.com/0b1c2d3e'

  it('leaves the query of the request and artwork layers off data: artwork', async () => {
    const track = { title: 'T', artwork: dataUrl } as Track
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      track,
      { query: { key: 'k' } },
      { query: { v: '2' } }
    )

    expect(out?.uri).toBe(dataUrl)
  })

  it('leaves query parameters off blob: URLs in buildUrl, media, and artwork', async () => {
    expect(
      RequestConfigBuilder.buildUrl({
        baseUrl: 'https://api.example.com',
        path: blobUrl,
        query: { token: 'abc' }
      })
    ).toBe(blobUrl)

    expect(
      RequestConfigBuilder.buildUrl({
        path: 'BLOB:https://app.example.com/0b1c2d3e',
        query: { token: 'abc' }
      })
    ).toBe('BLOB:https://app.example.com/0b1c2d3e')

    const media = await RequestConfigBuilder.resolveMediaRequest(
      blobUrl,
      { baseUrl: 'https://api.example.com', query: { key: 'k' } },
      { query: { token: 'abc' } }
    )
    expect(media.path).toBe(blobUrl)

    const artwork = await RequestConfigBuilder.resolveArtworkSourceAsync(
      { title: 'T', artwork: blobUrl } as Track,
      { query: { key: 'k' } },
      { query: { v: '2' } }
    )
    expect(artwork?.uri).toBe(blobUrl)
  })
})

/**
 * A media request needs more than its URL. The layers resolve headers (and a
 * user agent) alongside it, and native applies them to the AVURLAsset /
 * ExoPlayer DataSpec — so a resolver that returned only the URL left web unable
 * to play media that authenticated fine on iOS and Android.
 */
describe('RequestConfigBuilder.resolveMediaRequest', () => {
  const src = 'https://cdn.example.com/track.m3u8'

  it('keeps the headers a media transform resolves', async () => {
    const media = {
      transform: async (req: RequestConfig) => ({
        ...req,
        headers: { ...req.headers, Authorization: 'Bearer token' }
      })
    }

    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      undefined,
      media
    )

    expect(out.path).toBe(src)
    expect(out.headers).toEqual({ Authorization: 'Bearer token' })
  })

  it('keeps the headers of a static media config', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(src, undefined, {
      headers: { 'X-Api-Key': 'k' }
    })

    expect(out.headers).toEqual({ 'X-Api-Key': 'k' })
  })

  /** @canon spec-headers-and-query-merge-key-by-key */
  it('merges the shared request layer under the media layer', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      { headers: { 'User-Agent': 'shared', 'X-Shared': 'yes' } },
      { headers: { 'User-Agent': 'media' } }
    )

    expect(out.headers).toEqual({
      'User-Agent': 'media',
      'X-Shared': 'yes'
    })
  })

  /** @canon spec-headers-and-query-merge-key-by-key */
  it('merges the shared query under the media query key by key', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      '/t.mp3',
      { baseUrl: 'https://a', query: { a: '1', b: '1' } },
      { query: { b: '2' } }
    )

    expect(out.path).toBe('https://a/t.mp3?a=1&b=2')
  })

  it('folds baseUrl into the resolved path', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      '/track.m3u8',
      undefined,
      { baseUrl: 'https://cdn.example.com' }
    )

    expect(out.path).toBe('https://cdn.example.com/track.m3u8')
    expect(out.baseUrl).toBeUndefined()
  })

  it('leaves a blob src out of the shared baseUrl', async () => {
    const blob = 'blob:https://app.example.com/0b1c2d3e'
    const out = await RequestConfigBuilder.resolveMediaRequest(
      blob,
      { baseUrl: 'https://api.example.com' },
      undefined
    )

    expect(out.path).toBe(blob)
  })

  it('carries the media config query onto the resolved url', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(src, undefined, {
      query: { token: 'abc' }
    })

    expect(out.path).toBe(`${src}?token=abc`)
    // cleared so the resolved url can't be rebuilt and double-append it
    expect(out.query).toBeUndefined()
  })

  it('appends query to a url that already has one', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      'https://cdn.example.com/track.m3u8?v=2',
      undefined,
      { query: { token: 'abc' } }
    )

    expect(out.path).toBe('https://cdn.example.com/track.m3u8?v=2&token=abc')
  })

  it('falls back to the original src when a transform throws', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(src, undefined, {
      transform: async () => {
        throw new Error('boom')
      }
    })

    expect(out.path).toBe(src)
    expect(out.headers).toBeUndefined()
  })

  /** @canon spec-a-throwing-media-transform-keeps-the-request-layer */
  it('keeps the shared layer when the media transform throws', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      '/track.mp3',
      {
        baseUrl: 'https://api.example.com',
        headers: { Authorization: 'Bearer token' }
      },
      {
        transform: async () => {
          throw new Error('boom')
        }
      }
    )

    // the media layer is skipped, the ladder under it stands — dropping it too
    // would play a relative url with no credential
    expect(out.path).toBe('https://api.example.com/track.mp3')
    expect(out.headers).toEqual({ Authorization: 'Bearer token' })
  })
})

/**
 * `media.resolve(track)` is the final, most-specific layer — the shape native
 * runs (Android `applyMediaResolve`, iOS `RequestLayer.media`) and the one
 * the public docs promise. Web ignored it entirely until these landed, so a
 * config minting per-track signed URLs played on both native platforms and
 * silently played the unsigned src on web.
 */
describe('RequestConfigBuilder.resolveMediaRequest — media.resolve', () => {
  const src = '/track.mp3'
  const track: Track = { id: '7', title: 'Track 7', src }

  it('lets the resolver replace the url', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      undefined,
      { resolve: async (t) => ({ path: `/signed/${t.id}.mp3` }) },
      track
    )

    expect(out.path).toBe('/signed/7.mp3')
  })

  /** @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve */
  it('runs after the media transform, and wins over it', async () => {
    const order: string[] = []
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      undefined,
      {
        transform: async (req) => {
          order.push('transform')
          return { ...req, path: '/unsigned.mp3', headers: { A: 'transform' } }
        },
        resolve: async () => {
          order.push('resolve')
          return { path: '/signed.mp3', headers: { A: 'resolve' } }
        }
      },
      track
    )

    expect(order).toEqual(['transform', 'resolve'])
    expect(out.path).toBe('/signed.mp3')
    expect(out.headers).toEqual({ A: 'resolve' })
  })

  /** @canon spec-resolvesync-wins-over-resolve */
  it('merges resolveSync over resolve, and both over the layers', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      { headers: { 'X-Shared': 'yes' } },
      {
        headers: { 'X-Media': 'yes' },
        resolve: async () => ({ headers: { Authorization: 'async' } }),
        resolveSync: () => ({ headers: { Authorization: 'sync' } })
      },
      track
    )

    expect(out.headers).toEqual({
      'X-Shared': 'yes',
      'X-Media': 'yes',
      'Authorization': 'sync'
    })
  })

  it('reports the resolver contribution as a media-layer header', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      { headers: { 'X-Client-Version': '1.2.3' } },
      { resolve: async () => ({ headers: { 'X-Api-Key': 'k' } }) },
      track
    )

    // per-track and media-specific, so the web redirect probe should run
    expect(out.mediaLayerHeaders).toBe(true)
  })

  /** @canon spec-a-throwing-media-resolve-keeps-the-layers */
  it('keeps the layers when the resolver throws', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      src,
      { baseUrl: 'https://api.example.com', headers: { 'X-Shared': 'yes' } },
      {
        resolve: async () => {
          throw new Error('boom')
        }
      },
      track
    )

    // native loses the per-track shaping, not the layers under it
    expect(out.path).toBe('https://api.example.com/track.mp3')
    expect(out.headers).toEqual({ 'X-Shared': 'yes' })
  })

  /** @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s */
  it('falls back to the layers when the resolver never answers within 10 s', async () => {
    vi.useFakeTimers()
    vi.spyOn(console, 'error').mockImplementation(() => {})
    try {
      let out: RequestConfig | undefined
      void RequestConfigBuilder.resolveMediaRequest(
        src,
        { baseUrl: 'https://api.example.com' },
        { resolve: () => new Promise<RequestConfig>(() => {}) },
        track
      ).then((config) => (out = config))

      await vi.advanceTimersByTimeAsync(10_000)

      expect(out?.path).toBe('https://api.example.com/track.mp3')
    } finally {
      vi.useRealTimers()
      vi.restoreAllMocks()
    }
  })

  it('skips the resolver when there is no track', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(src, undefined, {
      resolve: async () => ({ path: '/signed.mp3' })
    })

    expect(out.path).toBe(src)
  })
})

describe('RequestConfigBuilder.resolveArtworkSource', () => {
  it('leaves a data artwork URL out of the artwork baseUrl', () => {
    const data = 'data:image/png;base64,iVBORw0KGgo='
    const out = RequestConfigBuilder.resolveArtworkSource(
      { title: 'T', artwork: data } as Track,
      undefined,
      { baseUrl: 'https://img.example.com' }
    )

    expect(out?.uri).toBe(data)
  })
})

describe('RequestConfigBuilder — a request layer whose transform throws', () => {
  const requestLayer: TransformableRequestConfig = {
    transform: async () => {
      throw new Error('boom')
    }
  }

  beforeEach(() => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
  })
  afterEach(() => vi.restoreAllMocks())

  it('leaves the media layer to the media request', async () => {
    const out = await RequestConfigBuilder.resolveMediaRequest(
      '/stream/1',
      requestLayer,
      { baseUrl: 'https://media.example.com' }
    )

    expect(out.path).toBe('https://media.example.com/stream/1')
  })

  it('leaves the artwork config to the artwork', async () => {
    const out = await RequestConfigBuilder.resolveArtworkSourceAsync(
      { title: 'One', artwork: '/art/1.png' },
      requestLayer,
      { baseUrl: 'https://img.example.com' }
    )

    expect(out?.uri).toBe('https://img.example.com/art/1.png')
  })
})

describe('RequestConfigBuilder — an async config callback that never settles', () => {
  const src = '/stream/1'
  const track: Track = { src, title: 'One' }
  const requestLayer: TransformableRequestConfig = {
    baseUrl: 'https://api.example.com'
  }
  const never = () => new Promise<RequestConfig>(() => {})

  beforeEach(() => {
    vi.useFakeTimers()
    vi.spyOn(console, 'error').mockImplementation(() => {})
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('falls back to the request layer when the media transform outruns 10 s', async () => {
    const out = RequestConfigBuilder.resolveMediaRequest(src, requestLayer, {
      transform: never
    })

    await vi.advanceTimersByTimeAsync(10_000)

    await expect(out).resolves.toMatchObject({
      path: 'https://api.example.com/stream/1'
    })
  })

  it('falls back to the layered config when media.resolve outruns 10 s', async () => {
    const out = RequestConfigBuilder.resolveMediaRequest(
      src,
      requestLayer,
      { resolve: never },
      track
    )

    await vi.advanceTimersByTimeAsync(10_000)

    await expect(out).resolves.toMatchObject({
      path: 'https://api.example.com/stream/1'
    })
  })

  it('leaves no artwork when the artwork transform outruns 10 s', async () => {
    const out = RequestConfigBuilder.resolveArtworkSourceAsync(
      { ...track, artwork: 'https://img.example.com/1.png' },
      requestLayer,
      { transform: never }
    )

    await vi.advanceTimersByTimeAsync(10_000)

    await expect(out).resolves.toBeUndefined()
  })
})
