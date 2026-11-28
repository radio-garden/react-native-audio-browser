/**
 * The runners of the canon's mirror files. A call stands for one Kotlin or
 * Swift test, which runs in its own platform's suite, so a call here does
 * nothing. canon reads a call as a test only when it has a body, hence the
 * empty one.
 */
type Test = (title: string, body: () => void) => void
type Runner = Test & { fails: Test }

const ignore: Test = () => {}
const runner = (): Runner =>
  Object.assign((() => {}) as Test, { fails: ignore })

export const android = runner()

export const ios = runner()
