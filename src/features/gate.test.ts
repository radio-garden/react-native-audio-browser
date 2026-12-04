import { describe, test, expect, vi, beforeEach } from 'vitest'

vi.mock('../native', () => ({ nativeBrowser: {} }))

import { nativeBrowser } from '../native'
import { setGate, clearGate } from './gate'

const chrome = { title: 'T', message: 'M' }

beforeEach(() => {
  ;(nativeBrowser as any).setGate = vi.fn()
  ;(nativeBrowser as any).clearGate = vi.fn()
})

describe('setGate', () => {
  test('setGate(gate) → chrome, no kinds resolved', () => {
    setGate(chrome)
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(chrome, [])
  })

  test('setGate(gate, resolve) → chrome, every kind resolved', () => {
    setGate(chrome, () => true)
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(chrome, [
      'browse',
      'search',
      'play'
    ])
  })

  test('setGate(resolve) → undefined chrome, every kind resolved', () => {
    setGate(() => false)
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(undefined, [
      'browse',
      'search',
      'play'
    ])
  })

  test('setGate(gate, resolve, { resolves }) → only the listed kinds', () => {
    setGate(chrome, () => true, { resolves: ['search', 'play'] })
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(chrome, [
      'search',
      'play'
    ])
  })

  test('setGate(resolve, { resolves }) → undefined chrome, the listed kinds', () => {
    setGate(() => true, { resolves: ['play'] })
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(undefined, ['play'])
  })

  test('setGate(gate, resolve, { resolves: [] }) → chrome, no kinds resolved', () => {
    setGate(chrome, () => true, { resolves: [] })
    expect(nativeBrowser.setGate).toHaveBeenCalledWith(chrome, [])
  })
})

describe('resolveGate (native→JS bridge)', () => {
  test('resolver true → gated, no override', async () => {
    setGate(chrome, () => true)
    expect(
      await (nativeBrowser as any).resolveGate({ reason: 'browse', path: '/x' })
    ).toEqual({ gated: true })
  })

  test('resolver false → not gated', async () => {
    setGate(chrome, () => false)
    expect(
      await (nativeBrowser as any).resolveGate({ reason: 'browse', path: '/x' })
    ).toEqual({ gated: false })
  })

  test('resolver Gate → gated + override chrome', async () => {
    const override = { title: 'O' }
    setGate(chrome, () => override)
    expect(
      await (nativeBrowser as any).resolveGate({
        reason: 'search',
        search: { query: 'q' }
      })
    ).toEqual({ gated: true, gate: override })
  })

  /** @canon spec-the-resolver-sees-the-tracks-it-decides */
  test('play request → resolver sees the tracks and decides allow or refuse', async () => {
    const allowed = [{ id: 'a', title: 'A', src: 'https://x/a.mp3' }]
    const blocked = [{ id: 'b', title: 'B', src: 'https://x/b.mp3' }]
    const resolve = vi.fn(
      (req) => req.kind === 'play' && req.tracks[0]?.id === 'b'
    )
    setGate(chrome, resolve)
    expect(
      await (nativeBrowser as any).resolveGate({
        reason: 'play',
        tracks: allowed
      })
    ).toEqual({ gated: false })
    expect(
      await (nativeBrowser as any).resolveGate({
        reason: 'play',
        tracks: blocked
      })
    ).toEqual({ gated: true })
    expect(resolve).toHaveBeenCalledWith({ kind: 'play', tracks: allowed })
    expect(resolve).toHaveBeenCalledWith({ kind: 'play', tracks: blocked })
  })

  test('play request → throwing resolver rejects resolveGate', async () => {
    const tracks = [{ id: 'a', title: 'A', src: 'https://x/a.mp3' }]
    setGate(chrome, () => {
      throw new Error('boom')
    })
    await expect(
      (nativeBrowser as any).resolveGate({ reason: 'play', tracks })
    ).rejects.toThrow('boom')
  })

  test('no resolver (static) → every request gated', async () => {
    setGate(chrome)
    expect(
      await (nativeBrowser as any).resolveGate({ reason: 'browse', path: '/x' })
    ).toEqual({ gated: true })
  })
})

describe('clearGate', () => {
  test('clears native gate state', () => {
    setGate(chrome, () => false)
    clearGate()
    expect(nativeBrowser.clearGate).toHaveBeenCalled()
  })
})
