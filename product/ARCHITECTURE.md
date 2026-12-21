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
No keys, accounts, servers or network use. The entry point (`MeditationEntryPoint`) has
nothing to bootstrap.

## `lighttool.toml`
```toml
id = "io.github.elwindewitte.meditate"
label = "Meditate"
permissions = []
capabilities = []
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
- `ui/` — `ConfigContent`, `RunningContent`, `StepperRow`, `FocusRing`, `BreathingRing`.

## Session clock
- `RunningViewModel.runSession()` runs on Main (the player is bound to it) and ticks every
  100ms. Everything is computed from the time since boot (`SystemClock.elapsedRealtime()`)
  since the start, so a late tick never makes the session drift, and changing the phone's
  clock can't move it. Bell protection uses the same clock.
- Interval bells fire when `elapsed / interval` moves on. Breath phase is
  `(elapsed % 4·pace) / pace`. Interval bells are ignored in Breathe mode even if one is saved.
- Before the start bell it waits up to 500ms for the LightOS haptics setting
  (`refreshHapticsEnabled()`); if there's no answer, bells vibrate.

## Sound
- **One player** (`LightPlayerSpec()` defaults). Every SDK player takes audio focus, so two
  would pause each other (D3). Sounds are sequenced: each `play()` replaces the queue.
- **Bell protection:** a breath cue arriving while a bell is still ringing (its
  `protectMs`) is skipped, so a bell is never cut off.
- **Start bell with cues:** in Breathe with cues on, the start bell's file has the opening
  breath cues mixed in, one file per pace (`chime_low_breathe_{2..6}s.wav`). The live cues
  they replace fall inside its `protectMs` and are skipped.
- **Silent bed:** each sound is queued ahead of enough 60s `silence.wav` items to cover the
  rest of the session. Keeping playback going keeps the process awake enough to ring the next
  bell on time with the screen off (D4). **Verify** on a real LP3: tested on the emulator only.
- **Headphones or Bluetooth disconnecting** makes the SDK pause a `Music` player, silent bed
  included. `SessionSounds` sees `playWhenReady` turn off and starts the bed again, at most once
  per sound. The SDK doesn't say *why* it paused, and it does the same when another app starts
  playing, so the limit keeps Meditate from fighting that app for audio focus.
- **Vibration:** bells play an `Alarm`-usage waveform, one 250ms pulse per strike, started
  90ms after `play()` to line up with the audible strike (measured on the emulator).
- Sounds are edited from three CC0 recordings (sources in `README.md`, Sounds), trimmed and stored as
  16-bit mono WAV (48 kHz; the silence is 8 kHz). Light's build server only accepts `.wav` and
  `.mp3` (D7), and refuses any file over 5 MB.

## Storage
DataStore keys `mode`, `duration_minutes`, `interval_minutes`, `breath_seconds`,
`breath_cues`. Nothing else is stored. Nothing is backed up (no `files/shared` data);
losing the settings just restores the defaults.

## Risks (settle early)
1. **Bells on time with the screen off on real hardware.** The silent-bed approach is only
   proven on the emulator. Test on an LP3 once sideloading or a Tool Library build is
   possible. Fallback: a detached player (`capabilities = ["detached-audio"]`) runs in a
   foreground service.
2. **Vibration lag on the LP3's slow motor.** The 90ms offset was measured on the emulator.
   Check that the buzz still lines up with the strike on the phone.
