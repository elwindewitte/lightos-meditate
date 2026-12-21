# Meditate — product spec

What the tool does, screen by screen. Written for design: what each screen shows and
why, not how it is built (see `ARCHITECTURE.md`). Decisions and their reasons live in
`DECISIONS.md`.

## Principles
- **One job:** a timed, distraction-free sit. No history, streaks, stats, guided talks or
  music.
- **Black & white only.** The LP3 display is greyscale, so weight, size, line style and icons
  carry all meaning. No grey is used to carry meaning.
- **The ring is the headline.** During a session the ring fills the middle of the screen
  (up to 880px across), with the time left inside it.
- **No pull-back mechanics.** The tool does nothing unasked: no reminders, notifications or
  badges. It only makes sound or vibrates during a session the user started.

## Visual language (used on every screen)
| Element | Look | Notes |
|---|---|---|
| Stepper row | `‹  value  ›`, the value centred, chevrons either side | Each value names what it sets ("10 min session"), so rows need no caption. Wraps around at both ends. |
| Bottom bar | SDK `LightBottomBar` with text buttons | START on setup; STOP and PAUSE (RESUME while paused) during a session. |
| Top bar | SDK `LightTopBar`, centred text | Only during a session: the mode ("Focus" / "Breathe"). |
| Focus ring | A thin full circle, 880px, that unwinds anti-clockwise from the top | Small gaps mark the start bell and each interval bell. |
| Breathing ring | A circle easing between 600px (out) and 880px (in) | Holds stay at the size they reached. The phase word is smaller than the Focus time (80 vs 115), so it has room in the smallest ring. |
| Time | `MM:SS`, large, centred in the ring | Rounded up to the whole second. |

## Flow
```
Setup ──START──► Session ──time up──► Session complete
  ▲                 │                       │
  └──────STOP / back┘◄──────close / leave───┘
```

## 1. Setup (the screen the tool opens on)
No top bar: the settings start at the top of the screen.
- **Mode:** Focus / Breathe.
- **Session length:** 3, 5, 10, 15, 20, 30, 45 or 60 min ("10 min session"). Default 10.
- Focus only — **Interval bells:** off, 1, 2, 5 or 10 min ("No chimes", "5 min chimes").
  Default off.
- Breathe only — **Breath pace:** 2–6 sec per phase ("4 sec breaths"). Default 4.
- Breathe only — **Breath cues:** "Cues on" / "Cues off". Default on.
- START opens a session with these settings.
- Every change is saved at once and is there next time the tool opens.

## 2. Session
- Top bar: the mode.
- **Focus:** the Focus ring with the time left inside, and the number of interval bells
  still to come below it (when interval bells are on). The receding end of the ring
  reaches each gap just as that bell rings.
- **Breathe:** the breathing ring, the phase ("In", "Hold", "Out", "Hold") and the time
  left. Each phase lasts the breath pace.
- Sounds: a low bell at the start, a high bell at each interval (Focus), an "in" and
  "out" cue at the start of each in and out breath (Breathe, cues on), and a triple bell
  at the end. Bells vibrate with their strikes, if haptics are on in LightOS.
- The screen stays on from the start bell until the end bell has rung out. If the phone
  sleeps anyway, bells still ring on time.
- During a session LightOS shows "Meditate" with its own playback buttons on the lock screen.
  They act on the session: pause, play, and stop (shown while paused).
- **Paused:** the top bar reads "Paused", the ring and time stand still, the screen may sleep,
  and PAUSE in the bottom bar becomes RESUME. Disconnecting headphones also pauses.
- STOP or the back button ends the session at once and returns to Setup. Leaving the tool
  mid-session keeps it running.

## 3. Session complete
- A full-page message: "Session complete" and "<N> min of focus" / "<N> min of breathing".
- Closing it, or leaving the tool, returns to Setup.

## Out of v1 (see `ROADMAP.md`)
Session history, streaks or stats; reminders or notifications; guided talks or music;
custom session lengths or bell sounds; other breathing patterns than box breathing.
