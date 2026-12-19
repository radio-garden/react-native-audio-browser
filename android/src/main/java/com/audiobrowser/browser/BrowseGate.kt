package com.audiobrowser.browser

import com.audiobrowser.util.awaitNestedOrTimeout
import com.margelo.nitro.audiobrowser.Gate
import com.margelo.nitro.audiobrowser.GateDecision
import com.margelo.nitro.audiobrowser.NativeGateReason
import com.margelo.nitro.audiobrowser.NativeGateRequest
import com.margelo.nitro.core.Promise
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** [chrome] is non-null whenever [gated] is true: the serve sites force-unwrap it. */
data class GateOutcome(val gated: Boolean, val chrome: Gate?)

/** The browse gate: whether one is up, its default chrome, and the request kinds JS decides. */
class BrowseGate {
  // One reference, so [decide] reads both fields at once: separate volatiles could tear against
  // [clear] into an active gate with no chrome. Written on the JS thread, read on the Media3
  // application thread.
  private class State(val chrome: Gate?, val resolves: Set<NativeGateReason>)

  @Volatile private var state: State? = null

  /** Raises the gate with the default [chrome]; only a request of a kind in [resolves] asks JS. */
  fun set(chrome: Gate?, resolves: Set<NativeGateReason>) {
    state = State(chrome, resolves)
  }

  /** Lowers the gate; false when none was up. */
  fun clear(): Boolean {
    if (state == null) return false
    state = null
    return true
  }

  /**
   * Whether [request] is gated, and with which chrome. No gate allows; a browse or search of a kind
   * the gate does not resolve gates with the default chrome, and such a play is allowed, neither
   * calling [resolve]. A resolver that throws, rejects or times out fails closed, gating rather
   * than serving content; only a successful `gated: false` allows. Chrome falls back from the
   * resolver's to the default to [BUILT_IN]. A caller cancelled while it waits gets the
   * cancellation.
   */
  suspend fun decide(
    request: NativeGateRequest,
    resolve: (NativeGateRequest) -> Promise<Promise<GateDecision>>,
  ): GateOutcome {
    val s = state ?: return GateOutcome(false, null)
    val default = s.chrome ?: BUILT_IN
    if (request.reason !in s.resolves) {
      // A gate blocks finding, never hearing: only a resolver refuses a play.
      return if (request.reason == NativeGateReason.PLAY) GateOutcome(false, null)
      else GateOutcome(true, default)
    }
    val result = runCatching { resolve(request).awaitNestedOrTimeout() }
    currentCoroutineContext().ensureActive()
    val decision = result.getOrNull() ?: return GateOutcome(true, default)
    if (!decision.gated) return GateOutcome(false, null)
    return GateOutcome(true, decision.gate ?: default)
  }

  /**
   * The gate tile's chrome: the default, or null with no gate. Never asks JS: the tile's sentinel
   * path does not name the level it was served on.
   */
  fun tileChrome(): Gate? = state?.let { it.chrome ?: BUILT_IN }

  companion object {
    val BUILT_IN = Gate("Unavailable", null)
  }
}
