package com.audiobrowser

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class ServiceLifecycleLogTest {
  private val lines = mutableListOf<String>()
  private val tree =
    object : Timber.Tree() {
      override fun isLoggable(tag: String?, priority: Int) = tag == ServiceLifecycleLog.TAG

      override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        lines += message
      }
    }

  @Before
  fun plant() {
    releaseStaleOwner()
    Timber.plant(tree)
  }

  @After fun uproot() = Timber.uproot(tree)

  private fun events() = lines.map { it.substringBefore(" pid=") }

  private fun instanceOf(line: String) = line.substringBefore(' ')

  private fun ownerIn(lines: List<String>) =
    instanceOf(lines.first { it.contains(" player created") })

  @Test
  fun `a created and destroyed service logs its lifecycle in order`() {
    buildService().destroy()

    val svc = instanceOf(lines.first())
    val owner = ownerIn(lines)
    assertEquals(
      listOf(
        "$svc onCreate live=0",
        "$owner player created",
        "$owner session built live=1",
        "$svc attached $owner",
        "$svc onDestroy",
        "$owner session released live=0",
        "$owner player destroyed",
      ),
      events(),
    )
  }

  @Test
  fun `each line carries the pid and the process uptime`() {
    buildService().destroy()

    assertTrue(lines.all { Regex(""" pid=\d+ up=\d+ms$""").containsMatchIn(it) })
  }

  @Test
  fun `a recreated service logs a new instance id`() {
    buildService().destroy()
    val first = instanceOf(lines.first())
    lines.clear()

    buildService().destroy()

    val second = instanceOf(lines.first())
    assertTrue(first != second)
    assertEquals("$second onCreate live=0", events().first())
  }

  @Test
  fun `a service created while another's session lives logs it as live, then attaches to it`() {
    val earlier = buildService()
    val svc = instanceOf(lines.first())
    val owner = ownerIn(lines)
    lines.clear()

    val later = buildService()

    val events = events()
    val created = instanceOf(lines.first())
    assertEquals(
      listOf("$created onCreate live=1", "$created attached $owner, replacing $svc"),
      events,
    )
    later.destroy()
    earlier.destroy()
  }

  @Test
  fun `a task swipe's teardown logs once, and onDestroy releases nothing again`() {
    val controller = buildService()
    val svc = instanceOf(lines.first())
    lines.clear()

    controller.get().onTaskRemoved(null)
    controller.destroy()

    val events = events()
    assertEquals(1, events.count { it.endsWith(" session released live=0") })
    assertTrue(events.first().startsWith("$svc onTaskRemoved"))
  }
}
