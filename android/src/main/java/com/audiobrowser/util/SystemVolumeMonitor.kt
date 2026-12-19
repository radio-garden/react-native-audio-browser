package com.audiobrowser.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import timber.log.Timber

/**
 * The music stream's volume as 0.0–1.0. Registers its receiver on construction; the owner must call
 * [destroy].
 *
 * Broadcast [AudioManager] reads run on a serialized background worker so Binder IPC to
 * AudioService never blocks the main thread, and callbacks arrive on the main thread.
 */
class SystemVolumeMonitor
internal constructor(private val context: Context, private val worker: Executor) {

  @OptIn(ExperimentalCoroutinesApi::class)
  constructor(context: Context) : this(context, Dispatchers.IO.limitedParallelism(1).asExecutor())

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile private var onVolumeChanged: ((Double) -> Unit)? = null

  @Volatile private var destroyed = false

  private val unregistered = AtomicBoolean(false)

  // Coalesces broadcasts while a read is queued so a stalled AudioService builds no backlog.
  private val readPending = AtomicBoolean(false)

  /**
   * Reads the current music stream volume synchronously from [AudioManager]; invoke off the main
   * thread.
   */
  fun getVolume(): Double = getCurrentVolume()

  /**
   * Clamps to 0.0–1.0 and truncates to the stream's step below. Calls [AudioManager] synchronously;
   * invoke off the main thread.
   */
  fun setVolume(volume: Double) {
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val newVolume = (volume.coerceIn(0.0, 1.0) * maxVolume).toInt()
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
  }

  fun setOnVolumeChanged(callback: (Double) -> Unit) {
    onVolumeChanged = callback
    if (destroyed) onVolumeChanged = null
  }

  private fun getCurrentVolume(): Double {
    val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    return normalizeVolume(currentVolume, maxVolume)
  }

  private fun normalizeVolume(currentVolume: Int, maxVolume: Int): Double =
    if (maxVolume > 0) currentVolume.toDouble() / maxVolume else 0.0

  private fun scheduleVolumeRead() {
    if (destroyed) return
    if (readPending.compareAndSet(false, true)) {
      worker.execute(::readAndNotify)
    }
  }

  private fun readAndNotify() {
    if (!readPending.getAndSet(false) || destroyed) return
    val volume =
      try {
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (destroyed) return
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        normalizeVolume(currentVolume, maxVolume)
      } catch (e: Exception) {
        Timber.w(e, "SystemVolumeMonitor: failed to read system volume")
        return
      }
    if (destroyed) return
    mainHandler.post {
      if (destroyed) return@post
      onVolumeChanged?.invoke(volume)
    }
  }

  private val volumeReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context, intent: Intent) {
        if (destroyed) return
        val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
        if (streamType == AudioManager.STREAM_MUSIC) {
          scheduleVolumeRead()
        }
      }
    }

  init {
    try {
      // Hidden AudioManager broadcast: the SDK has no public constant for it or its stream extra.
      context.registerReceiver(volumeReceiver, IntentFilter("android.media.VOLUME_CHANGED_ACTION"))
    } catch (e: RuntimeException) {
      Timber.w(e, "Volume receiver refused, reporting no volume changes")
      unregistered.set(true)
    }
  }

  /**
   * Unregisters the receiver. Without it the receiver leaks across JS runtime reloads. Safe to call
   * more than once.
   */
  fun destroy() {
    destroyed = true
    onVolumeChanged = null
    mainHandler.removeCallbacksAndMessages(null)
    if (unregistered.compareAndSet(false, true)) {
      try {
        context.unregisterReceiver(volumeReceiver)
      } catch (_: IllegalArgumentException) {}
    }
  }
}
