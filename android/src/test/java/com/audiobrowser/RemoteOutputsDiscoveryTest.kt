package com.audiobrowser

import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.audiobrowser.sonos.SonosOutputs
import com.margelo.nitro.audiobrowser.OutputType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.spy
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RemoteOutputsDiscoveryTest {
  private val context = RuntimeEnvironment.getApplication()

  @After
  fun tearDown() {
    RemoteOutputs.setEnabled(context, false, emptyMap())
    RemoteOutputs.mediaRouterProvider = { MediaRouter.getInstance(it.applicationContext) }
  }

  @Test
  fun `enabling remote outputs registers callback without continuous discovery flags`() {
    val realRouter = MediaRouter.getInstance(context)
    val observedFlags = mutableListOf<Int>()
    val router =
      object : InvocationRecorder(realRouter) {
          override fun onAddCallback(
            selector: MediaRouteSelector,
            callback: MediaRouter.Callback,
            flags: Int,
          ) {
            observedFlags += flags
          }
        }
        .spied()
    RemoteOutputs.mediaRouterProvider = { router }

    RemoteOutputs.setEnabled(
      context,
      true,
      mapOf("cast" to OutputType.CAST, SonosOutputs.CATEGORY to OutputType.SONOS),
    )

    assertTrue(observedFlags.isNotEmpty())
    assertEquals(listOf(0), observedFlags)
  }

  private abstract class InvocationRecorder(private val target: MediaRouter) {
    abstract fun onAddCallback(
      selector: MediaRouteSelector,
      callback: MediaRouter.Callback,
      flags: Int,
    )

    fun spied(): MediaRouter =
      spy(target).also { spied ->
        doAnswer { invocation ->
            onAddCallback(
              invocation.getArgument(0),
              invocation.getArgument(1),
              invocation.getArgument(2),
            )
            invocation.callRealMethod()
          }
          .`when`(spied)
          .addCallback(anyObject(), anyObject(), anyInt())
      }

    @Suppress("UNCHECKED_CAST")
    private fun <T> anyObject(): T = org.mockito.ArgumentMatchers.any<T>() as T
  }
}
