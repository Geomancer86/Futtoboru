# World divergence: how closely a career follows recorded history (DSN-world-divergence)

Status: **design only, nothing built.** It asks the producer five decisions (section 11). Checked against develop
`75df5436` (2026-12-02): `engine/random/RandomSource`, `system/DatabaseLoader`, `system/generators/`, the stream names
in `engine/**`, `gamedata/core/` and the staging proposals. Nothing was run.
Read with: [../VISION.md](../VISION.md) (pillars, Never), [../DATA_MODEL.md](../DATA_MODEL.md),
[STAGING_SCHEMA_PROPOSALS.md](STAGING_SCHEMA_PROPOSALS.md), [ERA_EVENTS_PROPOSAL.md](ERA_EVENTS_PROPOSAL.md),
ROADMAP D14, D17, D30, D39, D46. Where the options sit on screen is `SETTINGS_V2.md` (written in parallel); this page
owns what each option means, that page owns tabs, rows and layout. If the two disagree on a name, this page's keys win
and that page's placement wins.

## 1. The question and the short answer

A career starts on a date. Before that date the world is history. After it, something has to decide how much the
world still looks like the history books: who wins, who moves, who is appointed, who is voted out, who turns up.
Players want different things here: one wants pure simulation from a true start, one wants to meet the real men at
the real clubs for longer, one wants a world nobody has seen.

**Answer.** One career-level choice, made at New Game, with four named worlds. The default is the pillar itself:
**a sourced start, then simulation only.** The other three are labelled departures, off unless chosen:

| # | Name on screen | Start state | After the start | Label |
|---|---|---|---|---|
| A | **Real start, free world** (default) | sourced | simulation only | none |
| B | Guided by the record | sourced | simulation, with AI off-pitch choices leaning to what really happened | "Not pure simulation" |
| C | Real clubs, invented men | clubs, grounds, rules sourced; men generated | simulation only | "Invented men" |
| D | Invented world | generated from era parameters | simulation only | "Invented world" |

On the spectrum from most history to least: B, A, C, D. A sits second, on purpose: the default is not "as much
history as possible", it is "history up to the first day, and not one day more".

## 2. The tension with VISION, and how it is resolved

VISION pillar 2: "History is the start, never the script. Real tables, squads and fixtures begin the world and
calibrate the engine; they never decide, script or nudge a match you play (D17)." VISION Never: "No scripted history"
and "No anachronisms by default (options in Settings, labelled, off at New Game)".

Three ideas get mixed up when people say "follow history". They are separate, and only one is in tension.

| Class | What it is | Examples | Rule in every world |
|---|---|---|---|
| **I, inputs** | Facts the game does not simulate the cause of | who was born where and when; the laws and the bodies' rulings (`era/events.json`); wage and gate levels of a season (`contracts.json`, `economy.json`); the calendar rules (`season.json` `calendar`) | Follow the sourced data on its real date. This is pillar 1 (era truth), not scripting: an input is not an outcome. |
| **O, outcomes** | What the game's own systems produce | results, tables, champions, cup runs, signings, wages agreed, retained lists, appointments, re-election votes, gates, injuries, a club's money | **Never read from history after the start** (A, C, D). B may lean AI off-pitch choices only (section 5). No world ever reads a result. |
| **S, structure** | How football is organised | a league's size, a new division or competition, a cup's format | The **shape** follows the season pack (it is the era's calendar, pillar 1). **Who fills it** is an outcome (class O): sitting members, the simulated vote, the simulated table. |

**Resolution.** The default world A is exactly pillar 2 stated as a rule a lane can test:

1. On the start date the world is built from the start season's pack: sourced clubs, grounds, squads, ratings
   (D39), balances, officials, competition entrants, with each record's source and confidence (D14).
2. From that date, class O comes only from simulation. No code path reads a later season's squads, entrants,
   officials or results to decide anything. `history/ReferenceDataGuardTest` already enforces the results part.
3. Class I and the shape of class S keep arriving from the packs, because the era is the setting, not the story.

So A needs **no VISION change**. It only needs writing down, because today nothing says what a 1889-90 pack may and
may not do to a career that started in 1888 (section 6).

B is the real tension: leaning the world towards history is a soft form of "nudge". It is resolved the way VISION
already resolves anachronisms: it may exist **only as an option, labelled, off at New Game**, and with hard limits
(section 5) that keep the wording of pillar 2 true for the human: **no match is ever touched, and no decision the
player's club is a party to is ever touched.** That needs one sentence added to VISION's Never list and to D17
(decision DIV-D2). Until the producer says yes, B stays a design.

C and D do not conflict with pillar 2 at all (nothing is scripted). They conflict with pillar 1's "a source on every
record", so they are labelled as invented and their records never carry a source (section 4).

**Foreknowledge.** A different problem hides in A: a player who knows history knows which unknown lad becomes a great
player. The answers are (1) `Perception` already hides attributes behind what an observer has seen, for the player and
for AI judges alike; (2) a man's sourced rating is his quality as of that season, not his later fame; (3) the
"Newcomers" option (section 7) lets a player switch real newcomers off or re-draw their talent.

## 3. What each world fixes and what it generates

"Sourced" = from the packs, with the record's own confidence. "Generated" = made at New Game from the world seed and
era parameters. "Simulated" = produced day by day by the game's systems.

| Thing | A Real start, free world | B Guided by the record | C Real clubs, invented men | D Invented world |
|---|---|---|---|---|
| Countries, areas, places, languages | sourced | sourced | sourced | sourced (the map is real) |
| Laws, era events, wage/gate bands, calendar rules | sourced, on their dates | same | same | same (era truth holds in every world) |
| Competitions and their shape | sourced | sourced | sourced | generated from `worldgen.json` (a league of N, a cup of M) |
| Clubs, names, founding, grounds | sourced | sourced | sourced | generated (period name patterns on real places) |
| Start squads, positions, ratings | sourced; gaps filled as today | same | generated to the band's `squadSize` | generated |
| Start officials (secretary, trainer, committee) | sourced where known, else generated | same | generated | generated |
| Start balances and standing | sourced / band | same | band | generated from the band |
| Fixture list | generated schedule (D17) | same | same | same |
| Match results, tables, cups | simulated | simulated, **never biased** | simulated | simulated |
| AI signings, poaching, appointments | simulated | simulated with a lean (section 5) | simulated | simulated |
| Re-election, league membership | simulated | simulated with a lean when the player's club is not involved | simulated | simulated |
| Newcomers after the start | per "Newcomers" option; default real men where recorded, generated otherwise | same | generated only | generated only |
| History screens before the start | real (`history/`) | real | real | none ("This world has no record before today") |
| Drift rating (section 8) | yes | yes | clubs only | none |

Notes.
- C is the cheap cousin of D and useful on its own: it is the honest mode for a season whose squads are mostly
  `named` (STAGING_SCHEMA_PROPOSALS §7: 350 of 673 staged squads have fewer than 11 men). It uses the same completion
  code, applied to the whole squad.
- In C and D the player's own secretary is created as today. No real person appears as a player or official; real
  people may still be named in pre-start history texts in C.
- A, B and C share every rule after the start. Only B adds anything to the running game.

## 4. Sourced data and generated data: how they coexist

Generation is not new. The game already generates at four levels; C and D add two more. Each level has one owner
class and one family of random streams.

| Level | What is generated | Today | Owner | Stream (all under the game's root `RandomSource`) |
|---|---|---|---|---|
| G0 | Attributes of a sourced man (from his tier, D39) | yes | `PlayerAttributeGenerator`, `RatingProfile` | `fork("database").fork("player:<id>")`, `fork("rating")` |
| G1 | Unknown facts of a sourced man (birth year, position, languages) | yes | `DatabaseLoader`, `PositionAssigner`, `LanguageGenerator` | `fork("born:<id>")`, `fork("lang:<dataId>")` |
| G2 | Men who fill a gap (a short squad, a `named` squad) | partly (1 May rollover, §7 proposal) | `PlayerGenerator`, `ContractManager` | `fork("contracts:local:<club>")` and children `name`, `attributes`, `profession` |
| G3 | Candidates and newcomers in the pools | yes | `CandidatePools` | `fork("recruit:pool:<region>:<season>")`, `fork("recruit:cand:<n>")` |
| G4 | Whole squads and officials of sourced clubs (world C) | no | new `WorldGenerator.squads` | `fork("worldgen").fork("squad:<club>")`, `fork("worldgen").fork("staff:<club>")` |
| G5 | Clubs, grounds, competitions (world D) | no | new `WorldGenerator.clubs` | `fork("worldgen").fork("club:<n>")`, `fork("worldgen").fork("ground:<n>")`, `fork("worldgen").fork("league")` |

Rules that keep the two kinds apart.

1. **Packs hold only sourced or declared-placeholder records.** A generated man or club is never written into
   `gamedata/`; `validate.py` and `ids.json` are untouched by generation.
2. **A generated record says so.** `Person` and `Club` get an optional `origin` field: `sourced` (absent = sourced),
   `filled` (G2: generated to complete sourced data) or `invented` (G3-G5). It is not a confidence level: confidence
   grades how well a real fact is known; an invented man has no fact to grade. A generated record never has
   `sources`. A man's page shows "Invented for this career" where a sourced man shows his sources.
3. **Era parameters are data with sources.** What the generators draw from already exists per season: `names.json`,
   `areas.json` weights, `language_rates.json`, `nationality_modifiers.json`, `region_modifiers.json`,
   `contracts.json` (squad sizes, wage bands), `economy.json`, `recruitment/origins.json`, `origin_clubs.json` and
   `pools.json` (name patterns for local clubs). D needs one more file, `seasons/<id>/worldgen.json`: number of league
   clubs, number and spread of other clubs by area, share of each club `origin` (church, works, cricket...), founding
   year spread, ground capacity bands, tier spread of a league squad. Each value has `confidence` and `sources`
   (`estimate` or `placeholder` allowed, D30 A3). So a D world of 1888 is poor, northern and semi-professional because
   the parameters say so, not because the generator was written that way.
4. **Places are real even in D.** Generated clubs sit in real towns (the `place` kind, STAGING §2) and take period
   names from patterns: "{place} Rovers", "{place} St. {saint}'s", "{works} Works". A generated name that equals a
   sourced club's name or alias in that country is re-drawn, so an invented world never looks like a wrong copy of
   the real one. No modern badge, kit or name style (VISION Never, D26).
5. **Ids.** Sourced records keep their `ids.json` numbers. Generated men already take runtime ids from the game's
   `IdAllocator` (1 000 000+). Generated clubs, grounds and competitions do the same and have no `dataId`.
6. **Saves carry invented records in full.** A sourced club is saved as its data id and re-linked on load; an
   invented club has no data to re-link to, so the save holds its identity (name, town, founded, ground). The world
   is **not** regenerated from the seed on load: a later generator version would then change an old career. This is
   new optional save content; if `SaveCodec` cannot take it as optional fields it is a `SAVE_VERSION` step
   (BOOK3PRO's call, loader owner).
7. **Beyond the researched seasons.** A career that runs past the last installed pack already works by the existing
   rule "a later season without the file uses the latest earlier one" (calendar, contracts, economy). From that
   season on, newcomers are G3 only and no new era events arrive. The game says so once, in the rollover letter:
   "No researched season follows. The rules and money of {season} stay in force." The career row reads "past the
   record" (section 7). This is the same honesty rule as the placeholder register (PH-01).

### Seeds and determinism

- One game, one root seed, as today (`SaveGame.seed`; same seed and same choices = same game). The world choice is
  part of "same choices": it is saved in the career descriptor (section 7) and printed in the log header beside the
  seed, so a bug report reproduces.
- All new generation lives under `fork("worldgen")`, a sibling of `fork("database")`. Fork names carry what makes the
  draw unique (club index, slot), so adding a club to the parameters does not move another club's men.
- **Worlds A and B must build the same start world as today** for a given seed: the new code takes no draw from
  `fork("database")`. Every seeded golden stays valid, and every seeded test keeps running in world A.
- B adds **no random stream and takes no extra draw.** It changes the weights of a choice that an existing stream
  already makes (section 5). With pull 0, B is bit-identical to A; that is the regression test for the whole feature.
- A typed **world seed** (New Game) is the root seed. Two players who type the same seed, pick the same world and
  the same club get the same first day. Sharing a D world is sharing its seed and the game version: the career
  descriptor stores `worldGen` (the generator's version number), and the New Game screen warns when a typed seed came
  from another version.

## 5. Guided by the record (world B): a lean, never rails

**Why this is not pure simulation (the note the player reads):** "In this world, other clubs lean towards what the
record says they did: whom they signed, whom they appointed, how ambitious they were. Nothing is certain and no
match is touched, but the world is no longer the simulation alone. Your own club is never guided."

### What a hint is
A hint is one sourced statement about a class O fact after the start: "this man was at that club in that season",
"this man was that club's secretary from then", "this club was a leading side that season", "this club was voted in
that year". Hints live in one generated file per season, `seasons/<id>/guide.json`, kind-less (no `ids.json`
numbers), each row `{type, person?, club, from?, season, confidence, sources}`:

| `type` | Derived from | Used by |
|---|---|---|
| `move` | a man in club X's squad in season N and club Y's in N+1 (`squads.json` of both) | AI signing and poaching targets |
| `stay` | a man in the same club's squad in N and N+1 | AI retained list |
| `appointment` | `officials.json` rows (STAGING §3) | AI committee's choice of secretary and trainer |
| `standing` | the club's band in the real final table of season N (`leading`, `middling`, `small`) | AI committee ambition: wage offers inside the band, squad size |
| `membership` | the edition's participants in N+1 against N | AI clubs' votes at the annual meeting |

`python tools/data/derive_guide.py` writes the file from the packs and the reference results, copying each row's
sources and taking the **lower** confidence of the records it came from. Game code reads `guide.json` only, never
`results.json` or a later `squads.json`. `ReferenceDataGuardTest` gets one allowed reader, a new package
`engine/guide/`, and a second assertion: nothing under `engine/simulation`, `engine/team`, `engine/cup`,
`engine/temporal` or `match/` may import it.

### How the lean is applied
Every guided choice is one the simulation already makes by weighting options: an AI club picks among candidates, a
committee picks among applicants, a member club casts a vote. Let `w` be the simulation's own weight of an option.

```
w' = w * (1 + K * pull * c * live)
```
- `pull`: the player's setting, 0 to 1. Light 0.25, Medium 0.5 (the preset's default), Strong 1.0.
- `K`: one number in `guide/rules.json` (`placeholder`, start value 4). Strong on a verified hint multiplies an
  option's weight by 5 at most. No setting makes an outcome certain.
- `c`: the hint's confidence: `verified` 1, `unverified` 0.6, `estimate` 0.3, `placeholder` 0 (a placeholder never
  steers the world: D14 discipline applied to behaviour, not only to display).
- `live`: 1 while the hint's preconditions hold in this save, else 0 for good (it has **lapsed**): the man is alive,
  not retired, still where the hint expects him; the club exists and is in the standing the hint assumes.

### The limits (each one is a test)
1. **A hint is a preference, not an event.** Guided code changes weights. It never writes state: it cannot move a
   man, set a balance, appoint anyone or record a result. If the simulation's rules give an option weight 0 (no
   money, registration rule, the man refuses), the hint cannot raise it.
2. **No match, ever.** Streams never read by `engine/guide/`: `match:*`, `minutes:*`, `injuries:*`, `gate:*`,
   `weather:*`, `teamsheet:*`, `form:*`, `training-*`, `fans:*`, `cup-draw:*`, `draw:*`, `venue:*`,
   `replay-decider:*`. This covers AI against AI too: pillar 3 holds in every world.
3. **Never the player's club.** `pull` is treated as 0 in any choice where the player's club is buyer, seller,
   employer, applicant, candidate for re-election or the object of a vote. If the player's club is up for
   re-election, the whole vote runs unguided.
4. **The man's own answer is his own.** `recruit:wants:<man>` (what a man asks and accepts) is not guided; only
   which man an AI club goes for is.
5. **Hooks, and no others** (existing choices, existing streams): `recruit:ai-sign:<club>:<day>` (target choice),
   `recruit:poach:ai:*` (target choice), the AI side of the retained list (`contracts:committee:*`),
   `staff-appointment:*` and `trn:applicants:<club>:<day>` (choice among applicants), `reelection:vote:*` and
   `reelection:apply:*` (AI votes and applications), and the AI committee's ambition inputs. A new hook needs a line
   in this list first.
6. **One-way valve.** In a B career, Settings shows "Let the world go": pull becomes 0 for the rest of the career.
   It cannot be raised again, and A, C and D careers can never turn guidance on (a world cannot be steered back to a
   history it has left).

### Why it fades by itself
The lean needs no decay timer. Each season more hints lapse, because the world they describe is gone: the man moved
elsewhere, the club went down, the secretary was dismissed. In the first season after the start nearly every hint is
live; a few seasons on, mostly the `standing` hints are, and they only say "this committee is ambitious". A player
who joins a club and changes its fate lapses the hints around that club first. The guided world stays near history
where the player is not looking, and goes its own way where the player acts. That is the intended feel.

## 6. How divergence accumulates, and what a season pack may do to a running career

A pack serves two readers. A career that **starts** in its season uses all of it as the start state. A career
**already running** when its season arrives uses only what is not an outcome.

| Pack content | Career starting that season | Running career, A and C | Running career, B | D |
|---|---|---|---|---|
| `era/events.json`, `baseline.json` | applied | applied on their dates | same | same |
| `season.json` `calendar` | used | used | used | used |
| `contracts.json`, `economy.json` bands | used | used | used | used |
| `season.json` editions: **shape** (places, rounds, promotion and election rules) | used | used | used | from `worldgen.json` |
| `season.json` editions: **participants** | start list | **ignored**: members are those the save has, after its own votes and tables | `membership` hints | ignored |
| `squads.json` players, positions, ratings | start squads | **ignored** for men already in the world; a man first seen in this season enters his region's pool as a newcomer ("Newcomers" option) | `move`/`stay` hints + newcomers | ignored |
| `squads.json` ground, balance | start state | ignored (the save's club has its own) | ignored | ignored |
| `officials.json` | seeds staff | ignored | `appointment` hints | ignored |
| `results.json` | history before the start | never read | `standing` hints via `derive_guide.py` only | never read |
| `clubs.json`, `grounds.json` records new this season | part of the start world | the club becomes active (a non-league club with a generated G4 squad) on its founding date | same | ignored |
| `text/` history | shown | shown for seasons before the career's start only | same | pre-start texts hidden |

Three consequences worth stating.
- **A pack never rewrites a save.** It applies only to seasons the save has not started. Installing 1889-90 into a
  career standing in March 1890 changes nothing: that season is under way. The next pack first matters at the next
  rollover.
- **Structure meets a diverged membership.** If the pack says the League has 14 places in 1891-92 and the save's
  League has 12 members, the two extra places are filled the way the era filled them: the annual meeting elects
  among the applicants (`ReElectionManager`), drawn from the save's own strongest non-league clubs. The pack gives
  the number of chairs; the simulation decides who sits.
- **A club whose founding was itself an outcome** (a split, a merger, a move after a rent dispute) is the hard
  case. v1 rule: it still appears on its date, as a new non-league club, with a note in `clubs.json`
  (`foundingDependsOn`, free text for now). A proper conditional founding is post-1.0.

How the drift builds, in order of appearance: (1) match day one: results differ; (2) the first table and cup:
different champions, different gates and money; (3) the first 1 May: different retained lists, free agents and
signings, and the first re-election vote; (4) from season 2: different members, secretaries and wage levels, so the
real season's squads no longer describe anybody's club; (5) from about season 4: newcomers have careers the record
never had. Nothing pulls the world back in A. It stays **plausible** because the era data bounds it (wage bands,
registration rules, pool sizes, the laws), not because history is behind it. Whether a free world stays plausible
over four seasons (one club does not win everything, wages do not run away) is a measurement, not a belief: lane
DIV-00 in section 10.

## 7. The options

All of these are **career options**: chosen on the New Game "World" step, saved with the career, shown read-only in
Settings afterwards (except the one-way valve). They are not preferences, so they are not in the prefs file. The
save gets one optional object, `SaveGame.world`: `{mode, pull, newcomers, rulesCalendar, worldGen, pastRecord}`.
A save without it is world A with real newcomers (today's behaviour), so no migration is needed.

| # | Option (screen) | Control | Values, **default** | One-line help | Label shown | Phase |
|---|---|---|---|---|---|---|
| 1 | **The world** (New Game, World step) | four cards, one selected | **Real start, free world** · Guided by the record · Real clubs, invented men · Invented world | "The real clubs and men of {season} on the first day. After that, nothing is taken from the history books." (one per card, section 9) | none · "Not pure simulation" · "Invented men" · "Invented world" | A now; C P1; B P2; D P3 |
| 2 | **Pull of the record** (only with Guided) | segmented, 3 | Light · **Medium** · Strong | "How strongly other clubs lean towards what they really did. Never certain; never your club; never a match." | "Not pure simulation" | P2 |
| 3 | **Newcomers** (A and B only) | segmented, 3 | **Real men where recorded** · Real names, talent re-drawn · Invented men only | "Who turns up in later seasons: the men the record names, or strangers." | none · none · "Invented men" | P1 (value 2: P2) |
| 4 | **World seed** (all) | text field + "New seed" button | **empty = a fresh seed** | "The same seed, world and club give the same first day. Share it to share a world." | none | Dec |
| 5 | **League clubs**, **Other clubs** (only with Invented world) | two steppers | **from the era** (12 and the era's count) | "How large the invented world is. The era's own size is the default." | "Invented world" | P3 |
| 6 | **Rules calendar** (all) | segmented, 2 | **As history** · Keep the rules of the start season | "Whether law changes arrive in their real year." | none · "Anachronism" | P3 |
| 7 | **Let the world go** (Settings, Gameplay, "This career"; B only) | button with confirm | n/a | "Stops the lean towards the record for the rest of this career. This cannot be undone." | n/a | P2 |
| 8 | **This career** (Settings, Gameplay; read-only rows) | text rows | world, pull, newcomers, seed (with Copy), "past the record" when true | "Chosen when the career began." | the world's label | Dec (world + seed) |

Rules for the screens.
- The default card is pre-selected and listed first. A player who presses Next without reading gets the pillar.
  This is VISION's "off at New Game" for every departure.
- A card whose world is not built yet is **not shown** (no greyed "coming soon" card: INV-01, no dead ends).
- A departure's label is a small badge on the card, on the overview step, on the load list row of that save, and on
  the "This career" row. Three badges exist: **Not pure simulation** (B), **Invented** (C, D, invented newcomers),
  **Anachronism** (option 6 off-default; the same badge the other anachronism options use, see `SETTINGS_V2.md`).
- Options 2, 3 and 5 appear under the cards only when their world is selected (no disabled rows).
- The overview step prints one sentence for the choice, e.g. "Real start, free world: the clubs and men of 1888-89,
  then simulation only." It is the same sentence the load list shows as a tooltip.

### Rating surfaces (D46: a word in strong type plus 1-5 stars; figures behind "Show figures")

| Surface | Where | What it rates | Words, 5 to 1 stars | Figures behind "Show figures" |
|---|---|---|---|---|
| **Research depth** of a start season | New Game, beside the season; on card A/B | How well sourced the start state is: the share of squad places, positions, ratings and officials that are `verified` / `unverified` / `placeholder` (D14 made visible) | Thoroughly sourced · Well sourced · Partly sourced · Thinly sourced · Mostly placeholder | counts per confidence, e.g. "340 of 548 places sourced" |
| **Drift from the record** of a career | season page (AN-01), "This career" row, the secretary's book (PT-D02) | How far the world now is from recorded history, at each rollover (section 8) | Close to the record · Familiar · Drifting · Far from the record · A world of its own | the four overlap shares |
| **Record known** (the stars' spread) | same place | D46: the spread of the stars follows how well the thing is known. Here: how much reference data exists for that season | full stars = table, squads and officials all recorded; hollow range = partly; no stars, "not recorded" = past the record | which of the three exist |
| **Guide strength** (B only) | "This career" row | How much of the guide is still live | Strong · Firm · Fading · Faint · Gone | live hints / all hints |

Research depth is honest marketing for the data: a thin season says so before the player commits. It also gives the
content track (D42) a number that moves when a research batch is promoted.

## 8. The drift rating

Computed once per rollover by a class in `history/` (the package allowed to read reference data), stored as a small
record per season in the save, **display only**: no engine code reads it (a guard assertion). Four shares, each 0-1,
where the reference exists for that season; the rating is their mean over those that exist:

1. **Members:** league members in the save that were members in the record.
2. **Honours:** champion, cup winner, bottom club: each a match or not (the only result-shaped facts compared).
3. **Men:** squad men in the save who are at the club the record has them at.
4. **Officials:** secretaries and trainers at their recorded club.

Stars: 5 from 0.8, 4 from 0.6, 3 from 0.4, 2 from 0.2, else 1 (`placeholder` cuts). A, B: all four. C: members and
honours only (the men are invented). D: no rating; the row reads "Invented world". Past the last researched season
the row reads "not recorded" with no stars. In B the rating shows the player what the lean is buying; in A it is a
souvenir: "four seasons in, this is a world of its own".

## 9. Language-bundle keys (not implemented; all four bundles; names follow the existing `new_game_*` / `settings_*` style)

New Game, World step:
`new_game_world_title`, `new_game_world_intro`, `new_game_world_free`, `new_game_world_free_help`,
`new_game_world_guided`, `new_game_world_guided_help`, `new_game_world_guided_why`, `new_game_world_fresh`,
`new_game_world_fresh_help`, `new_game_world_invented`, `new_game_world_invented_help`,
`new_game_world_summary_free`, `new_game_world_summary_guided`, `new_game_world_summary_fresh`,
`new_game_world_summary_invented`, `new_game_world_default_mark`.
Pull: `new_game_pull`, `new_game_pull_help`, `new_game_pull_light`, `new_game_pull_medium`, `new_game_pull_strong`.
Newcomers: `new_game_newcomers`, `new_game_newcomers_help`, `new_game_newcomers_real`,
`new_game_newcomers_redrawn`, `new_game_newcomers_invented`.
Seed: `new_game_seed`, `new_game_seed_help`, `new_game_seed_new`, `new_game_seed_placeholder`,
`new_game_seed_bad`, `new_game_seed_other_version`.
Invented world size: `new_game_worldsize_league`, `new_game_worldsize_other`, `new_game_worldsize_help`,
`new_game_worldsize_era_default`.
Rules calendar: `new_game_rules_calendar`, `new_game_rules_calendar_help`, `new_game_rules_calendar_history`,
`new_game_rules_calendar_frozen`.
Badges: `world_badge_not_pure`, `world_badge_not_pure_tip`, `world_badge_invented`, `world_badge_invented_tip`,
`world_badge_anachronism` (shared with `SETTINGS_V2.md` if it already defines one; use that key then).
Settings, "This career": `settings_career_title`, `settings_career_help`, `settings_career_world`,
`settings_career_pull`, `settings_career_newcomers`, `settings_career_seed`, `settings_career_seed_copy`,
`settings_career_seed_copied`, `settings_career_past_record`, `settings_career_let_go`,
`settings_career_let_go_help`, `settings_career_let_go_title`, `settings_career_let_go_text`,
`settings_career_let_go_confirm`.
Research depth: `research_depth_title`, `research_depth_5` ... `research_depth_1`, `research_depth_figures`
(`{0} of {1} places sourced`), `research_depth_tip`.
Drift: `world_drift_title`, `world_drift_5` ... `world_drift_1`, `world_drift_invented`, `world_drift_not_recorded`,
`world_drift_members`, `world_drift_honours`, `world_drift_men`, `world_drift_officials`, `world_drift_tip`.
Guide strength: `guide_strength_title`, `guide_strength_5` ... `guide_strength_1`, `guide_strength_figures`.
Origin marks: `origin_invented` ("Invented for this career"), `origin_filled` ("Name not recorded; filled in"),
`origin_invented_club`, `history_none_invented` ("This world has no record before today").
Letters: `world_past_record_subject`, `world_past_record_body` (rollover, once), `world_club_founded_subject`,
`world_club_founded_body` (a pack's new club becomes active).
About 95 keys in all; the December slice (section 10) needs 14 of them.

## 10. Phased plan

Every phase keeps D14: a parameter or hint has `confidence` and `sources`; `placeholder` and `estimate` are allowed
(D30 A3) and listed in the placeholder register (PH-01); a placeholder hint has weight 0; an invented record has an
`origin` and never a source.

**December season (by 23 Dec): name the default, change no behaviour.** The season is full (SEASON_DEC_2026, D45
engine push), so only what is small, safe for goldens and useful at the 4 Dec and later sittings.
- **DIV-01** (one lane, under 90 min): optional `SaveGame.world` (absent = world A); the read-only "This career"
  rows (world, seed with Copy) in Settings; the one-sentence world summary on the New Game overview; seed and world
  in the log header. Tests: descriptor round-trip, an old save reads as A, headless layout of the two screens (D46-2).
- **DIV-02** (one lane, under 90 min): the **World seed** field on New Game (empty = `RandomSource.newSeed()`, so
  nothing seeded moves). Test: a typed seed reaches `SaveGame.seed`; two new games from one seed have the same day 1.
- **DIV-03** (optional, one lane): **Research depth** word + stars for the start season, from the confidence counts
  `GameData` already holds. Pure display. Only 1888-89 exists, so it is one rating; it earns its place when the
  staging promotion lands.
- Not in December: any card but A (it would be a dead choice), any guide code, any generator change.

**P1, January to 1.0 (the four seasons).** Makes world A true across packs, and adds the cheap departure.
- **DIV-00** drift and plausibility probe: a soak job on Jenkins (never a local gate) that plays N seeds through the
  four seasons in world A and prints the drift shares and plausibility bands (titles per club, wage levels, squad
  sizes). Advisory, like calibration; it answers "does the free world stay believable?".
- **DIV-04** the pack contract of section 6 in `GameData` / the rollover: a running career ignores participants,
  squads, balances and officials of a later pack; test with the 1889-90 pack once promoted. This is the lane that
  makes pillar 2 a tested rule rather than a habit. It belongs with Phase 5 wiring.
- **DIV-05** drift rating (section 8) on the season page; needs reference data for the season (staged).
- **DIV-06** Newcomers option, values "real" and "invented" (the pools already list real men with `from`..`until`).
- **DIV-07** world C: `WorldGenerator.squads` on the `named`-squad completion of STAGING §7, `origin` on `Person`,
  the card and badge. Needs §7 accepted.

**P2, post-1.0 (1.x).** World B, only after decision DIV-D2.
- `derive_guide.py` + `guide.json` + validator rules; `engine/guide/` with the weight formula; the six hooks, one
  lane per hook, each with its "pull 0 is bit-identical" test and its "player's club is never guided" test; the
  guard assertions; "Let the world go"; guide strength rating; "Real names, talent re-drawn" newcomers.

**P3, post-1.0 (later 1.x).** World D and the long career.
- `worldgen.json` per researched season; `WorldGenerator.clubs` (needs the `place` kind, STAGING §2); invented
  clubs, grounds and competitions in saves; world size options; the "past the record" letter and row; rules
  calendar option; conditional club foundings; generated worlds for countries with thin research (a D43 pack could
  ship a D-only country before its squads are researched, honestly labelled).

Order of value: DIV-04 matters most (it protects the pillar the moment a second season pack exists); DIV-01/02 are
cheap and make every bug report reproducible; B and D are the big, optional builds.

## 11. Decisions asked of the producer

| # | Question | Recommended |
|---|---|---|
| DIV-D1 | Is "Real start, free world" as defined in sections 2 and 6 (inputs and structure follow the packs; outcomes never do) the meaning of pillar 2? | Yes. No VISION change; add a pointer to this page. |
| DIV-D2 | May "Guided by the record" exist at all? It needs VISION's Never ("No scripted history") and D17 to say: "except as a labelled option, off at New Game, that leans AI off-pitch choices and never touches a match or the player's club". | **ANSWERED (producer, 2026-12-02, ROADMAP D48): Yes** — allowed as a labelled option, off at New Game, post-1.0, with the six limits of section 5 as written. The VISION "Never" is amended to carry this exception. |
| DIV-D3 | Default for newcomers in world A: real men where recorded, or invented only? | Real men where recorded (a birth is an input, a career is not), with the option to switch. |
| DIV-D4 | The December slice: DIV-01 and DIV-02 now, DIV-03 if a lane is free? | Yes; they change no behaviour and no golden. |
| DIV-D5 | Invented records in saves: optional fields or a `SAVE_VERSION` step? (BOOK3PRO owns the loader.) | Decide when DIV-07 is claimed; this page only requires "in full, never regenerated". |

## 12. Risks and open points

- **Guided could be read as "the real mode".** The card order, the default and the "Not pure simulation" badge exist
  to prevent that. If playtesters pick B because A feels wrong, the fix is in A's simulation, not in more pull.
- **Hint quality.** `move` hints come from consecutive squads; where squads are `named` or `placeholder` they are
  thin or wrong. The confidence weight handles it, but a season with poor squads gives a weak guide; the guide
  strength rating will show that.
- **Structure against membership** (section 6) is specified for league size only. Promotion and relegation between
  divisions (1892 on, test matches) and competitions that did not exist at the start need their own rules when those
  packs are designed.
- **Foreknowledge** is reduced, not removed, in A. Accepted: knowing the era is part of the fun, and Perception
  makes the player pay to confirm what he thinks he knows.
- **Drift numbers** (star cuts, `K`, pull presets) are placeholders until DIV-00 has run.
- **Era events with outcome-shaped causes** (a body rules because of what clubs did) stay inputs on their real date
  in every world. A conditional era event is out of scope here; note it in ERA_EVENTS_PROPOSAL.md if it is wanted.
