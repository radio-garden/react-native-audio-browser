# A paused restore claims the now-playing surfaces when a car connects

**Status:** accepted

A `restore` at setup brings the last session back paused and loads nothing: no stream and no audio session, and on Android no notification. In a car that leaves the now-playing card greyed: iOS keeps the last elected app's entry, whose Play opens the app and plays nothing, and Android Auto reads the idle session as "tap to open". So while a car is connected the restored track is offered on the card, still without loading it:

- **iOS** fires ADR 0005's silence burst for a paused restore too, outside that ADR's rule that the burst follows only a failed load with play intent: it activates the session, plays the burst, and schedules the session's release. It does this only when `isOtherAudioPlaying` is false, and once per restore unless a refused activation or an interruption cut a claim short (`RestoreCarClaim`). A play, a stop, another current track, or a burst that played ends the claim; a refused activation or an interruption leaves it to the next connect.
- **Android** shows the session a ready, paused player over the unprepared engine. `Service.onUpdateNotificationAsync` skips Media3's update for a restore that hasn't played, car or not, except an update that must start the foreground service: a play can reach Media3 before the restore's flag clears. The gate is on the async method because once the default `onUpdateNotification` has run, Media3 posts whatever an override of it does.

On both platforms a stop ends what a car is offered: after a stop the card reads as it would with no restore.

A car counts as connected on iOS when the audio route's first output is a car (`OutputType.car`, from the `.carAudio` port) or the CarPlay scene is connected (`CarConnectionTracker`). The scene connects only once the app is opened on CarPlay, so the route is what sees a car connect. On Android it is androidx.car.app's `CarConnection`, observed once per process (`CarConnectionState`).

## Considered options

- **Activate the session at every restore (iOS):** the card is live in the car too, but a launch on the phone would stop other apps' audio. Rejected.
- **Claim on every connect (iOS):** a burst on each reconnect or route flip, such as a call. Once per restore suffices, because the election outlasts the session's release (checked on an iPhone through CarPlay).
- **Prepare the engine on connect (Android):** opens the live stream and buffers it while the car is parked, and the play then skips past what it buffered to the live edge.
- **The CarPlay scene alone as the car (iOS):** a cold start followed by a car connect never claims.

## Consequences

- With other audio playing when the car connects, the iOS card stays as it was, and a later connect with nothing playing claims.
- On Android Automotive a car is always connected, so a restored session reads as ready from launch.
- A Bluetooth car stereo is not a car here: its output is a Bluetooth port.
