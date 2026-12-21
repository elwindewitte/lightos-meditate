# Meditate — architecture

How the tool works, for whoever builds on it. Product behaviour is in `SPEC.md`; reasons
for each choice are in `DECISIONS.md`. Everything here describes the code as of
0.3.0; items marked **Verify** have only been tried on the emulator.

## Overview
```
LP3 tool (Compose, Light SDK)
 ├─ Settings ──────► lightContext.dataStore (DataStore<Preferences>)
 ├─ Bells & cues ──► LightAudio player (one), bundled assets/sounds/*.wav
 └─ Vibration ─────► sealedActivity.vibrator, gated by the LightOS haptics setting
```
No keys, accounts, servers or network use. The `detached-audio` capability adds the two
foreground-service permissions; there is nothing for the user to grant. The entry point (`MeditationEntryPoint`) has
nothing to bootstrap.

## `lighttool.toml`
```toml
id = "io.github.elwindewitte.meditate"
label = "Meditate"
permissions = []
capabilities = ["detached-audio"]
```

## Code layout
`tool/src/main/kotlin/com/thelightphone/meditate/` (the package name predates the
`io.github.elwindewitte.*` id convention and is independent of it):
- `MeditationScreen` (`@InitialScreen`) + `ConfigViewModel` — the setup screen. Loads
  settings once when created, saves every change in order.
- `RunningScreen` + `RunningViewModel` — one session and its completion page. Popping the
  screen destroys the view model, which releases audio, so leaving a finished session
  pops it only once the end bell has rung out.
- `MeditationSettings` — the settings, their preset lists and labels, and DataStore keys.
- `audio/SessionSounds` — the one player, bell protection, silent bed and vibration.
- `ui/` — `ConfigContent`, `RunningContent`, `StepperRow`, `FocusRing`, `BreathingRing`, `TimeLeft`.

## Session clock
- `RunningViewModel.runSession()` runs on Main (the player is bound to it) and ticks every
  100ms. Everything is computed from `SessionClock`: time since boot
  (`SystemClock.elapsedRealtime()`) since the start, minus pauses. So a late tick never makes the
  session drift, and changing the phone's clock can't move it. Bell protection uses the same
  clock.
- Interval bells fire when `elapsed / interval` moves on. Breath phase is
  `(elapsed % 4·pace) / pace`. Interval bells are ignored in Breathe mode even if one is saved.
- Before the start bell it waits up to 500ms for the LightOS haptics setting
  (`refreshHapticsEnabled()`); if there's no answer, bells vibrate.

## Sound
- **One player**, detached (`LightAudioPlayback.Detached`). Every SDK player takes audio focus, so two
  would pause each other (D3). Sounds are sequenced: each `play()` replaces the queue.
- **Bell protection:** a breath cue arriving while a bell is still ringing (its
  `protectMs`) is skipped, so a bell is never cut off.
- **Start bell with cues:** in Breathe with cues on, the start bell's file has the opening
  breath cues mixed in, one file per pace (`chime_low_breathe_{2..6}s.wav`). The live cues
  they replace fall inside its `protectMs` and are skipped.
- **Detached playback + silent bed:** LightOS freezes a tool about 10 seconds after the screen
  goes off, and a frozen tool can't ring. A detached player plays from a foreground service,
  which isn't frozen, but only while it plays. So each sound is queued ahead of enough 60s
  `silence.wav` items to cover the rest of the session (D4). Checked on an LP3 (LightOS 610,
  2026-12-21): a 3 min session with the screen off from the start rang every bell on time.
- **The service outlives the tool's handle**, so `SessionSounds` stops it and empties the queue
  after the end bell and on release. The session clock waits (up to 3s) for it to connect.
- **Lock screen controls:** LightOS shows the session as playing "Meditate", and the session
  follows its buttons. Pause stops the clock, ring and sound together, play carries on from the
  same point, stop (shown while paused) ends the session. Skipping ahead only shortens the
  silence, which is laid again when it runs out; previous can ring the last bell again.
- **Headphones or Bluetooth disconnecting**, or another app starting to play, also pauses the
  session: the SDK pauses the player and doesn't say why, so it can't be told apart from the
  pause button (D8).
- **Sound refused:** if Android denies audio focus, the player stops again within half a second
  of starting. That isn't a pause: the session runs on without sound, still vibrating,
  and each bell tries again. A phone call doesn't do this: Android then makes the sound wait. With the screen off LightOS can freeze the tool meanwhile, since
  nothing is playing.
- **A session can outlive its screen.** Android may destroy the activity while the service keeps
  the session going, and the SDK doesn't clear the old screen away. Opening the tool afresh ends
  that session (`SessionSounds.endLeftover()`): nothing on screen could control it, and its player
  would block the next one, as the SDK allows one detached player at a time.
- **Vibration:** bells play an `Alarm`-usage waveform, one 250ms pulse per strike, started
  90ms after `play()` to line up with the audible strike (measured on the emulator). On an LP3 the buzz and the
  audio track start within about 40ms of each other. **Over Bluetooth the buzz comes first**, as
  earbuds add a few hundred ms and the SDK doesn't tell a tool where sound goes.
- Sounds are edited from three CC0 recordings (sources in `README.md`, Sounds), trimmed and stored as
  16-bit mono WAV (48 kHz; the silence is 8 kHz). Light's build server only accepts `.wav` and
  `.mp3` (D7), and refuses any file over 5 MB.

## Storage
DataStore keys `mode`, `duration_minutes`, `interval_minutes`, `breath_seconds`,
`breath_cues`. Nothing else is stored. Nothing is backed up (no `files/shared` data);
losing the settings just restores the defaults.

## Risks (settle early)
1. **Long sessions on battery.** Bells with the screen off are proven on an LP3 for 3 minutes on
   USB power. Still to do: 30-60 minutes, unplugged and lying still.
2. **Vibration lag on the LP3's slow motor.** The log looks right on the phone (see Sound). Still
   to do: feel it with the bells on the phone's own speaker.
