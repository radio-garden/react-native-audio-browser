import { describe, expect, it } from 'vitest'
import { gaps, kotlinTests, mirror, swiftTests } from './canon-platforms.ts'

const noTable = () => []

describe('kotlinTests', () => {
  it('reads the citations of a KDoc above @Test, under the class and test names', () => {
    const source = `class RetryTest {
  /** Gives up. @canon spec-a */
  @Test
  fun \`a dead address gives up\`() = runTest {}

  @Test
  fun \`an untagged test\`() {}
}`
    expect(kotlinTests(source, 'RetryTest.kt', noTable).tests).toEqual([
      {
        title: 'RetryTest › a dead address gives up',
        at: 'RetryTest.kt',
        cites: ['spec-a'],
        fails: false
      }
    ])
  })

  it('reads a test with annotations between its KDoc and its fun', () => {
    const source = `class T {
  /**
   * @canon spec-a
   * @canon spec-b
   */
  @Test(timeout = 5)
  @Config(sdk = [34])
  fun plain() {}
}`
    expect(kotlinTests(source, 'T.kt', noTable).tests[0]?.cites).toEqual([
      'spec-a',
      'spec-b'
    ])
  })

  it('marks a test whose body calls knownBug as an expected failure, and only that test', () => {
    const source = `class T {
  /** @canon bug-x-on-android */
  @Test
  fun pinned() { knownBug { check(false) } }

  /** @canon spec-y */
  @Test
  fun plain() {}

  @Test
  fun untaggedWithItsOwnBug() { knownBug { check(false) } }
}`
    expect(
      kotlinTests(source, 'T.kt', noTable).tests.map((t) => t.fails)
    ).toEqual([true, false])
  })

  it('credits each case of a table its own leaf', () => {
    const source = `class RetryCaseTest {
  /** @canon-cases spec/cases.json */
  @Test
  fun runsTheCases() {}
}`
    const table = () => [
      { name: 'one', canon: 'spec-one' },
      { name: 'untagged' },
      { name: 'two', canon: 'spec-two' }
    ]
    expect(
      kotlinTests(source, 'C.kt', table).tests.map((t) => [t.title, t.cites])
    ).toEqual([
      ['RetryCaseTest › runsTheCases › one', ['spec-one']],
      ['RetryCaseTest › runsTheCases › two', ['spec-two']]
    ])
  })
})

describe('stray tags', () => {
  it('counts a tag on a test the pattern cannot read', () => {
    const source = `struct T {
  /// @canon spec-a
  // MARK: in the way
  @Test func hidden() {}

  /// @canon spec-b
  @Test func read() {}
}`
    const file = swiftTests(source, 'T.swift', noTable)
    expect(file.tests.map((t) => t.cites)).toEqual([['spec-b']])
    expect(file.stray).toBe(1)
  })
})

describe('swiftTests', () => {
  it('names the type that holds the test, not a helper declared above it', () => {
    const source = `private struct Config {}

struct RequestLayerTests {
  /// @canon spec-a
  @Test func merges() {}
}`
    expect(swiftTests(source, 'R.swift', noTable).tests[0]?.title).toBe(
      'RequestLayerTests › merges'
    )
  })

  it('reads the citations of a /// comment above @Test, with arguments and other attributes', () => {
    const source = `@Suite("Retry")
struct RetryLoopTests {
  /// Gives up.
  ///
  /// @canon spec-a
  @Test("gives up", .timeLimit(.minutes(1)))
  @MainActor
  func aDeadAddressGivesUp() async throws {}

  @Test func untagged() {}
}`
    expect(swiftTests(source, 'RetryLoopTests.swift', noTable).tests).toEqual([
      {
        title: 'RetryLoopTests › aDeadAddressGivesUp',
        at: 'RetryLoopTests.swift',
        cites: ['spec-a'],
        fails: false
      }
    ])
  })

  it('marks a test whose body calls withKnownIssue as an expected failure', () => {
    const source = `struct T {
  /// @canon bug-x-on-ios
  @Test func pinned() async { await withKnownIssue { #expect(false) } }
}`
    expect(swiftTests(source, 'T.swift', noTable).tests[0]?.fails).toBe(true)
  })
})

describe('mirror', () => {
  it('writes one call per test, with its place and citations, and .fails for a pinned bug', () => {
    expect(
      mirror('ios', [
        {
          title: "T › it's",
          at: 'T.swift:3',
          cites: ['bug-x-on-ios'],
          fails: true
        }
      ])
    )
      .toBe(`// Written by scripts/canon-platforms.ts from the tagged Swift tests; edits are overwritten.
import { ios } from './runners'

/**
 * T.swift:3
 *
 * @canon bug-x-on-ios
 */
ios.fails('T › it\\'s', () => {})
`)
  })
})

describe('gaps', () => {
  const none = {
    android: new Set<string>(),
    ios: new Set<string>(),
    web: new Set<string>()
  }
  const canon = (body: string) => `# Canon\n\n## @axiom a\n\n> A.\n\n${body}`

  it('names each platform a leaf has no test on', () => {
    const doc = canon('#### @spec leaf\n\n> Leaf.\n')
    expect(gaps([doc], { ...none, ios: new Set(['spec-leaf']) })).toEqual([
      'spec-leaf has no test on android',
      'spec-leaf has no test on web'
    ])
  })

  it('owes nothing for a parent, which its leaves answer for', () => {
    const doc = canon('#### @spec parent\n\n> P.\n\n##### @spec leaf\n\n> L.\n')
    const all = new Set(['spec-leaf'])
    expect(gaps([doc], { android: all, ios: all, web: all })).toEqual([])
  })

  it('excuses the platform a bug inside the leaf names, and counts a test of the bug as a test of the leaf', () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\n##### @bug stalls-on-ios\n\n> Stalls.\n'
    )
    const leaf = new Set(['spec-leaf'])
    expect(
      gaps([doc], {
        android: leaf,
        ios: new Set(['bug-stalls-on-ios']),
        web: leaf
      })
    ).toEqual([])
  })

  it('owes only the platforms a Platforms: line names, on the spec or above it', () => {
    const doc = canon(
      '#### @spec cars\n\n> C.\n\nPlatforms: android, ios\n\n##### @spec leaf\n\n> L.\n'
    )
    expect(gaps([doc], { ...none, android: new Set(['spec-leaf']) })).toEqual([
      'spec-leaf has no test on ios'
    ])
  })

  it("counts a bug's test only on the bug's own platform", () => {
    const doc = canon(
      '#### @spec leaf\n\n> L.\n\n##### @bug stalls-on-ios\n\n> Stalls.\n'
    )
    expect(
      gaps([doc], {
        android: new Set(['bug-stalls-on-ios']),
        ios: new Set(),
        web: new Set(['spec-leaf'])
      })
    ).toEqual(['spec-leaf has no test on android'])
  })

  it('names an Untested on: line whose platform has a test', () => {
    const doc = canon('#### @spec leaf\n\n> L.\n\nUntested on: web\n')
    const leaf = new Set(['spec-leaf'])
    expect(gaps([doc], { android: leaf, ios: leaf, web: leaf })).toEqual([
      'spec-leaf has a test on web, which its "Untested on:" line names'
    ])
  })

  it('holds an exception to a test on its platform, and excuses the leaf beside it there', () => {
    const doc = canon(
      '#### @spec parent\n\n> P.\n\n##### @spec holds\n\n> H.\n\n##### @exception no-audio-focus-on-web\n\n> E.\n'
    )
    const leaf = new Set(['spec-holds'])
    expect(gaps([doc], { android: leaf, ios: leaf, web: new Set() })).toEqual([
      'exception-no-audio-focus-on-web has no test on web'
    ])
  })

  it('reads every document it is given', () => {
    const other = '# Other\n\n## @spec elsewhere\n\n> E.\n\nPlatforms: web\n'
    expect(
      gaps([canon('#### @spec leaf\n\n> L.\n\nPlatforms: web\n'), other], none)
    ).toEqual([
      'spec-leaf has no test on web',
      'spec-elsewhere has no test on web'
    ])
  })

  it('excuses the platforms an Untested on: line names', () => {
    const doc = canon('#### @spec leaf\n\n> L.\n\nUntested on: web, ios\n')
    expect(gaps([doc], { ...none, android: new Set(['spec-leaf']) })).toEqual(
      []
    )
  })
})
