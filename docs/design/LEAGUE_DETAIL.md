# League detail: how much of the world each league level runs, per country (DSN-1965-DETAIL, D73)

Status: **design only, nothing built.** Written 2026-12-06 against develop `d572292e3` (D73); the code and data named
below were read, nothing was run. Read with: ROADMAP D72 (the four tiers) and D73 (the new vision goal, WORLD Q5),
[WORLD_1965.md](WORLD_1965.md) (§5.2 detail levels L0/L1/L2, the foreign manifest), [COMPETITIONS_V2.md](COMPETITIONS_V2.md)
(§2.1 pyramids, §3 simulation depth `full`/`quick`/`digest`), [WORLD_SETTINGS.md](WORLD_SETTINGS.md) (Historical,
Living History, Sandbox), [RESEARCH_PLAN_1965.md](RESEARCH_PLAN_1965.md) (§7 gates, Q2 the `AI` level),
[CONTINENTAL_CUPS.md](CONTINENTAL_CUPS.md) §5, [TRANSFERS_ABROAD.md](TRANSFERS_ABROAD.md) §9, [NATIONAL_SIDES.md](NATIONAL_SIDES.md),
[MANAGER_CAREER.md](MANAGER_CAREER.md), [ECONOMY_1965.md](ECONOMY_1965.md). This page does not repeat them.

Producer's direction (D73, verbatim): "The detail every league level runs, on each country, should be a parameter in
new game, probably later allow to change it during a running game; this would allow to pick for example primera full
ai/full detail and second division as ai only/low detail; investigate how this is done in CM/FM; eventually the player
should mix and match leagues, countries, levels, details and rules and make their own history if they want to;
gameplay needs to accommodate that always as game vision and goals."

So this is a **vision goal, not a feature**: every system built from now on must work at every detail level, and the
D72 tiers stop being the world's shape and become its **default preset**.

## 1. How Championship Manager and Football Manager do it (research)

Sources are SEGA's support pages, the SI manual and fan sites; menu names change between versions. Marked
*(unverified)* where only a forum post or search summary says it, or the page refused a direct fetch.

| Topic | CM / FM behaviour | Source |
|---|---|---|
| Three states per league | **Playable** (you can manage there, every active player loaded), **View-only** (fixtures and tables shown, squads not fully loaded, matches on the quick match engine), **not loaded** | SEGA FM24 and FM26 support articles; SI forum topic 104741 *(unverified)* |
| CM origins | CM3 (1999) let the league systems of 15 nations (MobyGames: 16 leagues) be selected and all run at once on a strong enough machine; CM 01/02's New Game asks which leagues run concurrently, Quick Start allows one; many leagues = long start load | Wikipedia CM3, MobyGames CM3; FOFC forum thread on CM 01/02 *(unverified)* |
| Active / View-only / Inactive | at game creation each league is Active, View-Only or Inactive; an Active league can be sped up by setting its competition detail to None, "never as speedy as a View-Only league" | SI forum topic 104741 *(unverified, version unclear)* |
| Detail level (match processing) | a separate dial from playable: which competitions' matches run in **full detail** (same depth as the player's matches, so player stats and records are faithful) and which use the **quick match engine**; several steps from "none" to "all competitive matches"; FM24 splits it into international and club competition detail; can be changed in game from the FM menu | fmscout `detail_level.htm`; SI manual FM2019 "Advanced Game Setup" *(both unverified: search summaries)* |
| Speed indicator | Advanced Setup shows 1-5 stars of estimated game speed for the chosen leagues, database and detail; community guides call it a rough guide | SI manual FM2019 *(unverified)*; sortitoutsi guides |
| Database size | Small / Medium / Large / Custom: how many people outside the playable leagues are loaded; a playable league loads all its people regardless; Custom adds people by nation ("players based in nation", "players from top division clubs"), so a non-playable nation can still show its big clubs' squads | passion4fm database-size guide (fetched); SI forum *(unverified)* |
| Scale | FM26: 750,000+ people, 58 playable nations, 156 playable leagues; all men's leagues on the smallest database still load 183,730 players; above ~125,000 players the game warns (seasons take longer) | passion4fm (fetched); fmscout FM26 all-playable-leagues (fetched) |
| Changing in a running game | FM24/FM26: **Add/Remove Leagues** from the FM menu during a save, including a view-only league to playable; not on console; older versions (FM21 guides) could not add a league to a save | SEGA FM24/FM26 support (search summary, page refused fetch); sortitoutsi FM24 add/remove guide |
| Rules editing | unplayable leagues can be activated only through the pre-game editor ("add nation rules", "create new competition"), i.e. a new database, not a save | fmscout "Activating leagues in the FM editor" *(unverified)* |

What Futtoboru takes from it: **two separate dials** (who can be managed vs how deeply matches and people are
simulated); a **per-competition detail** setting changeable in game; **people loaded by importance** in leagues that
are not deep (big clubs' squads, internationals); a **speed/size indicator** in stars. What it does not take: a speed
rating as a goal (memory: performance is not a goal, 5 Dec), and rules editable only in a pre-game editor (Futtoboru's
Sandbox picks rules in New Game, WORLD_SETTINGS §6).

Sources: [SEGA FM26](https://support.sega.com/hc/en-us/articles/31629731464593), [SEGA FM24](https://support.sega.com/hc/en-us/articles/19452936071313),
[sortitoutsi add/remove](https://sortitoutsi.net/content/67789/fm24-guide-how-to-addremove-leagues-from-a-save),
[passion4fm database size](https://www.passion4fm.com/how-to-set-up-your-database-size-in-football-manager/),
[fmscout FM26 all leagues](https://www.fmscout.com/a-fm26-setup-all-playable-leagues.html), [fmscout detail level](https://www.fmscout.com/detail_level.htm),
[SI manual FM2019](https://community.sports-interactive.com/manual/football-manager-2019/enhancing-your-experience-further),
[SI forum 104741](https://community.sports-interactive.com/forums/topic/104741-need-info-on-quotmatches-in-full-detailquot-option),
[fmscout editor](https://www.fmscout.com/i-1278-Activating-leagues-in-the-FM-editor.html), [Wikipedia CM3](https://en.wikipedia.org/wiki/Championship_Manager_3),
[MobyGames CM3](https://www.mobygames.com/game/2273), [FOFC CM 01/02](https://forums.operationsports.com/fofc/archive/index.php/t-24495.html).

## 2. Findings: the levels Futtoboru already runs

Paths are under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/` unless written in full.

| # | Finding | Where |
|---|---|---|
| F1 | **Full engine:** every match of the day, the player's and the AI's, goes through one entry point and the career's engine (ECS or instant), each on its own fork `match:<key>`; AI clubs get every system (D31) | `engine/simulation/MatchResultRecorder.java:22-23`; `engine/simulation/MatchSimulator.java:385-398` |
| F2 | **Full, AI-only:** the Scottish League is founded by data on 30 April 1890 and played by the authority "like any league (AI only: the player stays in England)"; on its own calendar | `engine/season/LeagueFoundingDay.java:31-37`; `engine/FuttoboruGameEngine.java:1003`; `engine/AuthorityManager.java:2590-2595` |
| F3 | So "AI-only" today is a **playability** fact, not a detail level: Scotland is full detail, just not offered to the player. Nothing in data says so; it follows from the career's single start country | `system/newgame/NewCareerChoices.java:20`, `:206-223` |
| F4 | **Scores only:** `ForeignLeagues` = one hard-wired league (Argentina, from 1893), a pure function of seed + year, nothing saved, no men | `engine/foreign/ForeignLeagues.java:40-48` (WORLD_1965 F1-F5) |
| F5 | It runs only when the career has no Argentine league of its own; one paper block | `ForeignLeagues.java:114-124`; `engine/messages/WeeklyPaper.java:1201-1207` |
| F6 | A calendar-year country's founded league is built only in a career on that calendar; elsewhere it is the digest | `system/DatabaseLoader.java:915-935` (`foundsInThisCareer`) |
| F7 | WORLD_1965 names three detail levels: **L0 scores**, **L1 AI club** (aiOnly records, seeded squads saved once created, seeded unsaved scores), **L2 full** | `docs/design/WORLD_1965.md:205-215` |
| F8 | COMPETITIONS_V2 names three depths: **full** (squads, engine or instant), **quick** (squads, instant results only), **digest** (no saved matches); a digest club is materialised on continental qualification (Q3 A, decided D73); card C2-16 builds them | `docs/design/COMPETITIONS_V2.md:202-206`, `:265`, `:282-283` |
| F9 | Pyramids are data: levels, divisions per level, links (`auto`, `playoff`, `closed`...) and name-only feeders | `docs/design/COMPETITIONS_V2.md:63-104` |
| F10 | RESEARCH_PLAN_1965 adds an **`AI` gate level** below L1 (clubs + table + generated squads, Q2 A); gate levels L1-L3 (D61) are research levels, a different ladder from WORLD_1965's L0-L2 | `docs/design/RESEARCH_PLAN_1965.md:195-210`, `:272` |
| F11 | **World options** live in `SaveGame.world` (a TreeMap of text, optional keys, `saveVersion` unchanged); `nonDefault` badges them; Settings shows a read-only World tab | `system/newgame/WorldOptions.java:12-18`, `:197-230`; `screens/SettingsScreen.java:99-100`, `:580-587` |
| F12 | New Career World step: a card per country (on/off), the Realism preset dial (Historical, Balanced, Living, Sandbox, Custom) and the world-mode dial; research depth as word + stars per start season | `screens/NewCareerScreen.java:629-680`, `:432-440`; `system/newgame/RealismPreset.java:20-28`; `system/newgame/ResearchDepth.java:13-30` |
| F13 | World modes: HISTORICAL (default), LIVING_HISTORY, SANDBOX, fixed for the save; Sandbox has a rule book of V/T/S events | `system/newgame/WorldMode.java:13-20`; `docs/design/WORLD_SETTINGS.md:206-234` |
| F14 | Save format: `SAVE_VERSION = 7`; COMPETITIONS_V2 C2-04 moves to 8 (bodies in the save) | `system/save/SaveCodec.java:86`; `COMPETITIONS_V2.md:253` |

**Naming clash to remove:** three ladders say "L1" for three things (research gate D61, WORLD_1965 AI clubs, the
manifest `detail: "L1"`). This page gives detail its own **words** (§3.1) and maps the old names onto them.

## 3. Design

### 3.1 Two dials per league level: playable and detail

Every **pyramid level of every country** (COMPETITIONS_V2 §2.1: `argentina-afa` level 2 = Primera B) carries two
values. Regional groups on one level share them. Domestic cups take the highest detail of their entrants (§3.6).

**Playable** (yes / AI only): whether the player can start at, apply to or be offered a club of this level. Today's
Scotland is `full` + AI only (F2, F3); the producer's "Primera full AI / full detail" is `full` + playable.

**Detail**, six words, top to bottom (the stars are the D46 "how much is simulated" scale):

| Word (id) | Stars | What runs | Men and clubs | Saved per season | Old names |
|---|---|---|---|---|---|
| **Full** (`full`) | ★★★★★ | every match on the career's engine (ECS or instant, F1); all D31 systems: team sheets, friendlies, contracts, recruitment, finances, staff, votes | full club records, grounds, finances, staff; squads of ~25 | every match (lineups, scorers, logs as today) | L2, `full` |
| **Quick** (`quick`) | ★★★★ | as Full, but a match with no playable-detail interest (no player club, no club he watches) uses the instant result (`MatchSimulator`) | as Full | every result and scorer; no match logs | `quick` |
| **Squads** (`squads`) | ★★★ | seeded table from squad strength (the cheap result model, CONTINENTAL_CUPS §5.3); no letters, no finances beyond a wealth band; men age, retire, transfer, get season totals (apps, goals) derived from the seeded scores | `aiOnly` club records with ground name and capacity; seeded squads around sourced stars (D65 fill), saved once created | final table and season totals; results recomputable from the seed | L1, `AI` gate |
| **Scores** (`scores`) | ★★ | a pure function of seed + league + year (today's ForeignLeagues, F4); real seasons play back on their dates | club names only | nothing (recomputed) | L0, `digest` |
| **Names** (`names`) | ★ | no season runs; clubs exist as names (feeders for elections and `exit` links, history rows, the paper) | names | nothing | "feeders as names" |
| **Off** (`off`) | none | not in the world; its history rows stay readable | none | nothing | country card off |

Rules: **playable needs Quick or Full**. Any mix inside a pyramid is legal (a Full Primera B under a Scores Primera is
odd but allowed: "make your own history"). Detail never changes the *inputs* of history (laws, dates, members), only
how deeply they are simulated, so it is allowed in all three world modes (§3.5).

**Cost, shown not targeted.** The New Game page shows a **World size** word + stars (people and clubs simulated,
from the counts in the table) and, per country, the research depth word + stars (`ResearchDepth`, F12) so the player
sees how much of a Full league is generated. No speed estimate, no warnings: slow is fine (memory, 5 Dec); a real
freeze is a bug. Rough save weight per club-season: Full ≈ Quick > Squads (≈22 men + table row) ≫ Scores = Names = 0.

### 3.2 Presets from the D72 tiers

A world pack (`season.json`, WORLD_1965 Q8) gives each country a tier; a **preset** maps tiers to the two dials:

| Preset (id) | T1 levels | T2 top / T2 second | T3 top | T4 | Note |
|---|---|---|---|---|---|
| **Historical world** (`tiers`, default) | Full, playable (feeders Names) | Full playable / Squads AI | Squads AI | Off (national sides only, NATIONAL_SIDES) | D72/D73 as decided; WORLD Q7 "L1 default" |
| **Home only** (`home`) | the start country Full playable; other T1 Squads AI | Scores | Scores | Off | the leanest world; continental opponents materialise on entry (F8) |
| **Deep world** (`deep`) | Full | Full playable / Quick playable | Quick AI | Off | every researched level a job market |
| **Custom** (`custom`) | any | any | any | any | a hand change turns the dial to Custom, as `RealismPreset` does (F12) |

For a pre-1965 pack the same presets read that pack's tiers (1888: England T1, Scotland T1 AI-only from 1890,
Argentina T3 at Scores). **The Historical-world preset on today's packs reproduces today's careers byte-identical**
(England Full playable, Scotland Full AI, Argentina Scores, F2-F6): the guard every card keeps.

### 3.3 New Game UI (World step)

Built on the existing step (F12), words + stars everywhere (D46), every control with one "why" line:

1. **Preset dial** beside the Realism dial: Historical world / Home only / Deep world / Custom, and a why line
   ("Your country in full; the rest of Europe as AI clubs with real squads").
2. **Country cards** grow a tier badge and one summary line ("3 levels Full, playable; feeders as names"). Expanding a
   card shows **one row per pyramid level**: division name(s) of the start season, a **Detail** segmented control (the
   six words), a **Playable** toggle (disabled below Quick, with the why: "AI clubs only: nobody can manage here"),
   the research depth stars of that level's data.
3. **Totals** at the foot: World size word + stars; "Playable clubs: 214"; a badge for each non-default choice
   (`WorldOptions.nonDefault`, F11).
4. Validation, said in words, never a dead button: the start club's level must be playable; a country card turned
   off removes its levels; at least one playable level.

Keyboard and headless: every row named (`detail-<pyramid>-<level>`) for the D46 headless screen test.

### 3.4 Changing detail in a running game

FM allows adding leagues in a save; Futtoboru allows **both directions**, from Settings → World tab, which gains one
editable section "Leagues and detail" (the rest of the tab stays read-only). Rules:

- **When:** a change is **pending until that league's next close season** (its own calendar, F2), shown as "From
  1966-67: Primera B Squads → Full". A season never changes depth halfway, so tables, totals and the D31 systems stay
  coherent. Off → anything waits for the country's next season start.
- **Upgrade, one step at a time on the same day** (Scores → Squads → Quick/Full), each step a named seeded fork
  `detail:<league>:<season>:<step>`:
  - *Scores → Squads:* club records from the pack (or the scores table's names); squads by the WORLD_1965 W65-10
    generator, sourced stars first, D65 fill labelled; this is the same code as a digest club materialised for a
    continental tie (F8, CONTINENTAL_CUPS §5.1). A club already materialised keeps its men.
  - *Squads → Quick/Full:* finances from the wealth band in the country's currency (ECONOMY_1965), staff posts
    (MANAGER_CAREER), contracts under the country's registration system (TRANSFERS_ABROAD), ground records; the
    generated balance is labelled `generated` in the club history.
  - The past stays what it was: seasons played at Scores stay history rows; nobody "retro-plays" them.
- **Downgrade:**
  - *Full/Quick → Squads:* men, ages, ratings, contracts' end dates kept; finances folded into a wealth band (the
    last balance kept as a history row); staff kept as names on the club; match logs already saved stay.
  - *Squads → Scores:* men leave the simulation into a compact **dormant pool** per country (id, name, birth, rating,
    last club); men tied to the player (ever at his club, scouted, on his shortlist, capped by a T1-T3 national side)
    stay live as squads of their club's last record. A later upgrade draws the dormant men back first (Q4).
  - *Any → Names/Off:* as Scores, plus the league stops running; its clubs stay names for history and feeders.
- **Every change is logged** in a `detailLedger` (date applied, league, from, to, by whom: player / auto §3.6), shown on
  the World tab and the Competitions screen ("Primera B: Full since 1966-67").

### 3.5 Mix and match: "make your own history"

Detail and playability are **not anachronisms**: any world mode may set them, and a Historical career with a Full
Peruvian league is still Historical. What *changes history* stays where WORLD_SETTINGS put it:

| The player wants | Where it lives | World mode |
|---|---|---|
| any detail / playable per level, any set of countries from the pack | this page | all three |
| a different start country or tier per country (Peru as T1) | presets + Custom (tier is a preset input) | all three |
| rules per country differing from the record (substitutes in Argentina only, 3 points in Spain 1965) | Sandbox rule book (WORLD_SETTINGS §6) gains a **scope** column: world / body / country | Sandbox only |
| pyramid changes (sizes, promotion counts, a league founded early) | Sandbox rule book rows for pyramid links (COMPETITIONS_V2 data, values picked) | Sandbox only |
| invented leagues or countries | not in this design (Q10) | — |

A Sandbox world is labelled "Your own history" and its records tagged, as WORLD_SETTINGS §6 says. The vision rule for
every future card: **nothing may assume a country, a level or a detail**; a system asks "what does this level run?"
through one resolver (`LeagueDetail.of(game, league)`) and degrades as §3.6 says.

### 3.6 How every system degrades per level

| System | Full / Quick | Squads | Scores | Names / Off |
|---|---|---|---|---|
| Match engine | player's matches on the career engine; Quick: AI-v-AI instant | seeded table; a match against a playable club uses the real engine (CONTINENTAL_CUPS §5.3) | none | none |
| AI clubs (D31) | every system | squad turnover only (signings, retirements, youth) by the same rules with a cheap decision model; no letters | none | none |
| Transfers (TRANSFERS_ABROAD) | full market, same gates | men buyable and sell to anyone; fees from wealth band; Abroad filter shows them (their Q9: T3 stars) | nobody to buy; a famous man is materialised on demand as a single record (Q8) | none |
| Continental cups | clubs as they are | squads already exist | a qualifying club is materialised to Squads on entry (COMPETITIONS_V2 Q3 A) | cannot qualify; the edge falls back (COMPETITIONS_V2 §2.5) |
| National sides (NATIONAL_SIDES) | selection from the world | selection from the squads | the country's sourced pool, else a standing squad as T4 | standing squad (T4 path) |
| Manager career, jobs (MANAGER_CAREER) | offers and applications if playable | no offers; a job accepted abroad at an AI-only level upgrades it (Q8) | as Squads after upgrade | none |
| Economy (ECONOMY_1965) | ledgers in the country currency | wealth band | none | none |
| Governing bodies, votes | member clubs vote (GOVERNING_BODIES) | clubs vote by AI stance from wealth band and level | the body votes as a block, seeded | the body keeps its dated powers only |
| Paper, news, digest | as today | weekly lines and champions, capped (`PAPER_LINES`) | weekly lines (F5), champions | champions from history rows only |
| History, records | full | tables, champions, top scorers from season totals | tables, champions | sourced rows only |
| Living History pressures | read from simulated clubs | read from tables and wealth bands | from tables | not counted |

Domestic cups run at the highest detail of their entrants: a tie between two clubs below Quick uses the seeded
model, any tie with a Quick or Full club the engine.

### 3.7 Determinism and saves

- **Scores levels stay pure** (F4): seed + league + year, the RNG fork keys byte-identical (Argentina's pins hold).
  A Scores season never reads another league's detail, so changing Primera B never moves the Primera's scores; only
  *who is promoted* can differ, through the pyramid links, which are seeded per pyramid.
- **Squads levels:** scores seeded and unsaved, people saved (WORLD_1965 §5.2); results recompute from the seed plus
  the saved squad strengths of that day, so the saved strength snapshot per season is what makes them reproducible.
- **Upgrades** use named forks (§3.4), so the same save + seed + `detailLedger` reproduces the same world.
- **Save keys:** `world.leagueDetail` = the preset id; `world.leagueDetailOverrides` = compact text
  `argentina-afa:2=squads/ai;scotland-sl:1=full/play` (absent = preset); `detailLedger` an optional list, absent in
  saves that never changed. All optional: old saves load as the Historical-world preset of their pack and look
  exactly as today; no `saveVersion` step of its own (it rides C2-04's step 8 if a list field needs one).
- **Old saves** may change detail like any save (§3.4), the change shown as non-default.
- **Autotest:** `GameInvariants` gains "no system reads men of a Scores league", "every playable level is Quick or
  Full", "the default preset is today's world"; one headless season with a mixed preset (slow tier).

## 4. Build cards (~45 minutes each, dependency order)

Each lane: own unit tests + headless screen tests (D46) + the D40 guards; every card keeps the Historical-world preset
byte-identical (§3.2) and the ForeignLeagues pins green. Card ids LD-xx.

| Card | Needs | Scope | Done when |
|---|---|---|---|
| LD-01 vocabulary + presets | none | `Detail` enum (six words, stars, text keys), `detail/presets.json` (tiers → dials), validator in `tools/data`; manifest `detail` accepts the words, `L0`/`L1` read as aliases | loads, validates; nothing reads it |
| LD-02 world options | 01 | `WorldOptions` keys `leagueDetail`, `leagueDetailOverrides`; `nonDefault` badge; read-only row on the World tab | old saves show "Historical world"; round-trip test |
| LD-03 resolver | 01, 02; C2-05 for pyramid keys (before it: by league data id) | `LeagueDetail.of(game, league)` and `playable(...)`: pack tier → preset → override; Scotland's AI-only and Argentina's digest become data (F2-F6) | 1888-1900 harness (C2-02) identical |
| LD-04 Quick depth | 03, C2-16 | AI-v-AI matches of a Quick league through the instant result; scorers and results saved, no logs | a Quick Scottish season plays; England Full unchanged |
| LD-05 playable gate | 03 | start-club list, applications and job offers read `playable` | an AI-only level offers no job; test per path |
| LD-06 New Game rows | 02, 03 | preset dial, per-country level rows, World size stars, validation lines (§3.3) | headless layout test; preset → Custom on hand change |
| LD-07 materialise up (Scores → Squads) | W65-10, C2-16 | one generator path shared with continental entry; fork `detail:<league>:<season>:squads` | same seed, same squads; a T3 club entering the EC uses it |
| LD-08 Squads → Full | 07, ECO-06, MGR staff cards | finances from wealth band, staff, contracts, grounds, labelled generated | upgraded league plays a season, books balance |
| LD-09 compact down + dormant pool | 08 | Full → Squads → Scores, the kept-men rule, dormant pool and draw-back | down-then-up keeps the player's ex-men; test |
| LD-10 promotion across detail | 07-09, C2-07 | a club moving between levels of different detail changes with its league at rollover | Full B ↔ Squads Primera promotion round trip |
| LD-11 change in a running game | 06, 10 | World tab "Leagues and detail" section, pending at the league's rollover, `detailLedger` | headless: a change applies on the right day; ledger shown |
| LD-12 system degrade guards | 03, 07; TRANSFERS / NATIONAL_SIDES / CONTINENTAL cards | each system reads the resolver (§3.6): Abroad filter, national pools, paper cap, cup fallback | one test per row of §3.6 |
| LD-13 Sandbox scope | 11, WORLD_SETTINGS W-11 | rule book scope column (world / body / country), pyramid-link rows | a Sandbox Spain with 3 points runs a season |
| LD-14 mixed-world autotest | 11 | invariants of §3.7; one mixed-preset season in the slow tier | green on Jenkins |

**Fit with the sibling orders.** LD-01/02 run now, beside C2-01/C2-02 and W65-01/03/05. LD-03 follows C2-05 (or
lands earlier keyed by league id and re-keys in C2-05's lane). LD-04 rides with C2-16 (same files: depth per league);
LD-07 is W65-10's generator plus the entry hook of COMPETITIONS_V2 Q3, best one lane after both. LD-05/06 after LD-03,
in parallel. LD-08/09/10 after ECONOMY's ECO-06 and C2-07; LD-11 then; LD-12 as each system's own card lands (a line
in each sibling card's done-when: "reads `LeagueDetail`"); LD-13 after WORLD_SETTINGS W-11; LD-14 last. C2-18 (1965
data) and W65-11 (1965 world pack shell) write tiers that the LD-01 presets read; no change to those cards.

## 5. Open questions for the producer (recommended answer first)

**Decided (D73, producer 2026-12-06):** all as recommended except **Q8: offers and the Abroad filter only show levels that are playable or at Squads detail or more**; no automatic upgrade.


1. **Two dials or one ladder?** *Recommended: two* (playable yes/AI-only + detail), because today's Scotland is Full
   and AI-only (F2) and the producer's example pairs them. Alternative: one ladder where "playable" = Full, Quick =
   AI-only (simpler UI, but a Full AI-only league is lost).
2. **Granularity.** *Recommended: per pyramid level per country* (regional groups share). Alternatives: per division
   (a Third North Full and a Third South Squads); per country (one value for the whole pyramid).
3. **When a running change applies.** *Recommended: at that league's next close season.* Alternatives: at once
   (mid-season upgrade with a generated half-season); at one world date (1 July) for all leagues.
4. **Men on a downgrade to Scores.** *Recommended: dormant pool, men tied to the player stay live.* Alternatives:
   drop unconnected men (smaller saves, upgrades regenerate new faces); keep every man live and ageing (no loss,
   largest saves).
5. **Words.** *Recommended: Full / Quick / Squads / Scores / Names / Off*, and "L1" kept for research gates only.
   Alternatives: FM's words (Playable / View-only / Not loaded, plus a separate match-detail dial); numbers D0-D5.
6. **World size display.** *Recommended: words + stars of how much is simulated, no speed claim.* Alternatives: an
   FM-style speed estimate; nothing at all.
7. **Rules per country.** *Recommended: Sandbox only, through a scope column on the rule book.* Alternatives: allow
   per-country detail-like rule picks in Living History too (labelled); allow in all modes with a label.
8. **A job or a signing in a level that cannot hold it.** *Recommended: accepting a job at an AI-only level, or bidding
   for a Scores-league star, upgrades just what is needed (the league to Quick + playable; the one man materialised),
   logged in the ledger.* Alternatives: offers and the Abroad filter only show playable/Squads levels; ask the player
   to upgrade first.
9. **Default for an old save.** *Recommended: Historical-world preset of its pack, changeable in Settings.*
   Alternative: frozen at today's world (no detail changes for saves made before LD-11).
10. **Invented leagues and countries** (a pyramid editor, a fictional nation). *Recommended: not in this design;*
    revisit after LD-13 with WORLD_DIVERGENCE's "invented world". Alternative: a Sandbox pyramid editor now (adds a
    data editor and invented clubs to the scope).

## 6. Unverified facts on this page

The CM/FM rows marked *(unverified)* in §1 (Active/View-only/Inactive wording, detail-level steps, the speed stars,
CM3 nation count 15 vs 16, the editor route); the save-weight estimates of §3.1 (to be measured by LD-14, not a target).
