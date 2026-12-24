package com.audiobrowser

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import com.facebook.react.ReactApplication
import com.facebook.react.ReactInstanceEventListener
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactContext
import com.facebook.react.bridge.UiThreadUtil
import com.facebook.react.internal.featureflags.ReactNativeNewArchitectureFeatureFlags
import com.facebook.react.jstasks.HeadlessJsTaskConfig
import com.facebook.react.jstasks.HeadlessJsTaskContext
import com.facebook.react.jstasks.HeadlessJsTaskEventListener
import java.lang.ref.WeakReference
import timber.log.Timber

/**
 * Runs the JS headless task while [Service] holds its binding; binding starts the task. Unlike
 * React Native's `HeadlessJsTaskService`, it takes no wake lock.
 */
class HeadlessTaskService : Service(), HeadlessJsTaskEventListener {

  inner class LocalBinder : Binder() {
    fun getService() = this@HeadlessTaskService
  }

  private val binder = LocalBinder()
  private var destroyed = false
  private var removeInitListener: (() -> Unit)? = null
  private var taskContext: WeakReference<HeadlessJsTaskContext>? = null

  override fun onBind(intent: Intent): IBinder {
    Timber.d("starting headless task")
    if (!destroyed) startTask()
    return binder
  }

  /** Starts the task on the app's React context, starting React first when it has none. */
  @Suppress("DEPRECATION")
  private fun startTask() {
    UiThreadUtil.assertOnUiThread()
    val app = application as ReactApplication
    // The host getter comes before the flag: an app may load React Native in it, and the flag
    // reads through JNI.
    val host = app.reactHost
    if (ReactNativeNewArchitectureFeatureFlags.enableBridgelessArchitecture()) {
      checkNotNull(host) { "ReactHost is not initialized" }
      host.currentReactContext?.let {
        startTaskOn(it)
        return
      }
      awaitContext(
        addListener = host::addReactInstanceEventListener,
        removeListener = host::removeReactInstanceEventListener,
        start = host::start,
      )
    } else {
      val manager = app.reactNativeHost.reactInstanceManager
      manager.currentReactContext?.let {
        startTaskOn(it)
        return
      }
      awaitContext(
        addListener = manager::addReactInstanceEventListener,
        removeListener = manager::removeReactInstanceEventListener,
        start = manager::createReactContextInBackground,
      )
    }
  }

  private fun awaitContext(
    addListener: (ReactInstanceEventListener) -> Unit,
    removeListener: (ReactInstanceEventListener) -> Unit,
    start: () -> Unit,
  ) {
    val listener =
      object : ReactInstanceEventListener {
        override fun onReactContextInitialized(context: ReactContext) {
          removeInitListener = null
          removeListener(this)
          if (destroyed) return
          startTaskOn(context)
        }
      }
    removeInitListener = { removeListener(listener) }
    addListener(listener)
    start()
  }

  private fun startTaskOn(context: ReactContext) {
    if (destroyed) return
    val taskContext = HeadlessJsTaskContext.getInstance(context)
    this.taskContext = WeakReference(taskContext)
    taskContext.addTaskEventListener(this)
    UiThreadUtil.runOnUiThread {
      if (destroyed) return@runOnUiThread
      taskContext.startTask(
        HeadlessJsTaskConfig(
          TASK_KEY,
          Arguments.createMap(),
          0, // No timeout
          true, // Allowed while the app is in the foreground
        )
      )
    }
  }

  override fun onDestroy() {
    Timber.d("onDestroy")
    destroyed = true
    removeInitListener?.invoke()
    removeInitListener = null
    taskContext?.get()?.removeTaskEventListener(this)
    taskContext = null
    super.onDestroy()
  }

  override fun onHeadlessJsTaskStart(taskId: Int) {}

  override fun onHeadlessJsTaskFinish(taskId: Int) {
    Timber.d("task finished: $taskId")
  }

  companion object {
    const val TASK_KEY = "AudioBrowser"
  }
}
