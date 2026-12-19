package com.audiobrowser

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class PlayerOwnerTest {
  private val app = RuntimeEnvironment.getApplication()

  @Before fun fresh() = releaseStaleOwner()

  @Test
  fun `setup gets a player and session at once, with no service in the process`() {
    val owner = PlayerOwner.obtain(app)

    assertSame(owner, PlayerOwner.obtain(app))
    assertFalse(owner.player.exoPlayer.isReleased)
    assertNull(owner.service.value)
    owner.release()
  }

  @Test
  fun `a service created after setup attaches to the owner setup built`() {
    val owner = PlayerOwner.obtain(app)

    val service = buildService().get()

    assertSame(owner.player, service.player)
    assertSame(owner.session, service.session)
    assertSame(service, owner.service.value)
    assertTrue(service.isSessionAdded(owner.session))
  }

  @Test
  fun `a service created first builds the owner, and setup takes the same one`() {
    val service = buildService().get()

    assertSame(service.player, PlayerOwner.obtain(app).player)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `a wait for the service ends when a service attaches`() =
    runTest(UnconfinedTestDispatcher()) {
      val owner = PlayerOwner.obtain(app)
      val attached = async(start = CoroutineStart.UNDISPATCHED) { owner.awaitService() }
      assertFalse(attached.isCompleted)

      val service = buildService().get()

      assertSame(service, attached.await())
    }

  @Test
  fun `a destroyed service releases the owner, and the next setup builds a fresh one`() {
    val controller = buildService()
    val owner = PlayerOwner.obtain(app)

    controller.destroy()

    assertTrue(owner.player.exoPlayer.isReleased)
    assertNull(PlayerOwner.current.value)
    val next = PlayerOwner.obtain(app)
    assertNotSame(owner, next)
    next.release()
  }

  @Test
  fun `a later service, the earlier never destroyed, attaches to the same player and session`() {
    val earlier = buildService().get()

    val later = buildService().get()

    assertSame(earlier.player, later.player)
    assertSame(earlier.session, later.session)
    assertFalse(later.player.exoPlayer.isReleased)
  }

  @Test
  fun `the earlier service's destroy, after a later one attached, keeps the player`() {
    val earlier = buildService()
    val later = buildService().get()

    earlier.destroy()

    assertFalse(later.player.exoPlayer.isReleased)
    assertSame(later, PlayerOwner.current.value?.service?.value)
  }

  @Test
  fun `an owner whose session build throws releases its player and rethrows`() {
    // Holds the default session id, so the owner's own session build throws.
    val foreign = MediaSession.Builder(app, ExoPlayer.Builder(app).build()).build()

    val lines = mutableListOf<String>()
    val tree =
      object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
          if (tag == ServiceLifecycleLog.TAG) lines += message.substringBefore(" pid=")
        }
      }
    Timber.plant(tree)

    assertTrue(runCatching { PlayerOwner.obtain(app) }.isFailure)

    Timber.uproot(tree)
    assertNull(PlayerOwner.current.value)
    val owner = lines.first().substringBefore(' ')
    assertTrue(lines.contains("$owner player destroyed"))
    foreign.release()
    PlayerOwner.obtain(app).release()
  }
}
