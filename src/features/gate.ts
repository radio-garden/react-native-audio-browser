import type { Track } from '../types'
import type { SearchParams } from '../types/browser'
import { nativeBrowser } from '../native'
import { LazyNativeEmitter } from '../utils/LazyNativeEmitter'

// MARK: - Wire types (cross the Nitro bridge; native↔JS)

/** Discriminant for gate events. */
export type GateReason = 'browse' | 'search'

/**
 * Discriminant for native gate requests.
 * @internal
 */
export type NativeGateReason = GateReason | 'play'

/**
 * Flat wire struct for a gate request (crosses the Nitro bridge).
 * Use {@link GateRequest} in consumer-facing code; `gate.ts` converts between them.
 * @internal
 */
export type NativeGateRequest = {
  reason: NativeGateReason
  path?: string
  search?: SearchParams
  tracks?: Track[]
}

/**
 * Wire form of a resolver result (native awaits this from JS).
 * @internal
 */
export type GateDecision = { gated: boolean; gate?: Gate }

/**
 * Fired once per gated serve (each time the gate chrome is rendered for a
 * request). This is **not** once per user action: on car surfaces a single
 * action can serve the gate for several requests at once — e.g. building the
 * tab bar resolves and serves each gated tab, firing one event per gated tab.
 * There is no library-side dedup; debounce on the consumer side (e.g. record a
 * gate-hit at most once per session).
 */
export type GateEvent = { reason: GateReason }

// MARK: - Public types (consumer-facing)

/**
 * A gate's chrome (title and optional message).
 *
 * While the gate is up, a gated browse or search on CarPlay or Android Auto
 * shows this page instead of the content, and a gated voice search (Siri on
 * iOS, Google Assistant on Android, including from the phone) is refused.
 * Without a resolver, playback and the queue are unaffected; a resolver can
 * also refuse what a Siri request plays.
 *
 * - **CarPlay**: plain centered message page. Now Playing keeps its transport
 *   controls but hides the `carPlayNowPlayingButtons`.
 * - **Android Auto**: one non-playable list tile, with the title as its main
 *   line and the message as its subtitle.
 */
export type Gate = {
  /** Headline shown on the gate page. */
  title: string
  /**
   * The explanatory copy under the title: the centered message body on
   * CarPlay, the tile subtitle on Android Auto. Newlines become spaces on both.
   */
  message?: string
}

/**
 * The gate chrome crosses the bridge as-is; this alias marks the wire side.
 * @internal
 */
export type NativeGate = Gate

/**
 * Describes the request being decided by a {@link GateResolver}.
 * Discriminated by `kind`: `'browse'` for content navigation, `'search'` for
 * voice/manual search queries, `'play'` for the tracks a voice request is
 * about to play.
 *
 * A `'play'` request is asked only of a resolver: a gate without one never
 * refuses it. It is never served as gate chrome and never fires
 * {@link onGate}; a gated one is refused silently.
 *
 * @platform ios `'play'` is asked by Siri only: before a resume plays the
 * current or persisted track, and before a voice search's results replace the
 * queue. Android does not ask it yet.
 */
export type GateRequest =
  | { kind: 'browse'; path: string }
  | { kind: 'search'; params: SearchParams }
  | { kind: 'play'; tracks: Track[] }

/**
 * Decides per request whether to gate.
 * - Return a {@link Gate} to gate with specific chrome for this request.
 * - Return `true` to gate using the default chrome (or the built-in fallback).
 * - Return `false` to allow the request through.
 * - If the resolver throws, the request is gated (fails closed): only `false`
 *   lets a request through.
 */
export type GateResolver = (request: GateRequest) => Gate | boolean

/**
 * A resolver per request kind, each called with requests of its own kind and
 * answering as a {@link GateResolver} does. Only the kinds given are asked of
 * JS. A request of a kind left out is decided natively, as by a gate without a
 * resolver, and never crosses to JS: a browse or search is gated with the
 * default chrome, and a play is allowed.
 */
export type GateResolvers = {
  [K in GateRequest['kind']]?: (
    request: Extract<GateRequest, { kind: K }>
  ) => Gate | boolean
}

// MARK: - Internal state

/**
 * What native answers a kind it does not ask JS about, and what JS answers a
 * request of a kind with no resolver: one in flight across a later setGate or
 * clearGate. A gate blocks finding, never hearing, so only play is allowed.
 */
const UNASKED: Record<NativeGateReason, boolean> = {
  browse: true,
  search: true,
  play: false
}

const ALL_KINDS = Object.keys(UNASKED) as NativeGateReason[]

let resolvers: GateResolvers = {}

function decide(req: NativeGateRequest): Gate | boolean | undefined {
  switch (req.reason) {
    case 'browse':
      return resolvers.browse
        ? resolvers.browse({ kind: 'browse', path: req.path ?? '' })
        : UNASKED.browse
    case 'search':
      // req.search is always present on a well-formed search request — the
      // native wire contract guarantees it for reason:'search'. Assert the
      // native contract with `!` so we never hand consumer code a SearchParams
      // with its required `query` field missing.
      return resolvers.search
        ? resolvers.search({ kind: 'search', params: req.search! })
        : UNASKED.search
    case 'play':
      return resolvers.play
        ? resolvers.play({ kind: 'play', tracks: req.tracks ?? [] })
        : UNASKED.play
  }
}

// Native awaits this per request at a serve site. Only `false` allows: a
// resolver's `undefined` (plain JS, a forgotten else) gates.
nativeBrowser.resolveGate = async (
  req: NativeGateRequest
): Promise<GateDecision> => {
  const result = decide(req)
  if (result === false) return { gated: false }
  if (result === true || result == null) return { gated: true }
  return { gated: true, gate: result }
}

// MARK: - Public API

/**
 * Raises the gate with default chrome, optionally with a per-request resolver:
 * a {@link GateResolver} for every request kind, or {@link GateResolvers} for
 * only the kinds it names, so the others never cross to JS: a browse or search
 * of another kind is gated with this chrome, and a play is allowed.
 * Calling it again while a gate is already up updates the chrome in place,
 * keeping the current tab. Note this is **not** fully navigation-preserving: on
 * some surfaces (CarPlay) any gate change pops pushed navigation back to root,
 * so a page the user had drilled into is reset to the tab root. Set the gate
 * before the car connects and it'll be there the moment it does.
 *
 * @platform ios android
 * A no-op on web, which has no CarPlay or Android Auto surfaces for the gate to
 * cover. Nothing is lost: the gate never covered in-app browse UI on any
 * platform — that stays yours to gate.
 */
export function setGate(
  gate: Gate,
  resolve?: GateResolver | GateResolvers
): void
/**
 * Raises the gate with a resolver only (no default chrome), asked about every
 * request kind. It must return a {@link Gate} or `true` for gated requests;
 * native uses the built-in fallback chrome when `true` and no default is set.
 * A {@link GateResolvers} map needs the default chrome, so it takes the first
 * form.
 *
 * @platform ios android
 * A no-op on web — the resolver is never consulted there.
 */
export function setGate(resolve: GateResolver): void
export function setGate(
  a: Gate | GateResolver,
  b?: GateResolver | GateResolvers
): void {
  const [gate, resolve] = typeof a === 'function' ? [undefined, a] : [a, b]
  resolvers =
    typeof resolve === 'function'
      ? { browse: resolve, search: resolve, play: resolve }
      : { ...resolve }
  nativeBrowser.setGate(
    gate,
    ALL_KINDS.filter((kind) => resolvers[kind])
  )
}

/**
 * Drops the gate — the real content comes back. Android Auto keeps the current
 * tab; CarPlay rebuilds its tab bar on the first tab.
 *
 * @platform ios android
 * A no-op on web, where no gate was ever raised.
 */
export function clearGate(): void {
  resolvers = {}
  nativeBrowser.clearGate()
}

/**
 * Subscribes to gate events (fired when a request is gated).
 *
 * @platform ios android
 * Never fires on web — there are no gated serves to report.
 *
 * @returns An emitter — subscribe with `addListener(callback)`, which returns a cleanup function
 */
export const onGate = LazyNativeEmitter.emitterize<GateEvent>(
  (cb) => (nativeBrowser.onGate = cb)
)
