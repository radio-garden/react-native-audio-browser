/**
 * The runners of the canon's mirror files. A call stands for one Kotlin or
 * Swift test, which runs in its own platform's suite, so a call here does
 * nothing. canon reads a call as a test only when it has a body, hence the
 * empty one.
 */
type Test = (title: string, body: () => void) => void

const nothing: Test = () => {}

export const android = Object.assign(nothing, { fails: nothing })
export const ios = android
