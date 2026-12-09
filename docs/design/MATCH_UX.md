# MATCH_UX: the ECS watch screen, audited (MATCH-UX-0, 8 Dec 2026)

Playtest, 8 Dec: "Match UI is very bad, zero UI/UX there ... players still prefer legacy engines/results". ECS stays
the default (D53). Goal for the player: **they pick the ECS match because the screen helps them manage.**

Evidence: `MatchWatchCaptureTest` (`@Tag("slow")`, `futtoboru-core/src/test/java/.../autotest/`) plays a 1965-66
Liverpool career to 10 Aug 1965, then watches the next match (FA Charity Shield, Manchester United v Liverpool, ECS)
headless. It writes the stage's actor tree (class, name, stage bounds, shown or hidden, text) to
`futtoboru-core/target/match-ux/<moment>_<w>x<h>.txt` at 960x540 and 1920x1080: pre-match, kick-off, minute 22,
half-time scene, half-time panel, first goal, full-time scene, full-time panel. No PNG: a headless run has no offscreen GL.
(960x540 is below the 1280x720 floor of `UiScale`, so it is a stress size. The worst faults show at 1920x1080 too.)

## What the capture shows (today)

**Layout faults (bugs, D31):**
- **The right column overflows at every size.** `ticker.w` is 320, but the dock inside is 727 wide. The 1965 orders
  grid has six shape buttons in its first row, then rows laid out for three columns (`MatchWatchView.orders()`). So
  the dock spills 210 px left over the pitch and runs past the right edge of the window. 4-2-4, 4-3-3, "Full" and
  "4x" are cut off. This happens at 1920x1080.
- **At 960x540 the commentary has height 0** (`VisScrollPane 737x0`). "Skip to result", "Match result" and the keys
  line sit below y=0, off the screen. At 1920x1080 the commentary gets 316 px out of 1080.
- **The half-time and full-time panels are 1001 px wide** (about 30 stat rows, the shot map, the talk). At 960x540 they
  start at x=-181, so "Second half" and "Next" are partly off the screen.
- **The live stat panels sit on top of the scoreboard.** Possession is at y 445-521 and the scoreboard at 489-530, at
  960x540. Shots is at x 400-640 over the pitch's right corner.
- **The live Possession panel shows "100% / 0%" and "Passes found -1%"** at minute 22, while the half-time panel says
  48/52. Either the panel is stale or a "no data" value is printed raw (to confirm when fixing).
- **The pre-match card's gate is wrong:** it says "about 3,123" at Old Trafford, and the full-time card says 27,683.
  The pre-match card reads `live.input().attendance()` before the gate is set (`MatchWatchView.buildIntro`).
- **The scoreboard's clock reads "REPLAY"** while a replay runs, so the minute and the period are gone.

**Noise:** at minute 22 the ticker held 40 lines, about 30 of them free kicks for a push or a trip, and the shot off
the post was buried among them. The feed is set to Key level, but Key still prints every foul.

## What a manager-game player expects, and what we have today

| # | Expectation | Today | Gap |
|---|---|---|---|
| 1 | Always-visible scoreboard, clock and period | `Scoreboard` strip over the pitch with chips, score and "1st half, 22 min". The column repeats the score and the minute | Mostly there. The clock is lost to "REPLAY", and the stat panels cover the strip. Added time is not shown |
| 2 | Speed: x1/x2/x4, key highlights only, skip to result | 1x/2x/4x buttons and keys, Feed Key/Extended/Full, Next incident (N), Skip | All there but buried in a 10-button dock. "Highlights only" is the Feed switch under a word ("Key") the player does not read as highlights. Skip is off the screen at small sizes |
| 3 | A readable commentary/ticker line | Newsprint column, newest first, all events | Too many fouls, too thin, a scroll list. No single large "last event" line over the pitch |
| 4 | Live stats strip: shots, possession, corners | Two movable panels (Possession, Shots); Set pieces and Fouls start hidden; full stats only on S | Cards over the pitch rather than a strip. No corners in view by default. Data looks wrong live |
| 5 | Both team sheets with condition, rating word and 1-5 stars (D46) | Pre-match card lists the XIs. The "Each man (M)" table counts shots and fouls | **Missing**: no live sheet, no condition, no match rating, no stars for players. Stars only judge the instruction |
| 6 | One-click Orders / Substitute / Tactics, with the laws' substitute count shown | 16 order buttons always open in the dock. Substitute button and picker (TAC65-09). Orders (O) at half time | Orders are a wall of buttons, not one entry. No "Subs used 0/1" from the laws anywhere. No Tactics link |
| 7 | Goal/incident replay | Auto replay after a goal, "HOW THE GOAL CAME" caption, Replay button (R) | There, but it takes over the clock. No list of incidents to replay |
| 8 | Clear half-time and full-time cards | Half-time and full-time panels with stats, shot map, talk and summary | Too big (1001 px, 30 rows). The result and the next action are not the first thing seen |
| 9 | Keyboard shortcuts | Space, 1/2/4, N, S, M, O, L, P, R, Esc menu. A keys line under the dock | Good. The line is off the screen at small sizes. There is no help overlay (?/F1) |
| 10 | No clutter over the pitch | Scoreboard, timeline, two panels, banner, replay caption and minute card all over the pitch. The dock overflows onto it | Too much on the pitch. The column overflows onto it |

## Build cards, ranked (highest player value first; each under 45 min)

1. **MATCH-UX-1 (bug): the dock fits its column.** Lay out the orders grid with a fixed column count, wrapping the shapes
   (or a shape dropdown). Size the feed and control rows to `ticker.w`. Add a headless test: dock width <= `ticker.w`
   at 1280x720, 1920x1080 and 2560x1440 with the 1965 shapes. Files: `match/watch/MatchWatchView.java` (`orders()`,
   `feed()`, `controls()`), `match/watch/WatchQolLayoutTest.java`.
2. **MATCH-UX-2: orders collapse to one "Orders" button.** The dock shows Orders / Substitute / Stats as three large
   buttons. Orders opens `OrdersGrid` as a popover, the same widget as at half time. This frees about 280 px for the
   commentary. Files: `MatchWatchView.java`, `OrdersGrid.java`, `HalfTimeOrdersLayoutTest.java`.
3. **MATCH-UX-3: the transport bar under the pitch.** Pause, 1x/2x/4x, "Highlights / Full" (the feed renamed), Next
   incident, Skip, in one slim bar along the pitch's foot, always on the screen. The column keeps only the commentary.
   Files: `MatchWatchView.java` (`controls()`, `buildLayout()`), a new `match/watch/TransportBar.java` plus a layout test.
4. **MATCH-UX-4: live team sheets (D46).** A toggle (T) shows both XIs: name, position, a condition bar, and the match
   rating as a word and 1-5 stars (`PerceptionStars`), with subs marked. Files: a new `match/watch/LiveSheets.java`,
   reading `PlayerMatchStats`/`WatchMenTable` data, plus `MatchWatchView.java` and a layout test.
5. **MATCH-UX-5: the substitute count from the laws.** "Subs 0/1" (the era's laws, competition why) on the Substitute
   button and in the scoreboard strip. Files: `SubstitutePanel.java`, `SubstituteMenu.java`, `engine/team/Bench.java`.
6. **MATCH-UX-6: a stats strip, not cards.** One thin row under the scoreboard: possession, shots (on target), corners,
   fouls. The movable panels stay as options and start hidden. Fix the live possession and "-1%" values. Files:
   `StatPanels.java`, `StatPanelLayout.java` (defaults), a new `match/watch/StatsStrip.java`, `StatPanelsLayoutTest.java`.
7. **MATCH-UX-7: a headline line over the pitch.** The last key event (goal, chance, injury, booking) in large type at the
   foot of the pitch for 4 s. The ticker's Key level drops routine free kicks. Files: `MatchTickerText.java`,
   `Commentary.java`, `MatchWatchView.java` (`syncTicker`), `MatchFeedLevelTest.java`.
8. **MATCH-UX-8: compact half-time and full-time cards.** First the score, scorers and minutes, then 6 key stats, then
   the talk or the "Continue" button. Each card fits 1280x720 without scrolling. Full stats go behind "More (S)". Files:
   `MatchWatchView.java` (`showStats`), `MatchStatsTable.java`, `FullTimeSummary.java`, `MatchStatsTableLayoutTest.java`.
9. **MATCH-UX-9 (bug): the clock stays during a replay, and the gate is right.** The scoreboard keeps "2nd half, 55 min"
   with a small REPLAY tag. The pre-match card reads the gate the match will record. Files: `ui/Scoreboard.java`,
   `MatchWatchView.java` (`buildIntro`, `refreshScore`).
10. **MATCH-UX-10: a list of incidents to replay.** Click a mark on `MatchTimeline` (or a goal row) to replay that clip
    from `ReplayBuffer`. Files: `MatchTimeline.java`, `MatchWatchView.java`, `match/ecs/view/ReplayBuffer.java`.
11. **MATCH-UX-11: a keys overlay.** "?" or F1 shows all the shortcuts. The keys line goes. Files: `PauseMenu.java`,
    `MatchWatchView.java` (`input()`).
12. **MATCH-UX-12: the capture becomes a guard.** `MatchWatchCaptureTest` asserts that every shown button lies inside
    the window at 1280x720 and 1920x1080, and that nothing but the scoreboard, strip and headline covers the pitch.
    Runs nightly (slow). Files: `autotest/MatchWatchCaptureTest.java`.
