# LightOS Tool

A starter template for building a Light Phone III tool on the Light SDK
(a fork of https://github.com/lightphone/light-sdk).

Click **Use this template** (or clone) to start a new tool. Write your tool inside the
`tool/` module; the placeholder screens live in
`tool/src/main/kotlin/com/thelightphone/sample/`.

Build, sideload, and SDK rules live in **CLAUDE.md**, not here. The short version:
build with `./gradlew :tool:assembleDebug`, validate with `./gradlew check`, and run on
the **LightOS emulator** — sideloading onto real LP3 hardware is not available yet.

## Getting started
1. Rename the `com.thelightphone.sample` package and edit `tool/lighttool.toml`
   (id, label, permissions).
2. Read CLAUDE.md for the SDK's design ethos, the dependency allow-list, navigation,
   storage, and the emulator dev loop.
3. Run `/sync-upstream` regularly to pull the latest SDK changes — it's early and
   moving fast.

## Status
Template repo. Not a shippable tool on its own.
