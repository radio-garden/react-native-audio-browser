#!/usr/bin/env node
import { readUnits } from '@bigmistqke/canon/units'
/**
 * Brings the Kotlin and Swift tests to the canon checker, and holds every leaf
 * spec of CANON.md to a test on each platform.
 *
 * The checker reads only TypeScript, so this writes `canon/platforms/android.test.ts`
 * and `canon/platforms/ios.test.ts`: one call per native test whose doc comment
 * carries `@canon`, for `canon check` to judge. It then reports each leaf spec,
 * in any of the documents `package.json` lists, that a platform has no test for.
 * A spec is excused on a platform when it holds a bug or an exception for it
 * (its stem ends in `-on-<platform>`), when its `Platforms:` line leaves the
 * platform out, or when its `Untested on:` line names it. It also reports each
 * document over 1000 lines, and each `@canon` tag in a native file that sits on
 * no test it can read.
 *
 * Usage: `node scripts/canon-platforms.ts [--check]`. Without `--check` it
 * rewrites the mirror; with it, it fails when the mirror is stale. Either way
 * it exits 1 on a platform gap.
 */
import { readdirSync, readFileSync, realpathSync, writeFileSync } from 'node:fs'
import { join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'

export const PLATFORMS = ['android', 'ios', 'web'] as const
export type Platform = (typeof PLATFORMS)[number]
export type Native = Exclude<Platform, 'web'>

export interface NativeTest {
  title: string
  /** The test's file, and for a case of a table, the table it reads. */
  at: string
  cites: string[]
  fails: boolean
}

export interface TableCase {
  name: string
  canon?: string | string[]
}

const CITE = /@canon\s+([\w-]+)/g
const TABLE = /@canon-cases\s+(\S+)/

/** An attribute's arguments, nested up to three parentheses deep. */
const ARGS = String.raw`\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\)`

/** `@Test` among other annotations named by `name`, then the declaration `declaration` matches. */
const around = (name: string, declaration: string) =>
  String.raw`(?:@${name}(?:${ARGS})?\s*)*?@Test\b(?:${ARGS})?\s*(?:@${name}(?:${ARGS})?\s*)*${declaration}`

const citesIn = (doc: string) => [...doc.matchAll(CITE)].map((m) => m[1]!)

export interface NativeFile {
  tests: NativeTest[]
  /** `@canon` and `@canon-cases` tags outside the doc comment of a test the pattern matched. */
  stray: number
}

const KOTLIN_TEST = new RegExp(
  String.raw`\/\*\*((?:(?!\*\/)[\s\S])*)\*\/\s*${around('[\\w.]+', String.raw`(?:(?:internal|private|public|suspend)\s+)*fun\s+(\x60[^\x60]+\x60|\w+)`)}`,
  'g'
)
const KOTLIN_TYPE = /^([ \t]*)(?:[\w ]+ )?(?:class|object)\s+(\w+)/gm

const SWIFT_TEST = new RegExp(
  String.raw`((?:^[ \t]*\/\/\/.*\n)+)\s*${around('\\w+', String.raw`(?:(?:private|fileprivate|internal|public|static|nonisolated|mutating)\s+)*func\s+(\w+)`)}`,
  'gm'
)
const SWIFT_TYPE =
  /^([ \t]*)(?:[\w ]+ )?(?:struct|class|enum|extension)\s+(\w+)/gm

/**
 * The tests of one Kotlin file whose KDoc carries `@canon` or `@canon-cases`.
 * A test whose body calls `knownBug {` is an expected failure.
 */
export function kotlinTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[]
): NativeFile {
  return testsOf(
    source,
    file,
    KOTLIN_TEST,
    KOTLIN_TYPE,
    /\bknownBug\s*\{/,
    readTable
  )
}

/**
 * The tests of one Swift file whose `///` doc comment carries `@canon` or
 * `@canon-cases`. A test whose body calls `withKnownIssue` is an expected
 * failure.
 */
export function swiftTests(
  source: string,
  file: string,
  readTable: (path: string) => TableCase[]
): NativeFile {
  return testsOf(
    source,
    file,
    SWIFT_TEST,
    SWIFT_TYPE,
    /\bwithKnownIssue\b/,
    readTable
  )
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

function testsOf(
  source: string,
  file: string,
  test: RegExp,
  types: RegExp,
  failure: RegExp,
  readTable: (path: string) => TableCase[]
): NativeFile {
  const matches = [...source.matchAll(test)]
  const tests = matches.flatMap((match) => {
    const doc = match[1]!
    const name = match[2]!.replace(/^`|`$/g, '')
    const start = match.index
    const end = start + match[0].length
    const owner = ownerAt(
      source,
      start + match[0].lastIndexOf(match[2]!),
      types,
      file
    )
    const next = source.indexOf('@Test', end)
    const body = source.slice(end, next === -1 ? source.length : next)
    const fails = failure.test(body)
    const own: NativeTest[] = citesIn(doc).length
      ? [{ title: `${owner} › ${name}`, at: file, cites: citesIn(doc), fails }]
      : []
    const table = TABLE.exec(doc)?.[1]
    const cases = table
      ? readTable(table).flatMap((c) =>
          c.canon === undefined
            ? []
            : [
                {
                  title: `${owner} › ${name} › ${c.name}`,
                  at: `${file} (${table})`,
                  cites: [c.canon].flat(),
                  fails: false
                }
              ]
        )
      : []
    return [...own, ...cases]
  })
  const tags = (text: string) =>
    [...text.matchAll(/@canon(?:-cases)?\b/g)].length
  const claimed = matches.reduce((n, m) => n + tags(m[1]!), 0)
  return { tests, stray: tags(source) - claimed }
}

const quote = (text: string) =>
  `'${text.replaceAll('\\', '\\\\').replaceAll("'", "\\'")}'`

export function mirror(platform: Native, tests: NativeTest[]): string {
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

export type Citations = Record<Platform, Set<string>>

const listLine = (own: string, label: string) =>
  new RegExp(`^${label}:\\s*(.+)$`, 'm')
    .exec(own)?.[1]!
    .split(/[,\s]+/)
    .filter(Boolean)

export const MAX_LINES = 1000

/**
 * Each leaf spec that a platform owes a test and has none, across the
 * documents: as `spec-x has no test on web`. A test of a bug inside the spec
 * counts on the bug's own platform. An exception owes a test on its platform.
 * An `Untested on:` line that names a platform with a test is a finding too.
 */
export function gaps(documents: string[], citations: Citations): string[] {
  const units = documents.flatMap((d) => readUnits(d))
  const byId = new Map(units.map((u) => [u.id, u]))
  const children = new Map<string, string[]>()
  for (const u of units) {
    if (u.parent)
      children.set(u.parent, [...(children.get(u.parent) ?? []), u.id])
  }
  const claims = (id: string) =>
    (children.get(id) ?? []).filter((c) => /^(spec|exception)-/.test(c))
  const platformsOf = (id: string): string[] => {
    const own = byId.get(id)
    const line = own && listLine(own.own, 'Platforms')
    if (line) return line
    return own?.parent ? platformsOf(own.parent) : [...PLATFORMS]
  }
  const onPlatform = (id: string, platform: string) =>
    id.endsWith(`-on-${platform}`)
  const findings: string[] = []
  for (const unit of units) {
    if (unit.kind === 'exception') {
      const platform = PLATFORMS.find((p) => onPlatform(unit.id, p))
      if (platform && !citations[platform].has(unit.id))
        findings.push(`${unit.id} has no test on ${platform}`)
      continue
    }
    if (unit.kind !== 'spec' || claims(unit.id).length > 0) continue
    const nested = children.get(unit.id) ?? []
    const siblings = unit.parent ? (children.get(unit.parent) ?? []) : []
    const untested = listLine(unit.own, 'Untested on') ?? []
    for (const platform of platformsOf(unit.id)) {
      if (!PLATFORMS.includes(platform as Platform)) {
        findings.push(`${unit.id} names "${platform}", which is no platform`)
        continue
      }
      const cited = citations[platform as Platform]
      const broken = nested.filter((n) => onPlatform(n, platform))
      const tested = cited.has(unit.id) || broken.some((n) => cited.has(n))
      const excused =
        broken.length > 0 ||
        siblings.some(
          (s) => s.startsWith('exception-') && onPlatform(s, platform)
        )
      if (untested.includes(platform)) {
        if (tested)
          findings.push(
            `${unit.id} has a test on ${platform}, which its "Untested on:" line names`
          )
      } else if (!tested && !excused) {
        findings.push(`${unit.id} has no test on ${platform}`)
      }
    }
  }
  return findings
}

function filesUnder(dir: string, pattern: RegExp): string[] {
  let entries
  try {
    entries = readdirSync(dir, { withFileTypes: true })
  } catch {
    return []
  }
  return entries.flatMap((e) => {
    const path = join(dir, e.name)
    if (e.isDirectory())
      return e.name === 'node_modules' ? [] : filesUnder(path, pattern)
    return pattern.test(e.name) ? [path] : []
  })
}

function main(root: string, check: boolean): number {
  const rel = (path: string) => relative(root, path)
  const readTable = (path: string) =>
    (
      JSON.parse(readFileSync(join(root, path), 'utf8')) as {
        cases: TableCase[]
      }
    ).cases
  const files: Record<Native, [string, NativeFile][]> = {
    android: ['android/src/test', 'android/src/testCast']
      .flatMap((d) => filesUnder(join(root, d), /\.kt$/))
      .sort()
      .map((f) => [
        rel(f),
        kotlinTests(readFileSync(f, 'utf8'), rel(f), readTable)
      ]),
    ios: filesUnder(join(root, 'ios/Tests'), /\.swift$/)
      .sort()
      .map((f) => [
        rel(f),
        swiftTests(readFileSync(f, 'utf8'), rel(f), readTable)
      ])
  }
  const native: Record<Native, NativeTest[]> = {
    android: files.android.flatMap(([, f]) => f.tests),
    ios: files.ios.flatMap(([, f]) => f.tests)
  }
  const strays = [...files.android, ...files.ios]
    .filter(([, f]) => f.stray > 0)
    .map(
      ([path, f]) =>
        `${path}: ${f.stray} @canon tag(s) on no test this script reads; put the doc comment right above the test's annotations`
    )
  let stale = 0
  for (const platform of ['android', 'ios'] as const) {
    const path = join(root, 'canon', 'platforms', `${platform}.test.ts`)
    const text = mirror(platform, native[platform])
    let current = ''
    try {
      current = readFileSync(path, 'utf8')
    } catch {}
    if (current === text) continue
    if (check) {
      console.error(
        `${rel(path)} is stale: run node scripts/canon-platforms.ts`
      )
      stale++
    } else {
      writeFileSync(path, text)
      console.log(`wrote ${rel(path)}`)
    }
  }
  const web = new Set(
    filesUnder(join(root, 'src'), /\.(test|spec)\.tsx?$/).flatMap((f) =>
      citesIn(readFileSync(f, 'utf8'))
    )
  )
  const cited = (tests: NativeTest[]) => new Set(tests.flatMap((t) => t.cites))
  const { canon } = JSON.parse(
    readFileSync(join(root, 'package.json'), 'utf8')
  ) as {
    canon: { documents: string[] }
  }
  const documents = canon.documents.map(
    (d) => [d, readFileSync(join(root, d), 'utf8')] as const
  )
  const long = documents
    .filter(([, text]) => text.trimEnd().split('\n').length > MAX_LINES)
    .map(([d]) => `${d} is over ${MAX_LINES} lines: split it along its specs`)
  const findings = [
    ...strays,
    ...long,
    ...gaps(
      documents.map(([, text]) => text),
      {
        android: cited(native.android),
        ios: cited(native.ios),
        web
      }
    )
  ]
  for (const f of findings) console.error(f)
  return stale + findings.length > 0 ? 1 : 0
}

if (realpathSync(process.argv[1]!) === fileURLToPath(import.meta.url)) {
  const root = join(fileURLToPath(import.meta.url), '..', '..')
  process.exitCode = main(root, process.argv.includes('--check'))
}
