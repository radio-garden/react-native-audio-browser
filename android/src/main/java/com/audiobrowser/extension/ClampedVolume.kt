package com.audiobrowser.extension

/** [level] clamped to the player's 0–1 volume; null for NaN, which is nearer neither end. */
fun clampedVolume(level: Double): Float? =
  if (level.isNaN()) null else level.coerceIn(0.0, 1.0).toFloat()
