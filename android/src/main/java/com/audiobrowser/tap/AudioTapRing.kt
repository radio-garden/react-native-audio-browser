package com.audiobrowser.tap

import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal class DrainedSlot(
  val bytes: ByteArray,
  val presentationTimeUs: Long,
  val droppedFrames: Int,
)

/**
 * Lock-free SPSC ring buffer: only one producer thread may call [write] and only one consumer
 * thread may call [drainNext]. [write] must not lock, allocate, or block.
 */
internal class AudioTapRing(
  private val slotCount: Int = DEFAULT_SLOT_COUNT,
  val slotBytes: Int = DEFAULT_SLOT_BYTES,
) {
  init {
    require(slotCount > 0) { "slotCount must be positive" }
    require(slotBytes > 0) { "slotBytes must be positive" }
  }

  private val data = ByteArray(slotCount * slotBytes)
  private val lengths = IntArray(slotCount)
  private val presentationTimesUs = LongArray(slotCount)
  private val droppedFrames = IntArray(slotCount)
  private val sessions = LongArray(slotCount)
  private val writeIndex = AtomicLong(0)
  private val readIndex = AtomicLong(0)
  private val invalidated = AtomicBoolean(false)
  private val totalDroppedFramesCount = AtomicLong(0)

  // Producer thread only.
  private var pendingDropped = 0
  private var pendingDroppedSession = -1L

  val isInvalidated: Boolean
    get() = invalidated.get()

  val totalDroppedFrames: Long
    get() = totalDroppedFramesCount.get()

  fun invalidate() {
    invalidated.set(true)
  }

  fun write(
    src: ByteBuffer,
    presentationTimeUs: Long,
    session: Long,
    format: AudioTapFormat,
  ): Boolean {
    if (invalidated.get()) return false
    val frameBytes = format.bytesPerFrame
    if (frameBytes <= 0 || format.sampleRateHz <= 0) return false
    val chunkBytes = slotBytes - slotBytes % frameBytes
    if (chunkBytes <= 0) return false

    if (session != pendingDroppedSession) {
      pendingDropped = 0
      pendingDroppedSession = session
    }

    var wroteAny = false
    var framesDone = 0L
    while (src.hasRemaining()) {
      if (invalidated.get()) return wroteAny
      val length = minOf(src.remaining() - src.remaining() % frameBytes, chunkBytes)
      if (length == 0) {
        src.position(src.limit())
        return wroteAny
      }
      val frames = length / frameBytes
      val w = writeIndex.get()
      val r = readIndex.get()
      if (w - r >= slotCount) {
        pendingDropped = minOf(pendingDropped.toLong() + frames, Int.MAX_VALUE.toLong()).toInt()
        totalDroppedFramesCount.addAndGet(frames.toLong())
        src.position(src.position() + length)
      } else {
        val slot = (w % slotCount).toInt()
        src.get(data, slot * slotBytes, length)
        lengths[slot] = length
        presentationTimesUs[slot] = presentationTimeUs + framesToUs(framesDone, format.sampleRateHz)
        droppedFrames[slot] = pendingDropped
        sessions[slot] = session
        pendingDropped = 0
        writeIndex.set(w + 1)
        wroteAny = true
      }
      framesDone += frames
    }
    return wroteAny
  }

  /**
   * Copies out and advances [readIndex] before returning so slow consumer callbacks never pin a
   * slot.
   */
  fun drainNext(session: Long): DrainedSlot? {
    while (true) {
      if (invalidated.get()) return null
      val r = readIndex.get()
      val w = writeIndex.get()
      if (r == w) return null
      val slot = (r % slotCount).toInt()
      val matches = sessions[slot] == session
      val drained =
        if (matches) {
          val offset = slot * slotBytes
          DrainedSlot(
            bytes = data.copyOfRange(offset, offset + lengths[slot]),
            presentationTimeUs = presentationTimesUs[slot],
            droppedFrames = droppedFrames[slot],
          )
        } else {
          null
        }
      readIndex.set(r + 1)
      if (matches) {
        return if (invalidated.get()) null else drained
      }
    }
  }

  companion object {
    const val DEFAULT_SLOT_COUNT = 32
    const val DEFAULT_SLOT_BYTES = 16 * 1024
  }
}

internal fun framesToUs(frames: Long, sampleRateHz: Int): Long {
  val sr = sampleRateHz.toLong()
  return (frames / sr) * 1_000_000L + (frames % sr) * 1_000_000L / sr
}
