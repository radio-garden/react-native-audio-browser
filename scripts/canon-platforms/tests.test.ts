import { describe, expect, it } from 'vitest'
import { kotlinTests, mirror, swiftTests, webTests } from './tests.ts'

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

  it('reads the body to its closing brace, so a knownBug in a helper below the last test is not its own', () => {
    const source = `class T {
  /** @canon spec-y */
  @Test
  fun plain() = runTest {
    val s = "a } in a string"
    check(true)
  }

  private fun helper() { knownBug { check(false) } }
}`
    expect(kotlinTests(source, 'T.kt', noTable).tests[0]?.fails).toBe(false)
  })

  it("reads no body for a test without braces, so the next test's knownBug is not its own", () => {
    const source = `class T {
  /** @canon spec-y */
  @Test fun plain() = assertEquals(1, 1)

  /** @canon bug-x-on-android */
  @Test fun pinned() { knownBug { check(false) } }
}`
    expect(
      kotlinTests(source, 'T.kt', noTable).tests.map((t) => t.fails)
    ).toEqual([false, true])
  })

  it('reads no knownBug in a comment as an expected failure', () => {
    const source = `class T {
  /** @canon spec-y */
  @Test
  fun plain() {
    // once fixed, drop the knownBug { } wrapper
    check(true)
  }
}`
    expect(kotlinTests(source, 'T.kt', noTable).tests[0]?.fails).toBe(false)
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

  it('credits no case whose platforms leave the platform out', () => {
    const source = `class LoopCaseTest {
  /** @canon-cases spec/cases.json */
  @Test
  fun runsTheCases() {}
}`
    const table = () => [
      { name: 'everywhere', canon: 'spec-one' },
      { name: 'ios only', canon: 'spec-two', platforms: ['ios'] },
      {
        name: 'android too',
        canon: 'spec-three',
        platforms: ['android', 'ios']
      }
    ]
    expect(
      kotlinTests(source, 'C.kt', table).tests.map((t) => t.cites)
    ).toEqual([['spec-one'], ['spec-three']])
  })

  it('refuses a tag on an ignored test', () => {
    const source = `class T {
  /** @canon spec-a */
  @Ignore("flaky")
  @Test
  fun ignored() {}
}`
    const file = kotlinTests(source, 'T.kt', noTable)
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['T › ignored'])
  })
})

describe('kotlinTests on an ignored class', () => {
  it('refuses the tags of every test in it', () => {
    const source = `@Ignore("slow")
@RunWith(RobolectricTestRunner::class)
class T {
  /** @canon spec-a */
  @Test
  fun inside() {}
}`
    const file = kotlinTests(source, 'T.kt', noTable)
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['T › inside'])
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

  it('refuses a tag on a disabled test', () => {
    const source = `struct T {
  /// @canon spec-a
  @Test(.disabled("broken on CI"))
  func off() {}
}`
    const file = swiftTests(source, 'T.swift', noTable)
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['T › off'])
  })

  it('refuses a tag on a test enabled only on a condition, or in a disabled suite', () => {
    const source = `struct T {
  /// @canon spec-a
  @Test(.enabled(if: false))
  func conditional() {}
}

@Suite(.disabled())
struct U {
  /// @canon spec-b
  @Test func inside() {}
}`
    const file = swiftTests(source, 'T.swift', noTable)
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['T › conditional', 'U › inside'])
  })

  it('counts a tag on a test the pattern cannot read as stray', () => {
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

describe('webTests', () => {
  it('reads a JSDoc tag above it, test, it.fails and it.each', () => {
    const source = `/** @canon spec-a */
it('one', () => {})

/** @canon spec-b */
test("two", async () => {})

/** @canon bug-c-on-web */
it.fails('three', () => {})

/**
 * @canon spec-d
 * @canon spec-e
 */
it.each(CASES)('$name four', () => {})`
    expect(webTests(source, 'a.test.ts').tests).toEqual([
      { title: 'one', at: 'a.test.ts', cites: ['spec-a'], fails: false },
      { title: 'two', at: 'a.test.ts', cites: ['spec-b'], fails: false },
      { title: 'three', at: 'a.test.ts', cites: ['bug-c-on-web'], fails: true },
      {
        title: '$name four',
        at: 'a.test.ts',
        cites: ['spec-d', 'spec-e'],
        fails: false
      }
    ])
  })

  it('credits each case of a table its own leaf, on web only', () => {
    const source = `/** @canon-cases spec/cases.json */
it.each(CASES)('$name', () => {})`
    const table = () => [
      { name: 'one', canon: ['spec-one', 'spec-two'] },
      { name: 'native', canon: 'spec-three', platforms: ['android', 'ios'] },
      { name: 'untagged' }
    ]
    expect(webTests(source, 'a.test.ts', table).tests).toEqual([
      {
        title: '$name › one',
        at: 'a.test.ts (spec/cases.json)',
        cites: ['spec-one', 'spec-two'],
        fails: false
      }
    ])
  })

  it('counts a tag that sits on no test as stray', () => {
    const source = `/** @canon spec-a */
const fixture = 1

/** @canon spec-b */
it('reads', () => {})`
    const file = webTests(source, 'a.test.ts')
    expect(file.tests.map((t) => t.cites)).toEqual([['spec-b']])
    expect(file.stray).toBe(1)
  })

  it('refuses a tag on a skipped test', () => {
    const source = `/** @canon spec-a */
it.skip('off', () => {})

/** @canon spec-b */
test.todo('later')`
    const file = webTests(source, 'a.test.ts')
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['off', 'later'])
  })
})

describe('webTests in a skipped describe', () => {
  it('refuses a tag on a test inside describe.skip, and on it.runIf', () => {
    const source = `describe.skip('off', () => {
  /** @canon spec-a */
  it('inside', () => {})
})

/** @canon spec-b */
it.runIf(process.env.CI)('conditional', () => {})

describe('on', () => {
  /** @canon spec-c */
  it('runs', () => {})
})`
    const file = webTests(source, 'a.test.ts')
    expect(file.tests.map((t) => t.title)).toEqual(['runs'])
    expect(file.skipped).toEqual(['inside', 'conditional'])
  })
})

describe('suites by nesting', () => {
  it('refuses the tags of a test in a type nested in a disabled suite, under the inner type', () => {
    const source = `@Suite(.disabled())
struct Outer {
  struct Inner {
    /// @canon spec-a
    @Test func deep() {}
  }
}

struct Inner {
  /// @canon spec-b
  @Test func runs() {}
}`
    const file = swiftTests(source, 'T.swift', noTable)
    expect(file.tests.map((t) => t.title)).toEqual(['Inner › runs'])
    expect(file.skipped).toEqual(['Inner › deep'])
  })

  it('names the type a test sits in after a nested type closes', () => {
    const source = `class Outer {
  class Helper {
    fun help() {}
  }

  /** @canon spec-a */
  @Test
  fun after() {}
}`
    expect(kotlinTests(source, 'T.kt', noTable).tests[0]?.title).toBe(
      'Outer › after'
    )
  })

  it('refuses a tag on a Kotlin test with @Ignore above its KDoc', () => {
    const source = `class T {
  @Ignore
  /** @canon spec-a */
  @Test
  fun off() {}
}`
    const file = kotlinTests(source, 'T.kt', noTable)
    expect(file.tests).toEqual([])
    expect(file.skipped).toEqual(['T › off'])
  })
})

describe('expected failures', () => {
  it('takes no intermittent known issue as a pin', () => {
    const source = `struct T {
  /// @canon bug-x-on-ios
  @Test func flaky() async { withKnownIssue(isIntermittent: true) { #expect(false) } }
}`
    expect(swiftTests(source, 'T.swift', noTable).tests[0]?.fails).toBe(false)
  })

  it.each([
    ['a Swift raw string', 'let s = #"say "}" now"#'],
    ['a "{" inside Swift interpolation', 'let s = "\\(flag ? "{" : "")"']
  ])('reads the body to its end, past %s', (_, line) => {
    const test = (after: string) => `struct T {
  /// @canon bug-x-on-ios
  @Test func pinned() {
    ${line}
    ${after}
  }

  func helper() { withKnownIssue { #expect(false) } }
}`
    const fails = (after: string) =>
      swiftTests(test(after), 'T.swift', noTable).tests[0]?.fails
    expect([
      fails('withKnownIssue { #expect(false) }'),
      fails('#expect(true)')
    ]).toEqual([true, false])
  })

  it.each([
    ['a Kotlin raw string ending in a backslash', 'val s = """a\\"""'],
    ['a backtick name with an apostrophe', "val f = ::`it's here`"],
    ['a "{" inside a string template', 'val s = "${if (flag) "{" else ""}"']
  ])('reads the body to its end, past %s', (_, line) => {
    const test = (after: string) => `class T {
  /** @canon bug-x-on-android */
  @Test
  fun pinned() {
    ${line}
    ${after}
  }

  private fun helper() { knownBug { check(false) } }
}`
    const fails = (after: string) =>
      kotlinTests(test(after), 'T.kt', noTable).tests[0]?.fails
    expect([fails('knownBug { check(false) }'), fails('check(true)')]).toEqual([
      true,
      false
    ])
  })

  it.each([['{x}'], ['@home']])(
    "reads a skipped describe whose title holds '%s'",
    (c) => {
      const source = `describe.skip('off ${c} here', () => {
  /** @canon spec-a */
  it('inside', () => {})
})`
      expect(webTests(source, 'a.test.ts').skipped).toEqual(['inside'])
    }
  )
})

describe('mirror', () => {
  it('imports no runner when there is no test to call it', () => {
    expect(mirror('android', [])).toBe(
      '// Written by scripts/canon-platforms.ts from the tagged Kotlin tests; edits are overwritten.\n'
    )
  })

  it('writes one call per test, with its place and citations, and .fails for a pinned bug', () => {
    expect(
      mirror('ios', [
        {
          title: "T › it's",
          at: 'T.swift',
          cites: ['bug-x-on-ios'],
          fails: true
        }
      ])
    )
      .toBe(`// Written by scripts/canon-platforms.ts from the tagged Swift tests; edits are overwritten.
import { ios } from './runners'

/**
 * T.swift
 *
 * @canon bug-x-on-ios
 */
ios.fails('T › it\\'s', () => {})
`)
  })
})
