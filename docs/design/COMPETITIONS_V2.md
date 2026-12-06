# Competitions v2: data-driven pyramids, cup formats and qualification (DSN-1965-COMP, D72)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a`; the code named below was read,
nothing was run. Read with: ROADMAP D72 (and its amendment: Argentina in T1 with England's depth), the gap analysis
`futtoboru-private/modern-era/1965-66.html` §5 rows 1-3 and 5, [GOVERNING_BODIES.md](GOVERNING_BODIES.md) (bodies,
dated parents), [LEAGUE_1892.md](LEAGUE_1892.md), [ARGENTINA_PLAYABLE.md](ARGENTINA_PLAYABLE.md). Sibling designs written
in parallel, referenced not repeated: WORLD_1965 (tiers, countries, calendars), CONTINENTAL_CUPS (EC, CWC, Fairs,
Libertadores: it consumes §2.5 here), TRANSFERS_ABROAD, ERA_RULES_1946_1966 (substitutes, points, dated rule events),
MANAGER_CAREER, NATIONAL_SIDES, ECONOMY_1965, RESEARCH_PLAN_1965.

Goal: one engine path that runs England's four divisions, Scotland's two, Argentina's whole ascenso pyramid, Spain's
promoción, the German Regionalligen and every T3 top flight at once, each on its own calendar, and that also runs the
1888-1939 packs (Alliance, Scottish League, AAFL 1891/1893) without the hand-written division classes.

History marked *(verify)* is from general reference and goes to RESEARCH_PLAN_1965 before any core data edit.

## 1. Findings: what runs today

All paths under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/`.

| # | Where | What it does | Limit for D72 |
|---|---|---|---|
| F1 | `engine/season/Leagues.java:27` | `FOOTBALL_LEAGUE = "football-league"`; 44 references in 17 files ask "is this the Football League" | one privileged league; every other league is "the other league" (`otherLeagueOf`, :183) |
| F2 | `Leagues.java:33-43` | `all()` returns only `game.getMainAuthority().getLeagues()` | one body per career; the Scottish League is founded *into* the English body (`engine/season/LeagueFoundingDay.java:190`) |
| F3 | `Leagues.java:192-215` | `levelOf`: 1 for the FL, else the league's own level, else 2; `dataLevel` only trusts records whose authority is `football-league` (:210-211) | level is global, not per pyramid: Scotland's level 1 is deliberately ignored (:205-206) |
| F4 | `Leagues.java:221-223` | `mayApplyFrom` compares levels across the whole world | an Argentine Primera B club "outranks" an English Third Division club |
| F5 | `Leagues.java:163-172` | `isFootballLeagueDivision` = FL, `SecondDivision.DATA_ID`, or a record with FL authority | pyramid membership by id prefix and authority, not by data |
| F6 | `engine/season/SecondDivision.java:53,161-233` | the Second Division is formed by code after ballot two; size, minimum (8), Alliance minimum (6) in `rules/football-league-second.json` or constants (:62-64) | a division's birth is a Java class; level falls back to 2 (:110) |
| F7 | `engine/season/ThirdDivision.java:43,112-154,197-212` | sections by id prefix `football-league-third`; champions up, Second's bottom down, sorted north to south by latitude | one shape (k sections → one division), hard prefix, moves stored as a fake `TestMatchSeries` (:163-165) |
| F8 | `engine/season/TestMatches.java:94-98,105-137,153-204` | test-match pairs and automatic places from era params `league.promotion` / `testMatchPairs` / `automaticPlaces`, always read for `FOOTBALL_LEAGUE` (:118,135,140); only FL ↔ Second (:155-156, 226-229) | exactly two divisions; draws replayed at most `MAX_REPLAYS = 2` (:70) then the upper club stays |
| F9 | `engine/season/ReElectionRule.java:38-49` | bottom `reElectionPlaces` retire for a vote, from the competition record or a rule file; `afterCompetition`, `chairs` | sound and generic enough; it is the vote, `ReElectionManager` (1614 lines) holds the FL/Alliance specifics |
| F10 | `data/CompetitionRules.java:22-45,88-100` | points 2/1/0 or 3/1/0; tie-break enum (GOAL_AVERAGE, GOAL_DIFFERENCE, HEAD_TO_HEAD...); `fromEra` builds a fixed four-step list from `league.tieBreak` | no deductions, no title/relegation play-off on equal points, no per-competition list from data |
| F11 | `engine/cup/CupBracketManager.java:84-129, 394-431` | a draw is replayed once at the away ground (or the same neutral ground, :415-416); a drawn replay → `fork("replay-decider:"+id).nextBoolean()` (:88-89) | no two legs, aggregate, away goals, extra time, second replay, neutral play-off, coin toss |
| F12 | `engine/cup/CupBracketGenerator.java:113-163` | power-of-two bracket, byes drawn (exempt first), open draw for every round | no seeding, no regional draw, no groups, no "enters at round n" |
| F13 | `engine/cup/CupEntry.java:40-46,107-108,267-310` | 1888 placeholders `PROPER_CLUBS 32`, `EXEMPT_COUNT 16`, `EXEMPT_LAST 16`, `MAX_QUALIFYING_ROUNDS 4`; pack `CupFormat` overrides three (`system/data/CupFormat.java:15`); exemptions topped up from the FL table; country = last entrants + FL clubs | the FA Cup only; no League Cup opt-in, no Scottish sections, no national cup per country |
| F14 | `engine/foreign/ForeignLeagues.java:25-36,40,114-124` | Argentina as an AI background league: a pure function of seed and year from `foreign/argentina.csv`, real seasons then generated (D65); off when the game has its own `argentine-primera-division` | one country, one division, no squads: cannot field a continental tie or sell a player |
| F15 | `system/DatabaseLoader.java:917-932`, `system/newgame/NewCareerBuilder.java:221-226` | an Argentine start (1891, 1893) ticks only Argentina; the AAFL is founded only in a career on Argentina's calendar; the 1891 league lapses with its dissolved body (`engine/AuthorityManager.java:2419-2428`) | "career country" is a global (`ContractCalendar.country()`); the British world is switched off rather than run alongside |
| F16 | `engine/AuthorityManager.java:848-868, 2495, 2522` | SCO-1890: a league on its own country calendar rolls over on its own day and names its season by it | good: per-league calendars already work; reuse |
| F17 | `engine/era/EraRules.java:103` | `at(date, competition)`: era params are already keyed by competition | good: per-competition dated rules need no new store |
| F18 | `tables/competitions/LeagueZones.java:21-27` | table zone marks from FL era params (test-match / re-election zones) | zones must come from the pyramid links |
| F19 | `system/save/SaveCodec.java:86` | `SAVE_VERSION = 7`, older versions climb `SaveMigrations` | the migration hook for §4 |

**Scotland today:** `scottish-league` is a `FoundedLeague` (`system/data/FoundedLeague.java:20`), joins the English
main authority on 30 April 1890, plays AI only on its own calendar (F16). There are no Scottish movements (no Second
Division before 1893 *(verify)*, no elections modelled) and no Scottish Cup draw by rule. **Argentina today:** in an
Argentine career the AAFL league *is* the main authority's only league and England is not ticked (F15); elsewhere it is
the F14 digest. Neither path can have Argentina and England both live, which D72 T1 requires.

**Verdict:** the per-league calendar (F16), per-competition era keys (F17), the re-election vote (F9), the seeded
named forks and the save migration chain (F19) carry over. What must go: the privileged id (F1, F5), the single body
(F2), global levels (F3, F4), the three division classes (F6-F8) and the cup's fixed tie rule and constants (F11-F13).

## 2. The data model

Three layers, all in pack data (`competitions.json` grows; two new files), all dated with `from`/`until` season keys
so 1888 and 1965 live in one record:

1. **Competition**: one record per competition, league or cup, with a dated `format` (§2.2-2.4).
2. **Pyramid**: per governing body (not per country: Argentina had rival bodies with parallel top flights in
   1912-14, 1919-26 and 1931-34 *(verify)*), dated levels and the links between them (§2.1).
3. **Qualification graph**: edges from a finished edition's outcome to a next edition's entry (§2.5).

### 2.1 Pyramids

```json
{ "id": "england-fl", "body": "football-league", "country": "england",
  "levels": [
    { "from": "1965-66", "level": 1, "divisions": ["football-league"] },
    { "from": "1965-66", "level": 2, "divisions": ["football-league-second"] },
    { "from": "1958-59", "level": 3, "divisions": ["football-league-third"] },
    { "from": "1958-59", "level": 4, "divisions": ["football-league-fourth"] } ],
  "links": [
    { "from": "1898-99", "upper": 1, "lower": 2, "up": {"auto": 2}, "down": {"auto": 2}, "eraKey": "league.automaticPlaces" },
    { "from": "1958-59", "upper": 3, "lower": 4, "up": {"auto": 4}, "down": {"auto": 4} },
    { "from": "1958-59", "lower": 4, "exit": {"reElection": 4, "body": "football-league"} } ],
  "feeders": ["southern-league", "northern-league"] }
```

- **Levels** hold one or more divisions; several divisions on one level are **regional groups** (Third North/South
  1921-58, the five Regionalligen, Spain's Segunda 2×16). A division's own record gives size, `region` and an optional
  `latitude`/area list for assignment.
- **Links** say how clubs move between two levels after a season. `up` and `down` are each a list of mechanisms,
  applied in order, so a link can say "champion up automatically, 2nd and 3rd to a play-off":

| Mechanism | Fields | Covers |
|---|---|---|
| `auto` | count, or `perGroup` | England 1898+, Scotland 2 up/2 down, Argentina's B → Primera *(verify counts per year)* |
| `testMatches` | pairs, `pairing` (n-k+1 v k), `legs`, `venue: neutral`, `tie` (§2.4) | FL 1893-98 (F8) |
| `playoff` | entrants by place, bracket or mini-league, `tie` | later England, Italy's spareggio *(as `tableTie`, §2.2)* |
| `promocion` | upper places (e.g. 13th, 14th) v lower places (e.g. each group's 2nd), `legs: 2` | Spain 1965-66 *(verify places)* |
| `round` | group size, legs, who qualifies, how many up | the German Regionalliga promotion round, 2 groups of 4 *(verify)* |
| `reElection` / `election` | places, body, chairs (F9) | FL to 1986, Scottish League elections *(verify dates)*, the AAFL's admissions |
| `averages` | seasons (3), points per game, minimum seasons | Argentina's promedios from 1983 *(verify)*, data-ready now |
| `assign` | `by: latitude | area | data` | relegated clubs into regional groups (F7's latitude rule becomes data) |
| `closed` | none | Argentina 1965-66 Primera, no relegation (gap page §2) *(verify)* |
| `expand` | target size, filled from `up` first, then `election` | FL 1892 and 1898 enlargements, Primera 18 → 20 in 1966, Bundesliga 16 → 18 in 1965 |

- **exit** links connect the bottom level to non-league feeders by vote or by a feeder league's champion; feeders that
  are names only (WORLD_1965 T1 "non-League feeders as names only") enter through the same edge.
- **formedBy** on a division: `data` (a founded league, today's `FoundedLeague`), `vote` (the 1892 Second Division:
  the ballot fills it, F6's rule with its minimums as fields), or `replaces` (FOUND-DIV3). `lapses` with a minimum club
  count (the Alliance, F6 :241-251).

**Order of a close season** per pyramid: tables final → title/relegation play-offs on equal points → `testMatches`/
`playoff`/`promocion`/`round` matches (blocking, as `TestMatches.blocks` does today) → `auto` and `assign` moves →
`reElection`/`election` meetings → `expand`/`formedBy`/`lapses` → next editions made. One generic `PyramidSeason` step
holds the "blocks" flag per pyramid (replacing F7/F8 `blocks`).

### 2.2 Table rules (points by era)

A dated `table` block per competition, resolved through `EraRules.at(date, competitionId)` (F17), so existing era keys
`league.pointsWin`, `league.pointsDraw`, `league.tieBreak` keep working for the FL and other leagues add their own:

```json
"table": { "from": "1965-66", "points": [2, 1, 0], "order": ["POINTS", "GOAL_AVERAGE", "GOALS_SCORED"],
           "tableTie": {"title": "PLAYOFF_NEUTRAL", "relegation": "ORDER"}, "deductions": true }
```

- `order` is the full list from data (replaces the fixed four of F10 :93-98); adds `GOAL_DIFFERENCE`, `HEAD_TO_HEAD`,
  `HEAD_TO_HEAD_GOALS`, `WINS`, `LOTS`.
- `tableTie` per zone: Argentina played title deciders on equal points in 1897 and 1898 (already in the CSV,
  F14 :76) and later *(verify)*; Italy decided relegation and title ties by spareggio *(verify for 1965-66)*.
- England goal average to 1975-76, goal difference after *(verify)*; 2 points for a win to 1981 (`MODERN_POINTS_YEAR`).

### 2.3 Cup formats

A cup is a list of dated **stages**; each stage is `knockout` or `groups` and names its **tie rule**:

```json
{ "id": "football-league-cup", "body": "football-league", "entry": {"optIn": true, "pyramid": "england-fl"},
  "stages": [
    { "rounds": "1-SF", "kind": "knockout", "legs": 1, "draw": "open",
      "tie": ["REPLAY:SWAP", "REPLAY:NEUTRAL*"] , "semi": {"legs": 2, "tie": ["REPLAY:NEUTRAL"]} },
    { "round": "F", "legs": 2, "tie": ["AGGREGATE", "REPLAY:NEUTRAL"] } ] }
```

- **legs** 1 or 2; **aggregate** for two-legged ties; **tie** is an ordered resolution list tried after normal time:
  `EXTRA_TIME`, `AWAY_GOALS` (dated per competition: the CWC from 1965-66, gap page §3), `REPLAY:SWAP|SAME|NEUTRAL`
  with `*` = repeat until decided (FA Cup to 1991 *(verify)*), `PLAYOFF_NEUTRAL` (European Cup 1965-66),
  `COIN_TOSS`, `LOTS`, `PENALTIES` (later eras), `UPPER_STAYS` (test matches, F8 :44), `SHARED` (Charity Shield 1965,
  shared *(verify)*), `CORNERS` (some early regional cups *(verify)*).
- **draw**: `open`, `seeded` (by coefficient, by last league place, holders apart), `regional` (north/south halves in
  qualifying rounds), `pots`, `fixed` (data gives the pairs: the start season's real edition, D17).
- **entry**: `exemptRound` per club class (FL clubs at round 3 of the FA Cup; holders), `qualifying` rounds computed
  from the entry as `CupEntry.next` does (F13), with today's placeholders becoming the defaults of a 1888 FA Cup format
  record, not constants; `optIn` for competitions a club may decline (League Cup 1960-66: several First Division clubs
  stayed out *(verify)*), the AI deciding by prestige and fixture load.
- **groups**: size, legs, points (own table rules, §2.2), `qualify` per group, `then` a knockout stage. Covers the
  Scottish League Cup sections (4 clubs, winners to two-legged quarter-finals, one-match semi-finals at a neutral
  ground *(verify)*), the Libertadores groups and the World Cup (NATIONAL_SIDES).
- **venue**: home of the first-drawn club, `neutral` (named ground or the TM-NEUTRAL rule in `TestMatches`), or a
  fixed final ground per edition (Wembley, Hampden, Heysel: data).

The tie resolver is one class; a match ends with a `TieState` (aggregate, away goals, replays used) and the resolver
answers "decided by X" or "next: replay on date D at V". `CupBracketManager` keeps the bracket graph and asks it.

### 2.4 Leagues that are cups and cups that are leagues

Some competitions mix both (the Libertadores 1966 semi-final group; Argentina's 1967+ Metropolitano/Nacional split
seasons and the reclasificatorio between them *(verify)*; the German promotion round). A competition is therefore a
list of stages of either kind; a "league" is a competition with one `table` stage. `League` (runtime) stays the object
for a table stage, so fixtures, tables, standings rows and UI keep working.

### 2.5 The qualification graph

Edges from outcomes to entries, resolved on a **qualification day** per target edition (a field of its format),
using the last *finished* edition of each source as of that day (so a calendar-year league feeds an August cup):

```json
{ "to": "european-cup", "from": "1955-56", "edges": [
    { "source": "HOLDER" },
    { "source": "LEAGUE_PLACE", "competition": "*national-top-flight", "places": [1], "perAssociation": 1 } ],
  "constraints": ["oneClubPerCity:off", "notAlreadyIn"], "fallback": "NEXT_PLACE" }
```

| Source | Meaning |
|---|---|
| `LEAGUE_PLACE` | final place(s) of a competition, a level of a pyramid, or every T1-T3 top flight via `*national-top-flight` |
| `CUP_WINNER`, `CUP_RUNNER_UP_IF_DOUBLE` | the national cup winner; the runner-up when the winner qualifies elsewhere (dated, CWC rule *(verify)*) |
| `HOLDER` | last edition's winner of the target itself |
| `INVITATION` | a committee list: Fairs Cup (city teams, then clubs), Mitropa; AI picks by prestige when data has no list |
| `NOMINEE` | the association names a club (early Libertadores, some UEFA associations *(verify)*) |
| `PYRAMID` | the domestic case: next season's division = the pyramid's moves (§2.1), so league membership uses the same graph |
| `STAGE` | within one competition: group winners into the knockout |

Constraints: `oneClubPerCity` (Fairs Cup), `perAssociation` caps, `notAlreadyIn`, `excludeIfIn` (a club in the EC is
not in the Fairs Cup *(verify)*), `fallback` (next place, runner-up, nobody). The domestic cups use the graph too
(FA Cup exemptions from last season's run, F13's rule, as an edge), so CONTINENTAL_CUPS only adds edges and formats.

## 3. Many countries and calendars in one career

- **Bodies, not one main authority.** `SaveGame.bodies` holds every live body with its leagues; `getMainAuthority()`
  becomes "the body of the player's club" (kept for UI and letters). `Leagues.all` iterates every body (F2). The
  Scottish League moves from the English body to `scottish-league` (GOVERNING_BODIES.md §1 already notes it lacks a
  record). Bodies come from GOVERNING_BODIES / WORLD_1965 data.
- **Levels are per pyramid.** `levelOf(league)` reads the pyramid; `mayApplyFrom` only compares leagues of one
  pyramid or a feeder edge (F3, F4). "In the Football League" becomes `inPyramid(club, "england-fl")`; the 44 calls
  of F1 are each one of: same pyramid, top level, body membership (votes, levies).
- **Calendars per league** stay as F16 does: each league rolls over on its country's calendar; `ContractCalendar.country()`
  stays the *player's* calendar (contracts, wages) and nothing in competitions reads it (F15). Cups use their own body's
  calendar; continental cups their confederation's (CONTINENTAL_CUPS).
- **Simulation depth per league**, a field set by WORLD_1965 tiers: `full` (squads, engine or instant result: England,
  Scotland, Argentina every division), `quick` (squads and instant results only: T2 top flights and second tiers),
  `digest` (no saved matches; a pure function of seed and year as F14, generalised to one CSV or generated table per
  league: T3 top flights). A `digest` club that qualifies for a continental tie is materialised with a generated squad
  around its sourced stars (WORLD_1965 / TRANSFERS_ABROAD), so a digest league can still feed §2.5.
- **Argentina at England's depth.** Its pyramid is data like England's: Primera (18 in 1965, 20 in 1966), Primera B,
  Primera C and the fourth level (Primera D / aficionados) *(verify names and sizes per year)*, calendar year March to
  December, `closed` between Primera and B in 1965-66 with `expand` filling the 1966 places *(verify how)*, `auto`
  between the lower levels as researched. The interior leagues (Rosario, Córdoba, Tucumán... affiliated *(verify)*)
  are separate pyramids under regional bodies with no link to the AFA pyramid until a qualification edge (the 1967
  Nacional's interior entrants *(verify)*). The 1891 AAFL (one season, body dissolved, F15) and the 1893 AAFL are the
  same model with `lapses` and `formedBy: data`. The 1931-34 professional/amateur split is two bodies with two pyramids
  in one country, merged by an event *(verify)*.
- **Fixture clashes across competitions** (league, two cups, a continental tie): one per-club calendar check already
  used by replays (`SeasonCalendar.replayDate`); continental dates are reserved weekdays (CONTINENTAL_CUPS).

## 4. Migration: today's saves and seeded results

**Rule: nothing a save or a golden shows changes by this work, except where a card says so and bumps the save version.**

1. **Data first, code reads it through adapters.** England 1888-1939 is written as pyramid/format data that says what
   the classes do now (FL 1888 alone; Second 1892 by vote; test matches 1893-98 with 3 pairs; auto 2 from 1898; Third
   1920 and North/South 1921 with latitude assignment; re-election everywhere it applies). The era keys stay where they
   are and links point at them (`eraKey`), so `events.json` is not rewritten.
2. **Parity harness before any switch.** A headless run of fixed seeds through 1888-1900 and the 1919-26 packs records
   tables, movements, fixtures, cup brackets, letters and the RNG fork names used (`cup-draw`,
   `replay-decider:<id>`, `testmatch:venue:<id>`, `foreign:<id>:<year>`). Each card that swaps a class for the generic
   path must keep the harness identical; the generic code reuses the same fork names and the same order of draws.
3. **Saves (SAVE_VERSION 8).** Load of ≤7: wrap `mainAuthority` as `bodies[0]`; move `scottish-league` to its own body;
   set each `League.pyramidId` from its data id (`football-league*` → `england-fl`, `football-alliance` → its own
   pyramid with a feeder edge, `scottish-league` → `scotland-sl`, `argentine-primera-division` → `argentina-afa`);
   keep saved `TestMatchSeries` and `ReElection` records as they are (the generic step reads them, and F7's automatic
   series is read as "moves applied"). League ids, competition ids and match ids never change.
4. **Results that would change** are gated by a per-save flag set at career start: `tieRules: legacy` for saves ≤7
   keeps "one replay then random winner" (F11) and `MAX_REPLAYS = 2` (F8); new careers use the dated data (FA Cup
   replays until decided *(verify for 1888)*). Removing the flag later is a producer call (§6 Q4).
5. **ForeignLeagues** stays a pure function: its Argentina output for a save that has no Argentine league must be
   identical after it becomes "the digest of `argentina-afa` level 1" (the ForeignLeaguesTests pins, memory note on
   re-pins, stay green).
6. **Adapters die last.** `SecondDivision`, `ThirdDivision`, `TestMatches` remain as thin wrappers (constants kept as
   data ids for old saves) until the harness has been green on develop for a week, then one card deletes them.

## 5. Build cards (~45-minute lanes, dependency order)

Each lane: own unit tests plus the D40 guards; engine cards keep the parity harness (C-02) identical.

| Card | Needs | Scope | Done when |
|---|---|---|---|
| C2-01 schema | - | JSON schema + loader records for `pyramids.json`, competition `format`/`table`/`stages`, `qualification.json`; `tools/data` validator | loads, validates, no behaviour |
| C2-02 parity harness | - | headless seed runs 1888-1900 and 1919-26; snapshot of tables, moves, brackets, letters, fork names | runs in the slow tier; baseline committed |
| C2-03 England data | 01 | FL 1888-1939 pyramid, links, FA Cup 1888 format reproducing F6-F8, F11, F13 | validator green; nothing reads it yet |
| C2-04 bodies in save | 01 | `SaveGame.bodies`, `Leagues.all` over bodies, SAVE_VERSION 8 migration (§4.3) | old saves load identical; harness identical |
| C2-05 pyramid levels | 03, 04 | `levelOf`, `mayApplyFrom`, `inPyramid`; replace F1/F5 calls file by file (two lanes: engine, UI/tables) | harness identical; no `FOOTBALL_LEAGUE` outside data ids |
| C2-06 table rules | 01 | dated `table` block via `EraRules.at(date, comp)`; full tie-break list; `tableTie` hook | FL tables identical |
| C2-07 auto + assign | 05 | generic `PyramidSeason` step: `auto`, `assign`; `ThirdDivision` becomes adapter | harness identical through 1926 |
| C2-08 test matches + playoff | 07, 10 | `testMatches`, `playoff`, blocking flag; `TestMatches` adapter | harness identical 1893-98 |
| C2-09 election + formation | 07 | `reElection`/`election` links, `formedBy: vote`, `lapses`, `expand`; `SecondDivision` adapter | 1892 meeting identical |
| C2-10 tie resolver | 01 | legs, aggregate, extra time, away goals (dated), replays n/∞, neutral play-off, coin toss, shared; legacy flag | unit table of every rule; FA Cup identical under legacy |
| C2-11 cup structure | 10 | stages, `exemptRound`, seeded/regional/fixed draws, `optIn`; `CupEntry` constants → FA Cup data | FA Cup 1888-99 identical |
| C2-12 group stages | 11, 06 | `groups` stage + `then`; Scottish League Cup sections as test data | a 1965 SLC edition plays to a winner |
| C2-13 qualification graph | 11 | edges, constraints, fallback, qualification day; FA Cup exemptions become an edge | domestic entries identical; a test graph seeds a fake EC |
| C2-14 promoción + round + closed + averages | 07, 08, 12 | the remaining link mechanisms | Spain 1965-66 and a Regionalliga round run on test data |
| C2-15 multi-calendar check | 04, 07 | no competition code reads `ContractCalendar.country()`; England + Argentina both `full` in one career | a 1893 career with both live runs a year |
| C2-16 depth + digest | 15 | `full`/`quick`/`digest` per league; `ForeignLeagues` → generic digest, one source per league | Argentina pins identical; a second digest league from CSV |
| C2-17 zones from links | 07 | `LeagueZones` reads link mechanisms | FL zone marks identical; Scottish and Argentine zones show |
| C2-18 1965 data | 14, 16, research | England 1965-66 4 divisions, FA Cup, League Cup, Charity Shield; Scotland 2 divisions + SC + SLC; Argentina pyramid (RESEARCH_PLAN_1965) | 1965 pack gate passes for competitions |
| C2-19 delete adapters | all, a week green | remove `SecondDivision`/`ThirdDivision`/`TestMatches` logic | harness identical |

Parallel lanes: 01 and 02 at once; then 03/04/06/10; then 05; then 07, 11 in parallel; the rest as the table says.
C2-05 and C2-07 touch the same files as Alliance/Scotland work: one lane at a time in `engine/season`.

## 6. Open questions (recommended answer first)

**Decided (D73, producer 2026-12-06):** all seven as recommended (A).


- **Q1 Pyramid owner: body or country?** A: body (rival Argentine bodies, Scottish Alliance, Irish split 1921
  *(verify)*), with `country` as a field. B: country (simpler, wrong for 1912-14 and 1931-34 Argentina).
- **Q2 Where do formats live?** A: inside `competitions.json` records with dated blocks, era keys only for rules that
  change by event (votes). B: everything as era events (heavy; votes on cup formats are rare).
- **Q3 Digest leagues and continental entry.** A: materialise a digest club with a generated squad on qualification
  (cheap, keeps T3 small). B: every T3 league `quick` from the start (≈40 leagues of squads in the save).
- **Q4 Legacy tie rules in old saves.** A: keep `legacy` for saves ≤7 forever (results never change under a player).
  B: switch on the next season's draw with a letter. C: switch at once.
- **Q5 `optIn` cups for the player.** A: the player's secretary decides by letter (League Cup 1960s), AI by prestige.
  B: everyone enters.
- **Q6 Club in two competitions' tables at once** (a reserve side in a lower league, Scottish clubs in the Alliance
  *(verify)*). A: not in this design; the one-league rule (`Leagues.join`) holds per pyramid, a club may be in one
  league per pyramid. B: allow reserve sides as separate club records.
- **Q7 Argentine split seasons from 1967.** A: model as stages of one competition per year (§2.4), reclasificatorio as
  a `round` stage. B: separate competitions linked by qualification edges. Both fit; A keeps one champion list per stage.
