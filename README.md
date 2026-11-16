> **This is the LightOS tool template.** Click **Use this template** to start a new Light
> Phone III tool on the [Light SDK](https://github.com/lightphone/light-sdk). The tool goes in
> `tool/`; build and SDK rules live in `CLAUDE.md`. This README, `CHANGELOG.md` and `product/`
> are blanks in the shape of `lightos-transit`: fill in every `<placeholder>`, delete the
> `<!-- hints -->` and this note, and open it as a "Milestone 0: plan" PR before writing code
> (CLAUDE.md, "Starting a new tool").

# <Tool name>
<One or two sentences: what the tool does, for whom. E.g. "A LightOS tool for getting around
better with public transit.">

## Features
<!-- What a user can do, one line each, in plain words. No API names. Before 1.0, say
"Planned for version 1.0:" above the list, and move lines to "Coming next:" when they slip. -->
- <Feature>
- <Feature>

## Status
<Tool name> is <being planned (milestone 0) | in development, at version 0.N>. Version 1.0 will
be the first complete release. See [`CHANGELOG.md`](CHANGELOG.md) for what's new and
[`product/ROADMAP.md`](product/ROADMAP.md) for what's next.

<!-- Optional sections, as the tool needs them:
## Open data            — the services it uses, with links and attribution
## Adding <your stuff>  — how a user gets their data in (e.g. via the Tool Manager)
-->

## Build
<Tool name> is built on the [Light SDK](https://github.com/lightphone/light-sdk). You need JDK 17.

```sh
./gradlew :tool:assembleDebug
```

To run it on the LightOS emulator, see [`docs/system_app/`](docs/system_app/).

## License
MIT, see [`LICENSE`](LICENSE).
