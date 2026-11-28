package com.audiobrowser

/**
 * Runs [block], the assertions of a bug that the canon records, and passes only while one of them
 * fails. Any other throw goes through, so a broken test cannot pass as the bug. Once the fix lands
 * it throws: remove the wrapper and make the test cite the spec instead of the bug.
 */
inline fun knownBug(block: () -> Unit) {
  val failed =
    try {
      block()
      false
    } catch (_: AssertionError) {
      true
    }
  if (!failed)
    throw AssertionError("a known bug no longer fails: unwrap the test and cite the spec")
}
