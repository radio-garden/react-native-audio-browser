package com.audiobrowser

import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ServiceBindingTest {

  private val app = RuntimeEnvironment.getApplication()
  private val intent = Intent(app, Service::class.java)
  private val unbindableIntent = Intent("unbindable").setPackage(app.packageName)

  private val connection =
    object : ServiceConnection {
      override fun onServiceConnected(name: ComponentName?, service: IBinder?) = Unit

      override fun onServiceDisconnected(name: ComponentName?) = Unit
    }

  @Test
  fun bindingTwiceTakesOnlyOneBinding() {
    val binding = ServiceBinding(app)

    assertTrue(binding.bind(intent, connection))
    assertTrue(binding.bind(intent, connection))

    assertEquals(1, shadowOf(app).boundServiceConnections.size)

    binding.unbind(connection)

    assertTrue(shadowOf(app).boundServiceConnections.isEmpty())
    assertEquals(1, shadowOf(app).unboundServiceConnections.size)
  }

  @Test
  fun unbindWithoutBindIsANoOp() {
    val binding = ServiceBinding(app)

    binding.unbind(connection)

    assertFalse(binding.isBound)
    assertTrue(shadowOf(app).unboundServiceConnections.isEmpty())
  }

  @Test
  fun failedBindStillHoldsAConnectionToRelease() {
    val binding = ServiceBinding(app)
    shadowOf(app).declareActionUnbindable("unbindable")

    assertFalse(binding.bind(unbindableIntent, connection))

    assertTrue(binding.isBound)

    binding.unbind(connection)

    assertEquals(1, shadowOf(app).unboundServiceConnections.size)
  }

  @Test
  fun bindingAgainAfterAFailedBindReportsTheFailure() {
    val binding = ServiceBinding(app)
    shadowOf(app).declareActionUnbindable("unbindable")

    assertFalse(binding.bind(unbindableIntent, connection))
    assertFalse(binding.bind(unbindableIntent, connection))
  }

  @Test
  fun unbindIsIdempotent() {
    val binding = ServiceBinding(app)
    binding.bind(intent, connection)

    binding.unbind(connection)
    binding.unbind(connection)

    assertEquals(1, shadowOf(app).unboundServiceConnections.size)
  }

  @Test
  fun aRefusedBindLeavesNothingBoundSoTheNextBindTriesAgain() {
    val binding = ServiceBinding(app)
    shadowOf(app).setThrowInBindService(SecurityException("Not allowed to bind to service"))

    assertThrows(SecurityException::class.java) { binding.bind(intent, connection) }

    assertFalse(binding.isBound)
    shadowOf(app).setThrowInBindService(null)
    assertTrue(binding.bind(intent, connection))
  }

  @Test
  fun aRefusedRebindAfterABindingDoesNotAnswerWithTheEarlierSuccess() {
    val binding = ServiceBinding(app)
    assertTrue(binding.bind(intent, connection))
    binding.unbind(connection)
    shadowOf(app).setThrowInBindService(SecurityException("Not allowed to bind to service"))

    assertThrows(SecurityException::class.java) { binding.bind(intent, connection) }

    assertThrows(SecurityException::class.java) { binding.bind(intent, connection) }
  }

  /** @canon spec-a-refused-service-bind-is-tried-again-until-one-holds */
  @Test
  fun ensureBoundAnswersARefusalWithNoBindingAndBindsOnceTheRefusalLifts() {
    val binding = ServiceBinding(app)
    shadowOf(app).setThrowInBindService(SecurityException("Not allowed to bind to service"))

    assertFalse(binding.ensureBound(intent, connection))
    assertFalse(binding.isBound)

    shadowOf(app).setThrowInBindService(null)
    assertTrue(binding.ensureBound(intent, connection))
  }

  /** @canon spec-a-refused-service-bind-is-tried-again-until-one-holds */
  @Test
  fun ensureBoundReleasesABindThatFailedAndBindsAgain() {
    val calls = mutableListOf<String>()
    val counting =
      object : ContextWrapper(app) {
        override fun bindService(service: Intent, conn: ServiceConnection, flags: Int): Boolean {
          calls += "bind"
          return super.bindService(service, conn, flags)
        }

        override fun unbindService(conn: ServiceConnection) {
          calls += "unbind"
          super.unbindService(conn)
        }
      }
    val binding = ServiceBinding(counting)
    shadowOf(app).declareActionUnbindable("unbindable")

    assertFalse(binding.ensureBound(unbindableIntent, connection))
    assertFalse(binding.ensureBound(unbindableIntent, connection))

    assertEquals(listOf("bind", "unbind", "bind"), calls)
  }

  @Test
  fun ensureBoundKeepsTheBindingItHolds() {
    val binding = ServiceBinding(app)

    assertTrue(binding.ensureBound(intent, connection))
    assertTrue(binding.ensureBound(intent, connection))

    assertEquals(1, shadowOf(app).boundServiceConnections.size)
    assertTrue(shadowOf(app).unboundServiceConnections.isEmpty())
  }
}
