package com.audiobrowser.tap

import android.os.Handler
import android.os.Looper
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.LockSupport
import timber.log.Timber

internal const val NO_SESSION = -1L
private const val DRAIN_INTERVAL_NS = 10_000_000L

internal data class EngineRegistration(val hasConsumers: Boolean)

internal class ActiveSession(val id: Long, val format: AudioTapFormat?, val ring: AudioTapRing?)

/**
 * Single-engine tap hub. [ringFor] and [isActiveSession] run on ExoPlayer's audio thread and must
 * not lock or allocate.
 */
internal class AudioTapHub(
  private val postToMain: (Runnable) -> Unit = defaultMainPoster(),
  private val startThread: Boolean = true,
  private val ringFactory: () -> AudioTapRing = ::AudioTapRing,
) {
  private class EngineState(
    val engine: Any,
    val onDemandChanged: (Boolean) -> Unit,
    var notifiedDemand: Boolean,
  ) {
    @Volatile var ring: AudioTapRing? = null
  }

  private class Entry(val id: Long, consumer: AudioTapConsumer) {
    val consumerRef = WeakReference(consumer)
    @Volatile var tokenRef: WeakReference<AudioTapSubscription>? = null
    @Volatile var cancelled = false

    // Written on the delivery thread only; volatile for visibility on 32-bit ABIs.
    @Volatile var preparedSession = NO_SESSION

    fun liveConsumer(): AudioTapConsumer? {
      if (cancelled) return null
      val token = tokenRef
      if (token != null && token.get() == null) return null
      return consumerRef.get()
    }
  }

  private val stateLock = Any()
  private val consumers = CopyOnWriteArrayList<Entry>()
  private val nextEntryId = AtomicLong(1)
  private val nextSessionId = AtomicLong(1)

  @Volatile private var engineState: EngineState? = null
  @Volatile private var session = ActiveSession(NO_SESSION, null, null)
  @Volatile private var deliveryThread: Thread? = null

  val isOnDeliveryThread: Boolean
    get() = Thread.currentThread() === deliveryThread

  val hasConsumers: Boolean
    get() = synchronized(stateLock) { pruneDeadConsumersLocked() }

  fun subscribe(consumer: AudioTapConsumer): AudioTapSubscription {
    val id = nextEntryId.getAndIncrement()
    val entry = Entry(id, consumer)
    val subscription = AudioTapSubscription(consumer) { unsubscribe(entry) }
    entry.tokenRef = WeakReference(subscription)

    val notifyEngine: Any? =
      synchronized(stateLock) {
        pruneDeadConsumersLocked()
        consumers.add(entry)
        val engine = engineState
        if (engine != null && engine.ring == null) {
          engine.ring = ringFactory()
        }
        if (engine != null && !engine.notifiedDemand) engine.engine else null
      }
    if (notifyEngine != null) scheduleDemandSync(notifyEngine)
    wake()
    return subscription
  }

  private fun unsubscribe(entry: Entry) {
    entry.cancelled = true
    val notifyEngine =
      synchronized(stateLock) {
        consumers.remove(entry)
        syncAfterConsumerChangeLocked()
      }
    if (notifyEngine != null) scheduleDemandSync(notifyEngine)
  }

  /**
   * Registers [engine] as the single active tap source; returns null while another engine holds the
   * slot. [onDemandChanged] is called on the main thread when consumer presence flips.
   */
  fun register(engine: Any, onDemandChanged: (Boolean) -> Unit): EngineRegistration? {
    val hasConsumers: Boolean
    synchronized(stateLock) {
      if (engineState != null) return null
      hasConsumers = pruneDeadConsumersLocked()
      val state = EngineState(engine, onDemandChanged, notifiedDemand = hasConsumers)
      if (hasConsumers) state.ring = ringFactory()
      engineState = state
    }
    return EngineRegistration(hasConsumers)
  }

  fun unregister(engine: Any) {
    val needsWake: Boolean
    synchronized(stateLock) {
      val current = engineState
      if (current == null || current.engine !== engine) return
      current.ring?.invalidate()
      current.ring = null
      engineState = null
      needsWake = endActiveSessionLocked()
    }
    if (needsWake) wake()
  }

  fun isEngine(engine: Any): Boolean = engineState?.engine === engine

  fun ringFor(engine: Any): AudioTapRing? {
    val current = engineState ?: return null
    return if (current.engine === engine) current.ring else null
  }

  fun isActiveSession(sessionId: Long): Boolean = sessionId != NO_SESSION && session.id == sessionId

  fun beginSession(engine: Any, format: AudioTapFormat): ActiveSession? {
    var notifyEngine: Any? = null
    val started: ActiveSession? =
      synchronized(stateLock) {
        val current = engineState
        if (current == null || current.engine !== engine) return@synchronized null
        if (!pruneDeadConsumersLocked()) {
          notifyEngine = syncAfterConsumerChangeLocked()
          return@synchronized null
        }
        val ring = current.ring ?: ringFactory().also { current.ring = it }
        ActiveSession(nextSessionId.getAndIncrement(), format, ring).also { session = it }
      }
    if (notifyEngine != null) scheduleDemandSync(notifyEngine!!)
    if (started != null) wake()
    return started
  }

  fun endSession(engine: Any, sessionId: Long) {
    if (sessionId == NO_SESSION) return
    val needsWake: Boolean
    synchronized(stateLock) {
      val current = engineState
      if (current == null || current.engine !== engine) return
      if (session.id != sessionId) return
      needsWake = endActiveSessionLocked()
    }
    if (needsWake) wake()
  }

  /**
   * Returns true while an active session must be polled every [DRAIN_INTERVAL_NS] (audio-thread
   * writes never call [wake]), or false when the delivery thread may park until woken.
   */
  internal fun deliver(): Boolean {
    while (true) {
      val notifyEngine = synchronized(stateLock) { syncAfterConsumerChangeLocked() }
      if (notifyEngine != null) scheduleDemandSync(notifyEngine)

      val current = session
      for (entry in consumers) {
        val consumer = entry.liveConsumer() ?: continue
        if (
          entry.preparedSession != NO_SESSION &&
            (entry.preparedSession != current.id || current.format == null)
        ) {
          entry.preparedSession = NO_SESSION
          notify(consumer) { onReset() }
        }
      }

      val format = current.format
      val ring = current.ring
      if (format == null || ring == null || consumers.isEmpty()) {
        if (session !== current) continue
        return false
      }

      for (entry in consumers) {
        if (session !== current) break
        val consumer = entry.liveConsumer() ?: continue
        if (entry.preparedSession != current.id) {
          entry.preparedSession = current.id
          notify(consumer) { onPrepare(format) }
        }
      }
      if (session !== current) continue

      while (session === current) {
        val slot = ring.drainNext(current.id) ?: break
        if (session !== current) break
        val shared = ByteBuffer.wrap(slot.bytes)
        for (entry in consumers) {
          if (session !== current) break
          val consumer = entry.liveConsumer() ?: continue
          if (entry.preparedSession != current.id) {
            entry.preparedSession = current.id
            notify(consumer) { onPrepare(format) }
            if (entry.cancelled || session !== current) continue
          }
          // asReadOnlyBuffer() resets byte order to BIG_ENDIAN.
          val view = shared.asReadOnlyBuffer().order(ByteOrder.nativeOrder())
          notify(consumer) { onBuffer(view, slot.presentationTimeUs, slot.droppedFrames) }
        }
      }

      if (session !== current) continue
      return consumers.isNotEmpty()
    }
  }

  private fun pruneDeadConsumersLocked(): Boolean {
    var hasLive = false
    for (entry in consumers) {
      if (entry.liveConsumer() == null) {
        consumers.remove(entry)
      } else {
        hasLive = true
      }
    }
    return hasLive
  }

  private fun syncAfterConsumerChangeLocked(): Any? {
    val hasLive = pruneDeadConsumersLocked()
    val engine = engineState
    if (!hasLive) {
      if (engine != null) detachEngineRingLocked(engine)
      endActiveSessionLocked()
    }
    return if (engine != null && engine.notifiedDemand != hasLive) engine.engine else null
  }

  private fun detachEngineRingLocked(engine: EngineState) {
    engine.ring?.invalidate()
    engine.ring = null
  }

  private fun endActiveSessionLocked(): Boolean {
    val hadActive = session.format != null
    session = ActiveSession(nextSessionId.getAndIncrement(), null, null)
    return hadActive || consumers.any { it.preparedSession != NO_SESSION }
  }

  private fun scheduleDemandSync(targetEngine: Any) {
    postToMain(
      Runnable {
        val pending: Pair<(Boolean) -> Unit, Boolean>? =
          synchronized(stateLock) {
            val current = engineState
            if (current == null || current.engine !== targetEngine) return@synchronized null
            val desired = pruneDeadConsumersLocked()
            if (desired == current.notifiedDemand) return@synchronized null
            current.notifiedDemand = desired
            current.onDemandChanged to desired
          }
        pending?.let { (callback, demanded) -> callback(demanded) }
      }
    )
  }

  private fun ensureDeliveryThread(): Thread {
    deliveryThread?.let {
      return it
    }
    synchronized(stateLock) {
      deliveryThread?.let {
        return it
      }
      val t =
        Thread(
            {
              while (true) {
                if (deliver()) {
                  LockSupport.parkNanos(this, DRAIN_INTERVAL_NS)
                } else {
                  LockSupport.park(this)
                }
              }
            },
            DELIVERY_THREAD_NAME,
          )
          .apply { isDaemon = true }
      deliveryThread = t
      t.start()
      return t
    }
  }

  private fun wake() {
    if (!startThread) return
    val t = deliveryThread ?: if (consumers.isNotEmpty()) ensureDeliveryThread() else return
    LockSupport.unpark(t)
  }

  private inline fun notify(consumer: AudioTapConsumer, call: AudioTapConsumer.() -> Unit) {
    try {
      consumer.call()
    } catch (e: Throwable) {
      Timber.e(e, "AudioTapConsumer threw")
    }
  }

  companion object {
    const val DELIVERY_THREAD_NAME = "com.audiobrowser.audio-tap"
    val shared = AudioTapHub()

    private fun defaultMainPoster(): (Runnable) -> Unit {
      val cached = AtomicReference<Handler?>(null)
      return { runnable ->
        val looper = Looper.getMainLooper()
        val handler =
          cached.get()?.takeIf { it.looper === looper } ?: Handler(looper).also { cached.set(it) }
        handler.post(runnable)
      }
    }
  }
}
