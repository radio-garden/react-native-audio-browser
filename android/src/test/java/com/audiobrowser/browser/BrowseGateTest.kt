package com.audiobrowser.browser

import com.audiobrowser.util.FALLBACK_TIMEOUT
import com.audiobrowser.util.JsPromise
import com.margelo.nitro.audiobrowser.Gate
import com.margelo.nitro.audiobrowser.GateDecision
import com.margelo.nitro.audiobrowser.NativeGateReason
import com.margelo.nitro.audiobrowser.NativeGateRequest
import com.margelo.nitro.core.Promise
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseGateTest {

  private fun raised(resolves: Set<NativeGateReason> = NativeGateReason.entries.toSet()) =
    BrowseGate().apply { set(Gate("Gated", null), resolves) }

  private fun answering(decision: GateDecision): Promise<Promise<GateDecision>> =
    JsPromise<Promise<GateDecision>>()
      .apply { resolve(JsPromise<GateDecision>().apply { resolve(decision) }.promise) }
      .promise

  private val request = NativeGateRequest(NativeGateReason.SEARCH, null, null, null)

  @Test
  fun `a decision whose caller is cancelled while it waits returns nothing`() = runTest {
    var outcome: GateOutcome? = null
    lateinit var caller: Job
    val gate = raised()

    caller = launch {
      outcome =
        gate.decide(request) {
          caller.cancel()
          // Cancelled while the resolver runs, which then fails.
          throw RuntimeException("Rejected")
        }
    }
    caller.join()

    assertNull(outcome)
  }

  @Test
  fun `a resolver's own cancellation fails closed while its caller is active`() = runTest {
    assertTrue(raised().decide(request) { throw CancellationException("Timed out") }.gated)
  }

  /** A resolver whose JS promise the test settles. */
  private fun pendingResolver():
    Pair<(NativeGateRequest) -> Promise<Promise<GateDecision>>, JsPromise<GateDecision>> {
    val decision = JsPromise<GateDecision>()
    val bridge = JsPromise<Promise<GateDecision>>().apply { resolve(decision.promise) }
    return { _: NativeGateRequest -> bridge.promise } to decision
  }

  @Test
  fun `a resolver answering inside the timeout decides`() =
    runTest(timeout = 5.seconds) {
      val (resolve, decision) = pendingResolver()
      val outcome = backgroundScope.async { raised().decide(request, resolve) }
      runCurrent()

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      decision.resolve(GateDecision(false, null))
      runCurrent()

      assertTrue(outcome.isCompleted)
      assertFalse(outcome.await().gated)
    }

  @Test
  fun `a resolver that never answers fails closed at the timeout`() =
    runTest(timeout = 5.seconds) {
      val (resolve, _) = pendingResolver()
      val outcome = backgroundScope.async { raised().decide(request, resolve) }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(outcome.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(outcome.isCompleted)
      assertTrue(outcome.await().gated)
    }

  @Test
  fun `a caller cancelled while the resolver is silent stops waiting`() =
    runTest(timeout = 5.seconds) {
      val (resolve, _) = pendingResolver()
      var returned = false
      val outcome =
        backgroundScope.launch {
          raised().decide(request, resolve)
          returned = true
        }
      runCurrent()

      outcome.cancel()
      runCurrent()

      assertTrue(outcome.isCompleted)
      assertFalse(returned)
    }

  /** @canon spec-a-kind-the-resolver-does-not-resolve-never-reaches-it */
  @Test
  fun `a kind the resolver does not resolve is gated with the default chrome without asking`() =
    runTest {
      var asked = 0
      val gate = raised(resolves = setOf(NativeGateReason.SEARCH))
      val resolve = { _: NativeGateRequest ->
        asked++
        answering(GateDecision(false, null))
      }

      val browse =
        gate.decide(NativeGateRequest(NativeGateReason.BROWSE, "/a", null, null), resolve)

      assertTrue(browse.gated)
      assertEquals("Gated", browse.chrome?.title)
      assertEquals(0, asked)
      assertFalse(gate.decide(request, resolve).gated)
      assertEquals(1, asked)
    }

  @Test
  fun `the tile ignores a resolver's chrome`() = runTest {
    val gate = raised()

    val outcome = gate.decide(request) { answering(GateDecision(true, Gate("Resolved", null))) }

    assertEquals("Resolved", outcome.chrome?.title)
    assertEquals("Gated", gate.tileChrome()?.title)
  }

  @Test
  fun `a lowered gate allows and has no tile`() = runTest {
    val gate = raised()

    assertTrue(gate.clear())

    assertFalse(gate.decide(request) { error("asked") }.gated)
    assertNull(gate.tileChrome())
    assertFalse(gate.clear())
  }

  @Test
  fun `a play of a kind the resolver does not resolve is allowed without asking`() = runTest {
    val gate = raised(resolves = setOf(NativeGateReason.SEARCH))

    val play =
      gate.decide(NativeGateRequest(NativeGateReason.PLAY, null, null, null)) { error("asked") }

    assertFalse(play.gated)
  }
}
