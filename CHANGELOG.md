# Changelog

What changed in Meditate, newest first. Each version lists what's **New**, what's
**Improved** and what's **Fixed**; a heading is left out when there's nothing under it.
Versions follow `versionName` in `tool/lighttool.toml`.

<!-- Shape of an entry. Open "unreleased" when a milestone or patch starts; put the date in
when its PR is merged. Write for the user: what they'll notice, not which file changed.

## 0.1.0 — unreleased

### New
- **<Short bold summary>.** <One or two sentences on what it does for the user.>

### Improved
- **<Summary>.** <What's better.>

### Fixed
- **<Summary>.** <What was wrong, and what happens now.>
-->

## 0.3.1 — unreleased

### Improved
- **Tidied up inside for the Tool Library.** The code now uses the same name as the tool id.
  Nothing changes in how Meditate looks or works.

## 0.3.0 — 2026-12-21

Milestone 3: ready for the Light Tool Library.

### New
- **Pause a session.** Press PAUSE, and RESUME to carry on from the same point. The playback
  buttons on the lock screen do the same; pause and then stop ends the session.
  Disconnecting headphones pauses it too.

### Improved
- **A simpler setup screen.** The title bar is gone, so the settings sit higher, and each
  value says what it sets ("10 min session", "5 min chimes", "4 sec breaths") instead of
  needing a label.
- **The session shows its mode.** The top bar during a session reads "Focus" or "Breathe".
- **Breath words fit the ring.** "In", "Hold" and "Out" are a bit smaller, so they no longer
  crowd the ring when it's at its smallest.
- **A steady countdown.** The digits are all equally wide now, so the time no longer shifts from
  side to side every second.
- **A new tool id**, `io.github.elwindewitte.meditate`, ready for the Tool Library. An older
  test install shows up as a separate tool; remove it by hand.

### Fixed
- **The end bell rings out.** Leaving the tool, or the screen going to sleep, while the end
  bell was still ringing cut it off. Now it finishes first; only closing the page or
  pressing back stops it.
- **Back to setup after a session that ended while you were away.** A session that finished
  with the tool in the background left its "Session complete" page up. Now you come back
  to the setup screen.
- **Changing the phone's clock doesn't affect a session.** Setting the clock back during a
  Breathe session could close the tool, and any clock change could stretch or cut short a
  session. Sessions now keep their own time.
- **Settings stay as you set them.** A tap made just as the setup screen opened could put
  back the defaults over your saved settings, or start a default session, and quick
  changes could be saved out of order. Now what you see is what's saved.
- **Bells really ring with the screen off.** On a Light Phone, Meditate was paused about ten
  seconds after the screen went off, so bells rang late or not at all. Now they ring on time.

## 0.2.0 — 2026-10-20

Milestone 2: recorded bells and vibration.

### New
- **Recorded bells and breath cues.** A low bell at the start, a high bell at each
  interval, a triple bell at the end, and an "in" and "out" sound at the start of each
  breath. Breath cues play from the very first breath.
- **Bells you can feel.** Each bell vibrates with its strikes, following your LightOS
  haptics setting.
- **Keeps time with the screen off.** Bells still ring on time after the phone sleeps.
- **A "Session complete" page** when the time is up. Close it, or leave the tool, to get
  back to the settings.

### Improved
- **The Focus ring marks the bells.** A small gap in the ring shows the start bell and each
  interval bell; the ring reaches a gap just as that bell rings.
- **The screen stays on** from the start bell until the end bell has rung out.

### Fixed
- **Interval bells no longer ring in Breathe mode.** An interval saved in Focus mode used
  to carry over into Breathe sessions.

## 0.1.0 — 2026-07-17

Milestone 1: the timer and the breathing guide. The first version.

### New
- **Two modes.** Focus is a silent timer marked by bells. Breathe is guided box breathing:
  in, hold, out, hold.
- **Session length** from 3 to 60 minutes, **interval bells** in Focus (every 1, 2, 5 or
  10 minutes, or off), and **breath pace** from 2 to 6 seconds in Breathe, with optional
  breath cues.
- **A ring that shows the session.** In Breathe mode it expands and contracts with your
  breath. In Focus mode it counts down the time left, with the time and the bells still to
  come inside it.
- **Bells and cues** as simple generated tones.
- **Remembers your settings** between sessions.
