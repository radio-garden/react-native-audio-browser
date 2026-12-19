package com.audiobrowser.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * A value kept per generation and shared by its callers.
 *
 * [invalidate] starts a new generation. A caller whose computation finishes or fails after an
 * invalidation computes again, so [value] never returns a stale result; `compute` must therefore
 * read the state it depends on when it runs, not capture it. A failure is not kept: the next caller
 * of the same generation tries again. A cancelled caller leaves at once and stops retrying; the
 * computation runs on for the others.
 *
 * The current generation's first value releases the callers of every run, earlier generations'
 * included; a run's failure releases only its own.
 */
internal class GenerationMemo<T>(private val scope: CoroutineScope) {
  private class Kept<T>(val value: T)

  private class Run<T>(val generation: Int) {
    val result = CompletableDeferred<T>()
  }

  private val lock = Any()
  private var generation = 0
  private var kept: Kept<T>? = null
  private val running = mutableListOf<Run<T>>()

  fun invalidate() {
    synchronized(lock) {
      generation += 1
      kept = null
    }
  }

  suspend fun value(compute: suspend () -> T): T {
    while (true) {
      currentCoroutineContext().ensureActive()
      var newJob: Job? = null
      val (gen, run) =
        synchronized(lock) {
          kept?.let {
            return it.value
          }
          val gen = generation
          val existing = running.firstOrNull { it.generation == gen }
          if (existing != null) {
            gen to existing
          } else {
            val created = Run<T>(gen)
            running.add(created)
            newJob =
              scope.launch(start = CoroutineStart.LAZY) {
                val outcome = runCatching { compute() }
                finish(created, outcome)
              }
            newJob?.invokeOnCompletion { cause ->
              if (cause != null && !created.result.isCompleted) {
                finish(created, Result.failure(cause))
              }
            }
            gen to created
          }
        }
      newJob?.start()
      val outcome =
        try {
          Result.success(run.result.await())
        } catch (e: CancellationException) {
          currentCoroutineContext().ensureActive()
          Result.failure(e)
        } catch (e: Throwable) {
          Result.failure(e)
        }
      val shouldReturn = synchronized(lock) { gen == generation || !scope.isActive }
      if (shouldReturn) return outcome.getOrThrow()
    }
  }

  private fun finish(run: Run<T>, result: Result<T>) {
    val toComplete: List<Run<T>> =
      synchronized(lock) {
        if (run.generation == generation && kept == null && result.isSuccess) {
          kept = Kept(result.getOrThrow())
          val released = running.toList()
          running.clear()
          released
        } else {
          if (running.remove(run)) listOf(run) else emptyList()
        }
      }
    val value = result.getOrNull()
    val failure = result.exceptionOrNull()
    for (target in toComplete) {
      if (failure != null) target.result.completeExceptionally(failure)
      else @Suppress("UNCHECKED_CAST") target.result.complete(value as T)
    }
  }
}
