# Meditate — decision log

Each decision has what we chose, why, and what we rejected. Don't reopen one without new
facts. If it changes, edit the entry and add the date and reason. These were written down
on 2026-11-17 from the decisions made while building 1.0.0 (PRs #1–#6, July–October 2026).

## D1 — Scope: two modes, presets only, nothing between sessions
- **Chosen:** Focus and Breathe, settings from preset lists, no record of past sessions.
- **Why:**
  - One job: a timed sit. History, streaks and stats are pull-back mechanics the Light ethos
    rules out.
  - Preset steppers are quick to use without a keyboard.
- **Catch:** no custom lengths (e.g. 25 min).
- **Rejected:**
  - **Session history / streaks:** a re-engagement mechanic, out of v1.
  - **Reminders:** notifications to pull the user back, out of v1.

## D2 — Versions
- **Chosen:** Meditate went straight to 1.0.0 before the template's milestone-per-minor
  convention existed, so 1.0.0 is its first release. From 1.0.0 on, plain semver: fixes are
  `1.0.x`, new features `1.x.0`. `versionCode` rises with every build, never repeats.
- **Why:** 1.0.0 is already feature-complete; renumbering it to 0.N.0 would only confuse.

## D3 — One audio player for every sound
- **Chosen:** a single SDK `LightAudioPlayer` plays bells, cues and silence in turn.
- **Why:**
  - Every SDK player requests audio focus, so two players pause each other instead of mixing.
- **Catch:** sounds can't overlap. A cue during a ringing bell is skipped, and the opening
  cues of a Breathe session are baked into one start-bell file per breath pace.
- **Rejected:**
  - **A player per sound:** they pause each other.
  - **Synthesized tones (`AudioTrack`, PR #1):** a raw Android API the guardrail doesn't
    allow once the SDK had an audio player; and recordings sound better.

## D4 — Keep time with the screen off via a silent audio bed
- **Chosen:** queue silence after each sound for the rest of the session.
- **Why:** ongoing playback keeps the tool alive and its clock running after the screen
  sleeps, with no extra permission or capability.
- **Catch:** proven on the emulator only (see ARCHITECTURE risk 1).
- **Rejected:**
  - **Alarms / WorkManager:** not precise enough for bells on the second, and alarms need
    raw Android APIs.
  - **Detached audio:** needs a capability and a foreground service; kept as the fallback.

## D5 — Bells vibrate, following the LightOS haptics setting
- **Chosen:** each bell plays a matching `Alarm` vibration, one pulse per strike, only when
  the user's global haptics setting is on.
- **Why:** you can feel a bell with the phone face down or on silent, and the user's
  system-wide choice is respected.
- **Rejected:**
  - **A Meditate-only vibration toggle:** one more setting for something LightOS already
    decides.

## D6 — Setting values name themselves
- **Chosen:** stepper values read "10 min session", "5 min chimes", "4 sec breaths", with no
  labels and no title bar on the setup screen (PR #6).
- **Why:** fewer words on screen; the settings sit higher and the screen reads at a glance.
