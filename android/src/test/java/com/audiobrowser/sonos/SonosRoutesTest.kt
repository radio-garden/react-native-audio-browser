package com.audiobrowser.sonos

import android.Manifest
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Looper
import androidx.mediarouter.media.MediaRouteDiscoveryRequest
import androidx.mediarouter.media.MediaRouteProvider
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.audiobrowser.RemoteOutputs
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mockito.never
import org.mockito.Mockito.spy
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SonosRoutesTest {

  private fun room(id: String, name: String) =
    SonosRoom(
      id = id,
      name = name,
      device =
        SonosDevice(
          udn = "uuid:$id",
          name = name,
          baseUrl = "http://10.0.0.1:1400",
          avTransportControlUrl = "http://10.0.0.1:1400/MediaRenderer/AVTransport/Control",
          groupRenderingControlUrl =
            "http://10.0.0.1:1400/MediaRenderer/GroupRenderingControl/Control",
          zoneGroupTopologyControlUrl = "http://10.0.0.1:1400/ZoneGroupTopology/Control",
        ),
    )

  private val dining = room("RINCON_A", "Dining Room")
  private val living = room("RINCON_C", "Living Room")

  private val componentThread = SonosOutputs.componentThread

  @Before
  fun setUp() {
    SonosOutputs.componentThread = Executor(Runnable::run)
  }

  @After
  fun tearDown() {
    SonosOutputs.componentThread = componentThread
    SonosOutputs.selected?.let { SonosOutputs.unselect(it) }
  }

  private class QueuedExecutor : Executor {
    private val queue = ArrayDeque<Runnable>()

    override fun execute(command: Runnable) {
      queue.addLast(command)
    }

    fun drain() {
      while (queue.isNotEmpty()) queue.removeFirst().run()
    }
  }

  @Test
  fun `offers each room as a remote output and as a Sonos room`() {
    val routes = sonosRouteDescriptors(listOf(dining, living), null) { null }.routes

    assertEquals(listOf("RINCON_A", "RINCON_C"), routes.map { it.id })
    assertEquals(listOf("Dining Room", "Living Room"), routes.map { it.name })
    for (route in routes) {
      val filter = route.controlFilters.single()
      assertTrue(filter.hasCategory(RemoteOutputs.CATEGORY))
      assertTrue(filter.hasCategory(SonosOutputs.CATEGORY))
      assertEquals(MediaRouter.RouteInfo.PLAYBACK_TYPE_REMOTE, route.playbackType)
    }
  }

  @Test
  fun `publishes the rooms with restricted visibility`() {
    val routes = sonosRouteDescriptors(listOf(dining, living), null) { null }.routes

    for (route in routes) {
      assertFalse(route.isVisibilityPublic)
      assertEquals(emptySet<String>(), route.allowedPackages)
    }
  }

  @Test
  fun `reports the selected room connected, and only that one`() {
    val routes = sonosRouteDescriptors(listOf(dining, living), "RINCON_C") { null }.routes

    assertEquals(
      listOf(
        MediaRouter.RouteInfo.CONNECTION_STATE_DISCONNECTED,
        MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTED,
      ),
      routes.map { it.connectionState },
    )
  }

  @Test
  fun `carries each room's speaker volume`() {
    val routes =
      sonosRouteDescriptors(listOf(dining, living), null) { mapOf("RINCON_C" to 12)[it] }.routes

    // A room whose volume is not yet known reports 0.
    assertEquals(listOf(0, 12), routes.map { it.volume })
    assertEquals(MediaRouter.RouteInfo.PLAYBACK_VOLUME_VARIABLE, routes[0].volumeHandling)
    assertEquals(100, routes[0].volumeMax)
  }

  @Test
  fun `a provider created again lists the selected room before any scan`() {
    SonosOutputs.select(living)

    val provider = SonosRouteProvider(RuntimeEnvironment.getApplication())

    assertEquals(listOf("RINCON_C"), provider.descriptor?.routes?.map { it.id })
    provider.release()
  }

  @Test
  fun `serves a session for this app, and refuses one for another app`() {
    val context = RuntimeEnvironment.getApplication()
    SonosOutputs.select(living)
    val provider = SonosRouteProvider(context)
    SonosOutputs.unselect(living)

    fun controllerFor(packageName: String) =
      provider.onCreateRouteController(
        "RINCON_C",
        MediaRouteProvider.RouteControllerOptions.Builder()
          .setClientPackageName(packageName)
          .build(),
      )

    assertNull(controllerFor("com.example.other"))
    controllerFor(context.packageName)!!.onSelect()
    assertEquals(living, SonosOutputs.selected)
    provider.release()
  }

  @Test
  fun `a late unselect of a room left behind keeps the room selected since`() {
    SonosOutputs.select(dining)
    SonosOutputs.select(living)
    SonosOutputs.unselect(dining)

    assertEquals(living, SonosOutputs.selected)
  }

  @Test
  fun `unselecting the selected room tells the listeners`() {
    var calls = 0
    val listener: () -> Unit = { calls++ }
    SonosOutputs.addListener(listener)
    try {
      SonosOutputs.select(dining)
      SonosOutputs.unselect(dining)
    } finally {
      SonosOutputs.removeListener(listener)
    }

    assertNull(SonosOutputs.selected)
    // Once for the select, once for the unselect.
    assertEquals(2, calls)
  }

  @Test
  fun `enabling turns the provider service on, disabling off`() {
    val context = RuntimeEnvironment.getApplication()
    val component = ComponentName(context, SonosRouteProviderService::class.java)

    SonosOutputs.setEnabled(context, true)
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      context.packageManager.getComponentEnabledSetting(component),
    )

    SonosOutputs.setEnabled(context, false)
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      context.packageManager.getComponentEnabledSetting(component),
    )
  }

  /** @canon spec-the-sonos-provider-is-turned-on-and-off-on-its-own-thread */
  @Test
  fun `enabling and disabling reach the package manager on the component thread`() {
    val context = RuntimeEnvironment.getApplication()
    val component = ComponentName(context, SonosRouteProviderService::class.java)
    val worker = QueuedExecutor()
    SonosOutputs.componentThread = worker

    SonosOutputs.setEnabled(context, true)
    SonosOutputs.setEnabled(context, false)
    SonosOutputs.setEnabled(context, true)
    assertEquals(
      "untouched on the caller",
      PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
      context.packageManager.getComponentEnabledSetting(component),
    )

    worker.drain()
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      context.packageManager.getComponentEnabledSetting(component),
    )
  }

  /** @canon spec-the-sonos-provider-builds-its-discovery-at-its-first-scan */
  @Test
  fun `a provider builds its discoverer at its first scan, off the main thread`() {
    val built = CountDownLatch(1)
    var builtOn: Thread? = null
    val provider =
      SonosRouteProvider(RuntimeEnvironment.getApplication()) {
        builtOn = Thread.currentThread()
        built.countDown()
        SonosDiscoverer(
          OkHttpClient(),
          object : SsdpScanner {
            override fun search(timeoutMs: Int, repeats: Int) = emptyList<SsdpResponse>()
          },
        )
      }
    try {
      assertEquals("not built in the bind", 1L, built.count)

      provider.onDiscoveryRequestChanged(
        MediaRouteDiscoveryRequest(
          MediaRouteSelector.Builder().addControlCategory(RemoteOutputs.CATEGORY).build(),
          false,
        )
      )

      assertTrue(built.await(5, TimeUnit.SECONDS))
      assertNotEquals(Looper.getMainLooper().thread, builtOn)
    } finally {
      provider.release()
    }
  }

  @Test
  fun `the multicast lock is taken only with the permission the app declares`() {
    val context = RuntimeEnvironment.getApplication()
    assertFalse(SonosOutputs.canHoldMulticastLock(context))

    shadowOf(context).grantPermissions(Manifest.permission.CHANGE_WIFI_MULTICAST_STATE)

    assertTrue(SonosOutputs.canHoldMulticastLock(context))
  }

  @Test
  fun `disabling forgets the selected room at once, so turning back on doesn't move playback there`() {
    val context = RuntimeEnvironment.getApplication()
    SonosOutputs.componentThread = QueuedExecutor()
    SonosOutputs.select(dining)

    SonosOutputs.setEnabled(context, false)

    assertNull(SonosOutputs.selected)
  }

  @Test
  fun `discovery holds a multicast lock only with the permission the app declares`() {
    val context = RuntimeEnvironment.getApplication()
    assertNull(wifiMulticastLock(context))

    shadowOf(context).grantPermissions(Manifest.permission.CHANGE_WIFI_MULTICAST_STATE)

    assertTrue(wifiMulticastLock(context) != null)
  }

  @Test
  fun `disabling at manifest default and re-enabling when already enabled skip setComponentEnabledSetting`() {
    val context = RuntimeEnvironment.getApplication()
    val component = ComponentName(context, SonosRouteProviderService::class.java)
    val spiedPm = spy(context.packageManager)
    val wrappedContext =
      object : ContextWrapper(context) {
        override fun getApplicationContext() = this

        override fun getPackageManager() = spiedPm
      }

    SonosOutputs.setEnabled(wrappedContext, false)
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
      context.packageManager.getComponentEnabledSetting(component),
    )
    verify(spiedPm, never()).setComponentEnabledSetting(any(), anyInt(), anyInt())

    SonosOutputs.setEnabled(wrappedContext, true)
    SonosOutputs.setEnabled(wrappedContext, true)
    verify(spiedPm, times(1))
      .setComponentEnabledSetting(
        component,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP,
      )
  }
}
