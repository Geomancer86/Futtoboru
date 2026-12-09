# Gap to 1.0 (GAP-1.0, BOOK3PRO, 2026-12-02)

1.0 = playable seasons **1888-89 to 1891-92**, ending at the 1891 laws (VISION). This page compares that with develop at
`08033750` (code, wiring and screens checked, not only docs) and turns the gaps into BOOK3PRO lane cards. Ownership:
until 15 Dec WORKSTATION owns finances, match engine/viewer/CAL, inbox/delegation; from 16 Dec BOOK3PRO owns everything
(SEASON_DEC §5.3). `gamedata/core` gets no D42 content before 15 Dec.

**Headline.** Season 1 is close to done: almost every December card (BUG-01..12, chunks 1-15) and most PARITY mid rows
(MOR-02..04, COM-01, FAN-01, SCT-02/03, TRN-01/02, SQD-02/03, DIS-02, GATE-02a, AGE-01, AN-01/02, NP-01s/02/04) are merged.
What blocks 1.0 now is **seasons 2-4 as content and rules**: core has one season pack, the League cannot grow to 14,
the instant result knows no 1891 law, the world outside the League is empty, and nothing defines 1 May 1892.

## 1. Requirements → status
| # | 1.0 requirement (VISION / ROADMAP) | Status | Evidence |
|---|---|---|---|
| 1 | New Game → first kick-off ≤ 15 min | partial | LP-01b probe merged; sitting 1 clock not filled (`playtest/PLAYTEST_2026-12-01_sitting1.md` l.4) |
| 2 | Secretary-only start, era roles | done | D36-9a/9b commits; `professions.json` |
| 3 | Season end: final table, re-election, rollover | done (bot) | `engine/season/ReElectionManager`, `ContractManager.rollover`, `GameplayLongTests` (5 seasons x 3 seeds, Jenkins) |
| 4 | Ageing and retirement at 1 May | done | AGE-01 `66c0fc52`, `engine/season/Ageing` |
| 5 | New men every season (real first, then generated) | partial | `CandidatePools` reads men listed for the season in `people.json`; the 1889-92 men are only in staging |
| 6 | Season packs 1889-90, 1890-91, 1891-92 | **missing** | `gamedata/core/seasons/` holds 1888-89 only; staging has squads only (69/80/64 rows), no `season.json`, results, calendar |
| 7 | League of 14 in 1891-92 | **missing** | era event `league-1891-fourteen-clubs` sets `league.topDivisionClubs`; no Java reads it; vote fills only the retiring places |
| 8 | FA Cup each season with its entry and exemptions | partial | `AuthorityManager.generateNextCupStaging` copies the last edition's participants |
| 9 | Calendar per season | partial | `SeasonCalendar`/`CalendarRules`: a season without a `calendar` block reuses 1888-89's rules |
| 10 | 1889/1890 law changes (referee free kick, no goal from goal kick) | done (ECS) / n.a. (instant) | `RulesProfile.fromEra`, `RestartLaws` |
| 11 | 1891 laws in the ECS engine (penalty, nets, referee on the pitch) | done | `RulesProfile` (`penalties`, `refereeOnField`), `LawsSystem.freeKick` → `PENALTY_KICK` |
| 12 | 1891 laws in the instant result | **missing** | `InstantMatchEngine` reads no era rule; only `MatchReport` uses `EraRules.goalNets` for disputed-goal lines |
| 13 | Engine on screen = engine that calibrated (E-06) | partial | ECS opt-in; needs 7 green verdicts + producer flip (BOARD "Blocked") |
| 14 | Era events 1888-92 in the inbox | partial | G-11 works on 12 core events; 200 staged 1888-92 events, none with gameplay effects |
| 15 | Influenza 1889-90/1891-92, the 1890-91 frost | **missing** | no illness or postponement code (grep `influenza|postpon` in `engine/`: none) |
| 16 | A world beyond the League (Football Alliance 1889-92) | **missing** | `ReElectionManager` javadoc: "no other competition or level exists in the data yet" |
| 17 | What happens on 1 May 1892 | **undefined** | era event `league-1892-second-division` sets `league.divisions`; code ignores it, would roll into a one-division 1892-93 |
| 18 | AI parity (D31) | done for built systems | contracts, recruitment (SCT-03, SQD-03b), friendlies, motions (COM-01), trainers (TRN-01/02), discipline (DIS-02), delegation (DELEG-02); second eleven absent on both sides |
| 19 | Save, quit, load; old tag saves load | partial | saves v3 + `SaveMigrations`; fixtures `v1_1888-89_new_game.json`, `v0.6.1_1888-89_autumn.json.gz` (1 MB) only; no fixture past season 1; size after 4 seasons unmeasured |
| 20 | "Why" lines on results, refusals, committee | done, unplayed | WHY-01a/b, PT-C02b, NEG-UX, RET-02 |
| 21 | No dead end (INV-01) | done (bot) | `GameInvariantsNoDeadEndTest`, `HL-B3a/b` headless flows; human check 4 Dec |
| 22 | Words + stars on everything judged (D46) | partial | STATUS: referees and press have no data/UI |
| 23 | 1280x720, languages | done | UI-scale tests, 4 bundles, TXT-ES |
| 24 | Performance | partial | ECS unwatched 0.90 s/match on 4 threads (E-19e) but 2.15 s on one i5 core (`ECS_PROFILE_2026-12-02.md`); 4-season load/save time unmeasured |
| 25 | Placeholder register printed | done | PH-01: 317 unsourced numbers (`docs/data/PLACEHOLDERS.md`) |
| 26 | Hand-played script covers each season | **missing** | `docs/PLAYTEST.md` covers 1888-89 only |
| 27 | Producer says "yes, next season" after each sitting set | **missing** | sittings 2-4 not played; next playtest Fri 4 Dec |
| 28 | Mod folder for packs (MOD-01, PARITY "1.0") | missing | none |
| 29 | Stub screens (Transfers, Scouting, Staff, Board) | done (gone) | no such tables in `tables/`; the STATUS "Not built" row is stale |

## 2. Gaps ranked by what blocks finishing 1.0
1. **Season-pack definition** (rows 6, 8, 9, 17): no spec for what a 1889-92 pack holds and what the running game reads
   from it at a rollover (D17: who plays comes from the vote, never the pack). Everything below hangs on it.
2. **League rules of 1889-92 in code** (7, 17): the 1891 expansion to 14 and the end at 1892.
3. **Content for 1889-92** (5, 6, 14): squads thin (1889-90: 5 of 24 clubs empty), no results references, no season.json;
   the WS research lanes moved to 1998-2014; promotion into core waits for 16 Dec.
4. **The 1891 laws in the instant result** (12): the default path plays 1891-92 with 1888 laws until E-06.
5. **The world outside the League** (16): re-election applicants come from nowhere; losers vanish into friendlies.
6. **FA Cup per season** (8): entry list and exemptions.
7. **Era truth that changes play in seasons 2-4** (15): the flu, the frost and postponements.
8. **Saves across four seasons** (19, 24): fixtures, size, load time.
9. **Play proof** (1, 26, 27): a script for seasons 2-4 and sittings that use it.
10. **Parity polish** (18, 28): second eleven (producer queue), FAN-02, GRD-01, MOD-01.

## 3. BOOK3PRO lane cards
One lane is the engine queue (E-21j-FIX → ANIM-01 → E-21m → E-21h); these cards feed the other lane, then both once the
engine queue ends. "≥16 Dec" = needs a package or `gamedata/core` that is not B3's before then. Size ≤ 90 min each.
Kinds: **B** build, **D** design, **R** research (staging, D42), **A** analysis.

**PK-00 (D) · Season packs spec** · Player: seasons 2-4 start with their own dates, cup and new men, while who plays is
still the vote. Scope: new `docs/design/SEASON_PACKS.md` (≤120 lines): pack contents per season (`season.json` calendar +
editions as reference, cup entry/exemptions, `results.json` reference D17, squads for start-in-season only, era events
with effects), the rollover read path (`AuthorityManager.generateNextSeason`/`generateNextCupStaging`, `CalendarRules`),
the end of 1891-92 (D-1), start seasons (D-2), the core slice (D-4), cost sheet per pack. AI: same path. Data: names
the placeholder fields. Save: none. Tests: none. Done: doc merged, decisions D-1/D-2/D-4 asked. 60 min. Needs: none.

**LG-14 (B) · The League grows to fourteen** · Player: at the 1891 annual meeting the clubs vote two new places; the
1891-92 table has 14 and the fixtures 26 rounds. Scope: `engine/season/ReElectionManager`, `ReElectionRule`,
`AnnualMeeting*`, `AuthorityManager.generateNextSeason`, `engine/temporal/LeagueFixtureGenerator`. AI: every member votes
through the same weights; applicants as today. Data: reads `league.topDivisionClubs` (sourced era event). Save: none (league
clubs list). Tests: vote at 1891 → retiring places + 2; 14-club fixture count; AGM letter names the extra places;
`MenuEntriesTests` untouched. Done: a seeded game reaching May 1891 shows the extra places in the AGM scene and a 14-club
1891-92 table. 75 min. Needs: none.

**END-92 (B) · The end of the 1.0 seasons** · Player: on 1 May 1892 the season page says what comes next; the game never
breaks or silently ignores the 1892 Second Division. Scope: `engine/season` (rollover), `SeasonPage`, a letter; per D-1.
AI: n.a. Save: an optional flag. Tests: rollover 1892 unit test (no crash, the chosen behaviour). Done: D-1 answered and
built. 60 min. Needs: D-1, PK-00.

**RS-89 (R) · 1889-90 gap fill** · Player: real men in every 1889-90 squad and pool. Scope: `docs/data/staging/incoming/RS-89/`:
squads for Bootle, Darwen, Sunderland Albion, Long Eaton, Birmingham St George's; FA Cup 1889-90 entry list and
exemptions; AGM 1889/1890 dates and votes (reference); `results_1889-90.csv` in the `results_1888-89.csv` shape. AI: n.a.
Data: sourced or listed as gap. Tests: `validate_staging.py --incoming RS-89` 0 errors. Done: merged, gaps listed. 90 min.

**RS-90 (R) · 1890-91** · as RS-89 for 1890-91 (Sunderland in, Stoke to the Alliance; the frost of 1890-91 with dated
postponements as reference; cup entry; results CSV). 90 min.

**RS-91 (R) · 1891-92** · as RS-89 for 1891-92 (Stoke and Darwen elected; first penalties: count per match and named
takers, nets in use by club, for MATCH-05i calibration bands; results CSV). 90 min.

**CUP-02 (B) · An FA Cup entry each season** · Player: each season's cup has its own entrants, qualifying rounds and
exempt clubs, not a copy of last year's. Scope: `engine/cup`, `AuthorityManager.generateNextCupStaging`, `CalendarRules`.
AI: every club enters by the same rule (League + Alliance + applicants, exemptions by last season's run). Data: pack entry
list when present, else the rule (placeholder exemption count, D30). Save: none. Tests: next edition from rule; from a
fixture pack. Done: 1889-90 cup in a seeded game has its own entrant list and exempt clubs. 75 min. Needs: PK-00.

**PACK-89 (B, data) · The 1889-90 pack into core** (then PACK-90, PACK-91 the same) · Player: 1889-90 runs on its own
calendar and cup entry; the season's real men enter the pools. Scope: `gamedata/core/seasons/1889-90/` (`season.json`,
`results.json` reference), promoted men via `promote_staging.py` filter, `assign_ids.py`, `pack.json`. AI: n.a. Data: a
source per record; PH-01 refreshed. Save: data ids only (append-only `ids.json`). Tests: `validate.py`, `pytest tools/data`,
a GameData load test for the season. Done: the 1889-90 calendar and pool come from the pack in a seeded game. 90 min each.
Needs: ≥16 Dec, PK-00, RS-89/90/91, D-4.

**MATCH-05i (B) · The 1891 laws in the instant result** · Player: from 1891-92 a foul near goal can give a penalty kick,
taken by the side's best penalty man; with nets no goal is disputed; the referee's word ends appeals (fewer umpire
leanings). Scope: `engine/simulation/InstantMatchEngine`, `MatchReport` lines, `EraRules.at(date)`. AI: same engine.
Data: law dates sourced (era events); penalty rate placeholder until RS-91 gives a band. Save: none (events in the result).
Tests: 1888 fixture never has a penalty; 1891 fixture rate inside a band; CAL-00 bands for 1888-89 unchanged (re-pin only
if they move). Done: a 1891-92 report shows penalties and no disputed goals. 90 min. Needs: ≥16 Dec (instant result is WS's).

**ALL-01a/b (B) · The Football Alliance, off-screen** · Player: the Alliance table in History and the paper; its clubs
apply for League places; a club voted out joins it. Scope: a competition record + 1889-92 editions (data ≥16 Dec; code can
land first on a test fixture pack), fixtures via `LeagueFixtureGenerator`, results on the instant result off-screen,
`ReElectionManager` applicants and losers. AI: all Alliance clubs fully simulated (D31). Data: members sourced (RESEARCH_1889-90).
Save: an extra league (additive). Tests: Alliance season completes; vote draws applicants from it; day-time budget. Done: a
seeded 1889-90 shows the Alliance table. 90 + 90 min. Needs: D-3.

**FLU-01 (B) · The influenza** · Player: the winter of 1889-90 (and 1891, 1891-92) lays men low for days; the trainer's note
and the paper say so; every club suffers by region. Scope: `engine/injuries` (an illness kind beside knocks), era events
with an effect, letters. AI: all clubs, one path. Data: dates sourced (R-12/VH-1), share ill placeholder. Save: optional
fields. Tests: no illness outside a wave; bounded share; invariant (no club below eleven fit). 90 min. Needs: D-5.

**POST-01 (B) · Frost and postponements** · Player: a frozen ground postpones the match; the League match is rearranged
on a free date, the cup tie replayed later; a letter says why. Scope: `engine/temporal` (`MatchScheduler`,
`CompetitionScheduler`), `MatchWeather`. AI: every fixture, same rule. Data: chance by month placeholder; 1890-91 frost
from RS-90. Save: rescheduled date on `Match` (exists). Tests: rearrangement keeps the season end; no double booking;
INV-01. 90 min. Needs: RS-90 helps, not blocks.

**SAVE-02 (B) · Saves across four seasons** · Player: a save from any earlier tag and any season loads. Scope:
`system/save`, a test that loads every file in `test/resources/saves/`, a size probe (inbox, match logs, history) with a
prune of old read letters and unwatched ECS logs past one season. AI: n.a. Save: no version bump unless pruning needs one.
Tests: all fixtures load; prune keeps history pages. Done: size per season in STATUS; fixture-per-tag step in BUILD.md
release checklist. 75 min. Needs: none.

**AIP-01 (A) · AI parity audit** · List every player-side system and the AI path that runs it, with the class and the
test, in `docs/analysis/AI_PARITY_<date>.md` (≤80 lines); each gap becomes a fix card (D31). 45 min. Needs: none.

**PT-02 (D) · Playtest script for seasons 2-4** · Extend `docs/PLAYTEST.md`: one sitting set per season with checks for
the rollover (retired men, new men, AGM vote, re-registration), the 1891 laws (penalty in a report, nets, referee), the
Alliance and the end of 1891-92. 45 min. Needs: D-1, D-3 answers help.

**RES-01 (B) · A second eleven** (producer queue, D28 = A) · Player: a second sheet (the committee picks unless you do)
plays Saturday friendlies on the instant result; men back from injury and trialists get minutes. Scope: per PARITY RES-01
(`engine/team` crossing until 15 Dec, `engine/temporal`). AI: every League club by the same path. Data: match pay sourced
for one club, gates placeholder. Save: additive. Tests: day budget; AI picks; INV-01. 90 min (RES-02 after). Needs: none.

**FAN-02 (B) · The mood reaches the gate and the committee** · per PARITY row FAN-02. 45 min. Needs: ≥16 Dec (gate model).

**GRD-01 (B) · Ground works in the close season** · per PARITY row GRD-01 (stand, banking, fencing; club money or a
patron's loan; AI by balance). 90 min. Needs: ≥16 Dec (finances), research for the price list.

### Order for the free B3 lane (top 10)
1 PK-00 · 2 LG-14 · 3 RS-89 · 4 SAVE-02 · 5 RS-90 · 6 RS-91 · 7 CUP-02 · 8 AIP-01 · 9 END-92 (after D-1) · 10 MATCH-05i
(16 Dec) — then PACK-89/90/91, ALL-01a/b (after D-3), POST-01, FLU-01 (after D-5), PT-02, RES-01, FAN-02, GRD-01.
RS-89..91 can run as the second lane whenever the engine queue pauses (research is cheap and unblocks PACK-*).

## 4. Producer decisions (pick-lists; recommended first)
- **D-1 What happens on 1 May 1892?** **A (rec):** the season page closes the 1.0 seasons; play may go on in a one-division
  world marked "beyond the packs" (era data still applies) · B: the career ends with a final annual · C: build the 1892
  Second Division and test matches into 1.0.
- **D-2 Which start seasons does New Game offer at 1.0?** **A (rec):** 1888-89 only; later seasons are reached by playing
  on, start-in-season comes with the next pack · B: all four (needs full squads + history for each).
- **D-3 The Football Alliance 1889-92?** **A (rec):** an AI-only league simulated off-screen, its table in History and the
  paper, its clubs apply for re-election · B: none (non-League clubs keep friendlies and the cup) · C: playable, the
  secretary can take an Alliance post.
- **D-4 Which staging goes into core for 1.0?** **A (rec):** the British and Irish 1888-92 slice (clubs, grounds, men listed
  1888-92, events to 1892, places) · B: everything staged (≈3,600 men, ≈600 events; load-time and review risk).
- **D-5 Illness in 1.0?** **A (rec):** the influenza waves only, as era events with days out for every club · B: the full
  VH-2..VH-7 vices and health · C: none in 1.0.

## 5. WORKSTATION items (listed for it, not B3 cards)
- **E-06** ECS as default: 7 green daily verdicts, the producer watches three matches and flips (D33-8, D36-1).
- **CAL-1891**: ECS calibration bands for 1891-92 (penalties, nets, referee on the pitch) once RS-91 gives a reference;
  CAL-00 bands for 1889-90/1890-91 results (results CSVs from RS-89/90).
- **CAL-01** the one calibration pass over the 317 placeholders before 1.0 (economy, injuries, wages, perception,
  committee, training); FAN-02 and GATE-02 tie into it.
- **MATCH-06 / STAT-01 / R-06** orders, counts and trial scenes in the watched match after E-06.
- **CMP-02** reporter lines in the ticker; **NP-03** the paper's rest; referees and press in words + stars (row 22).
- **MOD-01** drop-in folder for language and data packs (PARITY: WS, 1.0; the pack format frozen by PK-00).
- **DEL-01** remaining delegation categories; **JOB-02** AI secretaries change posts (inbox/jobs crossing).
- **Release cuts** v0.6.2 (14-15 Dec) with a save fixture (SAVE-02 adds the "load every fixture" test).
- **STATUS truth**: the "Not built" row (stub screens) is stale; first-kick-off time to fill at the 4 Dec playtest.
- **Research lanes**: they now work 1998-2014; RS-89..91 above cover 1889-92 on B3, so WS lanes need not return there
  unless B3 asks.
