export const PLATFORMS = ['android', 'ios', 'web'] as const
export type Platform = (typeof PLATFORMS)[number]
export type Native = Exclude<Platform, 'web'>

export interface Test {
  title: string
  /** The test's file, and for a case of a table, the table it reads. */
  at: string
  cites: string[]
  fails: boolean
}

export interface TestFile {
  tests: Test[]
  /** Titles of skipped tests that carry a tag: a skipped test proves nothing. */
  skipped: string[]
  /** `@canon` and `@canon-cases` tags outside the doc comment of a test the pattern matched. */
  stray: number
}

export interface TableCase {
  name: string
  canon?: string | string[]
}

const CITE = /@canon\s+([\w-]+)/g
const TABLE = /@canon-cases\s+(\S+)/
const TAG = /@canon(?:-cases)?\b/g

/** An attribute's arguments, nested up to three parentheses deep. */
const ARGS = String.raw`\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\)`

/** `@Test` among other annotations named by `name`, then the declaration `declaration` matches. */
const around = (name: string, declaration: string) =>
  String.raw`((?:@${name}(?:${ARGS})?\s*)*?@Test\b(?:${ARGS})?\s*(?:@${name}(?:${ARGS})?\s*)*)${declaration}`

const citesIn = (doc: string) => [...doc.matchAll(CITE)].map((m) => m[1]!)
const tagsIn = (text: string) => [...text.matchAll(TAG)].length

const KOTLIN_TEST = new RegExp(
  String.raw`\/\*\*((?:(?!\*\/)[\s\S])*)\*\/\s*${around('[\\w.]+', String.raw`(?:(?:internal|private|public|suspend)\s+)*fun\s+(\x60[^\x60]+\x60|\w+)`)}`,
  'g'
)
const KOTLIN_TYPE = /^([ \t]*)(?:[\w ]+ )?(?:class|object)\s+(\w+)/gm
const KOTLIN_SUITE = new RegExp(
  String.raw`((?:@[\w.]+(?:${ARGS})?\s*)+)(?:[\w ]+ )?(?:class|object)\s+(\w+)`,
  'g'
)

const SWIFT_TEST = new RegExp(
  String.raw`((?:^[ \t]*\/\/\/.*\n)+)\s*${around('\\w+', String.raw`(?:(?:private|fileprivate|internal|public|static|nonisolated|mutating)\s+)*func\s+(\w+)`)}`,
  'gm'
)
const SWIFT_TYPE =
  /^([ \t]*)(?:[\w ]+ )?(?:struct|class|enum|extension)\s+(\w+)/gm
const SWIFT_SUITE = new RegExp(
  String.raw`((?:@\w+(?:${ARGS})?\s*)+)(?:[\w ]+ )?(?:struct|class|enum|extension)\s+(\w+)`,
  'g'
)

const WEB_SKIPPED_SUITE =
  /\b(?:xdescribe|describe(?:\.\w+)*\.(?:skip|skipIf|runIf|todo))\b/g

const WEB_TEST = new RegExp(
  String.raw`\/\*\*((?:(?!\*\/)[\s\S])*)\*\/\s*(x?(?:it|test))((?:\.\w+)*)(?:${ARGS})?\(\s*(['"\x60])((?:\\.|(?!\4)[^\\])*)\4`,
  'g'
)

/**
 * The tests of one Kotlin file whose KDoc carries `@canon` or `@canon-cases`.
 * A test whose body calls `knownBug {` is an expected failure, and one marked
 * `@Ignore`, or in a class marked so, is skipped.
 */
export function kotlinTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[]
): TestFile {
  return nativeTests(source, file, readTable, {
    test: KOTLIN_TEST,
    types: KOTLIN_TYPE,
    suites: KOTLIN_SUITE,
    fails: /\bknownBug\s*\{/,
    skip: /@Ignore\b/
  })
}

/**
 * The tests of one Swift file whose `///` doc comment carries `@canon` or
 * `@canon-cases`. A test whose body calls `withKnownIssue` is an expected
 * failure, and one whose `@Test` or `@Suite` takes `.disabled` or `.enabled`
 * is skipped.
 */
export function swiftTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[]
): TestFile {
  return nativeTests(source, file, readTable, {
    test: SWIFT_TEST,
    types: SWIFT_TYPE,
    suites: SWIFT_SUITE,
    fails: /\bwithKnownIssue\b/,
    skip: /\.(?:disabled|enabled)\b/
  })
}

/**
 * The tests of one vitest file whose JSDoc carries `@canon`: an `it` or `test`
 * call, `.fails` an expected failure, and `.skip`, `.skipIf`, `.runIf`,
 * `.todo` or `xit`, or a place in a `describe` marked so, skipped.
 */
export function webTests(source: string, file: string): TestFile {
  const matches = [...source.matchAll(WEB_TEST)]
  const off = [...source.matchAll(WEB_SKIPPED_SUITE)].flatMap((m) => {
    const body = bodyAfter(source, m.index + m[0].length)
    return body ? [body] : []
  })
  const tests: Test[] = []
  const skipped: string[] = []
  for (const m of matches) {
    const cites = citesIn(m[1]!)
    if (cites.length === 0) continue
    const modifiers = m[3]!.split('.')
    const title = m[5]!
    if (
      m[2]!.startsWith('x') ||
      modifiers.some((x) => /^(skip|skipIf|runIf|todo)$/.test(x)) ||
      off.some((b) => b.start < m.index && m.index < b.end)
    )
      skipped.push(title)
    else
      tests.push({ title, at: file, cites, fails: modifiers.includes('fails') })
  }
  const claimed = matches.reduce((n, m) => n + tagsIn(m[1]!), 0)
  return { tests, skipped, stray: tagsIn(source) - claimed }
}

interface Grammar {
  test: RegExp
  types: RegExp
  /** A type's attributes, then its name. */
  suites: RegExp
  fails: RegExp
  skip: RegExp
}

function nativeTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[],
  grammar: Grammar
): TestFile {
  const matches = [...source.matchAll(grammar.test)]
  const off = new Set(
    [...source.matchAll(grammar.suites)]
      .filter((m) => grammar.skip.test(m[1]!))
      .map((m) => m[2]!)
  )
  const tests: Test[] = []
  const skipped: string[] = []
  for (const match of matches) {
    const [, doc = '', attributes = '', declared = ''] = match
    const name = declared.replace(/^`|`$/g, '')
    const at = match.index + match[0].lastIndexOf(declared)
    const owner = ownerAt(source, at, grammar.types, file)
    const title = `${owner} › ${name}`
    const table = TABLE.exec(doc)?.[1]
    if (citesIn(doc).length === 0 && !table) continue
    if (grammar.skip.test(attributes) || off.has(owner)) {
      skipped.push(title)
      continue
    }
    const body = bodyAfter(source, match.index + match[0].length)
    const fails = grammar.fails.test(body?.code ?? '')
    if (citesIn(doc).length)
      tests.push({ title, at: file, cites: citesIn(doc), fails })
    for (const c of table ? readTable(table) : []) {
      if (c.canon === undefined) continue
      tests.push({
        title: `${title} › ${c.name}`,
        at: `${file} (${table})`,
        cites: [c.canon].flat(),
        fails: false
      })
    }
  }
  const claimed = matches.reduce((n, m) => n + tagsIn(m[1]!), 0)
  return { tests, skipped, stray: tagsIn(source) - claimed }
}

/** The type that holds the declaration at `offset`: the nearest one above it, indented less. */
function ownerAt(
  source: string,
  offset: number,
  types: RegExp,
  file: string
): string {
  const lineStart = source.lastIndexOf('\n', offset) + 1
  const indent = /^[ \t]*/.exec(source.slice(lineStart))![0].length
  let owner = file
  for (const m of source.slice(0, lineStart).matchAll(types)) {
    if (m[1]!.length < indent) owner = m[2]!
  }
  return owner
}

interface Body {
  start: number
  end: number
  /** The body's text, its comments left out. */
  code: string
}

/**
 * The body of the declaration that starts at `from`: from its first `{` to the
 * brace that closes it, past strings and comments. None when another
 * declaration starts before that `{`, as after an expression body.
 */
function bodyAfter(source: string, from: number): Body | undefined {
  const open = source.indexOf('{', from)
  if (
    open === -1 ||
    /\/\*\*|\/\/\/|@\w|\bfunc?\b/.test(source.slice(from, open))
  )
    return undefined
  let depth = 0
  let code = ''
  for (let i = open; i < source.length; i++) {
    const c = source[i]!
    if (c === '"' || c === "'") {
      const triple = source.startsWith(c.repeat(3), i)
      const quote = triple ? c.repeat(3) : c
      const start = i
      i += quote.length
      while (i < source.length && !source.startsWith(quote, i))
        i += source[i] === '\\' ? 2 : 1
      i += quote.length - 1
      code += source.slice(start, i + 1)
      continue
    }
    if (source.startsWith('//', i)) {
      i = source.indexOf('\n', i)
      if (i === -1) break
      code += '\n'
      continue
    }
    if (source.startsWith('/*', i)) {
      i = source.indexOf('*/', i + 2) + 1
      if (i === 0) break
      continue
    }
    code += c
    if (c === '{') depth++
    else if (c === '}' && --depth === 0)
      return { start: open, end: i + 1, code }
  }
  return { start: open, end: source.length, code }
}

const quote = (text: string) =>
  `'${text.replaceAll('\\', '\\\\').replaceAll("'", "\\'")}'`

/** The mirror of one platform's tests, as a vitest file that canon reads. */
export function mirror(platform: Native, tests: Test[]): string {
  const calls = tests.map(
    ({ title, at, cites, fails }) =>
      `/**\n * ${at}\n *\n${cites.map((c) => ` * @canon ${c}\n`).join('')} */\n` +
      `${platform}${fails ? '.fails' : ''}(${quote(title)}, () => {})\n`
  )
  return (
    `// Written by scripts/canon-platforms.ts from the tagged ${platform === 'android' ? 'Kotlin' : 'Swift'} tests; edits are overwritten.\n` +
    (tests.length ? `import { ${platform} } from './runners'\n` : '') +
    calls.map((c) => `\n${c}`).join('')
  )
}
