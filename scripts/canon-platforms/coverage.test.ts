import { describe, expect, it } from 'vitest'
import { coverage, findings, type Citations } from './coverage.ts'

const none = (): Citations => ({
  android: new Set(),
  ios: new Set(),
  web: new Set()
})
const all = (...ids: string[]): Citations => ({
  android: new Set(ids),
  ios: new Set(ids),
  web: new Set(ids)
})
const canon = (body: string) => `# Canon\n\n## @axiom a\n\n> A.\n\n${body}`

describe('coverage', () => {
  it('stands each platform of a leaf as tested, owed, not owed, untested or pinned', () => {
    const doc = canon(`#### @spec leaf

> L.

Platforms: android, ios

Untested on: ios
`)
    expect(
      coverage([doc], { ...none(), android: new Set(['spec-leaf']) })
    ).toEqual(
      new Map([
        ['spec-leaf', { android: 'tested', ios: 'untested', web: 'not-owed' }]
      ])
    )
  })

  it('owes nothing for a parent, which its leaves answer for', () => {
    const doc = canon('#### @spec parent\n\n> P.\n\n##### @spec leaf\n\n> L.\n')
    expect([...coverage([doc], all('spec-leaf')).keys()]).toEqual(['spec-leaf'])
  })

  it('stands a platform as pinned when it cites the bug that names it', () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\n##### @bug stalls-on-ios\n\n> S.\n'
    )
    const cites = { ...all('spec-leaf'), ios: new Set(['bug-stalls-on-ios']) }
    expect(coverage([doc], cites).get('spec-leaf')?.ios).toBe('pinned')
  })

  it("stands a bug's platform as unpinned when no test there cites the bug, wherever else it is cited", () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\n##### @bug stalls-on-ios\n\n> S.\n'
    )
    const cites = {
      ...all('spec-leaf'),
      ios: new Set<string>(),
      web: new Set(['spec-leaf', 'bug-stalls-on-ios'])
    }
    expect(coverage([doc], cites).get('spec-leaf')?.ios).toBe('unpinned')
  })

  it('stands an Untested on: platform that has a test as stale', () => {
    const doc = canon('#### @spec leaf\n\n> L.\n\nUntested on: web\n')
    expect(coverage([doc], all('spec-leaf')).get('spec-leaf')?.web).toBe(
      'stale'
    )
  })

  it('reads every document it is given', () => {
    const other = '# Other\n\n## @spec elsewhere\n\n> E.\n\nPlatforms: web\n'
    expect([
      ...coverage([canon('#### @spec leaf\n\n> L.\n'), other], none()).keys()
    ]).toEqual(['spec-leaf', 'spec-elsewhere'])
  })
})

describe('findings', () => {
  it('names each platform owed a test, a pin or a fresh Untested on: line', () => {
    const doc = canon(`#### @spec owed

> O.

#### @spec broken

> B.

##### @bug stalls-on-web

> S.

#### @spec done

> D.

Untested on: web
`)
    const cites = {
      android: new Set(['spec-broken', 'spec-done']),
      ios: new Set(['spec-owed', 'spec-broken', 'spec-done']),
      web: new Set(['spec-owed', 'spec-done'])
    }
    expect(findings([doc], cites)).toEqual([
      'spec-owed has no test on android',
      'bug-stalls-on-web has no expected failure on web to pin it',
      'spec-done has a test on web, which its "Untested on:" line names'
    ])
  })

  it('names a platform a line names that is no platform', () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\nPlatforms: android, windows\n'
    )
    expect(findings([doc], all('spec-leaf'))).toEqual([
      'spec-leaf names "windows", which is no platform'
    ])
  })

  it('reads an empty line as naming no platform, not the line after it', () => {
    const doc = canon('#### @spec leaf\n\n> L.\n\nUntested on:\nweb is next.\n')
    expect(findings([doc], none())).toContain('spec-leaf has no test on web')
  })

  it('holds each bug to its own pin, two on one platform and one under a parent', () => {
    const doc = canon(`#### @spec parent

> P.

##### @bug drifts-on-web

> D.

##### @spec leaf

> L.

###### @bug stalls-on-web

> S.

###### @bug loops-on-web

> O.
`)
    const cites = { ...all('spec-leaf'), web: new Set(['bug-stalls-on-web']) }
    expect(findings([doc], cites)).toEqual([
      'bug-drifts-on-web has no expected failure on web to pin it',
      'bug-loops-on-web has no expected failure on web to pin it'
    ])
  })

  it('reads no line inside a code fence', () => {
    const doc = canon('#### @spec leaf\n\n> L.\n\n```\nUntested on: web\n```\n')
    expect(findings([doc], { ...all('spec-leaf'), web: new Set() })).toEqual([
      'spec-leaf has no test on web'
    ])
  })

  it('refuses an exception, which the platform check does not support yet', () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\n##### @exception no-focus-on-web\n\n> E.\n'
    )
    expect(
      findings([doc], all('spec-leaf', 'exception-no-focus-on-web'))
    ).toEqual([
      'exception-no-focus-on-web is an exception, which scripts/canon-platforms.ts does not support yet'
    ])
  })
})
