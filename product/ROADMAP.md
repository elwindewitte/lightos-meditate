# Meditate — roadmap

Meditate predates the template's milestone-per-minor-version convention (see DECISIONS D2):
its first milestones were built straight toward 1.0.0. From 1.0.0 on, versions follow plain
semver. Each milestone should end runnable on the LightOS emulator (`docs/system_app/`), with
`./gradlew :tool:check` green.

## Milestones
| # | Milestone | Done when |
|---|---|---|
| M1 | **Timer and breathing guide** (PR #1, July 2026) | Focus and Breathe work end to end with synthesized tones; settings are remembered. ✓ |
| M2 | **Recorded bells and vibration** (PR #4, October 2026) | Bundled bells and breath cues through the SDK player, vibration with each bell, bells on time with the screen off, a "Session complete" page. ✓ |
| M3 | **Tool Library submission** — to release as 1.0.0 | Tool id and docs ready (PRs #5, #6) ✓. `/review-tool` passes, the repo is public, and the build is submitted on the dashboard. |
| M4 | **Daily use** — fixes as 1.0.x | Use it on a real LP3 for a few weeks. Check bells with the screen off and vibration timing on the phone (ARCHITECTURE risks). Log every miss and fix or document it. |

## After 1.0 (ideas, not agreed)
- More session lengths, or a custom length.
- Other breathing patterns (e.g. 4-7-8) alongside box breathing.
