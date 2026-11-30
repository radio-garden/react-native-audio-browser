import Slider from '@react-native-community/slider'
import React, { useState } from 'react'
import {
  Modal,
  ScrollView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View
} from 'react-native'
import {
  clearLoopRange,
  play,
  seekTo,
  setLoopRange,
  togglePlayback,
  useActiveTrack,
  useLoopRange,
  useOutput,
  usePlayingState,
  usePolledProgress
} from 'react-native-audio-browser'

export function formatLoopTime(seconds: number): string {
  const tenths = Math.max(0, Math.round(seconds * 10))
  const minutes = Math.floor(tenths / 600)
  return `${minutes}:${((tenths % 600) / 10).toFixed(1).padStart(4, '0')}`
}

export function LoopRangeModal({ onClose }: { onClose: () => void }) {
  const track = useActiveTrack()
  const range = useLoopRange()
  const progress = usePolledProgress(250)
  const output = useOutput()
  const playing = usePlayingState()
  const [draft, setDraft] = useState(range ?? { start: 5, end: 15 })
  const [error, setError] = useState<string>()
  const duration = Number.isFinite(progress.duration) ? progress.duration : 0
  const gap = Math.min(0.5, duration / 2)
  const end = Math.min(draft.end, duration)
  const start = Math.max(0, Math.min(draft.start, end - gap))
  const remote = ['cast', 'sonos', 'remote'].includes(output?.type ?? '')
  const unavailable = !track
    ? 'Choose a track first.'
    : track.live
      ? 'Choose an on-demand track to loop a passage.'
      : remote
        ? 'Switch playback back to this device to use Loop Range.'
        : duration <= 0
          ? 'Waiting for the track duration…'
          : undefined

  function playSelection() {
    try {
      setLoopRange({ start, end })
      // Play can reload an ended track; seek after it so that load keeps our start.
      play()
      seekTo(start)
      setError(undefined)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : String(cause))
    }
  }

  return (
    <Modal
      visible
      animationType="slide"
      presentationStyle="pageSheet"
      onRequestClose={onClose}
    >
      <View style={styles.container}>
        <View style={styles.header}>
          <TouchableOpacity
            accessibilityRole="button"
            hitSlop={12}
            onPress={onClose}
          >
            <Text style={styles.done}>Done</Text>
          </TouchableOpacity>
        </View>
        <ScrollView contentContainerStyle={styles.content}>
          <View style={styles.heading}>
            <Text style={styles.title}>Loop Range</Text>
            <Text style={styles.track}>{track?.title}</Text>
            <Text style={styles.description}>
              Choose a passage to repeat. The loop keeps playing when you close
              this screen or lock your phone.
            </Text>
          </View>

          <View style={styles.status}>
            <Text style={styles.position}>
              {formatLoopTime(progress.position)}
              <Text style={styles.duration}> / {formatLoopTime(duration)}</Text>
            </Text>
            <Text
              accessibilityLiveRegion="polite"
              style={[styles.description, range && styles.active]}
            >
              {range
                ? `Loop set: ${formatLoopTime(range.start)} to ${formatLoopTime(range.end)}`
                : 'Looping is off'}
            </Text>
          </View>

          <View>
            <View style={styles.labelRow}>
              <Text style={styles.label}>Start</Text>
              <Text style={styles.time}>{formatLoopTime(start)}</Text>
            </View>
            <Slider
              accessibilityLabel="Loop start"
              accessibilityValue={{
                min: 0,
                max: duration,
                now: start,
                text: formatLoopTime(start)
              }}
              minimumValue={0}
              maximumValue={1}
              upperLimit={duration > 0 ? (end - gap) / duration : 0}
              value={duration > 0 ? start / duration : 0}
              step={duration > 0 ? 0.1 / duration : 0}
              disabled={!!unavailable}
              minimumTrackTintColor="#007AFF"
              maximumTrackTintColor="#333333"
              onValueChange={(value) =>
                setDraft({ start: Math.min(value * duration, end - gap), end })
              }
              style={styles.slider}
            />
            <View style={styles.labelRow}>
              <Text style={styles.label}>End</Text>
              <Text style={styles.time}>{formatLoopTime(end)}</Text>
            </View>
            <Slider
              accessibilityLabel="Loop end"
              accessibilityValue={{
                min: 0,
                max: duration,
                now: end,
                text: formatLoopTime(end)
              }}
              minimumValue={0}
              maximumValue={1}
              lowerLimit={duration > 0 ? (start + gap) / duration : 0}
              value={duration > 0 ? end / duration : 0}
              step={duration > 0 ? 0.1 / duration : 0}
              disabled={!!unavailable}
              minimumTrackTintColor="#007AFF"
              maximumTrackTintColor="#333333"
              onValueChange={(value) =>
                setDraft({
                  start,
                  end: Math.max(value * duration, start + gap)
                })
              }
              style={styles.slider}
            />
          </View>

          <View style={styles.actions}>
            <TouchableOpacity
              accessibilityRole="button"
              disabled={!!unavailable}
              style={[styles.playButton, unavailable && styles.disabled]}
              onPress={playSelection}
            >
              <Text style={styles.buttonText}>Play loop</Text>
            </TouchableOpacity>
            <TouchableOpacity
              accessibilityRole="button"
              disabled={!!unavailable}
              style={[styles.secondaryButton, unavailable && styles.disabled]}
              onPress={togglePlayback}
            >
              <Text style={styles.buttonText}>
                {playing.playing ? 'Pause' : 'Resume'}
              </Text>
            </TouchableOpacity>
          </View>

          {range && (
            <TouchableOpacity
              accessibilityRole="button"
              style={styles.secondaryButton}
              onPress={() => {
                clearLoopRange()
                setError(undefined)
              }}
            >
              <Text style={styles.buttonText}>Stop looping</Text>
            </TouchableOpacity>
          )}
          <Text style={styles.description}>
            Play loop starts at your selection. Stop looping lets playback
            continue. Changing tracks clears the range.
          </Text>
          {(unavailable || error) && (
            <Text style={styles.error} accessibilityRole="alert">
              {unavailable ?? error}
            </Text>
          )}
        </ScrollView>
      </View>
    </Modal>
  )
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#000000' },
  header: { alignItems: 'flex-end', padding: 20 },
  done: { color: '#007AFF', fontSize: 16, fontWeight: '600' },
  content: { padding: 24, paddingTop: 8, paddingBottom: 40, gap: 24 },
  heading: { gap: 12 },
  title: { color: '#ffffff', fontSize: 30, fontWeight: '700' },
  track: { color: '#ffffff', fontSize: 18, fontWeight: '500' },
  description: { color: '#aaaaaa', fontSize: 15, lineHeight: 22 },
  status: { paddingVertical: 12, gap: 8 },
  position: { color: '#ffffff', fontSize: 32, fontVariant: ['tabular-nums'] },
  duration: { color: '#888888', fontSize: 18 },
  active: { color: '#409CFF' },
  labelRow: { flexDirection: 'row', justifyContent: 'space-between' },
  label: { color: '#ffffff', fontSize: 17, fontWeight: '600' },
  time: { color: '#ffffff', fontSize: 17, fontVariant: ['tabular-nums'] },
  slider: { height: 52, marginBottom: 16 },
  actions: { flexDirection: 'row', gap: 12 },
  playButton: {
    flex: 1,
    minHeight: 48,
    borderRadius: 10,
    backgroundColor: '#007AFF',
    justifyContent: 'center',
    alignItems: 'center'
  },
  secondaryButton: {
    minHeight: 48,
    paddingHorizontal: 24,
    borderRadius: 10,
    backgroundColor: '#252525',
    justifyContent: 'center',
    alignItems: 'center'
  },
  buttonText: { color: '#ffffff', fontSize: 16, fontWeight: '600' },
  disabled: { opacity: 0.4 },
  error: { color: '#ff6b6b', fontSize: 15, lineHeight: 22 }
})
