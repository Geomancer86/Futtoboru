# Gap to 1.0, second pass (GAP-1.0b, BOOK3PRO, 2026-12-03)

1.0 = playable seasons **1888-89 to 1892-93** (VISION, D-1 A'): the 1891 laws, the 1892 meeting decided by the game's own
two ballots (First 16, Second 12), the first two-division season and the April 1893 test matches, then "beyond the packs".
Checked against develop `2b4127ce` (code, data, both logs of 2-3 Dec). Replaces the card list of `GAP_1.0_2026-12-02.md`.

**Headline.** In two days almost every *code* card of the first GAP merged: LOAD-02, LG-14, CUP-02, POST-01, FLU-01,
SAVE-02/03, RES-01, MATCH-05, PT-02, AIP-01, the whole Alliance (ALL-01a..f) and the 1892 chain (LG-1892b/d/f/g; c and e
folded into b and d). What is left for 1.0 is mostly **data into core** (the 16 Dec push: era params, the Alliance record,
four season packs), **proof** (hand-played sittings, E-06, a bot career to May 1893) and **two missing gameplay links**
(FAN-02, GRD-01). The code paths for 1892 are built but **era-gated off** until LG-1892a puts the params in core.

## 1. The previous GAP, item by item
| Card (02 Dec) | Now | Evidence |
|---|---|---|
| PK-00 season packs spec | done | `docs/design/SEASON_PACKS.md` |
| LOAD-02 (from PK-00) | done | `DatabaseLoader.isPlayEdition`, `pack.json` `startSeasons` = 1888-89; `SeasonPackLoadTests`, `SeasonPackRolloverTests` |
| SEA-01 next season on calendar, prizes from data | partly | start date done in LOAD-02; prizes per competition record via `Leagues.prizesOf` (ALL-01a), `AuthorityManager.LEAGUE_CHAMPION_PRIZE` kept as fallback; no `economy.json` prizes |
| LG-14 League of 14 | done | `ReElectionManager.open` reads `league.topDivisionClubs`; `LeagueGrowthTests`, `LeagueFourteenLayoutTest` |
| END-92 | replaced | by LG-1892a..h (D-1 A') |
| RS-89 / RS-90 / RS-90b / RS-91 / RS-92 | done, squads thin | results CSVs 1889-90..1892-93 (both divisions) reproduce tables; staging squads below 14 (§3) |
| CUP-02 cup entry by rule | done | `engine/cup/CupEntry`, `CupRounds` (placeholders 16/32/4) |
| PACK-89/90/91 | open | `gamedata/core/seasons/` holds 1888-89 only; staging season folders hold `squads.json` only (no `season.json`, no calendar) |
| MATCH-05i 1891 laws in the instant result | done (WS, MATCH-05 `1d366a9f`) | `engine/simulation/PenaltyKicks` from `rules.penaltyKick`; nets end disputed goals; umpire appeals are not modelled in the instant result (nothing to switch off). Penalty rate placeholder |
| ALL-01a/b (now a..h) | a-f done; g, h open | `engine/season/Leagues`, `AllianceFounding`; rule in `src/main/resources/rules/football-alliance.json` (outside core); bot tests `AllianceFoundingBotTest`, `AllianceSeasonBotTest` |
| FLU-01 influenza | done (WS) | `engine/injuries/Influenza`, `gamedata/core/health/influenza.json` (waves 15/8/10 %, placeholders) |
| POST-01 frost and postponements | done, era odds open | `engine/temporal/Postponements` (`FROST_UNFIT` 0.5 etc.); the 1890-91 hard winter is staged as three news events with **no effects** |
| SAVE-02 saves across seasons | done (WS, + SAVE-03) | `SavePruning`; `SaveFixturesLoadAllTests`; seed 1888 at 1 May 1892 ≈ 21.3 MB. Still only two fixtures (`v1_1888-89_new_game`, `v0.6.1_1888-89_autumn`), none past season 1 |
| AIP-01 AI parity audit | done (WS) | `docs/analysis/AI_PARITY_2026-12-03.md`; AIP-02 (WS, running), AIP-04 done, **AIP-03 (reward raises) open, B3** |
| PT-02 playtest script seasons 2-4 | done | `docs/PLAYTEST.md` sittings 5-8 + variants A/B; 1892 steps marked "from 16 Dec" |
| RES-01 second eleven | done | `Club.secondSheet`, day step `reserves.play`; RES-01b (trialists, local sides) waits for PT-FIX-RECRUIT |
| FAN-02 mood reaches gate and committee | open | `SupportersMood` javadoc: "It reaches nothing yet (FAN-02)" |
| GRD-01 ground works | open | `Motions`: "A ground work waits for GRD-01" |
| VAL-03 validator rules (SEASON_PACKS §7) | open | `tools/data/validate.py` checks `startSeasons` only; no size-vs-era, cup `format`, `--pack-ready` |
| MOD-01 | partly (WS) | language packs only (`docs/MODDING.md`); data packs (GameData loader, B3) not built |

## 2. What is left for 1.0
**Hard blockers first** (1.0 cannot be called without them):
1. **LG-1892a** era params in core. Without it 1 May 1892 runs today's one-division path: `league-1892-second-division`
   sets `divisions`/`promotion` but no `secondDivisionClubs`, `testMatchPairs`, `cupHolderExempt`, `topDivisionClubs` 16,
   so LG-1892b/d/f/g never fire. Blocks VISION "1892-93 in two divisions".
2. **ALL-01g**: Darwen and Newton Heath are **not in core** (`clubs.json`), so the founding invites 10 of 12 and the 1891
   League can never elect Darwen as history did; the Alliance record lives in a rules file.
3. **PACK-89..92**: "all four seasons are packs with a source per record" (Done for 1.0). Rules (calendar, cup format),
   newcomer men and reference data per season; under D-2 A the squads are not start state.
4. **Hand-played proof**: one human sitting so far (1 Dec); E-06 (ECS default) not flipped; no bot career past May 1892
   with the 1892 era on (LG-1892h claimed, uses a stubbed era).

**Per VISION "Playable" item**
| # | Item | State | Left |
|---|---|---|---|
| 1 | New Game → first kick-off ≤ 15 min | built, unmeasured by a person | 4 Dec playtest fills the clock |
| 2 | Every season to its end, no dead end | 1888-92 bot-green; 1892-93 era-gated | LG-1892a, LG-1892h, then GameplayLongTests over 5 seasons with the era on |
| 3 | A "why" for results, refusals, committee | done for built systems | FAN-02 and GRD-01 must ship with why lines |
| 4 | Save / load, old tags load | done (SAVE-02/03) | fixtures for v0.6.2 and a 1890-91 mid-season save; size past 1893 unmeasured |
| Done | Packs with sources; placeholders printed | register printed (394) | PACK-89..92; CAL-01 pass |
| Done | Script covers each season | done (PT-02) | sittings 5-8 played by the producer |
| Done | Engine on screen = engine calibrated | open | E-06: contract 5/5 green at ecs-0.26 (CAL-SHOT), wave ENG-MEN1 running moves it again; 7 green verdicts + flip |
| Done | "Would you start the next season?" yes | open | sittings 2-8 |

**Per pillar**
- **Era truth:** missing core data (1892 params, the Alliance, 1889-92 calendars, the hard winter as odds), the
  penalty rate band (unsourced), Darwen in 1888. 394 unsourced numbers (was 317), CAL-01 still to run.
- **History is the start, never the script:** guarded (`ReferenceDataGuardTest`, LOAD-02). Risk only in the packs: a
  `season.json` participant list must stay unread by play (VAL-03 + guard).
- **One living world:** AI parity holds for built systems; open: AIP-02 (WS), AIP-03, FAN-02 and GRD-01 for every club,
  RES-01b. E-06 for "a simulation you can watch" on every match.

## 3. The 16 Dec core-data push, ordered
Pre-freeze cards (4-15 Dec) touch staging, `tools/data` and code only; core cards start 16 Dec. Sizes in minutes.
| # | Card | Kind | What / done | Size | Needs |
|---|---|---|---|---|---|
| 1 | **FOLD-92** | R, staging | fold `incoming/ALL-00, ALL-1892, RS-90, RS-90b, RS-91, RS-92` into staging proper; `validate_staging.py` 0 errors | 45 | none (pre-freeze) |
| 2 | **VAL-03** | B, tools | SEASON_PACKS §7: league size vs era at season start, cup `format`, `history.json` kind, `--pack-ready <season>` report | 60 | none (pre-freeze) |
| 3 | **SJ-89..92** | R/D, staging | `season.json` per season in staging: `calendar` from the results CSV dates (opens/closes, no-match days, cup days), cup `format` block, `history.json` reference; 2 lanes × 2 seasons | 2 × 75 | FOLD-92, VAL-03 |
| 4 | **ALL-01f2** | B | New Game club step tag "Combination club" (ALLIANCE §3, Q1 A); reads the rules file now, the core record later | 45 | none (pre-freeze) |
| 5 | **LG-1892a** | B, data | `baseline.json` `secondDivisionClubs` 0, `testMatchPairs` 0, `cupHolderExempt` false, `secondDivisionReElection` 0; `league-1892-second-division` gets 12/3/true/4 and `topDivisionClubs` 16 (staged `league-1892-first-division-sixteen` promoted); `competitions.json` `football-league-second` (rules file retires); `EraProfileTests` 1892-09-01 | 45 | 16 Dec; Q-3 |
| 6 | **ALL-01g** | B, data | `football-alliance` record into `competitions.json`; Darwen (2 sourced + filler) and Newton Heath (13 sourced) in the 1888 world with grounds; Ardwick, Burton Swifts, Lincoln, Sheffield United with `founded`; `alliance` band to `contracts.json`; era authority `football-alliance`; ids | 90 | 16 Dec, FOLD-92, Q-1 |
| 7 | **REPIN-16** | T | one lane re-pins every seeded expectation moved by 5-6 (new 1888 clubs change seed-1888 draws everywhere), runs the guards + the touched classes | 60 | 5, 6 |
| 8 | **PACK-89** | B, data | `promote_staging.py` 1889-90: `season.json`, `results.json` (reference), newcomer men with `from`, clubs/grounds, events; `assign_ids.py`, `validate.py`, `pytest tools/data`, a GameData load test | 90 | 3, 6, VAL-03 |
| 9 | **PACK-90** | as 8 for 1890-91 | | 90 | 8 |
| 10 | **FROST-01** | B, data | era param `weather.frostShare` (baseline 1.0) raised between `press-1890-great-frost-begins` (25 Nov 1890) and `press-1891-great-frost-ends` (22 Jan 1891), read by `MatchWeather`/`Postponements`; placeholder multiplier (Q-2) | 45 | 9 (events in core) |
| 11 | **PACK-91** | as 8 for 1891-92 (14 clubs: VAL-03 checks the size rule) | | 90 | 9 |
| 12 | **PACK-92** | as 8 for 1892-93, two League editions + Alliance reference; 1892 meeting reference (`history.json`) | | 90 | 5, 11 |
| 13 | **LG-1892h-ON** | T | LG-1892h's bot career rerun on the core era (no stub), `@Tag("slow")`, Jenkins only | 30 | 5, 12 |
| 14 | **FAN-02** | B | supporters' mood moves the gate (`LeagueGate`) and the committee's judgement, why line, every club; placeholder weights | 45 | none in data; finance package is B3's from 16 Dec |
| 15 | **GRD-01** | B | close-season ground works (stand, banking, fencing, press seats) by money or a patron's loan, motion through `Motions`, ready by a date; AI by balance | 90 | 16 Dec; price list placeholder |
| 16 | **AIP-03** | B | AI reward raises via `BetterTerms.raise` | 30 | none (pre-freeze) |

**What each pack has ready vs thin** (staging + incoming; under D-2 A thin squads cost nothing in play, only newcomers):
| Season | Ready | Thin or missing |
|---|---|---|
| 1889-90 | results 132 + table; FA Cup entry 152 rows with exemptions; 1889/1890 meetings; Alliance members/table/results | no `season.json`/calendar; squads short of 14: Derby 10, Bolton 11, Preston 12, Wolves 13; Darwen, Long Eaton, St George's, Bootle, Albion near empty |
| 1890-91 | results 132 + table; FA Cup proper rounds; 1891 ballot votes | no `season.json`; short: Derby 7, Preston 9, Accrington 10, Sunderland/Burnley/WBA/Stoke 11, Bolton/Wolves 12, Blackburn 13; cup qualifying rounds missing |
| 1891-92 | results 182 + table; FA Cup 41 rows; 195 League men all sourced | no `season.json`; short: Darwen 7, Derby 9, Wolves/Notts/Accrington 11, Preston 12, Sunderland/Bolton 13 |
| 1892-93 | First 240 + Second 132 results, tables, the three test matches | no `season.json`; Second Division squads: Walsall 2, Northwich 2, Burton Swifts 3, Crewe/Grimsby/Darwen 4, Bootle 9 |

## 4. Risks
- **Seeded pins.** Since FIX-FLAKY-POST every `BaseTest` class runs at seed 1888. ALL-01g adds clubs to the 1888 world, so
  every seeded number can move at once (friendlies, cup entry, pools); PACK-89+ newcomers move recruitment from May 1889;
  LG-1892a moves anything past May 1892 (GameplayLongTests runs 5 seasons). Mitigation: land 5 and 6 on one day, REPIN-16
  right after, no other core lane that day; the first develop build after FIX-FLAKY-POST may already show lucky-seed reds.
- **Save size.** 21.3 MB at May 1892 on seed 1888 (SAVE-03); 1892-93 adds a second League division, the Alliance's third
  level, test matches and second-eleven results; the 30 MB ceiling is unmeasured past 1893. A size probe belongs in
  LG-1892h-ON.
- **Jenkins slow tier.** LG-1892h, ALL-01h and the 5-season long run are slow-tagged and only Jenkins runs them; B3 cannot
  reach Jenkins. Each core push day needs WS to glance once at the next "Futtoboru DEV" build (CLAUDE.md step 4).
- **Placeholders.** 394 (293 placeholder), up 77 in two days with the Alliance and 1892 rules; CAL-01 has one pass
  before 1.0. Each pack card must regenerate `PLACEHOLDERS.md`, never hand-merge it.
- **Engine.** E-06 needs 7 green verdicts; FUT-03 waves (ENG-MEN1 next) re-open calibration each time. If E-06 slips, 1.0
  ships on the instant result with the ECS opt-in, which VISION's "engine that calibrated" allows only if the producer says so (Q-5).
- **Two lanes in one area.** AIP-02 (WS, recruitment) and B3's money fixes touch the same paths; whoever merges second runs
  the other's tests.

## 5. Research still open (all to staging, D42)
| Gap | Best next source |
|---|---|
| Squads below 14 (lists in §3; worst: 1892-93 Second Division, Darwen, Derby) | Wayback copy of wolvescompletehistory match pages (XIs, surnames; works) cross-checked with a club-history book or the English National Football Archive for first names and birth years |
| Darwen 1888-89 men (2 sourced) | Darwen club histories; Lancashire newspaper archives (BNA) for line-ups |
| Penalty kicks 1891-92: count per match, takers | the same Wolves pages (scorers marked "pen") plus stevesfootballstats goal lists; gives the MATCH-05 band |
| Meeting days and venues 1889, 1890, 1891, May 1892; Second Division ballot figures; who voted | Athletic News, Sheffield Independent 14 May 1892 (BNA); Football League minute book via club histories |
| Alliance founding day, gates | Athletic News May 1889; club season pages (Newton Heath gates exist) |
| FA Cup 1890-91 qualifying rounds; 1889-92 cup exemption counts | FCHD / the FA Cup archive pages on Wikipedia per round; RSSSF |
| 1890-91 frost: dated postponements | stevesfootballstats dated results (gaps in Dec-Jan) + the staged press events |

## 6. Recommended order for free lanes
**4-15 Dec (pre-freeze).** B3 lane 1: LG-1892h (running) → VAL-03 → ALL-01f2 → AIP-03 → RES-01b (after PT-FIX-RECRUIT) →
FAN-02 (code with placeholder weights; the gate path is B3 recruitment/money crossing, logged). B3 lane 2: FOLD-92 →
SJ-89/90 → SJ-91/92 → squad research from §5 (Darwen first, it decides Q-1) → penalty band. WS: E-06 path (ENG-MEN1, CAL),
AIP-02, playtest fixes from 4 Dec, v0.6.2 cut 14-15 Dec with a save fixture, CAL-01 slices.
**16-23 Dec (B3 owns everything).** Day 1: LG-1892a + ALL-01g → REPIN-16. Then PACK-89 → PACK-90 → FROST-01 → PACK-91 →
PACK-92 → LG-1892h-ON; second lane: GRD-01 → MOD-01 data-pack loader (optional for 1.0) → CAL-01 (if WS hands it over).
Sittings 5-8 played whenever the producer plays; their bugs come before any card (D31).

**Top 10 cards in order:** 1 FOLD-92 · 2 VAL-03 · 3 SJ-89..92 · 4 ALL-01f2 · 5 LG-1892a · 6 ALL-01g · 7 REPIN-16 ·
8 PACK-89 · 9 PACK-90 · 10 FROST-01 (then PACK-91, PACK-92, LG-1892h-ON, FAN-02, GRD-01, AIP-03).

## 7. Producer questions (pick-lists, recommended first)
- **Q-1 Darwen in the 1888 world has 2 sourced men.** **A (rec):** add Darwen with its 2 men + 9 generated men marked
  `placeholder`, replaced as research finds them · B: leave Darwen out until 11 are sourced (the Alliance founds with 10
  invited, the 1891 League cannot elect Darwen) · C: hold ALL-01g until research finishes.
- **Q-2 The 1890-91 hard winter.** **A (rec):** an era param raises the frozen-ground chance between the dated frost events
  (placeholder ×3, D30) · B: no era effect; frost stays the month's ordinary chance · C: postpone named real matches (no: D17).
- **Q-3 Rules the 1892 sources do not give (placeholders under D30).** **A (rec):** Cup-holder exemption for 1892 only,
  Second Division bottom 4 re-election, test matches every season until the 1898 automatic-promotion event · B: the same
  but the Cup-holder exemption every year from 1892.
- **Q-4 Packs' calendars.** **A (rec):** each 1889-92 `season.json` carries its own calendar from the real fixture dates
  (opens, closes, no-match days, cup days) · B: every season inherits 1888-89's calendar (`CalendarRules` floor), only cup
  format and newcomers in the pack.
- **Q-5 If E-06 is not flipped by the 1.0 cut.** **A (rec):** 1.0 ships on the instant result, ECS opt-in labelled "watch",
  and VISION's line reads "the engine on screen is the engine that calibrated" for the instant result · B: 1.0 waits for E-06.
- **Q-6 Thin squads at promotion (D-2 A).** **A (rec):** promote every sourced man as a newcomer, no filler (a pack squad is
  never start state) · B: fill each League club to 14 with generated placeholder men so a later D-2 B is cheaper.
