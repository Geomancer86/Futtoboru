# Tactics Core (TAC-00 design, D59)

Status: approved design, 2026-12-03. All numbers in this page are **placeholders** (D30): they are starting values to be
calibrated against sourced data, not claims. Companion decisions: D59 in `docs/ROADMAP.md`; pillar 4 in `docs/VISION.md`.
Lessons from manager games were studied for mechanics only; that research is kept private.

## 1. Goals
- Tactics become a core system: a side plays a way that is **chosen, learned and remembered**.
- Few, readable choices in the words of the day, each with a stated effect and a counter.
- Familiarity and cohesion make a settled side play truer and a chopped-and-changed side less predictable.
- **One catalogue, every engine**: ECS (default), the instant result and the legacy modes all consume the same data.
- AI clubs use the same rules (D31). Every option is sourced to its era or labelled an anachronism (D14).
- No hidden modifiers: what a tactic does is shown before the match, in words and stars (D46).

## 2. What exists today
- Shape (2-3-5, 2-2-6, 1-2-7), style (dribbling or combination), one in-match instruction out of seven
  (`TeamInstruction`), a half-time talk. The ECS engine reads these.
- The standing order, the interval word, the pre-match word and the captain on the team sheet do nothing on ECS.
  The armband is ignored there; the best-leadership man is used.
- No familiarity, no cohesion, no saved tactics. AI clubs re-pick their tactic every match.
- Cheap places to compile into: `engine/brains.json` phase knobs and utility multipliers, `engine/trees/*.json`.

## 3. What is historical
Confidence: H primary text or law, M good secondary, L single or inferred.
- **Shapes.** 2-3-5 "the rule rather than the exception" by 1887-88 (H, Shearman 1888); credited to Cambridge in 1883
  (H, Alcock). 2-2-6 rare. One back to catch forwards offside "never took firm root" (H, Shearman).
- **Attack.** Combination (Preston, 1889, H); a judicious mixture of long and short, with the cross-field switch (H,
  Cobbold in Alcock); long passing and rushes (Blackburn Olympic, 1883, H); dribbling and kick-and-rush, "exploded"
  but still played (H). Passing could lose on rough or saturated ground (M); lofted passes fail in a high wind (H).
- **Defence.** Independent (halves first, backs last), safe with new men; combined (man for man, agreed in advance),
  which with men new to one another "would probably lead to disaster" (H, the Walters brothers in Alcock). Backs
  playing up for offside (H).
- **Goalmouth.** Rushing the keeper was legal (H; protected from 1892/94, flag below). Hustling the backs (H).
- **The toss.** The winner picks kick-off or ends; sides "elected to play with the wind" (H).
- **Who decides.** The committee picks the side; the captain is the "autocrat on the field" and reshuffles men
  during play (H). No source shows touchline coaching in 1888.
- **Cohesion in their words.** "A thorough understanding between the five" (Alcock); "the continual chopping and
  changing of playing men out of their proper positions" (Cricket and Football Field, April 1889); backs who "play
  together as it were by instinct" (Shearman). Preston used 18 men in 1888-89, three made all 26 appearances.

Sources are listed in section 17.

## 4. The option catalogue
Every option is defined **once, as data** (`tactics/options.json`, validated by `validate.py`): period wording, 2-4
notched steps (no sliders), effect per engine, counter or cost, era gate, source with confidence. Numbers stay
internal; the player sees words and stars (C1). About 15 settings in four groups plus one optional note per place (C2).

| Group | Setting | Steps | ECS effect | Instant effect | Counter or cost | Era gate | Source |
|---|---|---|---|---|---|---|---|
| Shape and places | Shape | 2-3-5, 2-2-6, 1-2-7, one back | slot anchors, duties | attack/defence multipliers | one back fails against combination; extra forward costs defence | one back from 1888 | H Shearman, Alcock |
| Shape and places | Centre-half | Feeder; Watch the centre forward | pass-on weight, depth | attack or defence shift | feeder leaves their centre forward freer | 1888 | H |
| Shape and places | Wing halves | Watch the prowlers; Push up | width of marking vs wings | defence shift | pushing up lets wings run in behind | 1888 | H |
| Shape and places | Place notes | 1 per place, e.g. "middle early", "run to the flag" | small utility bias for that man | none | each note adds complexity (slower to learn) | 1888 | H Cobbold, Shearman |
| Attack | Passing game | Combination; Long and short; Long passing and rushes; Dribbling and backing up | pass/dribble factors, support spots, planned moves | style fit | combination needs cohesion and suffers in mud; long fails in wind; dribbling tires | 1888 | H |
| Attack | Wing play | To the wings; Through the centre; Switch the play | spread, lateral pull, cross-field weight | style fit | their wing halves watching the prowlers | 1888 | H Cobbold |
| Attack | Pass height | Along the ground; Mixed; Lofted into the goalmouth | loft utility, variance | variance | high wind; backs head it away | 1888 | H Shearman |
| Attack | Forwards' work | Hold their places; Hustle the backs | screening runs, small attack gain | small attack gain | fouls, fatigue | 1888 | H |
| Defence | Defensive system | Independent; Combined (man for man) | marking weight and duty table | defence shift scaled by cohesion | combined with low cohesion: marking mix-ups ("disaster") | 1888 | H Walters |
| Defence | Backs | Stay home; Play up for offside | line height, offside appeals | variance | a ball over the top; a fast centre forward | 1888; stronger 1907 | H |
| Defence | Closing down | Wait; Go to the man | chasers | defence/fatigue | fatigue, gaps behind | 1888 | M |
| Goalmouth | Rush the keeper | No; At corners; Always | charge range, small attack gain | small attack gain | fouls; limited from 1892/94 | limited 1892/94 | H |
| Goalmouth | Keeper's ball | Throw to the side; Kick long | keeper distribution tree | possession shift | long kicks give the ball away | 1888; changes 1912 | H |
| Goalmouth | Corners and throws | Half-backs take them; Best kicker | taker choice | none | one forward fewer in the box | 1888 | H Shearman |
| Day | The toss | With the wind first; Against the wind first; Take the kick-off; Captain decides | choice of ends (wind, sun, slope) | conditional factors | wind turning; tiring late | 1888 | H law 1873, reports |
| Day | Effort | Easy; Usual; All out | reserve spend, fatigue | fatigue | injuries, the next match | 1888 | M |

Today's seven `TeamInstruction` values fold into this catalogue (section 14).

## 5. The tactic sheet (shape of the screen)
One sheet, period look: shape, the four groups as notched selects, place notes, and a footer with the captain's
comment, **Fit** and **Complexity** in stars, and Save, Save as, Load, Export, Ledger. Familiarity of the whole
sheet is shown in words ("the men are learning it"). The captain's comment names risks ("combined marking would be a
gamble with a new man in at back").

## 6. The captain's book (situations)
History has no touchline coaching in 1888: the captain carries out the orders agreed before the match (C3, C12).
- **Three tactics**: Plan, Chasing, Holding, chosen from the library.
- **Triggers** the captain acts on at the next dead ball: score and minute (behind after 60', two ahead after 70',
  level at the break); conditions (against the wind, heavy or frozen ground); men (a man hurt or off, their danger
  man unmarked).
- **Adherence** depends on the armband captain's leadership and football IQ: a weak captain acts late or misreads
  the trigger. The armband matters on every engine.
- **Era gating** (`benchOrders`): in 1888 shape and passing change only at the break; from 1894 orders reach the
  captain at any dead ball; from 1934 the touchline voice.
- Replaces the single `StandingOrder`. The secretary sets the book, the captain carries it out, the committee may
  grumble (C12). The AI captain's late-game logic becomes the same data-driven book.
- Built in TAC-05: `data.CaptainsBook` on the team sheet (chasing/holding library ids, up to 6 `BookTrigger`s); an old
  standing order is read as a book of one half-time trigger and migrates when the book is first written
  (`TeamSheet.editCaptainsBook`). An **empty book** is the captain's own reading (B-17 `Captain.order` on ECS, the AI
  interval word on the instant result): every default match is bit for bit as before. Adherence
  (`match.ecs.ai.CaptainBook`, placeholders): the armband man while on the field, else the best leader left; a
  situation in play is misread by low football sense, acted on after a delay and with a chance per dead ball by
  leadership; a half-time situation is carried out at the break surely. ECS: triggers fire at dead balls / the break as
  logged orders (`MatchCommand.Kind.TACTIC` switches the book slot, applied by the era bench rule like a shape);
  steps become their in-match order. Instant: read once at the interval (`CaptainsBooks.atInterval`): chasing = "Go at
  them", holding = "Keep it tight", a plan or step recompiles the second half's tactic, a hurt-man line sets the call.
  UI: `CaptainsBookPanel` on the tactic sheet and the hub's orders card. Not yet: "danger man unmarked", AI clubs
  writing books of their own (TAC-11/12), the ledger counting book plans.

## 7. Familiarity (the club knows the system)
- Per club, a value 0-100 for each shape, each passing game and each defensive system; the smaller settings share one
  "detail" bar. Minutes played count: league matches, friendlies and practice matches, and a "practice the
  combination" training session (C15).
- Growth levels off early: about **5-6 matches to "knows it"**, **12-15 to "second nature"** (C7).
- Decay when unused: half-life about **10 weeks**.
- **Complexity** slows learning: each place note and each non-default setting costs a little. A simple plan learns fast.
- **Changing tactic mid-match is free, but the new tactic plays at its own familiarity** (C8). A side that always
  switches never gets fluent.

## 8. Cohesion (these men know each other)
- A matrix of **shared minutes per pair of men**, weighted by neighbours on the field: wing pairs, back pairs,
  half-back line, inside-centre.
- A bonus for **shared success** (goals made together, wins).
- Line cohesion is the mean over the pairs in the line, shown in words.
- An **out-of-position penalty** when a man is moved from his proper place (the 1889 complaint). New signings start at
  zero with everyone. Slow decay when a pair is apart.
- Save size is checked (pairs are sparse; prune low values).

## 9. Effects
Execution plus variance (C5), total capped at about **plus or minus 6% team strength** (C6, placeholder), never
above ability: high values mostly cut variance and lift execution a little.

| Low familiarity or cohesion | ECS | Instant |
|---|---|---|
| Execution | more perception noise, later reactions on passes between low-cohesion pairs; combination suffers most | attack and defence multipliers down to the cap |
| Predictability | occasional "the men lost their places" spells: shape drift, duty mix-ups | higher variance of goal expectation |
| Combined marking | duty swaps fail, a man left unmarked | defence down, scaled by back and half-back cohesion |
| Offside play | line-timing noise, "play up" caught more often | more variance on goals against |

Calibration (placeholder, later): settled 1888-89 sides against high-turnover sides; players used per season against
points.

## 10. Library, files and presets
- **Library** per career, in the save: named tactics with date made and a familiarity snapshot (C9).
- Book slots Plan, Chasing, Holding are chosen from the library.
- **`*.tactic.json`** export and import with era checks: anachronistic options are refused or flagged.
- **Sourced presets** (data, `tactics/presets.json`): "The Preston passing game", "Olympic long passing and rushes",
  "Old dribbling game", "Sheffield passing on", "One-back offside trap (risky)". Each cites its source.
- Catalogue and presets live in the data pack, so mods can extend them (`docs/MODDING.md`).

## 11. Statistics: the ledger
- **Per club, per tactic**: matches, minutes in force, W/D/L, goals for and against per 90, by half, ground and weather,
  home and away, against each opposing shape and passing game; on ECS also shots, passes found, corners, offsides,
  fouls, and the familiarity and cohesion at the time (C10).
- Built from data the save already keeps (both frozen sheets, every order with its tick). New: a tactic id and hash on
  the frozen sheet and a small per-club aggregate that survives save pruning.
- **Papers column**: a league view worded as a period column ("which systems are winning this season").
- **Nightly sweep** (developer, Jenkins): plays every option against every option over N seasons and raises a
  **dominant-strategy alarm** when a win rate leaves the luck band.

## 12. AI clubs
- A **sourced identity** per club (data): e.g. Preston, combination; unknown clubs get one from their eleven's strengths
  (C11).
- Same library, book, familiarity and cohesion as the player (D31); changing tactic or eleven costs the same.
- **Adapts slowly**: an AI secretary changes identity only after a poor run; a new captain may bring his own game.
- **Counters** against the player: reads the opponent's usual shape and passing game (scout data), picks from the counter
  table and edits its book.

## 13. One catalogue, every engine
Catalogue -> compiler (tactic x familiarity x cohesion x captain adherence x era gate x conditions) -> **`TacticEffect`**
-> engine (C14).
- **ECS (default)**: per-phase knobs in `brains.json` (different per phase at last), utility multipliers, marking
  weight and duties, line height, chasers, loft and pass factors, allowed planned moves, set-piece trees, noise from
  familiarity and cohesion, book triggers as logged commands (replay-safe). Built in TAC-03: the adapter turns the
  compiled tactic into `match.ecs.ai.TacticKnobs` (one entry per in-match order: an order takes over its setting's
  step), carried on `TeamTacticsComponent` and hashed when not neutral; `brains.json` profiles may be keyed by a
  passing step (`longShort`, `longRushes`); the one-back 1-3-6 is a shape step (never an AI committee's pick); the toss
  setting decides the captain's call on both engines. The default tactic stays bit for bit (no engine version bump).
  Effects per step: `TacticEcsEffectTest`. Not yet: allowed planned moves (no step names any).
- **Familiarity and cohesion (TAC-08, `ecs-0.42`)**: `engine.team.Understanding` reads both at kick-off for every club
  (a club's first match seeds its identity tactic and first eleven at the neutral point 60/60, so a new game plays as
  before) into a `SideUnderstanding` frozen on the match (`Match.understanding`, replay-safe). Instant: attack/defence
  at most -6% / +2% and a wider or narrower form range (`options.json` `understanding`); combined marking hangs on the
  backs' and half-backs' cohesion, combination passing on the forwards'. ECS (`TeamUnderstanding`): pass noise by the
  pair's cohesion, confusion spells by the familiarity of the tactic in force (each bench order at its own, C8; the best
  leader protects), combined-marking duties and the offside line by the backs' cohesion (`AiParams`/`ActionParams`
  `understanding*`, ticks.json tuning). Report: `MatchWhy` lost_places / want_understanding / new_backs / settled.
  Tests: `TacticUnderstandingTest`, `TacticUnderstandingEffectTest` (slow); calibration advisory in the contract test.
- **Later-era steps (ERA-25, `ecs-0.46`)**: knob `thirdBack` (centre-half in the back line on the full backs' depth,
  takes the centre forward first, full backs 1.8x wider onto the wingers: `brains.json` `markingThirdBack`); shape
  `W_M` (the 2-3-5's men, insides and wing halves dropped, plus `thirdBack`; not an in-match order, and a sheet offers
  it only from 1926-27 via `TacticEra.shapesOffered`; an era-denied shape plays the 2-3-5 on ECS too); knob
  `freeKickSpecialist` (best free kicker takes every free kick, direct shot from 32 m, not 25). Effects:
  `Era25TacticEffectTest`. No step is `needsEngine` any more.
- **Instant (Classic mode and fallback)**: attack/defence multipliers per setting, conditional factors (wind, mud), a
  variance term, half-specific factors, counters against the opponent's settings.
- **Other legacy modes**: the same multipliers through `TeamStrength`.
- Every option has a test: its stated effect must show in the engine's stats (for example "Lofted into the goalmouth"
  raises lofted passes and goalmouth headers on ECS). The antidote to "the sliders do nothing".

## 14. Mapping today's seven instructions
| `TeamInstruction` | Catalogue setting |
|---|---|
| BACKS_UP | Backs: Play up for offside |
| STAY_HOME | Backs: Stay home |
| LONG_KICKS | Passing game: Long passing and rushes |
| MAN_FOR_MAN | Defensive system: Combined |
| WINGS | Wing play: To the wings |
| KEEP_TIGHT | Wing play: Through the centre |
| PRESS | Closing down: Go to the man |

Saved orders keep working through an ordinal map; the save version bumps in TAC-01.

## 15. Era gate timeline
| Date | Change | Unlocks or locks |
|---|---|---|
| 1891 | penalty, nets, referee on the field | penalty taker; disputed-goal appeals end |
| 1892/94 | keeper protected | "Rush the keeper" limited to when he holds the ball |
| 1894 | `benchOrders` = 1 | orders through the captain at any dead ball |
| 1903 | direct free kicks | free-kick routines |
| 1907 | no offside in own half | "Play up" stronger |
| 1912 | keeper handles only in the area | keeper settings change |
| 1925 | offside needs two men | third back or stopper; WM from about 1926 (ERA-25: both playable, `ecs-0.46`) |
| 1934 / 1965 | touchline voice / substitutes | `benchOrders` 2; substitution plans |

Modern roles and duties remain only as a labelled anachronism setting, off at New Game (VISION, Never list).

## 16. Cards
| Card | What | Size | Depends |
|---|---|---|---|
| TAC-00 | this page, VISION pillar 4, D59 | S | none |
| TAC-01 | Tactic model, `tactics/options.json`, validate spec, ordinal map from the 7 instructions, save version bump | M | 00 |
| TAC-02 | Compiler to `TacticEffect`; instant-engine mapping; a test per option | M | 01 |
| TAC-03 | ECS mapping: per-phase knobs, new passing games, defensive systems, half-back settings, rush the keeper, hustle; engine version and recalibration | L | 02 |
| TAC-04 | Tactic sheet UI (period look, notched selects, words and stars, captain's comment); match hub and watch dock use the catalogue | M | 01 |
| TAC-05 | Captain's book: 3 slots plus triggers; armband captain decides adherence; replaces `StandingOrder`; both engines | M | 02, 03 |
| TAC-06 | Familiarity: per-club bars, growth, decay, practice session, complexity | M | 01 |
| TAC-07 | Cohesion: shared-minutes pair matrix, line cohesion, position penalty; save size check | M | 06 |
| TAC-08 | Familiarity and cohesion effects on both engines (capped) plus calibration on 1888-89 settled-side data | M | 03, 07 |
| TAC-09 | Library: save, load, `*.tactic.json` with era checks; sourced presets | S | 01 |
| TAC-10 | Ledger: per-club aggregates, screen, league column | M | 01 |
| TAC-11 | AI identity data, slow adaptation, counters | M | 02, 06 |
| TAC-12 | Nightly tactic-matrix sweep, dominant-strategy alarm | S | 03 |
| TAC-13 | Era gates (1892/94 keeper, 1894 bench, 1907 offside, 1925 third back) plus the anachronism setting | S | 01 |

Timing (C16): everything starts now; the D57 lever freeze is pulled forward. Wave order: TAC-00, TAC-01/02 and
TAC-07, then 03-06 and 08-13.

## 17. Sources
Primary: M. Shearman, *Athletics and Football* (Badminton Library, 1887/88), Association chapter; C.W. Alcock,
*Football: The Association Game* (1890; text read: the 1906 revised edition, flagged) with W.N. Cobbold on attack and
A.M. and P.M. Walters on defence; 1888-89 match reports (Liverpool Mercury, Liverpool Courier, Cricket and Football
Field, Athletic News). Secondary: Wilson, Stocks, Wood and Clarke, "The Evolution of Football Passing in
Nineteenth-Century Britain", *International Journal of the History of Sport* 42:3 (2025); J. Wilson, *Inverting the
Pyramid* (2008). In-repo: `docs/data/history/RECRUITMENT_1888-1900.md`, `docs/design/MATCH_ENGINE_V2.md`.
Shared-experience research in team sport supports a real but modest effect that levels off early and acts mostly on
execution; detailed references are kept private.

## 18. Open flags
- Alcock 1890 against the 1906 text.
- Wrexham 1877 or 1878 for the earliest 2-3-5 claim.
- Keeper protection 1892 or 1894.
- Sudell's blackboard (single source).
- No law found on touchline coaching; corner counts exist only in words.
- All numbers (cap, curves, half-life, thresholds) are placeholders pending calibration (D30).
