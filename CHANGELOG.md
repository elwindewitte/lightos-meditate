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

## 1.0.0 — unreleased

The first release.

### New
- **Two modes.** Focus is a silent timer marked by bells. Breathe is guided box breathing:
  in, hold, out, hold.
- **Session length** from 3 to 60 minutes (3, 5, 10, 15, 20, 30, 45 or 60).
- **Interval bells** in Focus mode, every 1, 2, 5 or 10 minutes, or off.
- **Breath pace** in Breathe mode, from 2 to 6 seconds per phase, with optional sound cues
  at the start of each in and out breath.
- **A ring that shows the session.** In Breathe mode it expands and contracts with your
  breath. In Focus mode it counts down the time left, with a small gap for each bell.
- **Recorded start, interval and end bells**, with a matching vibration so you can feel
  them with the screen off. The vibration follows your LightOS haptics setting.
- **Keeps time with the screen off.** Bells still ring on time after the phone sleeps.
- **A "Session complete" page** when the time is up. Close it, or leave the tool, to get
  back to the settings.
- **Remembers your settings** between sessions.
