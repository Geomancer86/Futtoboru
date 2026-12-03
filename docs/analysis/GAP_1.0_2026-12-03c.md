# Gap to 1.0, fourth pass (GAP-1.0d, BOOK3PRO, 2026-12-03 night)

Checked against develop `f2f12661` (both logs to ECS-CAREER2, CAL-D, ENG-LINESMEN, D54 lane A, the WS Jenkins glance on #350).
Builds on `GAP_1.0_2026-12-03b.md` (GAP-1.0c; its 16 Dec card list stands). New since then: **E-06 is flipped** (D53 C-4/C-6,
`E06-FLIP`), so D52 Q-5 B ("1.0 waits for E-06") is met; CAL-D put the contract green (`ecs-0.38`, 4.44 g/g, H/D/A
59.5/17.4/23.1); ENG-LINESMEN is `ecs-0.39`; ECS speed is accepted as is (D53 C-9).

**Headline.** The engine is no longer the gate; **proof is**. Three things stand between develop and 1.0: (1) the **16 Dec core
push** (era params, the 1888 world gains Darwen/Newton Heath/Sunderland, four packs), (2) **the ECS default holding over five
seasons**: the career bot shows goals drifting to **5.2-5.4 a game in 1891-93 against 4.27 / 3.90 real**, and the worst match
day takes 15-20 s, and (3) **hand play** of seasons 2-5 on the jar. And one red to clear first: develop is red on 5 save
round-trip tests (Jenkins #350, WS log "GLANCE"), parked on B3 under a card that was about something else.

## 1. What 1.0 still needs, by pillar

**Era truth (laws, money, calendar of the season).**
- Core data: LG-1892a era params, FROST values, ALL-01g, PACK-89..92, the core corrections (GAP-1.0c §3). Inputs ready:
  PREP-DRY dry-runs 1889-90 into a core copy with **0 errors** (49 clubs, 21 grounds, 345 people, 418 ids), and after
  PREP-DEDUPE/2/3 `--strict` is **0 errors for 1889-90**; scoped double-squad men 0/0/1/0 (one left: sam-thomson-1862, 1891-92).
  PREP-DRY2 (running) does 1890-93 in season order on one core copy. Pack-ready blockers are only clubs not yet in core.
- Laws on ECS: 1891 penalties (ECS-PEN-TAKER), nets, the referee on the field and club linesmen (ERA-1891-VIEW, ENG-LINESMEN)
  are in. Nothing law-side is missing for 1888-93. Open check: sendings-off on ECS run 1-5 a season in the career (instant: 2),
  in an era where they were very rare: part of CAL-E below.
- Calendar: each pack has its own calendar (Q-4 A, staged). ECS-CAREER2 fixed a frost-postponed cup replay played after the next
  round's draw (both engines).

**History is the start, never the script.** Guarded (`ReferenceDataGuardTest` now also bans `SeasonHistory` outside history/).
The results CSVs may calibrate the engine in test code (D17), which is what CAL-E needs. Real figures from `docs/data/results_*.csv`:

| Season | Matches | Goals/game | H / D / A % |
|---|---|---|---|
| 1888-89 | 132 | 4.45 | 59.1 / 16.7 / 24.2 |
| 1889-90 | 132 | 4.63 | 56.1 / 17.4 / 26.5 |
| 1890-91 | 132 | 4.20 | 62.1 / 12.1 / 25.8 |
| 1891-92 | 182 | 4.27 | 62.6 / 12.6 / 24.7 |
| 1892-93 First | 240 | 3.90 | 57.9 / 19.2 / 22.9 |
| 1892-93 Second | 132 | 4.48 | 65.2 / 11.4 / 23.5 |

ECS career seed 1888 (ECS-CAREER2, `ecs-0.39`): 5.44 g/g in 1891-92, 5.18 in 1892-93, League home wins 61-64 %. Home share is
inside the real range; **goals are 1.2-1.3 a game high** by season 4 although the 1888-89 contract seed is centred (4.44). The
drift grows with seasons, so the cause is in the world state the engine reads (ratings after training/ageing/newcomers, the
1891 penalty, weaker 1892 clubs), not in the 1888 tuning. VISION "the engine on screen is the engine that calibrated" needs
this closed for every 1.0 season, not only 1888-89 (Q-9).

**One living world (AI same systems; every result from a simulation you can watch).**
- Every match, AI included, now runs on ECS; Classic stays a pickable mode and the fallback (D53). AI parity for built systems
  holds (AIP-01..04, the WS crossings TRN-02/RES-02/GATE-02/GRD-02).
- **Wall time a player waits:** ECS days are ~12.5x the instant result (1.38 s mean v 110 ms in the bot career); bot seasons take
  521-629 s; the **slowest day is 15-20 s** (Sat 2 Feb 1889 at 15-17 s on 16 threads; 20 s in 1892-93 with 28 League clubs, the
  Alliance and friendlies). PERF-2 cut the cut-down day to 3.8 s wall. C-9 rules out a perf pass; the open choice is what a
  busy Saturday shows and whether AI friendlies stay on ECS (Q-8).
- Viewer: ANIM-08/09, VIEW-NOKEEPER, VIEW-PERF (median 0.5-0.8 ms/frame), GFX-FALLBACK, WATCH-QOL, ECS-CMD are in. UX-D9:
  match-UI polish for both the watch screen and the Classic screen is still to card (WS).
- Injuries on ECS 1.19/match after CAL-D (instant 0.95); every rate placeholder (CAL-01).

**Playable (VISION 1-4).**
1. Kick-off within 15 min: first measured by a person at the **4 Dec playtest** (jar built Friday night, C-3; now on ECS, PLAYTEST
   "Variant E" becomes the main path).
2. Every season to its end: ECS career green 1888 → 1 Jun 1893, deterministic, but on the **stubbed** 1892 era, which formed a
   **Second Division of 9, not 12** (Darwen, Newton Heath, Sunderland not in core). LG-1892h-ON must show 12 after ALL-01g.
3. A "why": WHY-AUDIT closed 7 bare refusals. FAN-02/GRD-01/02 carry why lines.
4. Save/load: **develop red on 5 save round-trips** ("a second save is the same text": TurnProfessional x2, Signings, Perception,
   CandidateSources). ECS world saves ~29.0 MB projected for 1892 v the 30 MB ceiling; **1893 unmeasured** (second division,
   test matches, reserves). No ECS-world fixture in `test/resources/saves`; v0.6.2 fixtures after the 14-15 Dec tag.

## 2. Cut proposal and critical path

**In 1.0** (seasons 1888-89 to 1892-93, ECS default, Classic as a mode): everything merged today; the 16 Dec core push; CAL-E
(per-season goals inside the bands); the ECS soak through 1892-93; saves under 30 MB at May 1893 on ECS; UX-D7 squad depth (in);
UX-D9 match-UI polish (both screens); call-ups (D44-1, merged); hand-played sittings 2-9 (PT-02 sittings 2-8 plus one 1892-93 sitting, added to PLAYTEST.md after PACK-92) and their fixes (D31).

**Moves to 1.x:** D54 lane B UX substrate (forward nav, sortable tables, context menus; UX-D4/D6 already say mid/later) ·
MOD-01b data-pack loader · the Guided world (D48) · club stature (D50 CG-D3) · a playable national side (D44-2) · GRD-03, TRN-03,
RES-03, WLD-01 · ECS perf option C (lower update rate, C-9) · promotion of non-1.0 research (modern clubs, South America; D43) and
calendar-year seasons · any 1889-93 squad beyond the source ceiling (Q-6 A: the generator fills).

**Critical path (dates are proposals):**
| Date | Step | Owner |
|---|---|---|
| Fri 4 Dec | SAVE-RED fixed (develop green); playtest sitting 2 on the ECS jar | B3 / producer |
| 5-15 Dec | PT4-FIX lanes; CAL-PROBE → CAL-E; DAY-WAIT probe → MD-WAIT; SAVE-93 probe; TM-NEUTRAL; PREP-DRY2 | B3 + WS |
| Mon 14 - Tue 15 Dec | v0.6.2-alpha tag (WS), then SAVE-FIX-062 + ECS fixture | WS / B3 |
| Wed 16 Dec | LG-1892a + FROST, ALL-01g (2 halves) | B3 |
| Thu 17 Dec | REPIN-16, core corrections, PACK-89 | B3 |
| Fri 18 - Mon 21 Dec | PACK-90, PACK-91, PACK-92a/b, LG-1892h-ON on ECS (Second Division 12, save <= 30 MB) | B3 (WS glances Jenkins) |
| Wed 23 Dec | **v0.7.0-alpha = 1.0 content complete** (five seasons in core, ECS default) | B3 |
| 28 Dec - 10 Jan | producer sittings 2-9 (seasons 1-5), fixes the same day; ECS four-season nightly + 1892-93 | producer, both |
| **Fri 15 Jan 2027** | **1.0** if: the sittings answer "yes", 7 consecutive green dailies on ECS, CAL-E green | producer flips the tag |

Slack: the date slips week for week with the sittings, not with code. If CAL-E is not green by 23 Dec it becomes the top item of
the 28 Dec week; 1.0 does not ship with an uncalibrated season (VISION Done).

## 3. Cards (each <= 45 min, D41; B3 never edits `match/ecs/**` or the viewer, WS owns them)

**BOOK3PRO** (in order; bugs first, D31):
| # | Card | Goal / done when | Min | Model |
|---|---|---|---|---|
| 1 | **SAVE-RED** | the 5 save round-trip reds of #350 green ("a second save is the same text": map order or a transient field in TurnProfessional/Signings/Perception/CandidateSources); root cause in one line | 45 | opus |
| 2 | **PT4-FIX** (reserve, n lanes) | each 4 Dec playtest bug fixed with a unit + headless test | <= 45 each | sonnet |
| 3 | **TM-NEUTRAL** | a test match or replay neutral ground is in another town than both clubs and >= 15 km (placeholder) from each club's own ground (Bootle v Long Eaton not at Anfield); `GroundPlaces` town check + test over seeds 1-6 | 30 | sonnet |
| 4 | **CAL-PROBE** | ECS career harness (`League1892CareerBotTest -Dbot.engine=ecs`) writes per season: League goals/game split open play / penalties / set pieces, H/D/A, mean XI rating per club tier, dismissals, injuries, beside the CSV row above; report to WS. Harness only | 45 | sonnet |
| 5 | **DAY-WAIT** | the same harness lists the 10 slowest days: date, matches by kind (League, cup, Alliance, friendly, reserves), wall s; report to WS for Q-8 | 30 | sonnet |
| 6 | **SAVE-93** | ECS-world save size at 1 May 1893, seed 1888, in the career harness (probe, slow); <= 30 MB or a named grower to WS | 30 | sonnet |
| 7 | **PREP-DRY2** (running) | dry runs 1890-91/91-92/92-93 0 errors; sam-thomson-1862 and the Forest 1893-98 tom-mcinnes rows fixed | 45 | sonnet |
| 8 | **SAVE-FIX-ECS** | an ECS-world mid-1889 save fixture loads in `SaveFixturesLoadAllTests`; then SAVE-FIX-062 after the v0.6.2 tag | 30 + 45 | sonnet |
| 9-18 | **16 Dec core push** (GAP-1.0c §3): LG-1892a + FROST · ALL-01g-1 · ALL-01g-2 · REPIN-16 · core corrections · PACK-89 · PACK-90 · PACK-91 · PACK-92a · PACK-92b | as GAP-1.0c | 45 each | sonnet; REPIN opus |
| 19 | **LG-1892h-ON** | stub-free career on the core era, instant **and** ECS variants (slow, Jenkins); Second Division of 12; SAVE-93 assert | 30 | sonnet |
| 20 | **SIT-FIX** (reserve, 28 Dec on) | sitting bugs, same day | <= 45 each | as needed |

**WORKSTATION** (owner of `match/ecs/**`, the viewer and the match-day hub):
| # | Card | Goal / done when | Min |
|---|---|---|---|
| W1 | **CAL-E1** | contract gains per-season bands from the results CSVs (Q-9) and a season-4 world state (ratings after three rollovers); red is expected | 45 |
| W2 | **CAL-E2** | find the drift lever from CAL-PROBE (rating growth seen by the engine, penalty rate, finishing v era nets) and bring 1891-93 to the bands; goldens re-pinned once | 45 (+45) |
| W3 | **MD-WAIT** | a busy match day shows "results coming in" (the day's other results as they finish, the player's first), never a frozen screen; headless flow test (Q-8 A) | 45 |
| W4 | **ECS-SOAK3** | four-season nightly extended to 1892-93 after PACK-92 (two divisions, test matches); hard fails only | 30 |
| W5 | **UX-D9a / UX-D9b** | match-UI polish: watch screen, then the Classic screen (UI_UX_PARITY lane C items) | 45 each |
| W6 | **VERDICT-7** | daily verdict triage until 7 consecutive green on ECS (VISION Done) | 15/day |
| W7 | **v0.6.2 tag** | 14-15 Dec, with the release notes' UI/UX parity line (UX-D10) | 45 |

## 4. Producer questions (only where the plan cannot decide)
- **Q-8 The busiest match days on ECS take 15-20 s (mean day 1.4 s; C-9 accepted the per-match speed).**
  **A (rec):** keep ECS for every match and show the wait as play: a "results coming in" panel (MD-WAIT), no perf lane ·
  B: AI clubs' friendlies and non-League matches play on the instant result (amends D53 C-4 "every match"; cuts the busy days,
  breaks "every result from a simulation you can watch" for those) · C: reopen a perf lane only for days over 10 s.
- **Q-9 What calibrates seasons 2-5.** The ECS career scores 5.2-5.4 a game in 1891-93 against 4.27 / 3.90 real.
  **A (rec):** per-season bands from the real results CSVs (goals +/- 0.4, H/D/A +/- 5 points per season; 1892-93 First and
  Second apart), checked on a season-4 world · B: one band (4.45; 59/17/24) for every season, only a drift cap of +0.5 ·
  C: calibrate 1888-89 only; later seasons are what the world makes of it.
- **Q-10 1.0 date and how much hand play.**
  **A (rec):** v0.7.0-alpha on 23 Dec is content complete; the producer plays sittings 2-9 from 28 Dec to 10 Jan; **1.0 on Fri
  15 Jan 2027** after 7 green dailies on ECS · B: 1.0 on 23 Dec with bot proof for seasons 3-5 and one hand-played sitting
  per season later as 1.0.x (amends VISION "Done") · C: no date; 1.0 when the sittings say yes.
