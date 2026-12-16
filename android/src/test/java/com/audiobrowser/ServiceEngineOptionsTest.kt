package com.audiobrowser

import android.content.ComponentName
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import com.audiobrowser.model.EngineOptionsStore
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.player.Player
import com.audiobrowser.sonos.SonosOutputs
import com.audiobrowser.sonos.SonosRouteProviderService
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_NowPlayingUpdate___FormatNowPlayingParams as NowPlayingFormatter
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mockito.never
import org.mockito.Mockito.spy
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ServiceEngineOptionsTest {
  private val appOptions =
    PlayerSetupOptions(maxBufferMs = 120_000.0, retryPolicy = RetryPolicy.Infinite())

  @After
  fun tearDown() {
    RemoteOutputs.setEnabled(RuntimeEnvironment.getApplication(), false, emptyMap())
    SonosOutputs.setEnabled(RuntimeEnvironment.getApplication(), false).get(5, TimeUnit.SECONDS)
  }

  @Test
  fun `a recreated service builds its engine from the options the app last set up`() {
    buildService().apply { get().player.setup(appOptions) }.destroy()

    val controller = buildService()
    val player = controller.get().player
    assertEquals(appOptions.engineOptions(), player.engineOptions)
    val engine = player.exoPlayer
    player.setup(appOptions)

    assertSame(engine, player.exoPlayer)
    controller.destroy()
  }

  @Test
  fun `the module connecting before its setup keeps the engine`() {
    buildService().apply { get().player.setup(appOptions) }.destroy()

    val controller = buildService()
    val player = controller.get().player
    val engine = player.exoPlayer
    player.setupForModule(null)

    assertSame(engine, player.exoPlayer)
    controller.destroy()
  }

  @Test
  fun `a locked cache folder builds the defaults and keeps the stored options`() {
    val withCache = PlayerSetupOptions(maxCacheSizeMb = 10.0)
    buildService().apply { get().player.setup(withCache) }.destroy()
    val context = RuntimeEnvironment.getApplication()
    // A second SimpleCache on the folder throws, as the engine's would.
    val held =
      SimpleCache(
        File(context.cacheDir, "RNAB"),
        NoOpCacheEvictor(),
        StandaloneDatabaseProvider(context),
      )

    val controller = runCatching { buildService() }
    try {
      assertEquals(
        PlayerSetupOptions().engineOptions(),
        controller.getOrThrow().get().player.engineOptions,
      )
      assertEquals(withCache.engineOptions(), EngineOptionsStore.load(context))
    } finally {
      controller.getOrNull()?.destroy()
      held.release()
    }
  }

  @Test
  fun `stored options the engine throws on are replaced by the defaults`() =
    assertReplacedAfter(SecurityException("no cache folder"))

  @Test
  fun `stored options failing a state check are replaced by the defaults`() =
    assertReplacedAfter(IllegalStateException("no cache folder"))

  private fun assertReplacedAfter(failure: Exception) {
    val context = RuntimeEnvironment.getApplication()
    EngineOptionsStore.save(context, PlayerSetupOptions(maxCacheSizeMb = 10.0))
    val unreadableCache =
      object : ContextWrapper(context) {
        override fun getApplicationContext() = this

        override fun getCacheDir(): File = throw failure
      }
    val player = Player(unreadableCache)
    try {
      player.setupFromStore()

      assertEquals(PlayerSetupOptions().engineOptions(), player.engineOptions)
      assertEquals(PlayerSetupOptions().engineOptions(), EngineOptionsStore.load(context))
    } finally {
      player.destroy()
    }
  }

  @Test
  fun `stored options failing after the engine is built release that engine`() {
    val context = RuntimeEnvironment.getApplication()
    EngineOptionsStore.save(context, appOptions)
    lateinit var player: Player
    var failedEngine: ExoPlayer? = null
    // The retry policy's locks ask for Wi-Fi once the engine exists.
    val noWifi =
      object : ContextWrapper(context) {
        override fun getApplicationContext() = this

        override fun getSystemService(name: String): Any? {
          if (name != WIFI_SERVICE) return super.getSystemService(name)
          failedEngine = player.exoPlayer
          throw SecurityException("no Wi-Fi")
        }
      }
    player = Player(noWifi)
    try {
      player.setupFromStore()

      assertTrue(checkNotNull(failedEngine).isReleased)
      assertFalse(player.exoPlayer.isReleased)
    } finally {
      player.destroy()
    }
  }

  @Test
  fun `a recreated service and connect before setup keep Sonos enabled until setup disables it`() {
    val context = RuntimeEnvironment.getApplication()
    val component = ComponentName(context, SonosRouteProviderService::class.java)
    val sonosOptions =
      appOptions.copy(
        remoteOutputs =
          RemoteOutputsOptions(cast = null, castReceiverApplicationId = null, sonos = true)
      )
    buildService().apply { get().player.setup(sonosOptions) }.destroy()
    idleUntil("Sonos enabled") {
      context.packageManager.getComponentEnabledSetting(component) ==
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      context.packageManager.getComponentEnabledSetting(component),
    )

    val controller = buildService()
    try {
      val player = controller.get().player
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        context.packageManager.getComponentEnabledSetting(component),
      )

      player.setupForModule(null)
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        context.packageManager.getComponentEnabledSetting(component),
      )

      player.setup(appOptions)
      idleUntil("Sonos disabled") {
        context.packageManager.getComponentEnabledSetting(component) ==
          PackageManager.COMPONENT_ENABLED_STATE_DISABLED
      }
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        context.packageManager.getComponentEnabledSetting(component),
      )
    } finally {
      controller.destroy()
    }
  }

  @Test
  fun `setupFromStore and connect before setup make no PackageManager calls for Sonos`() {
    val context = RuntimeEnvironment.getApplication()
    EngineOptionsStore.save(context, appOptions)
    SonosOutputs.setEnabled(context, true)
    val spiedPm = spy(context.packageManager)
    val player = Player(contextWithPackageManager(context, spiedPm))
    try {
      player.setupFromStore()
      player.setupForModule(null)
    } finally {
      player.destroy()
    }

    verify(spiedPm, never()).setComponentEnabledSetting(any(), anyInt(), anyInt())
    verify(spiedPm, never()).getComponentEnabledSetting(any())
  }

  @Test
  fun `setupFromStore with an empty store makes no PackageManager calls for Sonos`() {
    val context = RuntimeEnvironment.getApplication()
    assertNull(EngineOptionsStore.load(context))
    val spiedPm = spy(context.packageManager)
    val player = Player(contextWithPackageManager(context, spiedPm))
    try {
      player.setupFromStore()
    } finally {
      player.destroy()
    }

    verify(spiedPm, never()).setComponentEnabledSetting(any(), anyInt(), anyInt())
    verify(spiedPm, never()).getComponentEnabledSetting(any())
  }

  private fun contextWithPackageManager(context: ContextWrapper, packageManager: PackageManager) =
    object : ContextWrapper(context) {
      override fun getApplicationContext() = this

      override fun getPackageManager() = packageManager
    }

  @Test
  fun `setupForModule without options resets now-playing while keeping engine and remote outputs`() {
    val context = RuntimeEnvironment.getApplication()
    val component = ComponentName(context, SonosRouteProviderService::class.java)
    val controller = buildService()
    try {
      val player = controller.get().player
      player.setup(
        appOptions.copy(
          autoUpdateNowPlayingMetadata = false,
          nowPlayingMetadataFormatter = NowPlayingFormatter { error("unused") },
          remoteOutputs =
            RemoteOutputsOptions(cast = null, castReceiverApplicationId = null, sonos = true),
        )
      )
      val engine = player.exoPlayer
      val sessionPlayer = player.sessionPlayer

      player.setupForModule(null)

      assertTrue(player.nowPlaying.enabled)
      assertNull(player.nowPlaying.formatter)
      assertSame(engine, player.exoPlayer)
      assertSame(sessionPlayer, player.sessionPlayer)
      idleUntil("Sonos enabled") {
        context.packageManager.getComponentEnabledSetting(component) ==
          PackageManager.COMPONENT_ENABLED_STATE_ENABLED
      }
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        context.packageManager.getComponentEnabledSetting(component),
      )
    } finally {
      controller.destroy()
    }
  }
}
