import { describe, expect, it } from 'vitest'
import type { Track } from '../../types'
import { getTrackIdentity } from '../../utils/getTrackIdentity'
import { FavoriteManager } from './FavoriteManager'

const withId: Track = {
  id: 'abc123',
  src: 'https://cdn.example.com/streams/abc123.mp3?token=x',
  title: 'With id'
}
const srcOnly: Track = {
  src: 'https://cdn.example.com/streams/plain.mp3',
  title: 'Src only'
}

describe('getTrackIdentity', () => {
  it('is the id when set', () => {
    expect(getTrackIdentity(withId)).toBe('abc123')
  })

  it('falls back to src when id is absent or blank', () => {
    expect(getTrackIdentity(srcOnly)).toBe(srcOnly.src)
    expect(getTrackIdentity({ id: '', src: 's' })).toBe('s')
    expect(getTrackIdentity({ id: '  ', src: 's' })).toBe('s')
  })

  it('is undefined for a browsable-only track', () => {
    expect(getTrackIdentity({ title: 'Folder' } as Track)).toBeUndefined()
  })
})

describe('FavoriteManager identity matching', () => {
  it('matches a stored id against track.id, not src', () => {
    const manager = new FavoriteManager()
    manager.setFavorites(['abc123'])
    expect(manager.hydrateFavorite(withId).favorited).toBe(true)
    // The id does not substring-match into another track's src
    expect(manager.hydrateFavorite(srcOnly).favorited).toBeUndefined()
  })

  it('matches a stored src for id-less tracks', () => {
    const manager = new FavoriteManager()
    manager.setFavorites([srcOnly.src!])
    expect(manager.hydrateFavorite(srcOnly).favorited).toBe(true)
  })

  it('does not src-match a track whose id takes identity precedence', () => {
    const manager = new FavoriteManager()
    manager.setFavorites([withId.src!])
    // identity of withId is its id, so a stored src must NOT match
    expect(manager.hydrateFavorite(withId).favorited).toBeUndefined()
  })

  it('never overwrites a caller-set favorited flag', () => {
    const manager = new FavoriteManager()
    manager.setFavorites(['abc123'])
    const preset: Track = { ...withId, favorited: false }
    expect(manager.hydrateFavorite(preset).favorited).toBe(false)
  })

  it('add/remove key the cache by identity', () => {
    const manager = new FavoriteManager()
    manager.addFavorite(withId)
    expect(manager.isFavorited(withId)).toBe(true)
    // Same identity, different src (volatile query param) still matches
    expect(
      manager.isFavorited({ ...withId, src: 'https://other.example/x.mp3' })
    ).toBe(true)
    manager.removeFavorite(withId)
    expect(manager.isFavorited(withId)).toBe(false)
  })

  it('hydrateChildren stamps favorited across a normalized page', () => {
    const manager = new FavoriteManager()
    manager.setFavorites(['abc123'])
    const page = manager.hydrateChildren({
      path: '/list',
      title: 'List',
      sections: [{ children: [withId, srcOnly] }]
    })
    const tracks = page.sections?.[0]?.children
    expect(tracks?.[0]?.favorited).toBe(true)
    expect(tracks?.[1]?.favorited).toBeUndefined()
  })
})

describe('FavoriteManager restamping', () => {
  it('setFavorites reports the identities whose state changed', () => {
    const manager = new FavoriteManager()
    const changes = [['a', 'b'], ['b', 'a'], ['b', 'c'], []].map((ids) => [
      ...manager.setFavorites(ids)
    ])
    expect(changes.map((ids) => ids.sort())).toEqual([
      ['a', 'b'],
      [],
      ['a', 'c'],
      ['b', 'c']
    ])
  })

  it('overwrites the flag of a track whose identity changed', () => {
    const manager = new FavoriteManager()
    manager.setFavorites(['abc123'])
    const changed = manager.setFavorites([])
    expect(
      manager.restamp({ ...withId, favorited: true }, changed)?.favorited
    ).toBe(false)
  })

  it('leaves a track whose identity did not change, or that agrees', () => {
    const manager = new FavoriteManager()
    const changed = manager.setFavorites(['abc123'])
    expect(manager.restamp({ ...srcOnly, favorited: true }, changed)).toBe(
      undefined
    )
    expect(manager.restamp({ ...withId, favorited: true }, changed)).toBe(
      undefined
    )
  })

  it('leaves an unset flag on a track that is not a favorite', () => {
    const manager = new FavoriteManager()
    manager.setFavorites(['abc123'])
    expect(manager.restamp(withId, manager.setFavorites([]))).toBe(undefined)
  })
})
