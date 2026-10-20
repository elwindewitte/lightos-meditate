# Meditate

Meditate gives you a timed, distraction-free sit. Choose Focus for silent meditation
marked by bells, or Breathe for guided box breathing with a ring that expands and
contracts with your breath.

A tool for the Light Phone III, built on the Light SDK
(https://github.com/lightphone/light-sdk).

## Features
- **Two modes.** Focus is a silent timer marked by bells. Breathe is guided box breathing:
  in, hold, out, hold.
- **Session length** from 3 to 60 minutes (3, 5, 10, 15, 20, 30, 45 or 60).
- **Interval bells** in Focus mode, every 1, 2, 5 or 10 minutes, or off.
- **Breath pace** in Breathe mode, from 2 to 6 seconds per phase.
- **Breath cues** in Breathe mode: a sound at the start of each in and out breath. Turn
  them off to follow the ring alone.
- **A ring that shows the session.** In Breathe mode it expands and contracts with your
  breath. In Focus mode it counts down the time left.
- **Recorded start, interval and end bells**, with a matching vibration so you can feel
  them with the screen off. The vibration follows your LightOS haptics setting.
- **Keeps time with the screen off.** Bells still ring on time after the phone sleeps.
- **Remembers your settings** between sessions.
- **No permissions, no network, no accounts.** All sounds come bundled with the tool.

## Building
Build and SDK notes live in [CLAUDE.md](CLAUDE.md). In short: build with
`./gradlew :tool:assembleDebug`, validate with `./gradlew check`, and test on the
LightOS emulator.

## License
See [LICENSE](LICENSE).
