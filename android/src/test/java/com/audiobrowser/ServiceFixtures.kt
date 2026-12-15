package com.audiobrowser

import android.content.ComponentName
import android.os.Binder
import android.os.Bundle
import android.os.Looper
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController

/** A created [Service], whose binding to HeadlessTaskService connects. */
fun buildService(): ServiceController<Service> = serviceController().create()

/**
 * Releases what an earlier test's owner holds, its player aside: Robolectric keeps statics across
 * tests, each test has an application of its own, and Media3 allows one session with an id per
 * process. That player is never released: its ExoPlayer thread outlives the test.
 */
fun releaseStaleOwner() {
  PlayerOwner.current.value
    ?.takeIf { it.context !== RuntimeEnvironment.getApplication() }
    ?.releaseAllButPlayer()
}

/** A [Service] not yet created, whose binding to HeadlessTaskService connects once it is. */
fun serviceController(): ServiceController<Service> {
  releaseStaleOwner()
  val application = RuntimeEnvironment.getApplication()
  // Robolectric connects an unregistered binding with a null ComponentName, which the
  // HeadlessTaskService connection's non-null parameter rejects.
  shadowOf(application)
    .setComponentNameAndServiceForBindService(
      ComponentName(application, HeadlessTaskService::class.java),
      Binder(),
    )
  return Robolectric.buildService(Service::class.java)
}

/** The service's session, which it otherwise hands only to a connecting controller. */
@get:OptIn(UnstableApi::class)
val Service.session: MediaLibrarySession
  get() {
    // onGetSession ignores its argument.
    val session =
      onGetSession(
        MediaSession.ControllerInfo.createTestOnlyControllerInfo(
          packageName,
          0,
          Process.myUid(),
          0,
          0,
          false,
          Bundle.EMPTY,
          false,
        )
      )
    return checkNotNull(session) { "the session is released" }
  }

/**
 * The future's value, running the main looper until it completes: a session callback applies a
 * request there before its future completes. Throws as [Future.get] does, after 5 s if it never
 * completes.
 */
fun <T> Future<T>.settled(): T {
  repeat(500) {
    if (isDone) return get(0, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()
    Thread.sleep(10)
  }
  return get(0, TimeUnit.SECONDS)
}
