import { readUnits } from '@bigmistqke/canon/units'
import { PLATFORMS, type Platform } from './tests.ts'

export type Citations = Record<Platform, Set<string>>

/**
 * Where a leaf spec stands on one platform:
 * - `tested`: a test there cites the spec;
 * - `pinned`: the spec holds bugs named for the platform, and a test there cites each;
 * - `unpinned`: the spec holds such bugs, and a test there cites none or only some;
 * - `not-owed`: a `Platforms:` line, on the spec or above it, leaves the platform out;
 * - `untested`: its `Untested on:` line names the platform, and no test there cites it;
 * - `stale`: its `Untested on:` line names the platform, and a test there cites it;
 * - `owed`: none of these.
 */
export type Standing =
  | 'tested'
  | 'pinned'
  | 'unpinned'
  | 'not-owed'
  | 'untested'
  | 'stale'
  | 'owed'

const listLine = (own: string, label: string) =>
  new RegExp(`^${label}:[ \\t]*(.+)$`, 'm')
    .exec(own)?.[1]!
    .split(/[,\s]+/)
    .filter(Boolean)

/** Each leaf spec of the documents, and where it stands on each platform. */
export function coverage(
  documents: string[],
  citations: Citations
): Map<string, Record<Platform, Standing>> {
  return judge(documents, citations).leaves
}

/**
 * What the platform check reports: each platform a leaf is owed a test on,
 * each bug with no expected failure on its platform, each stale
 * `Untested on:` line, each name that is no platform, and each exception,
 * which the check does not support yet.
 */
export function findings(documents: string[], citations: Citations): string[] {
  return judge(documents, citations).findings
}

function judge(documents: string[], citations: Citations) {
  const units = documents.flatMap((d) => readUnits(d))
  const byId = new Map(units.map((u) => [u.id, u]))
  const children = new Map<string, string[]>()
  for (const u of units) {
    if (u.parent)
      children.set(u.parent, [...(children.get(u.parent) ?? []), u.id])
  }
  const kids = (id: string, kind: string) =>
    (children.get(id) ?? []).filter((c) => byId.get(c)?.kind === kind)
  const platformOf = (bug: string) =>
    PLATFORMS.find((p) => bug.endsWith(`-on-${p}`))
  const owed = (id: string): string[] => {
    const own = byId.get(id)
    const line = own && listLine(own.own, 'Platforms')
    if (line) return line
    return own?.parent ? owed(own.parent) : [...PLATFORMS]
  }
  const findings: string[] = []
  const leaves = new Map<string, Record<Platform, Standing>>()
  for (const unit of units) {
    if (unit.kind === 'exception') {
      findings.push(
        `${unit.id} is an exception, which scripts/canon-platforms.ts does not support yet`
      )
      continue
    }
    if (unit.kind === 'bug') {
      const platform = platformOf(unit.id)
      if (!platform)
        findings.push(
          `${unit.id} names no platform: end its stem in -on-<platform>`
        )
      else if (!citations[platform].has(unit.id))
        findings.push(
          `${unit.id} has no expected failure on ${platform} to pin it`
        )
      continue
    }
    if (unit.kind !== 'spec' || kids(unit.id, 'spec').length > 0) continue
    const platforms = owed(unit.id)
    const untested = listLine(unit.own, 'Untested on') ?? []
    for (const name of [...platforms, ...untested]) {
      if (!PLATFORMS.includes(name as Platform))
        findings.push(`${unit.id} names "${name}", which is no platform`)
    }
    const bugs = kids(unit.id, 'bug')
    const standing = {} as Record<Platform, Standing>
    for (const platform of PLATFORMS) {
      const cited = citations[platform]
      const broken = bugs.filter((b) => platformOf(b) === platform)
      standing[platform] = !platforms.includes(platform)
        ? 'not-owed'
        : broken.length > 0
          ? broken.every((b) => cited.has(b))
            ? 'pinned'
            : 'unpinned'
          : untested.includes(platform)
            ? cited.has(unit.id)
              ? 'stale'
              : 'untested'
            : cited.has(unit.id)
              ? 'tested'
              : 'owed'
      if (standing[platform] === 'owed')
        findings.push(`${unit.id} has no test on ${platform}`)
      if (standing[platform] === 'stale')
        findings.push(
          `${unit.id} has a test on ${platform}, which its "Untested on:" line names`
        )
    }
    leaves.set(unit.id, standing)
  }
  return { leaves, findings }
}
