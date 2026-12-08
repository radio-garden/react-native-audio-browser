package com.audiobrowser

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Tracks placeholder ownership explicitly because `NotificationManager.activeNotifications` omits
 * `FOREGROUND_SERVICE_DEFERRED` placeholders and notifications when `POST_NOTIFICATIONS` is denied.
 */
internal class ForegroundHold<S>
internal constructor(
  private val service: S,
  private val startForeground: (Int, Notification) -> Unit,
) where S : MediaSessionService, S : MediaSessionService.Listener {

  constructor(
    service: S
  ) : this(service, { id, notification -> service.startForegroundMedia(id, notification) })

  var isPlaceholderActive = false
    private set

  /**
   * Runs [play] for a start sent with `startForegroundService`, with the service held in the
   * foreground meanwhile ([holdForeground]). [play] reports failure by returning false, not by
   * throwing; then the placeholder is released, and the service stops unless [hasMedia] says the
   * player still has something to keep it for.
   */
  fun playInForeground(
    scope: CoroutineScope,
    startId: Int,
    hasMedia: () -> Boolean,
    play: suspend () -> Boolean,
  ) {
    holdForeground()
    scope.launch {
      if (play()) return@launch
      releasePlaceholder()
      if (!hasMedia()) service.stopSelf(startId)
    }
  }

  /**
   * Calls `startForeground()` even when already foreground so a concurrent `startForegroundService`
   * cannot miss its deadline. Uses Media3's notification id and channel (valid while the library
   * sets no notification provider of its own). Holds nothing below API 26; a refusal reaches
   * [MediaSessionService.Listener.onForegroundServiceStartNotAllowedException] only when
   * [recordFailure] is true.
   */
  @OptIn(UnstableApi::class)
  fun holdForeground(recordFailure: Boolean = true) {
    if (Build.VERSION.SDK_INT < 26) return
    val existing = service.mediaNotification()?.notification
    val notification = existing ?: service.placeholder()
    val postedPlaceholder = existing == null
    val wasForeground = service.isForeground()
    if (
      !startForegroundSafe(
        DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
        notification,
        recordFailure,
      )
    ) {
      return
    }
    isPlaceholderActive = postedPlaceholder
    // Already foreground but activeNotifications was empty (e.g. POST_NOTIFICATIONS denied):
    // ask Media3 to re-post its MediaStyle notification over the placeholder.
    if (postedPlaceholder && wasForeground && service.sessions.isNotEmpty()) {
      service.triggerNotificationUpdate()
    }
  }

  /**
   * Satisfies and drops a `startForegroundService` start on a separate notification id so Media3's
   * detached notification is untouched and refusals do not record a battery warning.
   */
  fun dismissForegroundStart() {
    if (Build.VERSION.SDK_INT < 26) return
    if (
      startForegroundSafe(DISMISS_NOTIFICATION_ID, service.placeholder(), recordFailure = false)
    ) {
      ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
    isPlaceholderActive = false
  }

  fun stopForeground() {
    ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
    isPlaceholderActive = false
  }

  fun onMedia3NotificationUpdated() {
    isPlaceholderActive = false
  }

  /**
   * Asks Media3 to update its notification, then drops the placeholder if Media3 did not take over
   * (no session added yet, or the update was skipped).
   */
  @OptIn(UnstableApi::class)
  fun releasePlaceholder() {
    service.triggerNotificationUpdate()
    if (isPlaceholderActive) {
      stopForeground()
    }
  }

  private fun startForegroundSafe(
    notificationId: Int,
    notification: Notification,
    recordFailure: Boolean,
  ): Boolean {
    return try {
      startForeground(notificationId, notification)
      true
    } catch (e: IllegalStateException) {
      if (Build.VERSION.SDK_INT < 31 || e !is ForegroundServiceStartNotAllowedException) throw e
      Timber.w(e, "Foreground start refused")
      if (recordFailure) service.onForegroundServiceStartNotAllowedException()
      false
    }
  }
}

/** Whether this is a press `MediaButtonReceiver` starts the service in the foreground for. */
internal fun Intent.isForegroundStartKey(): Boolean {
  if (action != Intent.ACTION_MEDIA_BUTTON) return false
  val event = IntentCompat.getParcelableExtra(this, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
  return event != null &&
    event.action == KeyEvent.ACTION_DOWN &&
    event.repeatCount == 0 &&
    event.keyCode in PLAY_KEYS
}

internal const val MEDIA3_START_SELF_UID_EXTRA = "androidx.media3.session.intent.uid"

/** Separate from Media3's notification (1001) and shutdown notification (20938). */
internal const val DISMISS_NOTIFICATION_ID =
  DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID + 1

internal fun Intent.isMedia3StartSelf(): Boolean = hasExtra(MEDIA3_START_SELF_UID_EXTRA)

internal fun Intent.isForegroundStartIntent(): Boolean =
  action == "android.media.action.MEDIA_PLAY_FROM_SEARCH" ||
    isForegroundStartKey() ||
    isMedia3StartSelf() ||
    (Build.VERSION.SDK_INT in 26..30 && action == Intent.ACTION_MEDIA_BUTTON)

internal fun MediaSessionService.isForeground(): Boolean =
  Build.VERSION.SDK_INT >= 29 && foregroundServiceType != ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE

private val PLAY_KEYS =
  setOf(
    KeyEvent.KEYCODE_MEDIA_PLAY,
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
    KeyEvent.KEYCODE_HEADSETHOOK,
  )

private fun MediaSessionService.mediaNotification() =
  getSystemService(NotificationManager::class.java).activeNotifications.firstOrNull {
    it.id == DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
  }

private fun MediaSessionService.startForegroundMedia(
  notificationId: Int,
  notification: Notification,
) =
  ServiceCompat.startForeground(
    this,
    notificationId,
    notification,
    if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
  )

@OptIn(UnstableApi::class)
private fun MediaSessionService.placeholder(): Notification {
  NotificationManagerCompat.from(this)
    .createNotificationChannel(
      NotificationChannelCompat.Builder(
          DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID,
          NotificationManagerCompat.IMPORTANCE_LOW,
        )
        .setName(getString(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_NAME_RESOURCE_ID))
        .build()
    )
  return NotificationCompat.Builder(this, DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
    .setSmallIcon(androidx.media3.session.R.drawable.media3_notification_small_icon)
    .setVisibility(NotificationCompat.VISIBILITY_SECRET)
    .setCategory(Notification.CATEGORY_TRANSPORT)
    .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
    .build()
}
