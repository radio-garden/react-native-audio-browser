package com.audiobrowser.util

import android.content.Context
import java.util.concurrent.atomic.AtomicLong

/**
 * Remembers, across process death, that Android 12+ refused to start the foreground service from
 * the background (`ForegroundServiceStartNotAllowedException`, e.g. a Bluetooth resume while the
 * app is killed), so the app can warn the user on its next session.
 */
object BatteryWarningStore {
  private const val PREFS_NAME = "audio_browser_battery"
  private const val KEY_WARNING_PENDING = "warning_pending"

  private val writes = Any()
  private val version = AtomicLong()

  internal val warningVersion: Long
    get() = version.get()

  fun recordFailure(context: Context) {
    val editor = getPrefs(context).edit().putBoolean(KEY_WARNING_PENDING, true)
    synchronized(writes) {
      version.incrementAndGet()
      editor.apply()
    }
  }

  /** True from [recordFailure] until [clearWarning]. */
  fun isWarningPending(context: Context): Boolean =
    getPrefs(context).getBoolean(KEY_WARNING_PENDING, false)

  fun clearWarning(context: Context) {
    val editor = getPrefs(context).edit().putBoolean(KEY_WARNING_PENDING, false)
    synchronized(writes) {
      version.incrementAndGet()
      editor.apply()
    }
  }

  internal fun clearWarningIfPending(context: Context): Long? {
    val expectedVersion = warningVersion
    val prefs = getPrefs(context)
    if (!prefs.getBoolean(KEY_WARNING_PENDING, false)) return null
    val editor = prefs.edit().putBoolean(KEY_WARNING_PENDING, false)
    return synchronized(writes) {
      if (warningVersion != expectedVersion) return@synchronized null
      editor.apply()
      version.incrementAndGet()
    }
  }

  private fun getPrefs(context: Context) =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
