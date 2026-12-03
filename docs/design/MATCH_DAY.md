# Match day, designed (MD-01)

Design for PT1-07 (pre-match) and PT1-12 (the watched match) of
[sitting 1](../playtest/PLAYTEST_2026-12-01_sitting1.md). Docs only; the lane cards at the end are the code.
Futtoboru is a football manager: the secretary is the period's name for the manager's chair. The bar is what a
manager game of the 2005-06 seasons gave on a match day, told in the forms of 1888. Nothing here copies another
game's screens, names or look (VISION "Never"; D26): the forms are ours (newsprint ticker, committee room, team sheet).

**Status (2 Dec):** every card of section 3 is built: MD-01a..i, MD-02a..h and MATCH-01..03 are merged (SHAs in
section 3). The freeze below was lifted by D45; the text is kept as the design record.

**The freeze.** D40-2 / D41-3: no `match/ecs/**`, no viewer work except a crash fix, no `InstantMatchEngine` change
before January (R-FUT-D24); ROADMAP: no new match-view features until E-06. So this document is cut in two: what can
be built now on the instant result, and what waits for the producer to lift the freeze. New numbers are `placeholder`.

## 1. Pre-match

### 1.1 What the 2005-06 manager had, and its 1888 form

| Then | The 1888 form | Why (era truth) |
|---|---|---|
| A pre-match screen you work from and come back to | **The match hub**: one screen for the day, with every step one press away and a way back from each | PT1-05, PT1-07: leaving the preview lost the day's actions |
| Opposition report: likely eleven, form, key men, how they play | **"The other side"**: their expected eleven and shape, last results, the men to fear, who is out, what the committee and our watcher say | Clubs knew each other from the papers and from a man sent to watch (SCT-01) |
| Line-up and tactics, with a last check | **The team sheet** as ratified on committee night, its shape and style, with warnings (short, out of position, jaded, no captain) | The committee picks or ratifies the eleven (D36-8); the secretary posts the sheet |
| Substitutes' bench | **None.** Eleven men. A man who cannot start is replaced before kick-off only; a man hurt in play stays on as a passenger or the side plays short | The laws of 1888 (no substitutes) |
| Touchline instructions | **Orders to the captain** before kick-off. He leads on the field; the secretary does not shout from the ropes | The captain's role (parity plan, gap 1) |
| Team talk before the match | **A word to the men** in the dressing room: one of four short choices | The same act, plainer |
| Half-time talk and changes | **The interval**: the sides change ends; the captain reports; one word and one change of orders. No rest of fixed length is in the laws, so its length is a placeholder | Change of ends; umpires and a referee off the pitch until 1891 |

### 1.2 What exists today (read in the code)

| Piece | Where | State |
|---|---|---|
| Preview: competition, round, date, ground, kick-off, forecast, derby mark | `tables/match/preview/MatchPreviewScreenTable`, `MatchPreviewData` | works |
| "The committee thinks X the stronger side", strength in words, league place | same (PT-C01-3), `TeamStrength` | works |
| Both expected elevens with rating, "cannot play" and committee-night marks, "jaded" warning, W/D/L form | same (BUG-02, D36-8b, CON-01) | works |
| Buttons: Play match, Team sheet, Watch (only with the beta engine chosen) | same (BUG-04) | works; the way back is the hub's "Back to the match" bar (**Done**, MD-01a, 18b3577a) |
| Team sheet: shape, style, captain, places, "best shape", "same eleven" | `tables/squad/TeamSheetEditor`, `engine/team/TeamSheets` (SHEET-01) | works |
| Committee night changes one place when confidence is low | `engine/committee/CommitteeNight` | works |
| The minute ticker for the instant result | `tables/match/result/MinuteTicker` (CMP-01) | works (Skip: PT1-11, fix lane) |
| The why line, marks out of ten, man of the match | `engine/report/MatchWhy`, `MatchRatings` | works for every match |
| Pre-match card over the pitch, walk-out, the toss | `match/watch/PreMatchCard`, `match/ecs/view/PreMatchScene` (F-21) | watched match only (beta engine) |
| Orders while watching: shape, style, press / keep tight / wings; they bite at the next dead ball | `match/watch/MatchWatchView`, `match/ecs/ai/MatchCommand` (F-01) | watched match only |
| Half-time talk, five choices with stated effects; AI sides choose too | `match/ecs/ai/TeamTalk` (F-16) | watched match only; the instant result now has two halves and an interval order (**Done**, MATCH-01/02, d5fb34a5, cb9aef51) |
| Opposition view as a screen of its own | none (an AI club's team sheet can be opened from Club detail) | **Done** (MD-01b, ec7505ec: hub step 1, `OppositionData`) |
| A word to the men before kick-off | none | **Done** (MD-01d, 8859654c: `DressingRoomWord`) |
| Orders to the captain on the default path | none (`TeamStrength` reads shape, style and the captain's leadership, nothing else) | **Done** (MD-01c, 9e64f965; acts on the result since MATCH-02, cb9aef51) |

### 1.3 The match hub

The preview becomes the hub. It keeps today's header and adds a strip of four steps and one main button.
Each step shows its state in a word, opens in place or returns to the hub with a "Back to the match" bar
(mouse Back and Esc do the same), and none is compulsory: with nothing touched, "Play match and continue" is still
one press (pace target: a game week in 2 to 5 minutes).

| Step | Shows on the hub | Opens |
|---|---|---|
| 1. The other side | "Preston: a strong side, 2-3-5, combination. Unbeaten in five. Goodall has 9 goals." | The opposition card (1.4) |
| 2. The team sheet | "Eleven named. Holmes out of position. The committee changed one place." or a red "10 men: one place empty" | The team sheet editor, then back |
| 3. Orders to the captain | "Ross has his orders: 2-3-5, dribbling game." | Shape, style and captain from the sheet in one card, with the captain's answer in a line |
| 4. A word to the men | "Nothing said yet." | Four choices (1.5) |
| **Kick off** | The main button, with how to follow the match beside it: Result only, Minute by minute, Watch (beta, with its mode: section 2) | The match |

The choice of how to follow is remembered (Settings, with its help line, PT1-06) and offered again at each kick-off.

### 1.4 The other side
A pure `OppositionData` over what the game already holds, for any opponent (D31: the AI secretary's club is read by
the same functions as the player's own):
- their expected eleven in its shape, with our club's view of each man (R-04 perception words, never the truth);
- shape and style in words, and what that means against ours ("their 2-2-6 leaves two half backs: play to the wings");
- last five results, with the why line of their last match (`MatchWhy` codes are stored on every match);
- the men to fear: their top scorer and the crowd's favourite (`FanMeter.tierOf`); who cannot play;
- the committee's view of who is stronger (exists) and, when a man was sent to watch them (SCT-01), his line.

### 1.5 A word to the men
Four choices: say nothing, steady them, ask for more, remind them what the town expects. On the instant result
a word **cannot** change the score (the engine is frozen and reads only the sheets). It moves the men's spirits on
Monday (`Spirits`, placeholder sizes: praise after a win lifts, a hard word before a loss sinks), and the card says
so in one line: "A word changes how the men feel, not yet how they play." AI secretaries choose by the same rule.
When MATCH-02 (orders and the interval on the default path) lands, the same choice gains its match effect.

### 1.6 The interval
On the watched match it exists (stats panel and talk at half-time). On the default path the instant result has one
step, so an interval needs MATCH-01 (the result in two halves, R-FUT-D24) and is on the second list of section 3.
Until then the minute ticker marks the change of ends with the half-time score and the captain's line (2.4), read
from the stored goal minutes: a moment in the telling, not a decision. The design keeps that honest by showing no
button there.

## 2. The match itself

### 2.1 How a match can be followed

| Mode | What plays | Clock | Source | State |
|---|---|---|---|---|
| Result only | nothing; straight to the report | none | instant result | exists |
| Minute by minute | the newsprint ticker: goals and voices as their minute comes | about a minute, Space skips | instant result (stored goal minutes, why codes) | **Done** (voices MD-01g/h, 54c7abae, c0fecb74; modes MD-01i, 9739ce13) |
| Watch: key events | the pitch only for goals, disputed goals, injuries, sendings-off; the clock runs on between | 3 to 5 minutes | ECS world | exists (MD-02d: clips of 8 s before, 4 s after, placeholder) |
| Watch: extended | key events plus shots, saves and appeals upheld | 8 to 12 minutes | ECS world | exists (MD-02d: clips of 5 s before, 3 s after, placeholder) |
| Watch: full | every minute (today's Watch, with 1x / 2x / 4x and Skip) | 20+ minutes at 4x | ECS world | exists (beta) |

The three levels already exist as data: `MatchEventLevel.KEY / EXTENDED / FULL` classify every event, but the ticker
is fixed at `EXTENDED` (`MatchTickerText.LEVEL`) and the pitch always plays in full, which is PT1-12's first
complaint. Key and extended playback need the viewer to run the world ahead and show only the clips (the
`ReplayBuffer` already records poses for the goal replay). That is viewer work with no change to the simulation.

### 2.2 Telling the sides apart, and a scoreboard
**Done:** strip and chips on ticker and result (MD-01f, 54c7abae), strip over the pitch (MD-02a, c2b73eaf), sides
told apart on the pitch (MD-02b, 30f6fbbb). The clash rule's research is still open (D42).

- **Scoreboard strip**, top of every match view (ticker and pitch): home name, a shirt-colour chip, score, clock and
  half ("2nd half, 63 min"), chip, away name. The chip colour is the kit sheet's main colour, which the preview
  already reads (`MatchPreviewData`, the most frequent colour of the sheet). Kits are the repo's own generated or
  hand-authored sheets (D26).
- **Clash rule:** when the two shirt colours are too close (a distance threshold, placeholder), the visiting side
  is drawn in its change sheet or, with none, with a white sash; the chip follows. Who changed in 1888 and by what
  rule is **not sourced here**: placeholder, for the D42 research track.
- **On the pitch:** a small ground mark in the side's colour under each man, the keeper's distinct, and the
  surname labels (`LabelPass`) switchable. Every ticker line starts with its side's chip.
- The chip and strip on the ticker and the result screen are plain UI and can be built now; the pitch marks are
  viewer work (frozen).

### 2.3 Stats, live and at full time
**Done:** stats at any moment (MD-02e, c2b73eaf), passes and charges (MD-02f, a528be0e), stored-log events
(MD-02h, cfd987a7), the honest full-time panel (MD-01i, 9739ce13).


| Asked (PT1-12) | 1888 name on screen | Instant result today | ECS today | To add |
|---|---|---|---|---|
| Possession | Possession | unknown | live from ball-control ticks (`MatchStats.Tally`); estimated from the log for a stored match | nothing |
| Shots | Shots | unknown | counted (`SHOT`) | nothing |
| On target | On target | unknown | saves by the other keeper plus goals | nothing |
| Passes and % | Passes, passes that found a man | unknown | counted live by the tally from the action records (MD-02f; saved `T2:`); a pass is found when the next man to play the ball is of the same side | done: `PASS` events in the stored log (MD-02h) |
| Tackles | Charges (fair), charges penalised, ball won off the dribbler | unknown | fair charges (contact records) and balls won (an opponent's touch within 1 s of a dribbling touch) counted live (MD-02f); penalised charges from `FOUL` kinds 2 and 3 | done: `CHARGE` events (fair, forbidden, ball won) in the stored log (MD-02h) |
| Fouls | Fouls, free kicks | unknown | counted (upheld appeals) | nothing |
| Corners | Corners | unknown | live tally and `CORNER` events in the stored log (MD-02h) | done |
| (also there) | Offsides (three-player rule), saves, injuries | goals, scorers, minutes, injuries | counted | nothing |

- **Live:** the stats panel opens at any time on a key or a button, not only at half-time and full time; the same
  three-column table (`MatchStatsTable`) on the result screen.
- **The instant result knows goals only** (`MatchStats.goalsOnly()`), and the result screen says so plainly: "The
  reporter kept no count of this match" beside the dashes, with what it does know (scorers, marks, the why line,
  the gate). **This design does not invent shots or possession for an instant match.** A count drawn after the
  result would be an author's dice, against pillar 3. If the producer wants numbers on every match, the honest route
  is the ECS engine as the default (E-06).
- No stat is an anachronism here: all were countable from the ropes in 1888. Labels use the period's words.

### 2.4 The feed: reporter, captain, trainer, crowd
**Done:** four voices on the instant result (MD-01g/h, 54c7abae, c0fecb74) and on live events (MD-02g, 0bae2b5c).

Today one voice exists: the reporter on the touchline (`match/watch/Commentary`, three to five period variants per
event, chosen by a hash of the event, no random draw). The feed gains three voices on the same rule: **every line is
a function of an event, a stat or a why code that the match really produced**. No line invents an incident.

| Voice | Speaks when | Says | From (instant result) | From (ECS, more) |
|---|---|---|---|---|
| Reporter | every event at the chosen level | what happened | goals, scorers and minutes; injuries; weather; the gate | shots, saves, appeals, the heavy ball, sendings-off |
| Captain | at the interval, after a goal against, at full time; never in open play (he is on the field) | how it is going and why | `MatchWhy` codes: short, out of position, jaded, stronger, weaker, a regular missing | possession and shot counts by half, where the charges are being lost |
| Trainer (the "assistant" of 1888, with the sponge) | when a man is hurt or tiring; at the interval | who is fit to go on | injuries recorded with the result; condition before kick-off | knocks and passengers as they happen, the men's reserve |
| Crowd | goals, a favourite's name, a derby, a long spell without a shot | the mood of the ropes | gate size, derby flag, `FanMeter` tiers of the scorers, the score | `CrowdSystem` mood, encroachment, disputed goals |

Each line carries its voice as a small label; the level filter of 2.1 applies (key: goals, interval and full-time
lines; extended: all voices). Text is bundle keys in the four languages, variants picked by hash as `Commentary`
does, so the same match always reads the same.

### 2.5 What the instant result can supply, and what needs the ECS engine
**Status:** every row is built (cards in section 3), and the instant result now has an interval that changes the
second half (MATCH-01..03, d5fb34a5, cb9aef51, 9f6878a7). Stats beyond goals on an instant match stay refused.


| Wanted | Instant result (today's default) | Needs |
|---|---|---|
| Hub, opposition, orders card, a word to the men | yes | nothing frozen |
| Scoreboard and colour chips on ticker and result | yes | nothing frozen |
| Four voices in the minute ticker | yes, from goals, why codes, injuries, gate, fans | nothing frozen |
| Ticker modes (key / all voices) | yes | nothing frozen |
| Stats beyond goals | **no**, and not faked | ECS match (beta today; every match after E-06) |
| Key / extended / full on the pitch | no pitch on the instant result | freeze lifted for `match/watch` and `match/ecs/view` |
| Sides told apart on the pitch | same | same |
| Passes, pass %, fair charges | no | freeze lifted: tally (view side) or new events (sim) |
| An interval that changes the second half | no (one step); **Done** since MATCH-01..03 | MATCH-01 to 03: `InstantMatchEngine` in two halves (R-FUT-D24), or E-06 |

## 3. Lane cards

Sizes are one lane each, at most 45 minutes; a larger item is already split. D31: each card that adds a choice adds
the AI secretary's use of it.

### 3.1 No engine change (can start now)

| Id | Goal for the player | Scope | Done when | Size |
|---|---|---|---|---|
| **MD-01a** (done, 18b3577a) | The preview is a hub: four steps, a way back from each | `MatchPreviewScreenTable` (step strip, states), `MainMenuManager` ("Back to the match" bar on screens opened from the hub); builds on `ws/PT1-nav` | From the hub, team sheet and back, any number of times; the mouse Back button returns to the hub; nothing touched is still one press to play | 45 min |
| **MD-01b** (done, ec7505ec) | Know the other side before kick-off | new `tables/match/preview/OppositionData` (pure) and card: expected eleven with our view of each man, shape and style, form, their last why line, men to fear, men out | The hub's step 1 opens the card for any opponent; `OppositionDataTests` | 45 min |
| **MD-01c** (done, 9e64f965) | Orders to the captain, with his answer | hub card over `TeamSheets` (shape, style, captain) and its `Check` warnings; one captain's line per choice | Changing shape or style on the card changes the sheet; no captain, a short side or a man out of position shows red on the hub | 40 min |
| **MD-01d** (done, 8859654c) | A word to the men | new `engine/morale/DressingRoomWord` (pure; four choices moving `Spirits` on Monday, placeholder), hub card, the honest line; AI clubs choose by the same function | The choice is shown on the hub and named in Monday's trainer note as a cause; `DressingRoomWordTests` | 45 min |
| **MD-01e** (done, 4cdd86aa) | Choose how to follow the match at kick-off | hub main button with Result only / Minute by minute / Watch (beta); remembered in `GameOptions` with a help line | The last choice is offered first; "Play match and continue" still one press | 30 min |
| **MD-01f** (done, 54c7abae) | A scoreboard, and colours that tell the sides apart | new `ui/Scoreboard` widget (names, shirt-colour chips, score, clock, half) on `MinuteTicker` and `MatchResultScreenTable`; clash fallback for the chip (placeholder threshold) | Both screens show the strip; two clubs in like colours still get distinct chips | 40 min |
| **MD-01g** (done, 54c7abae) | The minute ticker has a reporter and a crowd | new `engine/report/MatchVoices` (pure: lines from goals, minutes, weather, gate, derby, fan tiers; hash-picked variants), `MinuteTicker`; bundle keys | An instant match reads as a column of period lines with voice labels; same match, same text (`MatchVoicesTests`) | 45 min |
| **MD-01h** (done, c0fecb74) | The captain and the trainer speak at the interval and at full time | `MatchVoices` (captain from `MatchWhy` codes, trainer from injuries and condition), the change-of-ends mark in `MinuteTicker` | At the half-time minute the ticker shows the score and "Ross: we are a man short at the back and it tells"; full time closes with the captain's line | 40 min |
| **MD-01i** (done, 9739ce13) | Ticker modes, and an honest full-time panel | `MinuteTicker` (key events / all voices, speed), result screen: what is known, and "the reporter kept no count" beside the unknown rows | Two modes switch in play; no dash without its explanation | 35 min |

**9 cards, about 6 hours.** They answer PT1-07 in full on the default path, and of PT1-12: team identification, a
scoreboard, the feed with four voices and the key / extended choice for the ticker.

### 3.2 Needs the engine unfrozen (producer decision)

Three different locks. The first group changes no match result and no determinism hash.

**A. Watch screen and viewer only (`match/watch/**`, `match/ecs/view/**`; lifts "no viewer work"):**

| Id | Goal for the player | Scope | Size |
|---|---|---|---|
| **MD-02a** (done, c2b73eaf) | The scoreboard strip over the pitch | `MatchWatchView` (the MD-01f widget) | 30 min |
| **MD-02b** (done, 30f6fbbb) | Sides told apart on the pitch | kit clash at `IndexActorSprites` / `SpriteIndex.resolveKit`, ground marks in the side's colour (`MarksPass`), labels switch | 45 min |
| **MD-02c** (done, c2b73eaf) | The feed at key / extended / full | `MatchTickerText.LEVEL` becomes the chosen level; a switch in the dock | 30 min |
| **MD-02d** (done, 04d46cf3) | Key and extended playback of the pitch | the viewer runs the world ahead and shows clips around events of the level (`ReplayBuffer`, `ViewerClock`); the clock runs on between | 2 x 45 min |
| **MD-02e** (done, c2b73eaf) | Stats at any moment | the stats panel on a key and a button, not only at the breaks | 30 min |
| **MD-02f** (done, a528be0e) | Passes, pass % and fair charges | `MatchStats.Tally` reads the action records each tick; new rows; saved form `T2:` (old `T1:` still read) | 45 min |
| **MD-02g** (done, 0bae2b5c) | Captain, trainer and crowd on live events | `Commentary` voices from live stats, `CrowdSystem` mood, knocks and passengers | 45 min |

**B. Simulation (`match/ecs/**`; lifts D40-2 for E-items; determinism hashes re-pinned):**

| Id | Goal | Scope | Size |
|---|---|---|---|
| **MD-02h** (done, cfd987a7) | Stats for ECS matches nobody watched (STAT-01) | `PASS` and `CHARGE` events in `MatchEventDetector` and the stored log; corners in the log | 45 min + re-pin |

**C. The default path (`InstantMatchEngine`; needs R-FUT-D24, or E-06 making the ECS engine the default):**
the existing cards of the parity plan, not re-carded here: **MATCH-01** (the result in two halves; the calibration
bands must hold), **MATCH-02** (orders to the captain and the word at the interval act on the result; MD-01c and
MD-01d become its inputs), **MATCH-03** (the hurt man at the interval). **Done:** MATCH-01 d5fb34a5, MATCH-02 cb9aef51,
MATCH-03 9f6878a7.

**8 new cards (9 lanes) plus the 3 existing MATCH cards.**

### 3.3 What lifting the freeze buys, in one paragraph
Group A alone (about 5 hours, no result changes) answers the rest of PT1-12 for a watched match: key / extended /
full on the pitch, sides told apart, live stats with passes and charges, and the voices on live events. It leaves
the watched match a beta option. Group C (or E-06) is what makes match day a place of decision for every player:
an interval, orders that matter, and, with E-06, a count for every match instead of goals only.

## 4. For the producer
1. **Overtaken:** the freeze was lifted (D45) and group A is built. **Lift "no viewer work" for group A?** It touches no simulation code and moves no result. Recommended once the
   3.1 cards are in, since PT1-12 was found on that screen.
2. **Stats on instant matches:** this design refuses to draw them after the fact. Confirm, or ask for E-06 earlier.
3. **Overtaken:** MATCH-01..03 put the interval on the default path (d5fb34a5, cb9aef51, 9f6878a7). **R-FUT-D24** stays the gate for an interval on the default path (January at the earliest by D41-3).
4. **Research (D42):** colour clashes in 1888-92 (who changed, by what rule) and the length of the interval.
