package com.audiobrowser.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class BatteryStatusMonitor(private val context: Context) {
  data class Change(val status: BatteryOptimizationHelper.Status, val warningClearedAt: Long?)

  private val mutex = Mutex()
  private var lastKnownStatus: BatteryOptimizationHelper.Status? = null

  suspend fun check(warningVersion: Long): Change? =
    mutex.withLock {
      withContext(Dispatchers.IO) {
        val current = BatteryOptimizationHelper.getStatus(context)
        val previous = lastKnownStatus
        lastKnownStatus = current
        if (previous == null || previous == current) return@withContext null
        val clearedAt =
          if (current == BatteryOptimizationHelper.Status.UNRESTRICTED) {
            BatteryWarningStore.clearWarningIfPending(context, warningVersion)
          } else null
        Change(current, clearedAt)
      }
    }
}
