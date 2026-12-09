package com.audiobrowser.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.MainThread
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.audiobrowser.RemoteOutputs
import com.margelo.nitro.audiobrowser.Output
import com.margelo.nitro.audiobrowser.OutputType
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import timber.log.Timber

/**
 * Reports the audio output media plays to: a selected [RemoteOutputs] route first, else the local
 * device.
 *
 * On API 33+ the local device is [AudioManager.getAudioDevicesForAttributes] for `USAGE_MEDIA`,
 * which follows a manual reroute through the system output switcher while headphones stay
 * connected; `isBluetoothA2dpOn` and MediaRouter's selected route report only the connected device.
 * Below 33 a heuristic over the connected devices stands in, and misses such a reroute.
 *
 * Monitoring [AudioManager] calls run on a serialized background worker so Binder IPC to
 * AudioService never blocks the main thread. Change events arrive on the main thread; [current]
 * reads [AudioManager] live and can be called from any non-main thread.
 */
class OutputMonitor internal constructor(context: Context, private val worker: Executor) :
  DefaultLifecycleObserver {

  @OptIn(ExperimentalCoroutinesApi::class)
  constructor(context: Context) : this(context, Dispatchers.IO.limitedParallelism(1).asExecutor())

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val mainHandler = Handler(Looper.getMainLooper())

  private val mediaAttributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()

  // Last emitted output, written on main only; [current] reads it from any thread.
  @Volatile private var cached: Output? = null

  @Volatile private var onOutputChanged: ((Output) -> Unit)? = null

  @Volatile private var destroyed = false

  // Main-thread only.
  private var started = false
  // Incremented whenever a remote output is active in [scheduleRecompute] — even when equal to
  // [cached] — so a local read started before a remote detour is dropped even if playback has
  // already returned to local (or re-selected the same remote before the local read settled).
  @Volatile private var remoteEpoch = 0L

  // Serialized on [worker].
  private var deviceCallbackRegistered = false

  // Coalesces triggers while a read is queued so a stalled AudioService builds no backlog.
  private val pendingReason = AtomicReference<String?>(null)

  /**
   * Read live; the last emitted output when there is no reading, null before any. Calls
   * [AudioManager] synchronously, so invoke off the main thread.
   */
  val current: Output?
    get() = RemoteOutputs.current ?: computeLocalOutput() ?: fallbackOutput()

  fun setOnOutputChanged(callback: (Output) -> Unit) {
    onOutputChanged = callback
  }

  private val deviceCallback =
    object : AudioDeviceCallback() {
      override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) =
        scheduleRecompute("device-added")

      override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) =
        scheduleRecompute("device-removed")
    }

  private val remoteOutputListener = { scheduleRecompute("remote-output") }

  // API 33+ only: a manual reroute to an already-connected device emits no public event
  // (AudioDeviceCallback is add/remove only and getAudioDevicesForAttributes has no listener).
  // Below 33 the legacy heuristic cannot see such a reroute, so polling adds nothing.
  private val poll =
    object : Runnable {
      override fun run() {
        if (destroyed) return
        scheduleRecompute("poll")
        mainHandler.postDelayed(this, POLL_INTERVAL_MS)
      }
    }

  /** Safe from any thread: registers lifecycle on main and AudioManager off main. */
  fun start() {
    mainHandler.post {
      if (destroyed || started) return@post
      started = true
      worker.execute {
        if (destroyed) return@execute
        try {
          audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
          deviceCallbackRegistered = true
        } catch (e: Exception) {
          Timber.w(e, "OutputMonitor: failed to register audio device callback")
        }
      }
      RemoteOutputs.addListener(remoteOutputListener)
      // Delivers onStart at once when already in the foreground, which triggers a read.
      ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }
  }

  // Reads at once, so a reroute made in the background shows on return.
  override fun onStart(owner: LifecycleOwner) {
    if (destroyed) return
    scheduleRecompute("foreground")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      mainHandler.removeCallbacks(poll)
      mainHandler.postDelayed(poll, POLL_INTERVAL_MS)
    }
  }

  // The device callback stays registered in the background; only the poll stops.
  override fun onStop(owner: LifecycleOwner) {
    mainHandler.removeCallbacks(poll)
  }

  /** Must be called on the owner's dispose, or the callbacks leak across JS runtime reloads. */
  fun destroy() {
    destroyed = true
    onOutputChanged = null
    mainHandler.post {
      mainHandler.removeCallbacks(poll)
      if (started) {
        started = false
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        RemoteOutputs.removeListener(remoteOutputListener)
        worker.execute {
          if (!deviceCallbackRegistered) return@execute
          deviceCallbackRegistered = false
          try {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
          } catch (e: Exception) {
            Timber.w(e, "OutputMonitor: failed to unregister audio device callback")
          }
        }
      }
    }
  }

  @MainThread
  private fun scheduleRecompute(reason: String) {
    if (destroyed) return
    RemoteOutputs.current?.let { remote ->
      remoteEpoch++
      applyOutput(reason, remote)
      return
    }
    if (pendingReason.getAndSet(reason) == null) {
      worker.execute(::runRecompute)
    }
  }

  private fun runRecompute() {
    val reason = pendingReason.getAndSet(null) ?: return
    val epoch = remoteEpoch
    if (destroyed || RemoteOutputs.current != null) return
    val local = computeLocalOutput()
    mainHandler.post {
      if (destroyed || RemoteOutputs.current != null || epoch != remoteEpoch) return@post
      val output = local ?: fallbackOutput() ?: return@post
      applyOutput(reason, output)
    }
  }

  // With no local reading, a remote output that is gone falls back to the phone speaker, so
  // listeners and [current] never keep reporting a remote route that is no longer active.
  private fun fallbackOutput(): Output? =
    cached?.let { if (it.type in REMOTE_TYPES) PHONE_SPEAKER else it }

  @MainThread
  private fun applyOutput(reason: String, output: Output) {
    if (destroyed || output == cached) return
    cached = output
    Timber.d("OutputMonitor [%s]: type=%s name=%s", reason, output.type, output.name)
    onOutputChanged?.invoke(output)
  }

  private fun computeLocalOutput(): Output? =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val sinks =
          audioManager
            .getAudioDevicesForAttributes(mediaAttributes)
            .filter { it.isSink }
            .ifEmpty {
              return null
            }
        // Sinks with no output of their own, such as the remote submix of screen mirroring: no
        // reading would keep the last output, so headphones gone since would still show.
        sinks.firstNotNullOfOrNull(::outputOf) ?: PHONE_SPEAKER
      } else {
        computeOutputLegacy()
      }
    } catch (e: Exception) {
      Timber.w(e, "OutputMonitor: failed to read audio output")
      null
    }

  // API < 33: cannot tell which connected device renders, so it guesses from isBluetoothA2dpOn.
  @Suppress("DEPRECATION")
  private fun computeOutputLegacy(): Output? {
    val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filterNotNull()
    val device =
      when {
        audioManager.isBluetoothA2dpOn ->
          outputs.firstOrNull {
            outputTypeOf(it.type) == OutputType.BLUETOOTH &&
              it.type != AudioDeviceInfo.TYPE_BLUETOOTH_SCO
          }
        else ->
          outputs.firstOrNull { outputTypeOf(it.type) == OutputType.HEADPHONES }
            ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
      } ?: return null
    return outputOf(device)
  }

  companion object {
    private const val POLL_INTERVAL_MS = 1000L
    private val REMOTE_TYPES = setOf(OutputType.REMOTE, OutputType.CAST, OutputType.SONOS)

    private val PHONE_SPEAKER =
      Output(type = OutputType.SPEAKER, name = Build.MODEL, external = false)

    private fun outputOf(device: AudioDeviceInfo): Output? {
      // A bus's product name is its address, such as bus0_media_out.
      if (device.type == AudioDeviceInfo.TYPE_BUS) return PHONE_SPEAKER
      val type = outputTypeOf(device.type) ?: return null
      val name = device.productName?.toString()?.ifBlank { null } ?: Build.MODEL
      return Output(type = type, name = name, external = isExternal(type))
    }

    private fun isExternal(type: OutputType): Boolean =
      type != OutputType.SPEAKER && type != OutputType.RECEIVER

    /**
     * Maps an [AudioDeviceInfo] `TYPE_*` to an [OutputType]; null for a device no listener picks
     * for media, such as the remote submix of screen casting, and for any type not listed.
     */
    fun outputTypeOf(deviceType: Int): OutputType? =
      when (deviceType) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST,
        AudioDeviceInfo.TYPE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> OutputType.BLUETOOTH

        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET -> OutputType.HEADPHONES

        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> OutputType.USB

        AudioDeviceInfo.TYPE_HDMI,
        AudioDeviceInfo.TYPE_HDMI_ARC,
        AudioDeviceInfo.TYPE_HDMI_EARC -> OutputType.HDMI

        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> OutputType.RECEIVER

        AudioDeviceInfo.TYPE_MULTICHANNEL_GROUP,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
        AudioDeviceInfo.TYPE_AUX_LINE,
        AudioDeviceInfo.TYPE_DOCK,
        AudioDeviceInfo.TYPE_DOCK_ANALOG,
        AudioDeviceInfo.TYPE_IP -> OutputType.OTHER

        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE,
        // Android Automotive plays media through the car's own speakers on a bus.
        AudioDeviceInfo.TYPE_BUS -> OutputType.SPEAKER

        else -> null
      }
  }
}
