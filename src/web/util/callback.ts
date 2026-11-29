import type { NavigationErrorType } from '../../features'

const CALLBACK_FALLBACK_TIMEOUT_MS = 10_000

/**
 * What a JS callback settles with; rejects once it outruns 10 s.
 */
export async function awaitCallback<T>(value: T | Promise<T>): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined
  try {
    return await Promise.race([
      value,
      new Promise<never>((_resolve, reject) => {
        timer = setTimeout(
          () =>
            reject(
              new Error(
                `JS callback outran ${CALLBACK_FALLBACK_TIMEOUT_MS / 1000}s`
              )
            ),
          CALLBACK_FALLBACK_TIMEOUT_MS
        )
      })
    ])
  } finally {
    clearTimeout(timer)
  }
}

/**
 * Runs `call`, a call into a JS callback: what it throws or rejects with
 * becomes an `Error` with its message, `code: 'callback-error'`, and the
 * original as `cause`.
 */
export async function fromCallback<T>(call: () => T | Promise<T>): Promise<T> {
  try {
    return await call()
  } catch (error) {
    throw Object.assign(
      new Error(error instanceof Error ? error.message : String(error), {
        cause: error
      }),
      { code: 'callback-error' satisfies NavigationErrorType }
    )
  }
}

/**
 * Runs a single JS callback under both `fromCallback` error wrapping and the
 * 10 s `awaitCallback` timeout.
 */
export function runCallback<T>(call: () => T | Promise<T>): Promise<T> {
  return fromCallback(() => awaitCallback(call()))
}
