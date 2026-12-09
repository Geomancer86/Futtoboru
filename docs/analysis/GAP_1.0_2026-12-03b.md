# Gap to 1.0, third pass (GAP-1.0c, BOOK3PRO, 2026-12-03 evening)

Checked against develop after `41f427e7` (FIX-MIDRED) and WORKSTATION's 3 Dec merges (`3b015726`..`DOC-E06`), both logs, `validate_staging.py --pack-ready all`.
Replaces the card list of `GAP_1.0_2026-12-03.md`. Producer answers of 3 Dec are D52: Q-1 A, Q-2 A, Q-3 A, Q-4 A, **Q-5 B (1.0 waits for E-06)**, Q-6 A.

**Headline.** Every B3 pre-freeze code card of the last list is merged. What is left for 1.0 is the **16 Dec core push** (era params, the
1888 world gains Darwen, Newton Heath and Sunderland, four packs), **E-06** (WORKSTATION; streak 0/7, calibration red since ENG-FIX1) and **hand play**
(sitting 2 on 4 Dec onward). B3's December gameplay cards are all merged; 4-15 Dec is bugs from the playtest, a few mid-horizon cards, and
preparing every input of the 16 Dec lanes so each fits 45 minutes.

## 1. Done since GAP-1.0b (merge shas from the logs)
| Card | Sha | What |
|---|---|---|
| FOLD-92 | `d39e5c31` | six incoming packs folded into staging; merged by record id |
| VAL-03 | `361a1c38` | `season_rules.py` + `validate_staging.py --pack-ready <season\|all>`; `STRICT_SQUAD_DUPLICATES = False` until PACK-89 |
| SJ-89 / SJ-91 | `fd18e64f` / `130a176f` | staged `season.json` + `history.json` 1889-90..1892-93, own calendars (Q-4 A), cup format, the Sunderland -2 as history kind `adjustment`; `facup_1892-93.csv` |
| LG-1892h + FIX-APPLICANTS | `87d8fa52` / `cb3a9436` | 1888→1893 career bot (slow); amateur clubs no longer apply; Council refuses moves that leave a club under 11 |
| ALL-01f2 | `bccd6e45` | "Combination club" tag on New Game club step |
| FROST-01 | `650562e3` | `EraRules.frostShare(date)` code, era param `weather.frostShare` (default 1 = off); **values not in core yet** (§3 lane 1) |
| CLUB-STAGE | `e61c7708` | 7 cup clubs staged (Crusaders, Heanor, Loughborough, Marlow, Shankhouse, 93rd Highland, Kidderminster) |
| AIP-03, FIX-AIDEBT | `a353e88f`, `1e7eaf29` | AI reward raises; AI debt guard (no structural slide) |
| FAN-02 | `7cd94f11` | mood moves the gate (0.9-1.1) and the committee, every club, crowd line with why |
| GRD-01a/b | `0b4146e0` / `9caad844` | ground works by motion, committee loan, AI by balance, finish letter |
| RES-01b | `b1e6fd4e` | trialists play the second eleven; local sides; verdict letter |
| GD-PACK / GD-PACK2 | `61543a8d` / `ce2afc5c` | `GameData` reads cup `format`, `history.json`, squad `moves`, second-division edition, `level`; inert on core |
| RS-SQ90 / RS-SQ93 / RS-SQ93b | `cddb504d` / `3862d3c9` / `df2ac9e7` | squads: 1889-90 all 12 clubs >= 11 sourced; 1892-93 21 of 28 |
| FIX-MIDRED | `41f427e7` | develop red from MED-01's bone-setter fee (test-only) |
| in flight | | ROLL-TESTS, ANIM-08 then ANIM-09 (B3); GAP-1.0c (this) |

Also moved by WS (not B3's): E06-PLUMB (`ECS_BY_DEFAULT` flag exists, false), ECS-PARITY, GATE-36 (`verdict.py --gate`), E19-SOAK, ECS-SOAK2, ECS-SAVE
(29.0 MB projected 1892 vs 30 MB), ENG-FIX1, ENG-NVN, R-06, PERF-1/2, FIN-OD, DEL-01, JOB-02, MOD-01 (language packs).

**Pack-ready now** (`--pack-ready all`): 1889-90 READY (0 blockers). 1890-91: Sunderland not in core. 1891-92: Darwen, Sunderland. 1892-93: nine clubs
(Ardwick, Burslem Port Vale, Burton Swifts, Darwen, Lincoln City, Newton Heath, Northwich Victoria, Sheffield United, Sunderland). Squads: 1889-90 95% sourced;
1890-91 99%, Accrington 10; 1891-92 96%; 1892-93 87%, 7 clubs under 11 (Accrington 8, Darwen 9, Burton Swifts 5, Northwich 7, Bootle 9, Crewe 6, Walsall 4: the
generator fills, Q-6 A). Open conflicts per season: **19 / 20 / 22 / 22 double-squad men with no sourced `moves`**, 12 / 17 / 18 / 22 unapplied dedupe pairs.

## 2. What 1.0 still lacks (VISION "Playable and done" + Q-5 B)
| VISION line | State | Left |
|---|---|---|
| Playable 1: kick-off <= 15 min | built, never timed by a person | 4 Dec playtest |
| Playable 2: every season to its end | 1888-92 bot green; 1892-93 era-gated | LG-1892a (core), LG-1892h-ON, 5-season long run on Jenkins |
| Playable 3: a "why" | built systems have one; FAN-02, GRD-01 now do too | a why-audit on refusals (§4 WHY-AUDIT); Second Division screens |
| Playable 4: save/load, old tags load | SAVE-02/03 done | fixtures for v0.6.2 + a 1890-91 mid-season save; ECS-world save fixture |
| Done: packs with a source per record | staging 4 seasons ready except clubs | PACK-89..92 on 16 Dec; STRICT flip; PLACEHOLDERS (429 after FIX-APPLICANTS) printed again |
| Done: script covers each season | PT-02 written | producer plays sittings 2-8 |
| Done: engine on screen = engine that calibrated | **Q-5 B: waits for E-06** | below |
| Done: "start the next season?" yes | open | sittings |

**What 1.0 needs from E-06 (WORKSTATION's track, listed not planned).**
1. Calibration contract green again at the current `ecs-0.3x` (red since ENG-FIX1; CAL-D claimed), then `verdict.py --gate` 7/7 (now 0/7), then the producer flips `WorldOptions.ECS_BY_DEFAULT`.
2. Whole 1888-92 on ECS twice per seed without error, and 1892-93 (two divisions, test matches, Alliance level) on ECS: ECS-SOAK2 covers 1888-92 only.
3. Saves: ECS world under 30 MB through May 1893 (29.0 MB projected for 1892: 1893 adds a division, test matches, second-eleven results, so the margin is about 1 MB).
4. Wall time per match day inside the pace target (DAY-PERF: 400-600 ms/match, ok) with 28 clubs in 1892-93, not 12.
5. B3 side of E-06 (view only, no calibration): ANIM-08/09, `ViewerTickBudgetTest` stays advisory; nothing else blocks.
If E-06 slips past 23 Dec the 1.0 cut moves, it does not ship on the instant result (D52 Q-5 B); the instant result stays the default only until the flip.

## 3. 16 Dec core-push, lane order for B3 (each <= 45 min, inputs ready)
Rule: lanes 1+2 land the same day, lane 3 right after, no other core lane that day. After each merge run the four guards plus `validate.py` and `pytest tools/data`; `assign_ids.py` where a record is new.

| # | Lane | Min | Inputs already prepared (or prepared by §4 prep cards) | Done when |
|---|---|---|---|---|
| 1 | **LG-1892a** era params | 40 | `baseline.json` league: add `secondDivisionClubs 0`, `testMatchPairs 0`, `cupHolderExempt false`, `secondDivisionReElection 0`. `events.json` `league-1892-second-division` (now divisions 2, promotion TEST_MATCHES) gains `secondDivisionClubs 12`, `testMatchPairs 3`, `cupHolderExempt true` (Q-3 A: **1892 only**, so `league-1893-retain-and-transfer`, or a new `league-1893-cup-holder-exemption-ends` event, sets it false), `secondDivisionReElection 4`, `topDivisionClubs 16` (no staged `...-sixteen` event exists: check, else add the effect to the 1892 event). **`league-1898-automatic-promotion` must also set `testMatchPairs 0`** (`TestMatches` reads only `PAIRS`; Q-3 A: test matches yearly until 1898). `competitions.json`: `football-league-second` (staged, `level 2`) replaces `rules/football-league-second.json`. Tests: `EraProfileTests` at 1892-09-01 and 1898-09-01 | `EraProfileTests` green; LG-1892b/d/f/g paths fire on a seed-1888 run past May 1892 |
| 2 | **FROST values** (in lane 1's commit or its own 20 min) | 20 | `baseline.json` new group `weather.frostShare = 1`; core copies of staged events `press-1890-great-frost-begins` (25 Nov 1890, effect `weather.frostShare set 3`, Q-2 A placeholder) and `press-1891-great-frost-ends` (22 Jan 1891, `set 1`); both notes already say "PROPOSED FROST-01, to promote 16 Dec" (single 1918 source, placeholder D30). `validate_staging` rejects the effect until the baseline exists: order matters | a 1890-91 seed run has more frozen-ground postponements Dec-Jan than 1889-90; `PostponementsTests` pin |
| 3 | **ALL-01g** 1888 world | 45 (+45 second half) | Staged clubs exist: `darwen`, `newton-heath`, `sunderland` (Sunderland Albion in 1888), `sheffield-united`, `ardwick`, `burton-swifts`, `lincoln-city`. **Darwen: 2 sourced men + generated filler** (Q-1 A, marked `placeholder`, deterministic names from the surname pool, see PREP-FILL); Newton Heath 13 sourced; Sunderland per `squads.json` 1890-91 (11 sourced) back-dated with `from`. `football-alliance` record from `proposed/competition_football-alliance.json`; `alliance` contract band to `contracts.json`; era authority `football-alliance`; `founded` on Ardwick, Burton Swifts, Lincoln, Sheffield United. Half 1: clubs, grounds, men, ids. Half 2: Alliance record + authority; delete `rules/football-alliance.json` reads | `AllianceFoundingBotTest` invites 12 of 12; Darwen is electable in 1891; ids assigned |
| 4 | **REPIN-16** | 45 | list of seeded classes moved: all `BaseTest` (seed 1888 draws change with new clubs), cup entry, friendlies, pools, `GameplayMidTests`, `AiSigningRateTest`, `AiDebtGuardTests`; run only touched classes by name; no other lane the same day | guards + touched classes green |
| 5 | **Core corrections** | 30 | `proposed/core_corrections.json` (178 rows): includes the **billy-barbour-1865 correction** (born 1865 → 1865-09-21, WP; `staging.py corrections` reports it "not in people.json" because the person is core) and `ifab-1889-*` date rows; apply with `apply_corrections.py`, regenerate `PLACEHOLDERS.md` | `staging.py corrections` shows 0 held |
| 6 | **PACK-89** (1889-90) | 45 | `promote_staging.py`; READY today; PREP-DEDUPE has cleared 12 dedupe pairs and 19 double-squad men, so `STRICT_SQUAD_DUPLICATES = True` flips in this commit; `season.json`, newcomer men with `from`, `results.json` reference, events; `assign_ids.py` | `--pack-ready 1889-90` 0 blockers under STRICT; a `GameData` load test of the pack (use `GdPackTests` fixture style) |
| 7 | **PACK-90** (1890-91) | 45 | same; Sunderland now in core; Sunderland -2 stays `history.json` reference; 17 dedupe pairs, 20 double men | as 6 |
| 8 | **PACK-91** (1891-92) | 45 | 14 clubs (Darwen, Sunderland in core); 18 pairs, 22 men; VAL-03 size rule checks `topDivisionClubs 14` | as 6 |
| 9 | **PACK-92** (1892-93) | 45 + 45 | First 240 + Second 132 results, 28 clubs, 7 clubs thin (Q-6 A: **no filler in packs**, a pack squad is never start state, only sourced men enter as newcomers; the generator fills at play time); the three test matches and the May 1892 ballot stay `history.json`; two lanes: 9a clubs and men, 9b editions and calendar | `GameplayLongTests` 5 seasons with the era on; `--pack-ready all` 0 blockers |
| 10 | **LG-1892h-ON** | 30 | rerun `League1892CareerBotTest` on the core era without the stub (slow; Jenkins only); add a save-size probe (<= 30 MB at May 1893, seed 1888) and an ECS-world variant if WS provides the flag | WS glances at the next "Futtoboru DEV" build once |

Notes: the era-event notes for FROST are the only unreviewed numbers (placeholder). The 1.0 pack squads promote only sourced men, but ALL-01g's Darwen filler is the one place Q-1 A and Q-6 A meet: filler lives in the 1888 start squad (start state), never in a pack.

## 4. B3 cards, 4-15 Dec (no core data edits), in order
Bugs first. Day 4 Dec the producer's playtest report arrives; its fixes outrank everything (D31).

| # | Card | Pillar | The player sees | Min |
|---|---|---|---|---|
| 1 | **PT4-FIX** (reserve, as many lanes as the report needs) | all | the bug gone; each fix with a unit + headless screen test | <= 45 each |
| 2 | **WHY-AUDIT** (headless test + fixes) | History/One world; Playable 3 | every refusal, "cannot" or silent no-op in recruitment, contracts, committee, motions, ground works, friendlies answers with a reason line (a `Why`/because text). Test: walk the refusal paths of each manager and fail on a bare refusal | 45 |
| 3 | **PREP-DEDUPE** (staging, tools) | Era truth | none (data): apply the 12-22 dedupe pairs per season (`apply_dedupe.py`), resolve the 83 double-squad men (19/20/22/22) with a sourced `moves` entry or remove the wrong squad slot; left-over men go to a WS research card. Precondition of the PACK-89 STRICT flip | 2 x 45 |
| 4 | **PREP-FILL** (tools) | One living world | none (data): `tools/data/fill_squad.py` deterministic placeholder men for Darwen 1888 (9 men; surname/forename pools by region, birth years spread 1860-70, `placeholder`, source "generated D30/Q-1 A") written to `proposed/darwen_1888_filler.json`, with a test and `validate.py` acceptance | 45 |
| 5 | **PREP-DRY** (tools + test) | Era truth | none: dry-run `promote_staging.py` for 1889-90 into a temp copy of core, run `validate.py`, `assign_ids.py --dry`, and a `GameData` load test on it; fixes found go to the tool now, so PACK-89 is a 45-min lane | 45 |
| 6 | **GRD-02** turnstiles and gatemen | Era truth; living world (AI by balance) | in the close-season ground list a "Turnstiles" work (sourced purchase, placeholder leakage 8%): less gate money goes missing, the gate book shows "taken v counted" and why | 60 |
| 7 | **RES-02** minutes count | One living world | second-eleven minutes feed condition, marks and what judges have seen; the player sees "He has played 3 times for the reserves" on the player page and the trainer's note | 60 |
| 8 | **GATE-02b** season subscriptions and holiday prices | Era truth | at the annual meeting the secretary may propose a subscription card (placeholder prices; AI clubs by their rule), cup and holiday gate steps; the gate book says why a house was big or small | 75 |
| 9 | **ANIM-08 then ANIM-09** (claimed, view-only) | engine on screen | heading duels, keeper landing/get-up, tired men late on, wind on hair/caps | 2 x 60 |
| 10 | **SAVE-FIX-062** fixtures | Playable 4 | a v0.6.2 save and a 1890-91 mid-season save load in `SaveFixturesLoadAllTests`; cut after WS tags v0.6.2 on 14-15 Dec (bot-generated, no human) | 45 |

Reserve, if a slot is free: MOD-01b (data-pack loader in `<game>/mods/data`, loaded after core, validated by `validate.py` rules; the pack format is frozen at 1.0), SEC-01 Second Division player screens smoke test for the 1892-93 flow (headless, needs LG-1892a so it waits until 16 Dec), `ROLL-TESTS` (claimed, running).
Not for December: GRD-03 (landlord, company: to be sourced), TRN-03, RES-03, WLD-01, stature (D50 CG-D7).

## 5. Producer questions
None blocking. One real choice if it matters before 16 Dec:
- **Q-7 Cup-holder exemption data shape.** **A (rec):** `cupHolderExempt` true by the 1892 event and set false by a 1893 event (Q-3 A as written; one more dated event) · B: a one-year `until` field on the param (no new event, new code in `EraRules`).
