import { describe, it, expect } from 'vitest'
import { BrowserPathHelper } from './BrowserPathHelper'

describe('BrowserPathHelper contextual URL round-trip', () => {
  it('round-trips a src carrying its own query params', () => {
    // A src carrying its own query string (signed CDN URL) must survive the
    // build → extract/strip round-trip: an unescaped `&` would split the src
    // into stray query params, truncating the trackId and polluting the
    // parent path.
    const src = 'https://cdn.example.com/stream.mp3?token=abc&exp=1699999999'
    const url = BrowserPathHelper.build('/library', src)
    expect(BrowserPathHelper.extractTrackId(url)).toBe(src)
    expect(BrowserPathHelper.stripTrackId(url)).toBe('/library')
  })

  it('round-trips a src with equals and plus', () => {
    const src = 'https://cdn.example.com/a+b.mp3?sig=x=y'
    const url = BrowserPathHelper.build('/library', src)
    expect(BrowserPathHelper.extractTrackId(url)).toBe(src)
    expect(BrowserPathHelper.stripTrackId(url)).toBe('/library')
  })

  it('preserves unrelated parent query params when stripping', () => {
    const src = 'https://cdn.example.com/stream.mp3?token=abc&exp=1'
    const url = BrowserPathHelper.build('/search?q=jazz', src)
    expect(BrowserPathHelper.extractTrackId(url)).toBe(src)
    expect(BrowserPathHelper.stripTrackId(url)).toBe('/search?q=jazz')
  })

  it('round-trips the stamped index alongside the trackId', () => {
    const src = 'https://cdn.example.com/stream.mp3?token=abc&exp=1'
    const url = BrowserPathHelper.build('/library', src, 3)
    expect(BrowserPathHelper.extractTrackId(url)).toBe(src)
    expect(BrowserPathHelper.extractIndex(url)).toBe(3)
    expect(BrowserPathHelper.stripTrackId(url)).toBe('/library')
  })

  it('extracts no index from an index-less contextual URL', () => {
    const url = BrowserPathHelper.build('/library', 'song.mp3')
    expect(BrowserPathHelper.extractIndex(url)).toBeUndefined()
  })

  it('extracts no index from a non-contextual or malformed-index URL', () => {
    expect(BrowserPathHelper.extractIndex('/library')).toBeUndefined()
    expect(
      BrowserPathHelper.extractIndex('/library?__trackId=song.mp3&__index=x')
    ).toBeUndefined()
    expect(
      BrowserPathHelper.extractIndex('/library?__trackId=song.mp3&__index=-1')
    ).toBeUndefined()
  })
})

describe('BrowserPathHelper.navigationErrorKind', () => {
  it('is a search for a search path and a browse for anything else', () => {
    expect(
      BrowserPathHelper.navigationErrorKind(
        BrowserPathHelper.createSearchPath('jazz')
      )
    ).toBe('search')
    expect(BrowserPathHelper.navigationErrorKind('/search?q=jazz')).toBe(
      'browse'
    )
    expect(BrowserPathHelper.navigationErrorKind('/__searchable')).toBe(
      'browse'
    )
  })
})

describe('BrowserPathHelper.buildUrl', () => {
  const base = 'https://api.example.com'

  it('keeps a path with a colon after its first slash relative', () => {
    expect(BrowserPathHelper.buildUrl(base, '/shows/a:b')).toBe(
      `${base}/shows/a:b`
    )
    expect(BrowserPathHelper.buildUrl(base, 'shows/a:b')).toBe(
      `${base}/shows/a:b`
    )
  })

  it.each([
    'HTTPS://other.example.com/a.mp3',
    'blob:https://app.example.com/0b1c2d3e',
    'data:image/png;base64,iVBORw0KGgo=',
    'file:///music/a.mp3',
    '//cdn.example.com/a.mp3'
  ])('returns %s without the base', (url) => {
    expect(BrowserPathHelper.buildUrl(base, url)).toBe(url)
  })
})

describe('BrowserPathHelper linked paths', () => {
  it("strip to the linked page and name the tapped page's path", () => {
    const linked = BrowserPathHelper.buildLinked(
      '/recent',
      'a b',
      '/home?x=1',
      2
    )

    expect(BrowserPathHelper.stripTrackId(linked)).toBe('/recent')
    expect(BrowserPathHelper.extractTrackId(linked)).toBe('a b')
    expect(BrowserPathHelper.extractIndex(linked)).toBeUndefined()
    expect(BrowserPathHelper.extractOrigin(linked)).toBe(
      BrowserPathHelper.build('/home?x=1', 'a b', 2)
    )
    expect(
      BrowserPathHelper.extractOrigin(BrowserPathHelper.build('/home', 'a', 2))
    ).toBeUndefined()
  })
})

describe('BrowserPathHelper with # fragments in parent paths', () => {
  it('round-trips extractTrackId, extractIndex, and stripTrackId on paths containing #', () => {
    for (const parent of [
      '/library#rock',
      '/search?q=jazz#top',
      'https://example.com/list#sec'
    ]) {
      const url = BrowserPathHelper.build(parent, 'song.mp3', 2)
      expect(BrowserPathHelper.extractTrackId(url)).toBe('song.mp3')
      expect(BrowserPathHelper.extractIndex(url)).toBe(2)
      expect(BrowserPathHelper.stripTrackId(url)).toBe(parent)
    }
  })

  it('round-trips buildLinked and extractOrigin when paths contain #', () => {
    const linked = BrowserPathHelper.buildLinked(
      '/recent#top',
      'a b',
      '/home?x=1#sec',
      2
    )

    expect(BrowserPathHelper.stripTrackId(linked)).toBe('/recent#top')
    expect(BrowserPathHelper.extractTrackId(linked)).toBe('a b')
    expect(BrowserPathHelper.extractOrigin(linked)).toBe(
      BrowserPathHelper.build('/home?x=1#sec', 'a b', 2)
    )
  })
})
