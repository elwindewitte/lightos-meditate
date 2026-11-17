# Meditate — roadmap

Each milestone ships as its own version: M1 as 0.1.0, M2 as 0.2.0, and so on. When the
daily-use milestone is done, that is 1.0.0, the MVP (DECISIONS D2). Each milestone should end
runnable on the LightOS emulator (`docs/system_app/`), with `./gradlew :tool:check` green.

## Milestones
| # | Milestone | Done when |
|---|---|---|
| M1 | **Timer and breathing guide** — released as 0.1.0 (PR #1, 2026-07-17) | Focus and Breathe work end to end with generated tones; settings are remembered. ✓ |
| M2 | **Recorded bells and vibration** — released as 0.2.0 (PR #4, 2026-10-20) | Bundled bells and breath cues through the SDK player, vibration with each bell, bells on time with the screen off, a "Session complete" page. ✓ |
| M3 | **Ready for the Tool Library** — to release as 0.3.0 | Tool id and a simpler setup screen (PRs #5, #6) ✓, docs and template conventions ✓. `/review-tool` passes, the repo is public, and a build is submitted on the dashboard. |
| M4 | **Daily use** — fixes as 0.3.x, then 1.0.0 | Use it on a real LP3 for a few weeks. Check bells with the screen off and vibration timing on the phone (ARCHITECTURE risks). Log every miss and fix or document it. When done, release 1.0.0 with no new features. |

## After 1.0 (ideas, not agreed)
- More session lengths, or a custom length.
- Other breathing patterns (e.g. 4-7-8) alongside box breathing.
