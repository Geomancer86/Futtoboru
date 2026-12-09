# Season packs 1889-90 to 1891-92 (PK-00)

Status: **design only, nothing built.** Card PK-00 of `docs/analysis/GAP_1.0_2026-12-02.md` (rows 6-9, 16-17).
Checked against develop `30efe83f` (2026-12-02): `system/DatabaseLoader`, `system/NewGameClubs`,
`system/newgame/NewCareerBuilder`/`WorldOptions`, `engine/AuthorityManager`, `engine/season/ReElectionManager`/
`ReElectionRule`/`AnnualMeeting`, `engine/contracts/ContractManager`/`ContractCalendar`, `engine/recruitment/CandidatePools`,
`engine/temporal/CalendarRules`/`SeasonCalendar`, `gamedata/core`, `tools/data/validate.py`, `docs/data/staging/`.
Read with: [WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md) §6 (this page applies its table to 1889-92),
[../DATA_MODEL.md](../DATA_MODEL.md), [ERA_EVENTS_PROPOSAL.md](ERA_EVENTS_PROPOSAL.md), ROADMAP D17, D30, D42.

## 1. Five design choices
1. **A pack is rules plus a start state plus reference.** Rules (calendar, wage and money bands, cup format, era
   events) apply to every career on their dates. The start state (squads, balances, edition participants) is read
   only by a career that starts in that season. Reference (results, real votes, real moves) is never read by play.
2. **League rules live in the era parameters, not in `season.json`.** Size, divisions, points, re-election places and
   promotion are `league.*` parameters (`era/baseline.json` + dated `era/events.json`), already sourced
   (`league-1891-fourteen-clubs`, `league-1892-second-division`). A season's edition says nothing that contradicts them;
   the validator checks it (§7). One source of truth, and a mod changes a rule with one event.
3. **The pack gives the number of chairs, the game's vote decides who sits** (WORLD_DIVERGENCE §6, D17). At a rollover
   the League's members are the save's members after its own annual meeting; a pack's `participants` list is never read
   by a running career.
4. **The cup enters by rule, not by list.** Each `fa-cup` edition carries a `format` (qualifying rounds, clubs in the
   first round proper, exemption rule); the running game builds the entry from the save's world by that rule. The real
   entry list is start state (start-in-season careers) and reference.
5. **Loading is per start season.** Today the loader reads every season as start state (§4 finding); before the first
   later pack enters core, a loader slice (LOAD-02) splits rules from start state. Until then `gamedata/core` keeps one
   season and the packs grow in staging (D42).

## 2. What a pack holds (one folder per season, same names as core)
| File | Content for 1889-90 / 1890-91 / 1891-92 | Kind |
|---|---|---|
| `season.json` `start`, `countries` | start day of the season (1 April, as 1888-89), England (+ Scotland/Ireland as non-playable countries per D-4) | rule |
| `season.json` `calendar` | league opens/closes (1888-89: Saturday on or after 8 Sep to Saturday on or before 20 Apr), midweek day, no-match days (1888-89: 25 Dec), the cup's opening day, draw days, final day, proper-round start | rule |
| `season.json` `editions[]` league | id `football-league-<season>`, name, `participants` (real members: 12 / 12 / 14), sources | start state + reference |
| `season.json` `editions[]` cup | id `fa-cup-<season>`, `participants` (real entry, start state), **new** `format`: `qualifyingRounds`, `properClubs` (32), `exempt` (rule + count, below), `neutralVenues` (exists) | format = rule; list = start state |
| `squads.json` | per club: ground, balance, players, positions, ratings (as 1888-89) | start state; first appearance of a man feeds the pools (below) |
| `contracts.json`, `economy.json` | wage bands per standing, starting balances, admission prices, subscriptions; **new** optional `prizes` (champion, runner-up; today the constants `AuthorityManager.LEAGUE_CHAMPION_PRIZE`/`RUNNER_UP`) | rule |
| `results.json` | real League, cup (and Alliance after D-3) results, from `results_<season>.csv` | reference (D17) |
| `history.json` (new, reference) | real AGM outcomes (1889 all four re-elected; 1890 Stoke out, Sunderland in; 1891 Stoke and Darwen elected to 14), real AGM dates | reference |
| pack level `people.json` + `recruitment/pools.json` | men first recorded in the season, listed in their region with `from` = that season (`PoolRegion.listedIn`) | rule (newcomers) |
| pack level `clubs.json`, `grounds.json` | clubs and grounds the 1889-92 world needs (Alliance clubs, Darwen, Newton Heath...) with `founded` | start world |
| pack level `era/events.json` | the dated changes with effects: 1889 referee free kick, 1890 no goal from a goal kick, 1891 penalty kick, referee and linesmen, nets, 14 clubs; 1892 two divisions; flu waves and the 1890-91 frost when FLU-01/POST-01 exist | rule |

**Cup exemption rule** (`format.exempt`): `{ "rule": "previous-run", "round": "R3", "plusLeague": false, "count": n,
"confidence": ... }` = clubs that reached that round last season skip the qualifying rounds, topped up to `count` by
last season's League table. Count and round are `placeholder` (D30) until RS-89..91 source them; the 1888-89 edition
gets the same block so the rule has one shape.

**Squads of a later season in a running career** are not applied (WORLD_DIVERGENCE §6): a man already in the world
stays where the save has him; a man first recorded that season is a candidate in his region's pool from its 1 May
(`CandidatePools`, real men first). Promotion derives each man's `from` from his first squad season.

## 3. Core and staging
- Staging (`docs/data/staging/seasons/<season>/`) today holds `squads.json` only (1889-90: 24 clubs, 5 empty;
  1890-91: 18; 1891-92: 18). RS-89/90/91 add `season.json`, `results_<season>.csv` (`docs/data/`), the cup format and the
  `history.json` reference, all through `validate_staging.py` (D42: no core edits before 15 Dec).
- Promotion (PACK-89/90/91, from 16 Dec, slice per D-4): `promote_staging.py` copies the season folder into
  `gamedata/core/seasons/<season>/`, adds it to `pack.json` `seasons` and `files`, runs `assign_ids.py` (people, clubs,
  grounds, editions), `results_csv_to_json.py`, `validate.py`, `pytest tools/data`. `pack.json` gets a **new**
  `startSeasons` list (D-2): only those appear on the New Game season step.
- A mod pack uses the same folders; a mod that ships only rules (calendar, events) needs no squads.

## 4. What the code reads today, and the finding that blocks PACK-89
| Step (date) | Class | Reads now | Pack-era change |
|---|---|---|---|
| Load | `DatabaseLoader.loadSeasons` | **every** `season.json`: squads, editions, scripts | LOAD-02: rules from all, start state from the chosen season only |
| New Game | `NewCareerBuilder.seasons()`, `NewGameClubs.addTo` | every loaded season is offered; participants of **all editions of all seasons** enter the world | offer `startSeasons`; world = start season's editions + every slice club founded by the start date |
| Calendar | `CalendarRules.install` / `forSeason(year)` | per-season `calendar`, else latest earlier | none (already pack-ready) |
| Bands, money | `DatabaseLoader.getContractBands/getEconomies(year)` | latest season ≤ year (floor) | none; `getSeasonLeagueClubs(year)` gives standing from **real** participants: use the save's League members in a running career |
| League ends | `AuthorityManager.completeLeagueSeason` → `ReElectionManager.open` | places = `competitions.json` `reElectionPlaces` (4), seasons 1888-1891 | LG-14: places + (`league.topDivisionClubs` at next season start − members) |
| AGM (+7 days, placeholder) | `ReElectionManager.holdDueMeetings`, `AnnualMeeting.hold` | applicants = save clubs of the country with ≥ 11 men and a ground | Alliance clubs as applicants (ALL-01) |
| 1 May | `ContractManager.rollover`, `Ageing`, `CandidatePools` | next season's bands (floor), men `listedIn(season)` | none |
| Next season | `AuthorityManager.generateNextSeason` | members from the save; **start hard-coded 1 Sep**, end from calendar | start = calendar `league.opens` (SEA-01) |
| Next cup | `generateNextCupStaging` | **copies last edition's participants** | CUP-02: entry by `format` from the save's world |

**LOAD-02 done (2026-12-02):** the loader builds start state from `pack.json` `startSeasons` (1888-89) only; later seasons give rules (calendar, bands, economy); `isPlayEdition` keeps a later season's data editions out of play; `findUpcomingEdition` matches the current season label; a generated League season opens on its own data calendar's `league.opens`, else 1 Sep; `ReferenceDataGuardTest` also guards `participants`, edition records and `history.json`. Proof: `SeasonPackLoadTests`, `SeasonPackRolloverTests` (test fixture pack 1889-90). The finding below is the state before it.

**Finding (verified in code):** adding a second `season.json` to core today would break D17 and the 1888-89 start.
`loadSquads` keys clubs globally and skips a club's later squad ("has a second squad this season"); `NewGameClubs`
adds every season's edition participants to an 1888-89 world; and `needsNextSeasonGeneration` sees the data edition
"…1889-90" already present, so the next League season would not be generated from the vote but carried in from the
data, real members and all. Two more hard-codes: `findUpcomingEdition` matches the name "1888-89", and
`ReferenceDataGuardTest` guards `results.json` only, not other seasons' `participants`. Hence LOAD-02 before PACK-89.

## 5. When the world leaves history (WORLD_DIVERGENCE §6, world A)
| Case | What the game does |
|---|---|
| The vote drops a club history kept (Notts County out in 1889) | it leaves the League (`currentLeague` null), keeps squad, cup, friendlies; Alliance member after ALL-01 (D-3 A); an applicant next year |
| The vote keeps a club history dropped (Stoke stays in 1890) | it plays 1890-91 in the League; the pack's 1890-91 list is not read |
| A club history elected is not elected (Sunderland 1890) | stays outside, applies again; its pool men are unaffected |
| 1891: two new chairs | LG-14 fills them from the save's applicants; if fewer applicants than chairs, the chair stays empty and the AGM letter says so (never a crash, INV-01) |
| A pack man is already elsewhere in the save | he stays; `CandidatePools` skips men in a squad (`inSquads`) |
| A pack club not founded yet at the start | appears as a non-league club on its `founded` date (WORLD_DIVERGENCE §6) |
| A pack's `history.json` names a club the save lost | history pages show it as history only for seasons before the start; nothing else reads it |
| Cup exemptions name a club now outside the world's top | the rule uses the save's last cup and table, not the real list |

## 6. Pending decisions
**D-2 Start seasons at 1.0.** **START-89 (producer 4 Dec): B for 1889-90.** The classpath pack `gamedata/season-1889-90/`
(listed in `index.txt`, `startSeasons: ["1889-90"]`, ids block 800 000) is built from staging by
`python tools/data/build_start_pack.py --season 1889-90` (staged squads + the clubs, grounds and men core lacks;
short squads topped up to 11 with `generated` men, D65; missing grounds/capacities generated, D67; contracts and
economy carried from 1888-89 as placeholders). New Game lists every declared start season; picking one rebuilds the
database for it (`DatabaseLoader.chooseStartSeason`, `GameData.useStartSeason`); a save rebuilds for the season of its
`gameStartDate`. Core stays 1888-89 only; PACK-89 retires the pack when it promotes the season into core.
**PACK-92 (D61 Q-6 B, D68):** `season-1892-93` (ids block 700 000) and `season-1893-94` (600 000) are built the same way
(`--season 1892-93`, then `--season 1893-94`; a build reads only the packs listed before it in `index.txt`). A start
pack also brings the staged seasons between the last loaded season and its own as history (`season.json` without
calendar, `history.json`, real results from the `docs/data` CSVs: 1890-91 and 1891-92 ride in `season-1892-93`), the
real results of its own season (an edition with an undated played match is left out: 1893-94 First Division), the
staged League events core lacks (`league-1892-first-division-sixteen` in `season-1892-93/era/events.json` until a
promotion moves it to core; a rebuild then drops it), and a staged man that `proposed/dedupe.json` merged into a loaded
man takes his id. `--results-only` adds real results to a built pack (`season-1889-90`). `pack_ready`/`pack_gate` count
every loaded pack as core.
**PACK-90 (D61 L1, "Over the Border"):** `season-1890-91` (reserved block 810 000) is the first follow-on pack:
`--season 1890-91 --follow-on`, listed in `index.txt` after `season-1889-90`. No `startSeasons`, no generated start
state; the calendar, wage bands, economy, cup format, squads (newcomers), editions, history and real results of 1890-91.
Records later packs held move into it with their numbers, and `season-1892-93` handed the 1890-91 history season over
(it carries 1891-92 only). The Irish League is a founded AI league (`irish-league`: 14 March 1890, eight founders,
Ireland's `countryCalendars` in the 1890-91 season), as the Scottish League; its real table is in the 1890-91
`history.json`. Rebuild after a later pack changes: restore the later packs, then run the build again.
**PACK-91 (D61 L1):** `season-1891-92` (block 820 000) the same way (`--season 1891-92 --follow-on`, after `season-1890-91` in `index.txt`): the 14-club League, real calendar (5 Sep 1891 to 30 Apr 1892, Cup final 19 Mar), Scotland's own 1891-92 dates (15 Aug to 21 May), bands/economy, 32-club Cup format, squads, history, 223 results; `season-1892-93` handed 1891-92 over and now carries no history season. A season record's `countryCalendars` entry now keys to the season of the same name (it replaced the year before when the country turns after 1 April), and Ireland's calendars (1890-91, 1891-92) keep England's FA Cup dates free, since Irish clubs enter the FA Cup.
- **A (rec): 1888-89 only.** `startSeasons: ["1888-89"]`. Later packs need only rules, the newcomer listing, clubs and
  reference; thin squads (1889-90 has 5 empty) cost nothing in play. LOAD-02 stays small (start state = 1888-89).
  `WorldOptions.nonDefaultSeason` is never true; one save fixture line; the playtest script stays one path.
- **B: all four.** Each start season needs a full start state: every League, Alliance and cup club with ≥ 11 men,
  balances, contracts, the season's real members as start members, history screens for the seasons before it
  (`results.json` of 1888-89..), the cup and AGM of the previous May as finished history, a secretary's club past.
  Cost per season: one more research pass to fill squads (RS-89 gaps + Alliance squads), a START-xx build card (75 min:
  New Game path + a determinism test + a save fixture), a playtest sitting each. Can be added per pack later by
  extending `startSeasons`; choosing A now does not close B.

**D-1 What 1 May 1892 does.** Today: `ReElectionRule` covers seasons 1888-1891, so a vote is held in May 1892, then
`generateNextSeason` makes a one-division 1892-93; the era event `league-1892-second-division` sets `league.divisions = 2`
and nothing reads it.
- **A (rec): the 1.0 seasons close, play may go on "beyond the packs".** The season page and a letter say the recorded
  seasons end here; the career continues in a one-division League of the save's 14 (the 1892 expansion to 16 is not
  applied), era events after 1892 still apply. The divisions effect is read and explicitly ignored with a logged note;
  the re-election rule continues as a placeholder (`reElectionUntil` lifted, places 4). A badge "Beyond the packs"
  on the load list (same style as WORLD_DIVERGENCE badges). Size: END-92, 60 min.
- **B: the career ends with a final annual.** After the 1892 AGM a closing page (table of four seasons, the
  secretary's record, honours), the save stays loadable read-only, Continue disabled with a "why" line. 60 min.
- **C: build 1892-93 into 1.0.** A Second Division of 12 (from the Alliance, needs D-3 A or C), the First at 16, test
  matches (bottom three against top three), elections into the Second. Needs a 1892-93 pack, divisions in
  `League`/fixtures/tables, test-match ties on the cup path. ≈ 5 cards (PACK-92, DIV2-01a/b, TEST-01, history UI), and
  it goes past VISION's "ending at the 1891 laws".

## 7. Validation to add
`validate.py` (core and, through `staging.py validate`, the staging copy):
1. `season.json` `start` falls in the season its id names; `pack.json` `seasons` contiguous; a 1.0 season without
   `calendar` is a warning (it inherits).
2. Edition ids `<competition>-<season>`; one edition per competition per season.
3. A league edition's participant count equals `league.topDivisionClubs` resolved from baseline + events on the season's
   first League day (error): catches a 14-club 1891-92 list with a 12 rule.
4. Every era-event `effects.param` exists in `baseline.json` (error).
5. Cup `format`: enums, counts ≥ 0, `confidence` on `exempt`, `properClubs` a power of two.
6. `pack.json` `startSeasons` ⊆ `seasons`; for a start season every edition participant has a squad of ≥ 11 (error);
   for other seasons a short squad is a warning.
7. `results.json`: every club of a result is a participant of its edition (error); a League edition has n(n−1) results.
8. `history.json` (new kind): references resolve; marked reference-only in the spec comment.
9. A man in two squads of one season: from warning to error for 1889-92 seasons (the copied-roster debt stays a warning
   for 1888-89 until slice 4 ends).
`validate_staging.py`: allow `season.json`, `history.json`, `results.json` in staging season folders; a
`--pack-ready <season>` report (season.json, calendar, cup format, results, squads ≥ 11 per participant, gaps).
Java: `ReferenceDataGuardTest` also forbids reading `editions[].participants` of a season other than the start season
outside `DatabaseLoader`'s start path and `history/`.

## 8. Follow-up cards (B build, R research, D design; sizes in minutes)
| Card | Kind | What | Size | Needs |
|---|---|---|---|---|
| LOAD-02 | B | per-start-season load (rules from all seasons, start state from one), `startSeasons`, guard test, kill the "1888-89" name match | 75 | none |
| SEA-01 | B | next League season starts on the calendar's `league.opens`, prizes from `economy.json` when present | 30 | none |
| LG-14 | B | extra chairs from `league.topDivisionClubs`; 14-club fixtures; AGM letter | 75 | none |
| CUP-02 | B | cup `format` + entry by rule in `generateNextCupStaging`; 1888-89 gets the block | 75 | PK-00 |
| VAL-03 | B | validator rules §7 + tests in `tools/data` | 60 | PK-00 |
| RS-89 / RS-90 / RS-91 | R | staging `season.json`, calendar, cup format and entry, `history.json`, results CSV, squad gaps | 90 each | none |
| PACK-89 / PACK-90 / PACK-91 | B data | promote into core per D-4, ids, load test for the season's rules | 90 each | ≥ 16 Dec, LOAD-02, RS-xx, D-4 |
| END-92 | B | 1 May 1892 per D-1 | 60 (A/B) | D-1 |
| START-90/91/92 | B | only if D-2 = B: New Game from that season + fixture | 75 each | D-2 B, PACK-xx |
| ALL-01a/b | B | Football Alliance off-screen; applicants and losers | 90 + 90 | D-3 |
| PT-02 | D | playtest script seasons 2-4 | 45 | D-1 |
Order: LOAD-02 → SEA-01 → LG-14 → VAL-03 → RS-89..91 → CUP-02 → (16 Dec) PACK-89..91 → END-92.

**Cost sheet per pack** (after LOAD-02, VAL-03): research 90 min (RS), promotion 90 min (PACK), playtest one sitting
(PT-02). Placeholders the pack adds to the PH-01 register: cup exemption round and count, AGM date (`annualMeetingAfterDays`),
prizes, any squad man with an estimated birth year.
