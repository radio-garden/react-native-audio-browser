#!/usr/bin/env node
/**
 * Brings the Kotlin and Swift tests to the canon checker, and holds every leaf
 * spec of the canon to a test on each platform.
 *
 * The checker reads only TypeScript, so this writes `canon/platforms/android.test.ts`
 * and `canon/platforms/ios.test.ts`: one call per native test whose doc comment
 * carries `@canon`, for `canon check` to judge. `canon-platforms/coverage.ts`
 * says what each leaf spec owes on each platform. This also reports a tag on a
 * skipped test or on no test at all, and each canon document over 1000 lines.
 *
 * Usage: `node scripts/canon-platforms.ts [--check]`. Without `--check` it
 * rewrites the mirror; with it, it fails when the mirror is stale. Either way
 * it exits 1 on a finding.
 */
import { readdirSync, readFileSync, realpathSync, writeFileSync } from 'node:fs'
import { join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'
import { findings } from './canon-platforms/coverage.ts'
import {
  kotlinTests,
  mirror,
  swiftTests,
  webTests,
  type Platform,
  type TableCase,
  type TestFile
} from './canon-platforms/tests.ts'

const MAX_LINES = 1000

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
  const read = (path: string) => readFileSync(join(root, path), 'utf8')
  const readTable = (path: string) =>
    (JSON.parse(read(path)) as { cases: TableCase[] }).cases
  const list = (dirs: string[], pattern: RegExp) =>
    dirs
      .flatMap((d) => filesUnder(join(root, d), pattern))
      .map(rel)
      .sort()
  const files: Record<Platform, [string, TestFile][]> = {
    android: list(['android/src/test', 'android/src/testCast'], /\.kt$/).map(
      (f) => [f, kotlinTests(read(f), f, readTable)]
    ),
    ios: list(['ios/Tests'], /\.swift$/).map((f) => [
      f,
      swiftTests(read(f), f, readTable)
    ]),
    web: list(['src'], /\.(test|spec)\.tsx?$/).map((f) => [
      f,
      webTests(read(f), f, readTable)
    ])
  }
  const all = Object.values(files).flat()
  const out = [
    ...all
      .filter(([, f]) => f.stray > 0)
      .map(
        ([path, f]) =>
          `${path}: ${f.stray} @canon tag(s) on no test this script reads; put the doc comment right above the test`
      ),
    ...all.flatMap(([path, f]) =>
      f.skipped.map(
        (title) =>
          `${path}: "${title}" is skipped, so its @canon tag proves nothing`
      )
    )
  ]
  for (const platform of ['android', 'ios'] as const) {
    const path = join('canon', 'platforms', `${platform}.test.ts`)
    const text = mirror(
      platform,
      files[platform].flatMap(([, f]) => f.tests)
    )
    let current = ''
    try {
      current = read(path)
    } catch {}
    if (current === text) continue
    if (check) out.push(`${path} is stale: run node scripts/canon-platforms.ts`)
    else {
      writeFileSync(join(root, path), text)
      console.log(`wrote ${path}`)
    }
  }
  const { canon } = JSON.parse(read('package.json')) as {
    canon: { documents: string[] }
  }
  const documents = canon.documents.map((d) => [d, read(d)] as const)
  out.push(
    ...documents
      .filter(([, text]) => text.trimEnd().split('\n').length > MAX_LINES)
      .map(([d]) => `${d} is over ${MAX_LINES} lines: split it along its specs`)
  )
  const cited = (platform: Platform) =>
    new Set(files[platform].flatMap(([, f]) => f.tests.flatMap((t) => t.cites)))
  out.push(
    ...findings(
      documents.map(([, text]) => text),
      { android: cited('android'), ios: cited('ios'), web: cited('web') }
    )
  )
  for (const f of out) console.error(f)
  return out.length > 0 ? 1 : 0
}

if (realpathSync(process.argv[1]!) === fileURLToPath(import.meta.url)) {
  const root = join(fileURLToPath(import.meta.url), '..', '..')
  process.exitCode = main(root, process.argv.includes('--check'))
}
