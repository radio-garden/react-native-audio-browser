package com.audiobrowser

import android.app.NotificationManager
import android.app.SearchManager
import android.content.ContextWrapper
import android.content.Intent
import android.os.Looper
import android.os.Process
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.app.ServiceCompat
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.audiobrowser.player.PlaybackStateStore
import com.margelo.nitro.audiobrowser.RepeatMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowService

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class ServiceForegroundStartTest {

  private val controller = buildService()
  private val service = controller.get()
  private val player = service.player

  private var destroyed = false

  @After
  fun tearDown() {
    if (!destroyed) {
      destroyed = true
      controller.destroy()
    }
  }

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  /** Robolectric 4.11.1 leaves `foregroundServiceType` and foreground flags set after stop. */
  private fun resetShadowForegroundState() {
    val shadow = shadowOf(service)
    listOf("foregroundServiceType", "lastForegroundNotificationId").forEach { name ->
      ShadowService::class.java.getDeclaredField(name).apply {
        isAccessible = true
        setInt(shadow, 0)
      }
    }
    listOf("foregroundStopped", "notificationShouldRemoved").forEach { name ->
      ShadowService::class.java.getDeclaredField(name).apply {
        isAccessible = true
        setBoolean(shadow, false)
      }
    }
  }

  private fun startSelfIntent(uid: String) =
    Intent(service, Service::class.java).putExtra(MEDIA3_START_SELF_UID_EXTRA, uid)

  private fun mediaButtonIntent(
    keyCode: Int = KeyEvent.KEYCODE_MEDIA_PLAY,
    action: Int = KeyEvent.ACTION_DOWN,
  ) = Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, keyCode))

  private fun mediaNotificationManager(): Any {
    val getManager =
      MediaSessionService::class.java.getDeclaredMethod("getMediaNotificationManager")
    getManager.isAccessible = true
    return getManager.invoke(service)!!
  }

  private fun media3StartSelfUid(): String {
    val manager = mediaNotificationManager()
    val getUid = manager.javaClass.getDeclaredMethod("getStartSelfIntentUid")
    getUid.isAccessible = true
    return getUid.invoke(manager) as String
  }

  private fun isUserEngagedTimeoutEnabled(): Boolean {
    val manager = mediaNotificationManager()
    val field = manager.javaClass.getDeclaredField("isUserEngagedTimeoutEnabled")
    field.isAccessible = true
    return field.getBoolean(manager)
  }

  private fun markStartedInForeground() {
    val manager = mediaNotificationManager()
    val field = manager.javaClass.getDeclaredField("startedInForeground")
    field.isAccessible = true
    field.setBoolean(manager, true)
  }

  private fun shouldRunInForeground(startInForegroundRequired: Boolean = false): Boolean {
    val manager = mediaNotificationManager()
    val method =
      manager.javaClass.getDeclaredMethod("shouldRunInForeground", Boolean::class.javaPrimitiveType)
    method.isAccessible = true
    return method.invoke(manager, startInForegroundRequired) as Boolean
  }

  private fun captureInFlightNotification(): Pair<Int, MediaNotification> {
    val manager = mediaNotificationManager()
    val countField = manager.javaClass.getDeclaredField("totalNotificationCount")
    countField.isAccessible = true
    val notifField = manager.javaClass.getDeclaredField("mediaNotification")
    notifField.isAccessible = true
    val notif = notifField.get(manager) as? MediaNotification
    assertNotNull(notif)
    return countField.getInt(manager) to notif!!
  }

  private fun replayNotificationUpdated(
    count: Int,
    session: MediaSession,
    notification: MediaNotification,
  ) {
    val manager = mediaNotificationManager()
    val onUpdated =
      manager.javaClass.getDeclaredMethod(
        "onNotificationUpdated",
        Int::class.javaPrimitiveType,
        MediaSession::class.java,
        MediaNotification::class.java,
      )
    onUpdated.isAccessible = true
    onUpdated.invoke(manager, count, session, notification)
  }

  private fun connectCarController(session: MediaSession) {
    val application = RuntimeEnvironment.getApplication()
    val autoPkg = "com.google.android.projection.gearhead"
    shadowOf(application.packageManager)
      .setPackagesForUid(Process.myUid(), application.packageName, autoPkg)
    val autoContext =
      object : ContextWrapper(application) {
        override fun getPackageName() = autoPkg
      }
    val carController = MediaController.Builder(autoContext, session.token).buildAsync()
    idle()
    carController.get()
  }

  @Test
  fun `a stale Media3 start-self intent after an earlier self-start satisfies startForeground and stops self`() {
    val session = service.session
    service.addSession(session)
    idle()
    val ownUid = media3StartSelfUid()
    markStartedInForeground()
    service.onStartCommand(startSelfIntent(ownUid), 0, 1)
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelfIntent("stale-previous-instance-uid"), 0, 2)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertEquals(2, shadowOf(service).stopSelfId)
  }

  @Test
  fun `a stale Media3 start-self intent while restoredUnprepared with hidden notifications dismisses and stops self`() {
    val session = service.session
    service.addSession(session)
    val station =
      TestFixtures.track(title = "a", id = "a", src = "https://example.com/a.mp3", live = true)
    player.restore(
      PlaybackStateStore.PersistedState(
        track = station,
        positionMs = C.TIME_UNSET,
        repeatMode = RepeatMode.QUEUE,
        shuffleEnabled = false,
        playbackSpeed = 1f,
        queue = listOf(station),
        queueIndex = 0,
      ),
      expanded = null,
      restoreRepeatMode = true,
      restoreShuffle = true,
    )
    idle()
    val ownUid = media3StartSelfUid()
    markStartedInForeground()
    service.onStartCommand(startSelfIntent(ownUid), 0, 1)
    service.getSystemService(NotificationManager::class.java).cancelAll()
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelfIntent("stale-previous-instance-uid"), 0, 2)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertEquals(2, shadowOf(service).stopSelfId)
  }

  @Test
  @Config(sdk = [34])
  fun `a stale start-self intent arriving ahead of this instance's own during playback does not kill foreground`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    assertTrue(service.isPlaybackOngoing)

    val result = service.onStartCommand(startSelfIntent("stale-previous-instance-uid"), 0, 1)

    assertEquals(android.app.Service.START_STICKY, result)
    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )
    assertFalse(shadowOf(service).isForegroundStopped)
    assertFalse(shadowOf(service).isStoppedBySelf)
    assertTrue(isUserEngagedTimeoutEnabled())
  }

  @Test
  @Config(sdk = [34])
  fun `a stale start-self intent during an in-flight play-from-search does not strip foreground or stop self`() {
    val searchIntent =
      Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").putExtra(SearchManager.QUERY, "jazz")
    service.onStartCommand(searchIntent, 0, 1)
    assertFalse(service.isPlaybackOngoing)
    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )

    val result = service.onStartCommand(startSelfIntent("stale-previous-instance-uid"), 0, 2)

    assertEquals(android.app.Service.START_STICKY, result)
    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )
    assertFalse(shadowOf(service).isForegroundStopped)
    assertEquals(0, shadowOf(service).stopSelfId)
  }

  @Test
  @Config(sdk = [34])
  fun `a late start-self intent while paused and detached with hidden notifications uses the dismiss id and keeps the service`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    player.pause()
    ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_DETACH)
    service.getSystemService(NotificationManager::class.java).cancelAll()
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelfIntent(media3StartSelfUid()), 0, 3)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertEquals(0, shadowOf(service).stopSelfId)
  }

  @Test
  @Config(sdk = [34])
  fun `a late start-self intent after onTaskRemoved while AudioBrowser is bound dismisses and stops self`() {
    controller.bind()
    val session = service.session
    service.addSession(session)
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    val startSelf = shadowOf(RuntimeEnvironment.getApplication()).nextStartedService
    assertNotNull(startSelf)
    assertTrue(startSelf!!.isMedia3StartSelf())
    service.onTaskRemoved(null)
    idle()
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelf, 0, 4)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertEquals(4, shadowOf(service).stopSelfId)
  }

  @Test
  fun `a play key arriving after teardown satisfies startForeground, removes it, and stops self`() {
    service.onTaskRemoved(null)
    idle()

    val result = service.onStartCommand(mediaButtonIntent(), 0, 5)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertEquals(5, shadowOf(service).stopSelfId)
  }

  @Test
  fun `a play-from-search arriving after teardown satisfies startForeground, removes it, and stops self`() {
    service.onTaskRemoved(null)
    idle()

    val searchIntent =
      Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").putExtra(SearchManager.QUERY, "jazz")
    val result = service.onStartCommand(searchIntent, 0, 6)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertEquals(6, shadowOf(service).stopSelfId)
  }

  @Test
  fun `a stale start-self intent arriving after teardown satisfies startForeground, removes it, and stops self`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    service.onTaskRemoved(null)
    idle()
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelfIntent("stale-uid"), 0, 7)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertEquals(7, shadowOf(service).stopSelfId)
  }

  @Test
  fun `onUpdateNotificationAsync after teardown does not run Media3's notification update`() {
    val session = service.session
    service.addSession(session)
    idle()
    service.onTaskRemoved(null)
    idle()

    val ran = MediaSessionService::class.java.getDeclaredField("defaultMethodCalled")
    ran.isAccessible = true
    ran.setBoolean(service, false)

    service.onUpdateNotificationAsync(session, true)

    assertFalse(ran.getBoolean(service))
  }

  @Test
  fun `onTaskRemoved without AudioBrowser bound invalidates in-flight notification callbacks before onDestroy`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()

    val (inFlightCount, inFlightNotif) = captureInFlightNotification()
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()

    service.onTaskRemoved(null)

    assertFalse(service.isSessionAdded(session))
    replayNotificationUpdated(inFlightCount, session, inFlightNotif)

    assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
  }

  @Test
  fun `onTaskRemoved while AudioBrowser is bound invalidates in-flight callbacks and does not arm the foreground timeout`() {
    controller.bind()
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()

    val (inFlightCount, inFlightNotif) = captureInFlightNotification()
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()

    service.onTaskRemoved(null)

    replayNotificationUpdated(inFlightCount, session, inFlightNotif)
    assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
    assertTrue(shadowOf(service).isForegroundStopped)

    idle()
    assertFalse(shouldRunInForeground())
  }

  @Test
  fun `onTaskRemoved after pausing while AudioBrowser is bound suppresses foreground until playback resumes`() {
    controller.bind()
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    // Arms Media3's 10-minute MSG_USER_ENGAGED_TIMEOUT before the swipe.
    player.pause()
    idle()
    assertTrue(shouldRunInForeground())
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()

    service.onTaskRemoved(null)
    idle()
    player.load(TestFixtures.track(title = "b", src = "https://s/b.mp3"))
    idle()

    assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)

    player.play()
    idle()
    assertNotNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
  }

  @Test
  fun `onTaskRemoved while AudioBrowser is bound followed immediately by onDestroy cleans up without error`() {
    controller.bind()
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()

    service.onTaskRemoved(null)
    destroyed = true
    controller.destroy()
    idle()

    assertFalse(service.isSessionAdded(session))
    assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
    assertTrue(shadowOf(service).isForegroundStopped)
  }

  @Test
  @Config(sdk = [28])
  fun `on API 28 delivering Media3's start-self intent during playback does not loop or drop foreground even with hidden notifications`() {
    val session = service.session
    service.addSession(session)
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    val startSelf = shadowOf(RuntimeEnvironment.getApplication()).nextStartedService
    assertNotNull(startSelf)
    assertTrue(startSelf!!.isMedia3StartSelf())
    shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices()
    service.getSystemService(NotificationManager::class.java).cancelAll()

    service.onStartCommand(startSelf, 0, 1)
    idle()

    assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
    assertFalse(shadowOf(service).isForegroundStopped)
  }

  @Test
  @Config(sdk = [28])
  fun `on API 28 non-play and ACTION_UP media buttons dismiss foreground when idle or torn down and keep it while playing`() {
    service.onStartCommand(mediaButtonIntent(KeyEvent.KEYCODE_MEDIA_PAUSE), 0, 1)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    idle()

    val session = service.session
    if (!service.isSessionAdded(session)) service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    assertFalse(shadowOf(service).isForegroundStopped)

    service.onStartCommand(mediaButtonIntent(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_UP), 0, 2)
    assertFalse(shadowOf(service).isForegroundStopped)

    service.onTaskRemoved(null)
    idle()
    resetShadowForegroundState()

    val result = service.onStartCommand(mediaButtonIntent(KeyEvent.KEYCODE_MEDIA_STOP), 0, 3)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertEquals(3, shadowOf(service).stopSelfId)
  }

  @Test
  @Config(sdk = [28])
  fun `on API 28 while paused during Media3's foreground timeout a stale start-self or media button keeps foreground`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    player.pause()
    idle()
    assertTrue(shouldRunInForeground())
    assertFalse(shadowOf(service).isForegroundStopped)

    val startSelfResult = service.onStartCommand(startSelfIntent("stale-uid"), 0, 1)

    assertEquals(android.app.Service.START_STICKY, startSelfResult)
    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )
    assertFalse(shadowOf(service).isForegroundStopped)
    assertEquals(0, shadowOf(service).stopSelfId)

    service.onStartCommand(mediaButtonIntent(KeyEvent.KEYCODE_MEDIA_NEXT), 0, 2)

    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )
    assertFalse(shadowOf(service).isForegroundStopped)
  }

  @Test
  @Config(sdk = [28])
  fun `on API 28 a start-self intent arriving after play() before Media3 calls startForeground still calls startForeground`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    idle()
    player.pause()
    idle()
    player.play()
    resetShadowForegroundState()

    val result = service.onStartCommand(startSelfIntent("stale-uid"), 0, 1)

    assertEquals(android.app.Service.START_STICKY, result)
    assertEquals(
      DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
      shadowOf(service).lastForegroundNotificationId,
    )
    assertFalse(shadowOf(service).isForegroundStopped)
  }

  @Test
  fun `a stale start-self intent while bound and never started in foreground dismisses without disabling Media3's timeout`() {
    controller.bind()
    val session = service.session
    service.addSession(session)
    idle()

    val result = service.onStartCommand(startSelfIntent("stale-from-dead-instance"), 0, 3)

    assertEquals(android.app.Service.START_NOT_STICKY, result)
    assertEquals(DISMISS_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertEquals(3, shadowOf(service).stopSelfId)
    assertTrue(isUserEngagedTimeoutEnabled())
  }

  @Test
  fun `onTaskRemoved while a car is connected after pausing suppresses foreground and invalidates in-flight callbacks until play resumes`() {
    val session = service.session
    service.addSession(session)
    player.load(TestFixtures.track(title = "a", src = "https://s/a.mp3"))
    player.play()
    connectCarController(session)
    val (inFlightCount, inFlightNotif) = captureInFlightNotification()
    player.pause()
    idle()
    assertTrue(shouldRunInForeground())
    val application = RuntimeEnvironment.getApplication()
    shadowOf(application).clearStartedServices()

    service.onTaskRemoved(null)
    replayNotificationUpdated(inFlightCount, session, inFlightNotif)
    service.triggerNotificationUpdate()
    idle()

    assertNull(shadowOf(application).nextStartedService)
    assertFalse(player.playWhenReady)
    assertTrue(shadowOf(service).isForegroundStopped)
    assertTrue(shadowOf(service).notificationShouldRemoved)
    assertFalse(shadowOf(service).isStoppedBySelf)

    player.play()
    idle()
    assertNotNull(shadowOf(application).nextStartedService)
  }
}
