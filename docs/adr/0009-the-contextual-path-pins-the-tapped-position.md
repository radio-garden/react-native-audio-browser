# The contextual path pins the tapped position

**Status:** accepted

Queue expansion scopes to the tapped section (ADR 0006), and sections are
located by track identity (ADR 0008). A page holding the same identity in
more than one place therefore made expansion guess which surface was tapped
([#94](https://github.com/radio-garden/react-native-audio-browser/issues/94)).

The guess had a fixed bias: an image row beat a flat-list duplicate, an
earlier `groupTitle` run beat a later one, and the first copy inside a
section beat the one actually tapped. The contextual path only encoded `parentPath + __trackId`, which cannot
distinguish copies.

The browse pipeline now stamps the child's page position into the
contextual path — `{parentPath}?__trackId={identity}&__index={position}`;
an image-row item carries its **row's** position — and resolution uses it
as a tie-breaker, never an identifier. Identity stays the check at every
step:

- The child at the stamped index still carries the tapped identity
  (directly, or in its image row) → that position pins the section and the
  exact copy.
- It doesn't (the list shifted) → fall back to the first section holding an
  enabled copy of the identity, else the first holding it at all — the
  pre-stamp behavior, preferring an enabled copy.
- The identity is gone from the page entirely → abort expansion,
  single-track fallback (unchanged from ADR 0006).

A stale index can therefore never select a different track — at worst a
different copy of the same one, which is exactly what the pre-stamp
behavior always did.

The staleness window is also narrow: at tap time the rendered rows and the
expansion resolve against the same cached page snapshot, so the stamp is
fresh where the duplicate bugs fire. Only resumption and voice-initiated playback re-resolve against a possibly
changed page.

Skip-in-place rides along. When the queue came from the same page, the
tapped row is matched by full contextual path first (which carries the
stamp). A duplicate-identity tap in another section therefore re-expands
and re-scopes instead of silently skipping inside the old section's queue.

The bare identity match remains for index-less paths (pre-stamp persisted
state), which degrade to the old behavior, once.

## Considered options

- **Stamp a section ordinal** — pins the section but not the copy within
  it; the item index gives both, and the section is derivable from it.
- **Abort expansion on a stale index** (this decision's first framing) —
  rejected: an index mismatch alone must not abort playback of a track
  that is still on the page. Aborting stays reserved for a vanished
  identity.
- **Structural sections ([#93](https://github.com/radio-garden/react-native-audio-browser/issues/93))**
  — would make section identity declared rather than derived, but doesn't
  pin the copy within a section. Complementary: if it lands, the stamp
  keeps doing the within-section work.

## Consequences

- The guide constraint "a src should appear in at most one section per
  page" is lifted — a tap resolves to the section it happened in. The old
  precedence order still governs index-less paths and stale stamps.
- If the page was reordered between stamping and resumption, "which copy's
  section was tapped" is unrecoverable — that information isn't in the
  new list; no stamping scheme fixes it. Resolution degrades to the
  first enabled identity match.
- _(Superseded for Android Auto by the ADR 0016 amendment below.)_ The car
  now-playing row indicator still matches by identity alone on CarPlay, so
  duplicate copies of the playing track all light up there. On Android,
  `TrackFactory.queueMediaId` keeps queue items on the bare `id` while
  `TrackFactory.browseMediaId` stamps playable browse rows with their
  contextual path (ADR 0016).
- _(Superseded for Android Auto by the ADR 0016 amendment below.)_ Previously,
  an Android Auto tap on an id-bearing duplicate round-tripped only the
  context-free stable mediaId through the track cache. Android browse rows now
  carry their contextual path, so Android Auto round-trips the exact stamp
  too, matching in-app taps, CarPlay, and id-less tracks.

_Amended by ADR 0010: with structural sections, `__index` is the flat
position over the page's flattened sections (children concatenated in
section order). Rail items carry their own positions, removing the
within-row residual described above (an image-row item sharing its row's
position)._

_The old image-row/run precedence survives only as the index-less fallback
(first section holding an enabled copy of the identity, else the first
holding it)._

_Amended by ADR 0015: a `'path'`-queued section's child is stamped against
the linked page without `__index`, and carries `__from` and `__fromIndex`,
the page it sits on and its position there. Its queue falls back to that
page's section._

_Amended: an index-stamped tap with no exact match still matches the playing
track by identity, since a page that reorders on play (a recency list) moves
it. A tap on the playing track's copy in another section therefore keeps the
current queue; every other stale stamp re-expands as above._

_Amended by ADR 0016: Android playable browse rows now carry their contextual
path as `mediaId` (while queue items keep the stable `id`), so duplicates
on Android Auto round-trip their exact stamp too._
