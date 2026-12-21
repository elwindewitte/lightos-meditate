# Meditate — decision log

Each decision has what we chose, why, and what we rejected. Don't reopen one without new
facts. If it changes, edit the entry and add the date and reason. These were written down
on 2026-11-17 from the decisions made while building 0.1.0–0.3.0 (PRs #1–#6, July–October 2026).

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
- **Chosen:** until 1.0.0, milestone N ships as `0.N.0`, with `0.N.x` patches between
  milestones. 1.0.0 is the MVP: the daily-use milestone done, no new features in it. From 1.0.0
  on, plain semver. `versionCode` rises with every build, never repeats.
- **Why:** every milestone is a version you can install and point at. Meditate isn't done
  until it has been used daily on a real phone, so it isn't 1.0 yet.
- **History** (2026-11-17): `versionName` used to read `1.0.0`, but that was the template's
  placeholder (`"1.0"` in PR #1), never a release. Versions were assigned afterwards from the
  PRs: 0.1.0 = PR #1, 0.2.0 = PR #4 (PR #3 was a template sync with nothing for the user),
  and 0.3.0 = PRs #5 and #6 onwards. Nothing had been built for anyone yet, so moving
  `versionName` down breaks nothing; `versionCode` went from 1 to 2.
- **Rejected:**
  - **Keep 1.0.0:** it claims a finished, daily-tested tool that Meditate isn't yet.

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

## D4 — Keep time with the screen off via detached audio and a silent bed
- **Chosen:** play through the SDK's detached player (a foreground service), and queue silence
  after each sound for the rest of the session. Changed 2026-12-21; before, it was the silence
  alone.
- **Why:**
  - On a real LP3 the silence alone failed: LightOS froze Meditate 10 seconds after the screen
    went off, so a 1:00 bell rang at 1:30 (when the tool was opened) and the end bell didn't ring.
    The emulator never showed this.
  - The service is only protected while it plays, so the silence is still needed.
- **Catch:** needs the `detached-audio` capability, which adds two foreground-service permissions
  (no prompt, no network, no user data), an agreed exception to D1. LightOS shows "Meditate" with
  playback buttons on the lock screen during a session.
- **Rejected:**
  - **Silence through an attached player:** see above.
  - **Alarms / WorkManager / scheduled alerts:** not precise enough, or bring the tool forward
    and turn the screen on at every bell.
  - **Keeping the screen on instead:** sitting with the screen off is a core use.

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

## D7 — Sounds are WAV files
- **Chosen:** 16-bit mono WAV for every bundled sound (2026-12-21).
- **Why:**
  - Light's build server refuses `.m4a`, which the sounds used to be. It takes only `.wav` and
    `.mp3`.
  - WAV keeps each file's exact length and start, which bell protection and the vibration timing
    rely on, and doesn't compress the recordings a second time.
- **Catch:** the sounds take about 9.5 MB instead of 1.3 MB.
- **Rejected:**
  - **MP3:** smaller, but adds a little silence at the start and a second lossy step.

## D8 — Playback controls pause and stop the session
- **Chosen:** the lock screen's pause, play and stop act on the whole session (2026-12-21).
  The session screen has a matching PAUSE / RESUME button next to STOP.
- **Why:** LightOS shows those buttons for any detached player (D4), so they should do what
  they say.
- **Catch:** disconnecting headphones, or another app playing, pauses the session too, and it
  waits until it's resumed. That's how other audio behaves, and it keeps bells from suddenly
  ringing through the speaker.
- **Rejected:**
  - **Carrying on through a pause:** the pause button then seems broken.
