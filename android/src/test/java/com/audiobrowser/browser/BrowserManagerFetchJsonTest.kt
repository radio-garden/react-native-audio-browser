package com.audiobrowser.browser

import com.audiobrowser.http.HttpClient
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrowserManagerFetchJsonTest {
  /** @canon spec-android-browse-json-decoding-and-validation-leave-main */
  @Test(timeout = 15000)
  fun `a blocked decoder leaves the caller free and validation runs off main`() {
    val mainThread = Thread.currentThread()
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val serializer =
      object : KSerializer<String> {
        override val descriptor = String.serializer().descriptor

        override fun deserialize(decoder: Decoder): String {
          assertNotSame(mainThread, Thread.currentThread())
          entered.countDown()
          assertTrue("decoder was not released", release.await(5, TimeUnit.SECONDS))
          return decoder.decodeString()
        }

        override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
      }

    MockWebServer().use { server ->
      server.enqueue(MockResponse().setBody("\"decoded\""))
      runBlocking {
        val fetched =
          async(start = CoroutineStart.UNDISPATCHED) {
            BrowserManager().fetchJson(
              HttpClient.HttpRequest(server.url("/").toString()),
              "a string",
              serializer,
            ) {
              assertNotSame(mainThread, Thread.currentThread())
              assertEquals("decoded", it)
            }
          }
        try {
          withContext(Dispatchers.IO) {
            assertTrue("decoder did not start", entered.await(5, TimeUnit.SECONDS))
          }
          assertFalse(fetched.isCompleted)
        } finally {
          release.countDown()
        }
        assertEquals("decoded", fetched.await().value)
      }
    }
  }

  @Test(timeout = 15000)
  fun `a decoder or validation failure keeps the response status`() {
    MockWebServer().use { server ->
      for (body in listOf("{bad json", "\"valid but refused\"")) {
        server.enqueue(MockResponse().setBody(body))
        runBlocking {
          try {
            BrowserManager().fetchJson(
              HttpClient.HttpRequest(server.url("/").toString()),
              "an accepted string",
              String.serializer(),
            ) {
              require(it != "valid but refused")
            }
            fail("Expected a response error")
          } catch (error: HttpStatusException) {
            assertEquals(200, error.statusCode)
          }
        }
      }
    }
  }

  @Test(timeout = 15000)
  fun `cancellation in validation stays a cancellation`() {
    MockWebServer().use { server ->
      server.enqueue(MockResponse().setBody("\"decoded\""))
      runBlocking {
        try {
          BrowserManager().fetchJson(
            HttpClient.HttpRequest(server.url("/").toString()),
            "a string",
            String.serializer(),
          ) {
            throw CancellationException("cancelled validation")
          }
          fail("Expected cancellation")
        } catch (_: CancellationException) {}
      }
    }
  }
}
