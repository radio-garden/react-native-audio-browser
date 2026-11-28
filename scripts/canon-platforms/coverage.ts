import { readUnits } from '@bigmistqke/canon/units'
import { PLATFORMS, type Platform } from './tests.ts'

export type Citations = Record<Platform, Set<string>>

/**
 * Where a leaf spec stands on one platform:
 * - `tested`: a test there cites the spec;
 * - `pinned`: the spec holds a bug named for the platform, and a test there cites the bug;
 * - `unpinned`: the spec holds such a bug, and no test there cites it;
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

const MESSAGES: Partial<
  Record<Standing, (spec: string, platform: Platform, bug?: string) => string>
> = {
  owed: (spec, platform) => `${spec} has no test on ${platform}`,
  unpinned: (_, platform, bug) =>
    `${bug} has no expected failure on ${platform} to pin it`,
  stale: (spec, platform) =>
    `${spec} has a test on ${platform}, which its "Untested on:" line names`
}

/** Each leaf spec of the documents, and where it stands on each platform. */
export function coverage(
  documents: string[],
  citations: Citations
): Map<string, Record<Platform, Standing>> {
  return new Map(
    [...judge(documents, citations).leaves].map(([id, leaf]) => [
      id,
      leaf.standing
    ])
  )
}

/**
 * What the platform check reports: each platform a leaf is owed a test or a
 * pin on, each stale `Untested on:` line, each name on a line that is no
 * platform, and each exception, which the check does not support yet.
 */
export function findings(documents: string[], citations: Citations): string[] {
  const { leaves, problems } = judge(documents, citations)
  const out = [...problems]
  for (const [id, leaf] of leaves) {
    for (const platform of PLATFORMS) {
      const message = MESSAGES[leaf.standing[platform]]
      if (message) out.push(message(id, platform, leaf.bugs[platform]))
    }
  }
  return out
}

interface Leaf {
  standing: Record<Platform, Standing>
  bugs: Partial<Record<Platform, string>>
}

function judge(documents: string[], citations: Citations) {
  const units = documents.flatMap((d) => readUnits(d))
  const byId = new Map(units.map((u) => [u.id, u]))
  const children = new Map<string, string[]>()
  for (const u of units) {
    if (u.parent)
      children.set(u.parent, [...(children.get(u.parent) ?? []), u.id])
  }
  const problems: string[] = []
  const owed = (id: string): string[] => {
    const own = byId.get(id)
    const line = own && listLine(own.own, 'Platforms')
    if (line) return line
    return own?.parent ? owed(own.parent) : [...PLATFORMS]
  }
  const leaves = new Map<string, Leaf>()
  for (const unit of units) {
    if (unit.kind === 'exception') {
      problems.push(
        `${unit.id} is an exception, which scripts/canon-platforms.ts does not support yet`
      )
      continue
    }
    const nested = children.get(unit.id) ?? []
    if (unit.kind !== 'spec' || nested.some((c) => c.startsWith('spec-')))
      continue
    const platforms = owed(unit.id)
    const untested = listLine(unit.own, 'Untested on') ?? []
    for (const name of [...platforms, ...untested]) {
      if (!PLATFORMS.includes(name as Platform))
        problems.push(`${unit.id} names "${name}", which is no platform`)
    }
    const leaf: Leaf = { standing: {} as Record<Platform, Standing>, bugs: {} }
    for (const platform of PLATFORMS) {
      const cited = citations[platform]
      const bug = nested.find(
        (n) => n.startsWith('bug-') && n.endsWith(`-on-${platform}`)
      )
      if (bug) leaf.bugs[platform] = bug
      leaf.standing[platform] = !platforms.includes(platform)
        ? 'not-owed'
        : bug
          ? cited.has(bug)
            ? 'pinned'
            : 'unpinned'
          : untested.includes(platform)
            ? cited.has(unit.id)
              ? 'stale'
              : 'untested'
            : cited.has(unit.id)
              ? 'tested'
              : 'owed'
    }
    leaves.set(unit.id, leaf)
  }
  return { leaves, problems }
}
