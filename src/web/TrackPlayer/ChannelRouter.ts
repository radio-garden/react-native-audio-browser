import type { ChannelMode } from '../../features'

/**
 * Applies the Channel Mode on web by routing the audio element through a Web
 * Audio graph:
 *
 *   element → source → first two → up-mix → splitter(2) → merger(2) → destination
 *
 * Only the splitter→merger edges change with the mode. Created once per
 * element, because a browser allows one `MediaElementAudioSourceNode` per
 * element and the element has no direct output once it exists.
 *
 * The two gain nodes before the splitter shape the source into the
 * splitter's two channels, using the Web Audio channel mixing rules:
 *
 * - "first two" (`clamped-max`, 2, `discrete`) keeps a mono or stereo source
 *   as it is and drops every channel past the first two of a wider one, so a
 *   5.1 source gives its front left and right, not a speaker down-mix.
 * - "up-mix" (`explicit`, 2, `speakers`) copies a mono source to both
 *   channels, so a mono source plays the same in every mode, and leaves two
 *   channels as they are.
 */
export class ChannelRouter {
  private readonly context: AudioContext
  private readonly splitter: ChannelSplitterNode
  private readonly merger: ChannelMergerNode

  constructor(element: HTMLMediaElement, mode: ChannelMode) {
    const context = new AudioContext()
    const source = context.createMediaElementSource(element)
    const firstTwo = context.createGain()
    firstTwo.channelCount = 2
    firstTwo.channelCountMode = 'clamped-max'
    firstTwo.channelInterpretation = 'discrete'
    const upmix = context.createGain()
    upmix.channelCount = 2
    upmix.channelCountMode = 'explicit'
    upmix.channelInterpretation = 'speakers'
    this.splitter = context.createChannelSplitter(2)
    this.merger = context.createChannelMerger(2)

    source.connect(firstTwo)
    firstTwo.connect(upmix)
    upmix.connect(this.splitter)
    this.merger.connect(context.destination)
    this.context = context
    this.setMode(mode)
  }

  /** Rewires the splitter at once; the next render quantum hears it. */
  setMode(mode: ChannelMode): void {
    const [toLeft, toRight] =
      mode === 'left' ? [0, 0] : mode === 'right' ? [1, 1] : [0, 1]
    this.splitter.disconnect()
    this.splitter.connect(this.merger, toLeft, 0)
    this.splitter.connect(this.merger, toRight, 1)
  }

  /**
   * Lets the context run. A context made without a user gesture starts
   * suspended, and the element is silent until it runs, so every play calls
   * this. A rejection (no user activation yet) is ignored: the next play
   * tries again.
   */
  resume(): void {
    if (this.context.state === 'running') return
    this.context.resume().catch(() => {})
  }
}
