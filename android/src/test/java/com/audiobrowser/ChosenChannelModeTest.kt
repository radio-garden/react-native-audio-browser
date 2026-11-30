package com.audiobrowser

import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.player.FakeChannelMixer
import com.audiobrowser.player.Player
import com.margelo.nitro.audiobrowser.ChannelMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The module keeps the app's Channel Mode, so a mode set before setup, or before the service's
 * Player is replaced, is the mode the Player plays.
 */
@RunWith(RobolectricTestRunner::class)
class ChosenChannelModeTest {
  private val emitted = mutableListOf<ChannelMode>()
  private val chosen = ChosenChannelMode { emitted.add(it) }
  private val players = mutableListOf<Player>()

  private fun newPlayer(): Player =
    Player(RuntimeEnvironment.getApplication(), createChannelMixer = ::FakeChannelMixer)
      .apply { setup(PlayerSetupOptions()) }
      .also { players.add(it) }

  @After fun release() = players.forEach { it.destroy() }

  @Test
  fun `before setup it reports stereo`() {
    assertEquals(ChannelMode.STEREO, chosen.get(null))
  }

  /** @canon spec-a-mode-set-before-setup-applies-from-setup */
  @Test
  fun `a mode set before setup is reported and emitted`() {
    chosen.set(ChannelMode.LEFT, null)
    chosen.set(ChannelMode.LEFT, null)

    assertEquals(ChannelMode.LEFT, chosen.get(null))
    assertEquals(listOf(ChannelMode.LEFT), emitted)
  }

  /** @canon spec-a-mode-set-before-setup-applies-from-setup */
  @Test
  fun `a mode set before setup reaches the player without a second event`() {
    chosen.set(ChannelMode.RIGHT, null)
    val player = newPlayer()
    val callbacks = mock(Callbacks::class.java)

    chosen.handTo(player)
    player.setCallbacks(callbacks)

    assertEquals(ChannelMode.RIGHT, player.channelMode)
    assertEquals(ChannelMode.RIGHT, chosen.get(player))
    assertEquals(listOf(ChannelMode.RIGHT), emitted)
    assertEquals(0, mockingDetails(callbacks).invocations.size)
  }

  /** @canon spec-a-mode-set-before-setup-applies-from-setup */
  @Test
  fun `a mode set on one player reaches the player that replaces it`() {
    val first = newPlayer()
    chosen.handTo(first)
    chosen.set(ChannelMode.LEFT, first)

    // The service was destroyed and created again: its new Player starts in stereo.
    val second = newPlayer()
    chosen.handTo(second)

    assertEquals(ChannelMode.LEFT, second.channelMode)
  }

  @Test
  fun `a player's mode stays when the app never chose one`() {
    val player = newPlayer()
    player.channelMode = ChannelMode.RIGHT

    // A reloaded runtime connects to the Player still playing.
    chosen.handTo(player)

    assertEquals(ChannelMode.RIGHT, player.channelMode)
    assertEquals(ChannelMode.RIGHT, chosen.get(player))
  }

  @Test
  fun `with a player, the player emits the change`() {
    val player = newPlayer()
    chosen.handTo(player)

    chosen.set(ChannelMode.LEFT, player)

    assertEquals(ChannelMode.LEFT, player.channelMode)
    assertEquals(emptyList<ChannelMode>(), emitted)
  }
}
