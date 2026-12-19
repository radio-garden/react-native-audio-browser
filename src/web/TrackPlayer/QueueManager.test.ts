import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Track } from '../../types'
import { QueueManager } from './QueueManager'
import { RepeatMode } from './RepeatMode'

// Make shuffle deterministic (identity) so the shuffle-order navigation path is
// assertable: shuffleOrder becomes [0,1,2,…] before the current-first swap.
vi.mock('../util/shuffle', () => ({
  fisherYatesShuffle: () => {}
}))

const tracks = (n: number): Track[] =>
  Array.from({ length: n }, (_, i) => ({ src: `s${i}` }) as Track)

describe('QueueManager', () => {
  let q: QueueManager

  beforeEach(() => {
    q = new QueueManager()
  })

  describe('current index', () => {
    it('tracks the previous index as lastIndex on set', () => {
      q.currentIndex = 2
      expect(q.lastIndex).toBeUndefined()
      q.currentIndex = 5
      expect(q.lastIndex).toBe(2)
      expect(q.currentIndex).toBe(5)
    })
  })

  describe('insert', () => {
    it('adjusts currentIndex when inserting before the current track', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1

      q.insert([{ src: 'x' } as Track], 0)

      // The pointer must stay on the same track (remove()/move() already do
      // this; native adjusts automatically).
      expect(q.currentIndex).toBe(2)
      expect(q.getTrack(q.currentIndex!)?.src).toBe('s1')
    })

    it('keeps currentIndex when inserting after the current track', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1

      q.insert([{ src: 'x' } as Track], 2)

      expect(q.currentIndex).toBe(1)
    })

    it('keeps currentIndex when appending', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1

      q.insert([{ src: 'x' } as Track])

      expect(q.currentIndex).toBe(1)
    })
  })

  describe('sequential navigation', () => {
    beforeEach(() => {
      q.setTracks(tracks(3))
      q.currentIndex = 0
    })

    /** @canon spec-next-and-previous-stop-at-the-ends-with-repeat-off */
    it('advances and stops at the end (no wrap by default)', () => {
      expect(q.nextIndex()).toBe(1)
      q.currentIndex = 2
      expect(q.nextIndex()).toBeUndefined()
    })

    /** @canon spec-next-and-previous-stop-at-the-ends-with-repeat-off */
    it('goes back and stops at the start', () => {
      q.currentIndex = 1
      expect(q.previousIndex()).toBe(0)
      q.currentIndex = 0
      expect(q.previousIndex()).toBeUndefined()
    })

    it('returns undefined navigation when there is no current track', () => {
      const empty = new QueueManager()
      empty.setTracks(tracks(3))
      expect(empty.nextIndex()).toBeUndefined()
      expect(empty.previousIndex()).toBeUndefined()
    })
  })

  describe('wrap-around (repeat playlist)', () => {
    beforeEach(() => {
      q.setTracks(tracks(3))
      q.currentIndex = 2
    })

    /** @canon spec-next-and-previous-wrap-with-repeat-on-the-queue */
    it('only wraps when repeat mode is playlist', () => {
      expect(q.wrapAroundFirstIndex()).toBeUndefined()
      expect(q.wrapAroundLastIndex()).toBeUndefined()
      q.repeatMode = RepeatMode.Queue
      expect(q.wrapAroundFirstIndex()).toBe(0)
      expect(q.wrapAroundLastIndex()).toBe(2)
    })
  })

  describe('shuffle navigation', () => {
    beforeEach(() => {
      q.setTracks(tracks(4))
      q.currentIndex = 0
      q.setShuffleEnabled(true) // identity shuffle → order [0,1,2,3]
    })

    it('navigates along the shuffle order with the current track first', () => {
      // current (0) is already at position 0, so order stays [0,1,2,3]
      expect(q.nextIndex()).toBe(1)
      q.currentIndex = 3
      expect(q.nextIndex()).toBeUndefined()
      expect(q.previousIndex()).toBe(2)
    })

    it('moves the current track to the front of the shuffle order on regen', () => {
      q.currentIndex = 2
      q.regenerateShuffleOrder()
      // order was [0,1,2,3]; current (2) swapped to front → [2,1,0,3]
      expect(q.previousIndex()).toBeUndefined()
      expect(q.nextIndex()).toBe(1)
    })

    it('keeps the shuffle order and history when shuffle is enabled again', () => {
      q.currentIndex = 2

      q.setShuffleEnabled(true)

      // order stays [0,1,2,3]; a regeneration would lead with 2 → [2,1,0,3]
      expect(q.previousIndex()).toBe(1)
      expect(q.nextIndex()).toBe(3)
    })

    // Mutations maintain the shuffle order in place (matching iOS/ExoPlayer)
    // instead of regenerating it — a regeneration erased the played history,
    // leaving previous() dead after any add/remove/move.

    it('keeps the shuffle history across an append', () => {
      q.currentIndex = 2 // identity order [0,1,2,3], position 2
      const random = vi.spyOn(Math, 'random').mockReturnValue(0.999)
      try {
        q.insert([{ src: 'x' } as Track]) // appended at the order's end
      } finally {
        random.mockRestore()
      }
      expect(q.previousIndex()).toBe(1)
      expect(q.nextIndex()).toBe(3)
    })

    it('keeps the shuffle history across a remove of another track', () => {
      q.currentIndex = 2
      q.remove([0]) // order [0,1,2,3] → [0,1,2] with current now at index 1
      expect(q.currentIndex).toBe(1)
      expect(q.previousIndex()).toBe(0)
      expect(q.nextIndex()).toBe(2)
    })

    it('does not let a stale order survive clear()', () => {
      // Mutations no longer regenerate the order, so clear() must reset it —
      // otherwise the first post-clear insert shifts a 4-entry ghost order.
      q.clear()
      q.insert(tracks(1))
      q.currentIndex = 0
      expect(q.previousIndex()).toBeUndefined()
      expect(q.nextIndex()).toBeUndefined()
    })

    // Filling a queue that had no current track: the order is shuffled with
    // nothing to lead it, so the track that becomes current can land anywhere —
    // last included, which reads as end-of-queue from the very first track.
    it('leads the order with the start track when setTracks fills an empty queue', () => {
      const fresh = new QueueManager()
      fresh.setShuffleEnabled(true) // shuffle already on, queue still empty
      fresh.setTracks(tracks(4))
      fresh.currentIndex = 2 // the start index

      // identity order [0,1,2,3] re-pinned on 2 → [2,1,0,3]
      expect(fresh.previousIndex()).toBeUndefined()
      expect(fresh.nextIndex()).toBe(1)
    })

    it('leads the order with the start track when insert fills an empty queue', () => {
      const fresh = new QueueManager()
      fresh.setShuffleEnabled(true)
      const random = vi.spyOn(Math, 'random').mockReturnValue(0.999)
      try {
        fresh.insert(tracks(4)) // slotted in at the order's end → [0,1,2,3]
      } finally {
        random.mockRestore()
      }
      fresh.currentIndex = 3 // would sit LAST in the order without the re-pin

      expect(fresh.nextIndex()).toBe(1)
      expect(fresh.previousIndex()).toBeUndefined()
    })

    it('keeps every track at its shuffle position across a move', () => {
      q.currentIndex = 1
      q.move(1, 3) // tracks [s0,s2,s3,s1]; order remapped to [0,3,1,2]
      expect(q.currentIndex).toBe(3)
      expect(q.previousIndex()).toBe(0)
      expect(q.nextIndex()).toBe(1)
    })
  })

  describe('insert', () => {
    it('appends when no insert index is given', () => {
      q.setTracks(tracks(2))
      q.insert(tracks(1))
      expect(q.length).toBe(3)
    })

    it('splices at the given index', () => {
      q.setTracks([{ src: 'a' }, { src: 'b' }] as Track[])
      q.insert([{ src: 'x' }] as Track[], 1)
      expect(q.tracks.map((t) => t.src)).toEqual(['a', 'x', 'b'])
    })

    it('throws on a negative index other than the -1 append sentinel', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1
      // -2 used to splice from the end while still shifting the pointer,
      // leaving currentIndex on a different track (native throws here).
      expect(() => q.insert(tracks(1), -2)).toThrow('use -1 to append')
      expect(q.currentIndex).toBe(1)
      expect(q.length).toBe(3)
    })

    it('throws on a past-the-end index', () => {
      q.setTracks(tracks(3))
      expect(() => q.insert(tracks(1), 4)).toThrow('out of bounds')
    })

    it.each([NaN, Infinity, -Infinity, 0.5, 1.5])(
      'throws on %s and leaves the queue as it was',
      (index) => {
        q.setTracks(tracks(3))
        q.currentIndex = 1
        q.setShuffleEnabled(true)

        expect(() => q.insert(tracks(1), index)).toThrow('out of bounds')
        expect(q.tracks.map((t) => t.src)).toEqual(['s0', 's1', 's2'])
        expect(q.currentIndex).toBe(1)
        expect(q.nextIndex()).toBe(0)
      }
    )
  })

  describe('remove', () => {
    beforeEach(() => {
      q.setTracks(tracks(5)) // s0..s4
      q.currentIndex = 2
    })

    it('keeps the current track, shifting its index down for removals before it', () => {
      const result = q.remove([0])
      expect(result).toEqual({ kind: 'kept' })
      expect(q.currentIndex).toBe(1)
    })

    it('reports the index to reload when the current track is removed', () => {
      const result = q.remove([2])
      // index clamped into the shrunken queue; current reset so caller reloads
      expect(result).toEqual({ kind: 'reload', index: 2 })
      expect(q.currentIndex).toBeUndefined()
    })

    it('wraps to the first track when the current track was the last', () => {
      const result = q.remove([4])
      expect(result).toEqual({ kind: 'kept' })
      q.currentIndex = 3 // now the last track
      // Documented contract (and iOS behavior): removing the last-and-current
      // track activates the first, not the new last.
      expect(q.remove([3])).toEqual({ kind: 'reload', index: 0 })
    })

    it('reports emptied when the last remaining track is removed', () => {
      q.setTracks(tracks(1))
      q.currentIndex = 0
      expect(q.remove([0])).toEqual({ kind: 'emptied' })
    })

    it('reports no-current when nothing is playing', () => {
      const idle = new QueueManager()
      idle.setTracks(tracks(3))
      expect(idle.remove([0])).toEqual({ kind: 'no-current' })
      expect(idle.length).toBe(2) // filter still applied
    })
  })

  describe('move', () => {
    beforeEach(() => {
      q.setTracks(tracks(4)) // s0..s3
    })

    it('follows the current track to its new position', () => {
      q.currentIndex = 1
      q.move(1, 3)
      expect(q.tracks.map((t) => t.src)).toEqual(['s0', 's2', 's3', 's1'])
      expect(q.currentIndex).toBe(3)
    })

    it('shifts the current index when a track moves across it', () => {
      q.currentIndex = 2
      q.move(0, 3) // moving an earlier track past current shifts current down
      expect(q.currentIndex).toBe(1)
    })

    it('throws on an out-of-bounds source index', () => {
      expect(() => q.move(9, 0)).toThrow('index out of bounds')
    })

    it('throws on an out-of-bounds destination index', () => {
      expect(() => q.move(0, 9)).toThrow('index out of bounds')
      expect(() => q.move(0, -1)).toThrow('index out of bounds')
    })

    it.each([NaN, Infinity, -Infinity, 0.5, 1.5])(
      'throws on a destination of %s and leaves the queue as it was',
      (index) => {
        q.currentIndex = 1
        q.setShuffleEnabled(true)

        expect(() => q.move(1, index)).toThrow('index out of bounds')
        expect(q.tracks.map((t) => t.src)).toEqual(['s0', 's1', 's2', 's3'])
        expect(q.currentIndex).toBe(1)
        expect(q.nextIndex()).toBe(0)
      }
    )
  })

  describe('removeUpcoming', () => {
    it('drops everything after the current track', () => {
      q.setTracks(tracks(5))
      q.currentIndex = 1
      q.removeUpcoming()
      expect(q.tracks.map((t) => t.src)).toEqual(['s0', 's1'])
    })
  })

  describe('clear', () => {
    it('empties the queue and resets the index', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1
      q.clear()
      expect(q.length).toBe(0)
      expect(q.currentIndex).toBeUndefined()
    })
  })

  describe('replaceEach', () => {
    it('replaces the tracks the transform returns, in place', () => {
      q.setTracks(tracks(3))
      q.currentIndex = 1

      const replaced = q.replaceEach((t) =>
        t.src === 's0' ? undefined : { ...t, title: 'new' }
      )

      expect(replaced).toBe(true)
      expect(q.tracks.map((t) => t.title)).toEqual([undefined, 'new', 'new'])
      expect(q.currentIndex).toBe(1)
    })

    it('reports when it replaces nothing', () => {
      q.setTracks(tracks(2))
      expect(q.replaceEach(() => undefined)).toBe(false)
    })
  })
})
