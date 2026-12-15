package com.audiobrowser.remote

import android.os.Looper
import androidx.mediarouter.media.MediaRouter
import com.audiobrowser.RemoteOutputs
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
  /** What started, in order: the media router and Cast. */
  private val starts = mutableListOf<String>()
  private val controller =
    RemoteOutputsController(
      RuntimeEnvironment.getApplication(),
      local = { local },
      resolveUrls = { RemoteUrls(it.src ?: "", null) },
      castRemote = { _, receiver ->
        FakeRemote(looper).also {
          starts += "cast"
          if (castSessionUp) it.sessionUp()
          casts += it to receiver
        }
      },
      sonosRemote = { _, _ -> FakeRemote(looper).also { sonoses += it } },
      resolveContext = EmptyCoroutineContext,
      onPlayerChanged = { playerChanges++ },
    )

  private fun idle() = shadowOf(looper).idle()

  private fun assertChanged(block: () -> Unit) {
    val before = playerChanges
    block()
    assertEquals("player changes", before + 1, playerChanges)
  }

  private fun assertUnchanged(block: () -> Unit) {
    val before = playerChanges
    block()
    assertEquals("player changes", before, playerChanges)
  }

  @After
  fun release() {
    controller.release()
    RemoteOutputs.setEnabled(RuntimeEnvironment.getApplication(), false, emptyMap())
    RemoteOutputs.mediaRouterProvider = { MediaRouter.getInstance(it.applicationContext) }
  }

  private fun options(cast: Boolean? = null, receiver: String? = null, sonos: Boolean? = null) =
    RemoteOutputsOptions(cast = cast, castReceiverApplicationId = receiver, sonos = sonos)

  @Test
  fun `no remote outputs, no switch`() {
    assertUnchanged { controller.apply(null) }
    assertUnchanged { controller.apply(options()) }
    assertNull(controller.player)
  }

  @Test
  fun `an output turned on builds its remote and the switch once`() {
    assertChanged { controller.apply(options(sonos = true)) }
    val switch = controller.player
    assertNotNull(switch)

    assertUnchanged { controller.apply(options(sonos = true)) }

    assertSame(switch, controller.player)
    assertEquals(1, sonoses.size)
  }

  @Test
  fun `Cast starts in a main-thread message of its own, and builds the switch there`() {
    assertUnchanged { controller.apply(options(cast = true, receiver = "ABCD1234")) }
    assertTrue("not started in the call", casts.isEmpty())
    assertNull(controller.player)

    idle()

    assertEquals(listOf("ABCD1234"), casts.map { it.second })
    assertNotNull(controller.player)
    assertEquals(1, playerChanges)
  }

  @Test
  fun `Cast started after Sonos joins the switch Sonos built`() {
    assertChanged { controller.apply(options(cast = true, sonos = true)) }
    val switch = controller.player

    assertUnchanged { idle() }

    assertSame(switch, controller.player)
    casts.single().first.startSession()
    idle()
    assertTrue("on Cast", controller.player!!.isRemote)
  }

  @Test
  fun `Cast starts after the media router`() {
    RemoteOutputs.mediaRouterProvider = {
      starts += "router"
      MediaRouter.getInstance(it.applicationContext)
    }

    controller.apply(options(cast = true))
    idle()

    assertEquals(listOf("router", "cast"), starts)
  }

  @Test
  fun `a release before Cast starts never starts it`() {
    controller.apply(options(cast = true))

    controller.release()
    idle()

    assertTrue(casts.isEmpty())
  }

  @Test
  fun `Cast left on keeps its remote while Sonos turns on`() {
    controller.apply(options(cast = true))
    idle()

    controller.apply(options(cast = true, sonos = true))
    idle()

    assertFalse("released", casts.single().first.released)
  }

  @Test
  fun `Cast turned on twice before it starts starts once`() {
    controller.apply(options(cast = true, receiver = "ABCD1234"))
    controller.apply(options(cast = true, receiver = "ABCD1234"))

    idle()

    assertEquals(1, casts.size)
  }

  @Test
  fun `Cast turned off before it starts never starts`() {
    controller.apply(options(cast = true))
    controller.apply(null)

    idle()

    assertTrue(casts.isEmpty())
    assertNull(controller.player)
  }

  @Test
  fun `a Cast session already up when the app starts takes playback once Cast starts`() {
    castSessionUp = true
    controller.apply(options(cast = true, sonos = true))
    assertFalse(controller.player!!.isRemote)

    idle()

    assertTrue(controller.player!!.isRemote)
  }

  @Test
  fun `turning one output off releases its remote and keeps the switch`() {
    controller.apply(options(cast = true, sonos = true))
    idle()
    val switch = controller.player

    assertUnchanged { controller.apply(options(sonos = true)) }

    assertSame(switch, controller.player)
    assertTrue(casts.single().first.released)
    assertFalse(sonoses.single().released)
  }

  @Test
  fun `turning every output off releases the switch and its remotes`() {
    controller.apply(options(cast = true, sonos = true))
    idle()

    assertChanged { controller.apply(null) }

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
        local = { local },
        resolveUrls = { RemoteUrls(it.src ?: "", null) },
        castRemote = { _, _ ->
          attempted = true
          throw RuntimeException("Too many NetworkRequests filed")
        },
        sonosRemote = { _, _ -> FakeRemote(looper).also { sonoses += it } },
        resolveContext = EmptyCoroutineContext,
        onPlayerChanged = { playerChanges++ },
      )
    try {
      assertChanged { refusingCast.apply(options(cast = true, sonos = true)) }
      idle()

      assertTrue(attempted)
      assertNotNull(refusingCast.player)
      assertFalse(sonoses.single().released)
    } finally {
      refusingCast.release()
    }
  }
}
