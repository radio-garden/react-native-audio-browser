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
  /** The runners the case is limited to; every runner when absent. */
  platforms?: string[]
}

type Language = 'kotlin' | 'swift' | 'ts'

const CITE = /@canon\s+([\w-]+)/g
const TABLE = /@canon-cases\s+(\S+)/
const TAG = /@canon(?:-cases)?\b/g

/** An attribute's arguments, nested up to three parentheses deep. */
const ARGS = String.raw`\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\)`

const citesIn = (doc: string) => [...doc.matchAll(CITE)].map((m) => m[1]!)
const tagsIn = (text: string) => [...text.matchAll(TAG)].length

/** Attributes named by `name` on lines of their own, then on the declaration's own line. */
const attributes = (name: string) =>
  String.raw`(?<attrs>(?:[ \t]*@${name}(?:${ARGS})?[ \t]*\n)*)^[ \t]*(?<inline>(?:@${name}(?:${ARGS})?[ \t]+)*)`

/**
 * A doc comment `doc` with any attributes above it, then `@Test` among other
 * attributes, then the declaration `declaration` matches, naming the test.
 */
const testPattern = (name: string, doc: string, declaration: string) =>
  new RegExp(
    String.raw`(?<before>(?:[ \t]*@${name}(?:${ARGS})?\s*)*)${doc}\s*(?<attrs>(?:@${name}(?:${ARGS})?\s*)*?@Test\b(?:${ARGS})?\s*(?:@${name}(?:${ARGS})?\s*)*)${declaration}`,
    'gm'
  )

interface Grammar {
  language: Language
  platform: Platform
  test: RegExp
  /** A type declaration: its attributes, then its name. */
  type: RegExp
  fails: RegExp
  skip: RegExp
}

const KOTLIN: Grammar = {
  language: 'kotlin',
  platform: 'android',
  test: testPattern(
    '[\\w.]+',
    String.raw`\/\*\*(?<doc>(?:(?!\*\/)[\s\S])*)\*\/`,
    String.raw`(?:(?:internal|private|public|suspend)\s+)*fun\s+(?<name>\x60[^\x60]+\x60|\w+)`
  ),
  type: new RegExp(
    String.raw`${attributes('[\\w.]+')}(?:\w+[ \t]+)*(?:class|object)[ \t]+(?<name>\w+)`,
    'gm'
  ),
  fails: /\bknownBug\s*\{/,
  skip: /@Ignore\b/
}

const SWIFT: Grammar = {
  language: 'swift',
  platform: 'ios',
  test: testPattern(
    '\\w+',
    String.raw`(?<doc>(?:^[ \t]*\/\/\/.*\n)+)`,
    String.raw`(?:(?:private|fileprivate|internal|public|static|nonisolated|mutating)\s+)*func\s+(?<name>\w+)`
  ),
  type: new RegExp(
    String.raw`${attributes('\\w+')}(?:\w+[ \t]+)*(?:struct|class|enum|extension|actor)[ \t]+(?!func\b|var\b|let\b)(?<name>\w+)`,
    'gm'
  ),
  fails: /\bwithKnownIssue\b(?!\s*\([^)]*\bisIntermittent:\s*true)/,
  skip: /\.(?:disabled|enabled)\b/
}

const WEB_SKIPPED_SUITE = new RegExp(
  String.raw`\b(?:xdescribe|describe(?:\.\w+)*\.(?:skip|skipIf|runIf|todo))(?:${ARGS})?\(\s*(['"\x60])(?:\\.|(?!\1)[^\\])*\1`,
  'g'
)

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
  return nativeTests(source, file, readTable, KOTLIN)
}

/**
 * The tests of one Swift file whose `///` doc comment carries `@canon` or
 * `@canon-cases`. A test whose body calls `withKnownIssue`, other than as
 * intermittent, is an expected failure, and one whose `@Test` or a `@Suite`
 * around it takes `.disabled` or `.enabled` is skipped.
 */
export function swiftTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[]
): TestFile {
  return nativeTests(source, file, readTable, SWIFT)
}

/**
 * One test for each case of `table` that names its specs in `canon` and runs
 * on `platform`. A case whose `platforms` leaves the platform out proves
 * nothing there.
 */
function tableTests(
  cases: TableCase[],
  table: string,
  title: string,
  file: string,
  platform: Platform
): Test[] {
  return cases.flatMap((c) =>
    c.canon === undefined ||
    (c.platforms !== undefined && !c.platforms.includes(platform))
      ? []
      : [
          {
            title: `${title} › ${c.name}`,
            at: `${file} (${table})`,
            cites: [c.canon].flat(),
            fails: false
          }
        ]
  )
}

/**
 * The tests of one vitest file whose JSDoc carries `@canon` or
 * `@canon-cases`: an `it` or `test` call, `.fails` an expected failure, and
 * `.skip`, `.skipIf`, `.runIf`, `.todo` or `xit`, or a place in a `describe`
 * marked so, skipped.
 */
export function webTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[] = () => []
): TestFile {
  const matches = [...source.matchAll(WEB_TEST)]
  const off = [...source.matchAll(WEB_SKIPPED_SUITE)].flatMap((m) => {
    const body = bodyAfter(source, m.index + m[0].length, 'ts')
    return body ? [body] : []
  })
  const tests: Test[] = []
  const skipped: string[] = []
  for (const m of matches) {
    const cites = citesIn(m[1]!)
    const table = TABLE.exec(m[1]!)?.[1]
    if (cites.length === 0 && !table) continue
    const modifiers = m[3]!.split('.')
    const title = m[5]!
    if (
      m[2]!.startsWith('x') ||
      modifiers.some((x) => /^(skip|skipIf|runIf|todo)$/.test(x)) ||
      off.some((b) => b.start < m.index && m.index < b.end)
    )
      skipped.push(title)
    else {
      if (cites.length)
        tests.push({
          title,
          at: file,
          cites,
          fails: modifiers.includes('fails')
        })
      if (table)
        tests.push(...tableTests(readTable(table), table, title, file, 'web'))
    }
  }
  const claimed = matches.reduce((n, m) => n + tagsIn(m[1]!), 0)
  return { tests, skipped, stray: tagsIn(source) - claimed }
}

interface Type {
  name: string
  start: number
  end: number
  skipped: boolean
}

function nativeTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[],
  grammar: Grammar
): TestFile {
  const types: Type[] = [...source.matchAll(grammar.type)].flatMap((m) => {
    const body = bodyAfter(source, m.index + m[0].length, grammar.language)
    const { attrs = '', inline = '', name = '' } = m.groups!
    return body
      ? [{ name, ...body, skipped: grammar.skip.test(attrs + inline) }]
      : []
  })
  const matches = [...source.matchAll(grammar.test)]
  const tests: Test[] = []
  const skipped: string[] = []
  for (const match of matches) {
    const { before = '', doc = '', attrs = '', name = '' } = match.groups!
    const at = match.index + match[0].length
    const around = types.filter((t) => t.start < at && at < t.end)
    const owner = around.reduce<Type | undefined>(
      (inner, t) => (!inner || t.start > inner.start ? t : inner),
      undefined
    )
    const title = `${owner?.name ?? file} › ${name.replace(/^`|`$/g, '')}`
    const table = TABLE.exec(doc)?.[1]
    if (citesIn(doc).length === 0 && !table) continue
    if (grammar.skip.test(before + attrs) || around.some((t) => t.skipped)) {
      skipped.push(title)
      continue
    }
    const body = bodyAfter(source, at, grammar.language)
    const fails = grammar.fails.test(body?.code ?? '')
    if (citesIn(doc).length)
      tests.push({ title, at: file, cites: citesIn(doc), fails })
    if (table)
      tests.push(
        ...tableTests(readTable(table), table, title, file, grammar.platform)
      )
  }
  const claimed = matches.reduce((n, m) => n + tagsIn(m.groups!.doc!), 0)
  return { tests, skipped, stray: tagsIn(source) - claimed }
}

interface Body {
  start: number
  end: number
  /** The body's text, its comments left out. */
  code: string
}

/**
 * The body of the declaration that starts at `from`: from its first `{` to the
 * brace that closes it, past literals and comments. None when another
 * declaration starts before that `{`, as after an expression body.
 */
function bodyAfter(
  source: string,
  from: number,
  language: Language
): Body | undefined {
  const open = source.indexOf('{', from)
  if (
    open === -1 ||
    /\/\*\*|\/\/\/|@\w|\b(?:func?|class|object|struct|enum|extension|actor)\b/.test(
      source.slice(from, open)
    )
  )
    return undefined
  let depth = 0
  let code = ''
  for (let i = open; i < source.length; i++) {
    const end = literalEnd(source, i, language)
    if (end !== -1) {
      code += source.slice(i, end + 1)
      i = end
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
    const c = source[i]!
    code += c
    if (c === '{') depth++
    else if (c === '}' && --depth === 0)
      return { start: open, end: i + 1, code }
  }
  return { start: open, end: source.length, code }
}

/**
 * Where the literal that starts at `i` ends, its last character: a string,
 * raw or with templates, a character, or a Kotlin backtick name. -1 when
 * none starts there.
 */
function literalEnd(source: string, i: number, language: Language): number {
  const c = source[i]
  if (c === '`' && language === 'kotlin') return source.indexOf('`', i + 1)
  if (c === "'") return quotedEnd(source, i, "'", language, false)
  const hashes =
    language === 'swift'
      ? (/^#*(?=")/.exec(source.slice(i, i + 8))?.[0].length ?? 0)
      : 0
  if (source[i + hashes] !== '"' && !(c === '`' && language === 'ts')) return -1
  const quote = source.startsWith('"""', i + hashes)
    ? '"""'
    : source[i + hashes]!
  const raw = hashes > 0 || (language === 'kotlin' && quote === '"""')
  return quotedEnd(
    source,
    i + hashes,
    quote + '#'.repeat(hashes),
    language,
    raw
  )
}

/** The last character of the string whose opening quote is at `start`, and which `close` ends. */
function quotedEnd(
  source: string,
  start: number,
  close: string,
  language: Language,
  raw: boolean
): number {
  const hashes = close.length - close.replace(/#+$/, '').length
  const escape = '\\' + '#'.repeat(hashes)
  let k = start + close.length - hashes
  while (k < source.length) {
    if (source.startsWith(close, k)) return k + close.length - 1
    if (language === 'swift' && source.startsWith(escape + '(', k))
      k = nestedEnd(source, k + escape.length + 1, '(', ')', language)
    else if (
      language !== 'swift' &&
      close !== "'" &&
      source.startsWith('${', k)
    )
      k = nestedEnd(source, k + 2, '{', '}', language)
    else if (!raw && source[k] === '\\') k += 2
    else k++
  }
  return source.length - 1
}

/** Just past the `close` that ends the code of a template, which starts at `k`. */
function nestedEnd(
  source: string,
  k: number,
  open: string,
  close: string,
  language: Language
): number {
  let depth = 1
  while (k < source.length) {
    const end = literalEnd(source, k, language)
    if (end !== -1) k = end + 1
    else if (source[k] === open) {
      depth++
      k++
    } else if (source[k] === close && --depth === 0) return k + 1
    else k++
  }
  return k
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
