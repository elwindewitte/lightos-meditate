# Meditate

Meditate gives you a timed, distraction-free sit on the Light Phone III. Choose Focus for
silent meditation marked by bells, or Breathe for guided box breathing with a ring that
expands and contracts with your breath.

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
- **No network, no accounts, nothing to allow.** All sounds come bundled with the tool. The one
  extra it declares lets bells keep playing while the screen is off.

## Status
Meditate is in development, at version 0.3 (getting ready for the Light Tool Library).
Version 1.0 will be the first complete release, after a few weeks of daily use on a phone.
See [`CHANGELOG.md`](CHANGELOG.md) for what's in each version and
[`product/ROADMAP.md`](product/ROADMAP.md) for what's next.

## Build
Meditate is built on the [Light SDK](https://github.com/lightphone/light-sdk). You need JDK 17.

```sh
./gradlew :tool:assembleDebug
```

To run it on the LightOS emulator, use `./scripts/install-emulator.sh` (see
[`docs/system_app/`](docs/system_app/) for setting up the emulator). Build and SDK notes
live in [`CLAUDE.md`](CLAUDE.md).

## Sounds
All sounds are edited from three recordings released under
[CC0](https://creativecommons.org/publicdomain/zero/1.0/) on Freesound (downloaded through
Pixabay). CC0 asks for no credit, but thank you to their makers:
- **Bells:** [Chime](https://freesound.org/people/ikonochris/sounds/213380/) by ikonochris.
- **"In" cue:** [Long single breath through nose (male) 01](https://freesound.org/people/thomasXkiteXforXlife/sounds/410864/)
  by thomasXkiteXforXlife.
- **"Out" cue:** [Long single breath trough mouth (male) 01](https://freesound.org/people/thomasXkiteXforXlife/sounds/410865/)
  by thomasXkiteXforXlife.

## License
See [`LICENSE`](LICENSE).
