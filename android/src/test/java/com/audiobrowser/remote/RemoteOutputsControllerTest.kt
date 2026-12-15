package com.audiobrowser.remote

import android.os.Looper
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RemoteOutputsControllerTest {
  private val looper = Looper.getMainLooper()
  private val local = FakeLocalPlayer(looper)
  private val casts = mutableListOf<Pair<FakeRemote, String?>>()
  private val sonoses = mutableListOf<FakeRemote>()
  private var playerChanges = 0
  /** Set to give the next Cast remote a session already up, as one Cast resumes at a cold start. */
  private var castSessionUp = false
  private val controller =
    RemoteOutputsController(
      RuntimeEnvironment.getApplication(),
      resolveUrls = { RemoteUrls(it.src ?: "", null) },
      castRemote = { _, receiver ->
        FakeRemote(looper).also {
          if (castSessionUp) it.sessionUp()
          casts += it to receiver
        }
      },
      sonosRemote = { _, _ -> FakeRemote(looper).also { sonoses += it } },
      resolveContext = EmptyCoroutineContext,
      onPlayerChanged = { playerChanges++ },
    )

  private fun idle() = shadowOf(looper).idle()

  @After fun release() = controller.release()

  private fun options(cast: Boolean? = null, receiver: String? = null, sonos: Boolean? = null) =
    RemoteOutputsOptions(cast = cast, castReceiverApplicationId = receiver, sonos = sonos)

  @Test
  fun `no remote outputs, no switch`() {
    assertFalse(controller.apply(null, local))
    assertFalse(controller.apply(options(), local))
    assertNull(controller.player)
  }

  @Test
  fun `an output turned on builds its remote and the switch once`() {
    assertTrue(controller.apply(options(sonos = true), local))
    val switch = controller.player
    assertNotNull(switch)

    assertFalse(controller.apply(options(sonos = true), local))

    assertSame(switch, controller.player)
    assertEquals(1, sonoses.size)
  }

  @Test
  fun `Cast starts in a main-thread message of its own, and builds the switch there`() {
    assertFalse(controller.apply(options(cast = true, receiver = "ABCD1234"), local))
    assertTrue("not started in the call", casts.isEmpty())
    assertNull(controller.player)

    idle()

    assertEquals(listOf("ABCD1234"), casts.map { it.second })
    assertNotNull(controller.player)
    assertEquals(1, playerChanges)
  }

  @Test
  fun `Cast started after Sonos joins the switch Sonos built`() {
    assertTrue(controller.apply(options(cast = true, sonos = true), local))
    val switch = controller.player

    idle()

    assertEquals(1, casts.size)
    assertSame(switch, controller.player)
    assertEquals(0, playerChanges)
  }

  @Test
  fun `Cast turned on twice before it starts starts once`() {
    controller.apply(options(cast = true, receiver = "ABCD1234"), local)
    controller.apply(options(cast = true, receiver = "ABCD1234"), local)

    idle()

    assertEquals(1, casts.size)
  }

  @Test
  fun `Cast turned off before it starts never starts`() {
    controller.apply(options(cast = true), local)
    controller.apply(null, local)

    idle()

    assertTrue(casts.isEmpty())
    assertNull(controller.player)
  }

  @Test
  fun `a Cast session already up when the app starts takes playback once Cast starts`() {
    castSessionUp = true
    controller.apply(options(cast = true, sonos = true), local)
    assertFalse(controller.player!!.isRemote)

    idle()

    assertTrue(controller.player!!.isRemote)
  }

  @Test
  fun `turning one output off releases its remote and keeps the switch`() {
    controller.apply(options(cast = true, sonos = true), local)
    idle()
    val switch = controller.player

    assertFalse(controller.apply(options(sonos = true), local))

    assertSame(switch, controller.player)
    assertTrue(casts.single().first.released)
    assertFalse(sonoses.single().released)
  }

  @Test
  fun `turning every output off releases the switch and its remotes`() {
    controller.apply(options(cast = true, sonos = true), local)
    idle()

    assertTrue(controller.apply(null, local))

    assertNull(controller.player)
    assertTrue(casts.single().first.released)
    assertTrue(sonoses.single().released)
  }

  /** @canon spec-a-refused-cast-setup-plays-without-cast */
  @Test
  fun `a Cast remote the system refuses leaves Cast off and the other outputs on`() {
    var attempted = false
    val refusingCast =
      RemoteOutputsController(
        RuntimeEnvironment.getApplication(),
        resolveUrls = { RemoteUrls(it.src ?: "", null) },
        castRemote = { _, _ ->
          attempted = true
          throw RuntimeException("Too many NetworkRequests filed")
        },
        sonosRemote = { _, _ -> FakeRemote(looper).also { sonoses += it } },
        resolveContext = EmptyCoroutineContext,
      )
    try {
      assertTrue(refusingCast.apply(options(cast = true, sonos = true), local))
      idle()

      assertTrue(attempted)
      assertNotNull(refusingCast.player)
      assertFalse(sonoses.single().released)
    } finally {
      refusingCast.release()
    }
  }
}
