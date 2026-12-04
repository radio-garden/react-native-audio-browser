package com.audiobrowser

import com.audiobrowser.util.FALLBACK_TIMEOUT
import com.audiobrowser.util.JsPromise
import com.margelo.nitro.audiobrowser.Gate
import com.margelo.nitro.audiobrowser.GateDecision
import com.margelo.nitro.audiobrowser.NativeGateReason
import com.margelo.nitro.audiobrowser.NativeGateRequest
import com.margelo.nitro.core.Promise
import java.util.concurrent.atomic.AtomicReference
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
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.Mockito.mock

class GateDecisionTest {

  // AudioBrowser's constructor needs JNI, so the browser is a mock that runs its real methods,
  // with an active gate written to the field setGate writes.
  private fun gatedBrowser(
    resolves: Set<NativeGateReason> = NativeGateReason.entries.toSet(),
    resolveGate: (NativeGateRequest) -> Promise<Promise<GateDecision>>,
  ): AudioBrowser {
    val browser = mock(AudioBrowser::class.java, CALLS_REAL_METHODS)
    AudioBrowser::class
      .java
      .getDeclaredField("gateState")
      .apply { isAccessible = true }
      .set(browser, AtomicReference(gateState(resolves)))
    browser.resolveGate = resolveGate
    return browser
  }

  private fun gateState(resolves: Set<NativeGateReason>, title: String = "Gated"): Any =
    Class.forName("com.audiobrowser.AudioBrowser\$GateState")
      .getDeclaredConstructor(
        Boolean::class.java,
        Gate::class.java,
        Set::class.java,
        Gate::class.java,
        Any::class.java,
      )
      .apply { isAccessible = true }
      .newInstance(true, Gate(title, null), resolves, null, Any())

  /** Raises a new gate in place, as setGate does, without its controller refresh. */
  @Suppress("UNCHECKED_CAST")
  private fun raiseAgain(browser: AudioBrowser, title: String) {
    val field = AudioBrowser::class.java.getDeclaredField("gateState").apply { isAccessible = true }
    (field.get(browser) as AtomicReference<Any>).set(
      gateState(NativeGateReason.entries.toSet(), title)
    )
  }

  private fun answering(decision: GateDecision): Promise<Promise<GateDecision>> =
    JsPromise<Promise<GateDecision>>()
      .apply { resolve(JsPromise<GateDecision>().apply { resolve(decision) }.promise) }
      .promise

  private val request = NativeGateRequest(NativeGateReason.SEARCH, null, null, null)

  @Test
  fun `a decision whose caller is cancelled while it waits returns nothing`() = runTest {
    var outcome: AudioBrowser.GateOutcome? = null
    lateinit var caller: Job
    val browser = gatedBrowser {
      caller.cancel()
      // Cancelled while the resolver runs, which then fails.
      throw RuntimeException("Rejected")
    }

    caller = launch { outcome = browser.gateDecision(request) }
    caller.join()

    assertNull(outcome)
  }

  @Test
  fun `a resolver's own cancellation fails closed while its caller is active`() = runTest {
    val browser = gatedBrowser { throw CancellationException("Timed out") }

    assertTrue(browser.gateDecision(request).gated)
  }

  /** A gated browser whose resolver's JS promise the test settles. */
  private fun pendingResolver(): Pair<AudioBrowser, JsPromise<GateDecision>> {
    val decision = JsPromise<GateDecision>()
    val bridge = JsPromise<Promise<GateDecision>>().apply { resolve(decision.promise) }
    return gatedBrowser { bridge.promise } to decision
  }

  @Test
  fun `a resolver answering inside the timeout decides`() =
    runTest(timeout = 5.seconds) {
      val (browser, decision) = pendingResolver()
      val outcome = backgroundScope.async { browser.gateDecision(request) }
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
      val (browser, _) = pendingResolver()
      val outcome = backgroundScope.async { browser.gateDecision(request) }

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
      val (browser, _) = pendingResolver()
      var returned = false
      val outcome =
        backgroundScope.launch {
          browser.gateDecision(request)
          returned = true
        }
      runCurrent()

      outcome.cancel()
      runCurrent()

      assertTrue(outcome.isCompleted)
      assertFalse(returned)
    }

  @Test
  fun `a reason the resolver does not resolve is gated with the stored chrome without asking`() =
    runTest {
      var asked = 0
      val browser =
        gatedBrowser(resolves = setOf(NativeGateReason.SEARCH)) {
          asked++
          answering(GateDecision(false, null))
        }

      val browse =
        browser.gateDecision(NativeGateRequest(NativeGateReason.BROWSE, "/a", null, null))

      assertTrue(browse.gated)
      assertEquals("Gated", browse.chrome?.title)
      assertEquals(0, asked)
      assertFalse(browser.gateDecision(request).gated)
      assertEquals(1, asked)
    }

  @Test
  fun `the gate tile shows the chrome last served, else the stored one`() = runTest {
    val browser = gatedBrowser { answering(GateDecision(true, Gate("Resolved", null))) }

    assertEquals("Gated", browser.gateTileChrome()?.title)
    browser.gateDecision(request)

    assertEquals("Resolved", browser.gateTileChrome()?.title)
  }

  @Test
  fun `the gate tile shows the chrome of the decision that finished last`() = runTest {
    val (browser, first) = pendingResolver()
    val slow = backgroundScope.async { browser.gateDecision(request) }
    runCurrent()
    browser.resolveGate = { answering(GateDecision(true, Gate("Second", null))) }

    browser.gateDecision(request)
    first.resolve(GateDecision(true, Gate("First", null)))
    slow.await()

    assertEquals("First", browser.gateTileChrome()?.title)
  }

  @Test
  fun `a decision that finishes after the gate is raised again leaves the new gate's chrome`() =
    runTest {
      val (browser, decision) = pendingResolver()
      val slow = backgroundScope.async { browser.gateDecision(request) }
      runCurrent()

      raiseAgain(browser, "Raised again")
      decision.resolve(GateDecision(true, Gate("Stale", null)))
      slow.await()

      assertEquals("Raised again", browser.gateTileChrome()?.title)
    }
}
