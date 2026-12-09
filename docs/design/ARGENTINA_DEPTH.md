# Argentina 1965+ top notch (ARG-DEPTH-DSN, D87)

Design only. Read with [START_1965](START_1965.md), [ARGENTINA_PLAYABLE](ARGENTINA_PLAYABLE.md), [WORLD_1965](WORLD_1965.md),
[ERA_RULES_1946_1966](ERA_RULES_1946_1966.md) and ARGENTINA_1967 (branch `ws/ARG67-DSN`, D85), which owns the regional leagues,
the Metropolitano/Nacional and the 1967 start (cards ARG67-xx, not repeated here). Every history item below is "to be sourced"
until research verifies it (D30, D85). Checked on `origin/develop` of 8 Dec; "not verified" means I did not open that code path.

## 1. The release checklist against Argentina (FUT-05 L1-L9; G items only where Argentina is touched)

| Item | State | Evidence |
|---|---|---|
| L1 a season finished by hand | partial: bots finish seasons, no human season yet (PR-04) | `autotest/Argentina1965SeasonBotTest`, `Argentina1965DayOneTests` |
| L2 the 1965 game speaks Spanish | missing: `sp_la` has 173 fragment files against 350 in `en_uk`; Argentine fragments exist (ARG-AI, ARG65-04/08, ARG-PLAY-3..8), most of the game is English; ES-01/02 not started | `mods/language/fragments/sp_la/`, `season-1965/text/es/history.json` |
| L3 real president and stadium, 18 clubs | partial: 7 sourced directores tecnicos, the rest of DT and comision presidents generated; all 94 grounds generated (START-89) | `season-1965/pack.json` notes, `season-1965/grounds.json` |
| L4 idols in the dressing room | partial: Primera A squads are sourced men plus generated fill (L2 for A); idol flag not checked (H-11 owns it) | `season-1965/seasons/1965/squads.json` |
| L5 pesos that mean something | partial: books in m$n at ~481 per GBP (ECO-11/15); wage bands and price curve `placeholder` | `core/countries.json`, `engine/finances/CareerCurrency.java`, `ECONOMY_1965.md` |
| L6 no England in my Argentina | partial: only two Argentine papers, both English-language 1890s ones (The Standard, Buenos Aires Herald); no 1965 paper; English cups gated by country (not verified for 1965) | `core/press/papers.json`, `engine/cup/CharityCups.java` |
| L7 the copa | partial: Libertadores 1966 entry is data (holders, champion, runner-up), groups format built; no domestic cup row for 1965 | `season-1965/qualification.json`, `engine/cup/ContinentalCups.java` |
| L8 a door for the fans | not verified (PR-10); socio dues exist (ARG65-08) | `engine/finances/MemberClubs.java` |
| L9 same day, same build | n/a to Argentina | the tag |
| G6 money with a memory | partial: m$n books yes; the 1965 peso price curve is `placeholder` | `ECONOMY_1965.md` |

Rules already in place (not checklist lines, but Argentine depth): the pase (`engine/recruitment/Pase.java`, market rows
`market-argentina-1931/1934` in `core/transfers/markets.json`), strict amateurism to 1931 (`engine/era/Amateurism.java`), the comision
directiva and its election day (`engine/committee/ComisionElections.java`), the "director tecnico" title (`engine/club/RoleTitles.java`),
calendar-year contracts and season (`ContractCalendar`).

## 2. Gaps an Argentine player notices in the first season, most visible first

1. **The text is English** around a Spanish game: letters, news, menus (L2).
2. **No clasicos.** The 94 clubs of the pack have no `rivals` row (only 15 English clubs in core have them), so River-Boca,
   Independiente-Racing, San Lorenzo-Huracan carry no extra pull, no derby tag, no crowd bonus (G-10 reads `rivals`).
3. **Grounds are generated**: no La Bombonera, Monumental, Cilindro; generated capacities; gate and fixture card look wrong.
4. **The press has no 1965 voice**: no El Grafico, Clarin, La Nacion, Cronica; the paper names are the 1890s English ones.
5. **The pase and the foreign quota are stand-ins**: the 1934 row's flat 3 foreigners a club (`foreignQuota`, placeholder), who counts as
   Argentine, the fee scale and the transfer window are unsourced. The first sale or purchase is the most visible rule.
6. **The interior clubs are idle** (12 in the pack, in no league) and no regional league runs (ARG67 owns this).
7. **The Libertadores has three Argentine routes** (holders, champion, runner-up) and a placeholder field for the other countries;
   the Argentine side meets generated opponents with no ground and no stakes beyond the table.
8. **Money feels English**: m$n sums without the Argentine price feel; admission, socio and transfer scales untuned.
9. **The 1965-66 league format**: no relegation in 1965-66 (ERA_RULES), promedios from 1957 not yet exercised by the 1965 rollover.
10. **Officials and AFA letters** (tribunal, sanctions) are English-shaped.

## 3. Cards (priority order; each under 45 min; Sonnet unless marked)

FUT-05 gaps first (01-05), then the visible gaps. ARG67 cards are named where this one needs them.

| Card | Goal | Deps | Done when |
|---|---|---|---|
| ARGD-01 ES-ARG-FIRST-HOUR | translate the Argentine career's first-hour text (day-one inbox, board, comision, transfer letters, season-start card) into `sp_la` fragments; the career runs in the player's Spanish setting | ES-01 | headless: first-hour screens in `sp_la` show no English key text (key-leak test per screen) |
| ARGD-02 GROUNDS-18 | sourced grounds of the 18 Primera A clubs of 1965 (name, city, dated capacity) replace the generated ones | RES-ARG-GROUNDS | validate + touched pytest; `Argentina1965DayOneTests` unchanged |
| ARGD-03 PRESIDENTS-18 | real comision presidents and DTs for the 18 Primera A clubs (L3) | RES-ARG-PRES | `clubs.json` rows sourced, 18 of 18 |
| ARGD-04 CLASICOS-DATA | `rivals` rows for Primera A (B and the interior where sourced), no Java | RES-ARG-CLASICOS | unit test: a rival fixture gets the G-10 bonus; validate |
| ARGD-05 CLASICO-TAG | derby tag on the fixture list, the preview letter and the paper headline, generic (England gets it too) | 04 | headless fixture-list layout test; keys in `ARGD-05.properties` |
| ARGD-06 PRESS-65 | 1965 Argentine papers as data in `press/papers.json` (dated, Spanish phrase lists); the 1890s English papers get `until` | RES-ARG-PRESS, 01 | unit test: a 1965 Argentine career reads a 1965 paper; the 1893 career still reads The Standard |
| ARGD-07 PASE-65 (**Opus**: seeded transfers, saves) | 1960s market rows: pase fee scale, foreign quota and who counts as Argentine, transfer window, dated 1965-72 in `markets.json`; no Java | RES-ARG-PASE | unit test per row shape; AI clubs on the same rows (D31); England fixed-seed run unchanged |
| ARGD-08 PESO-SCALES | 1965 m$n wage bands, socio dues, admission and transfer scale as sourced | RES-ARG-MONEY | unit test: a Primera A balance sheet in a plausible band |
| ARGD-09 LIBERTADORES-ARG | Argentine entries 1966-72 as sourced rows (the 1967+ route through Nacional/Metropolitano); opponents as named names-only clubs from the CONMEBOL list | ARG67-01b, RES-ARG-COPA | rows validate; headless: a 1966 Argentine club meets named foreign clubs |
| ARGD-10 INTERIOR-65 | interior clubs of the 1965 pack get sourced grounds and a 1965 regional league (names-only where unsourced); this is the 1965 slice of ARG67-07, do not build twice | ARG67-03, 04, 07 | an interior pick has a league and a first fixture |
| ARGD-11 AFA-OFFICIALS | Argentine officials and AFA letters (tribunal, sanctions) as dated data in Spanish voice | 01 | unit test: an Argentine sanction letter names the AFA tribunal |
| ARGD-12 RELEGATION-1965 | read the 1957 promedios and the 1965-66 rows (no relegation, 20 clubs in 1966, Colon and Quilmes up) in the rollover | none | headless rollover test: the two promoted, nobody down |
| ARGD-13 CUP-65 | whichever domestic cup research finds for 1965-72 as a data cup, or "none, sourced" in the pack notes | RES-ARG-CUP | cup row or sourced note |

Order: 01 and 07 (Opus) in parallel; then 02, 03, 04; then 05, 06, 08; then 09, 10, 11; then 12, 13.

Research asks (one lane, two reads each, D85): **RES-ARG-GROUNDS** the 18 grounds with 1965 capacity; **RES-ARG-PRES** presidents and
DTs of 1965 per Primera A club; **RES-ARG-CLASICOS** the named clasicos per club and the local pairs of the interior; **RES-ARG-PRESS**
Argentine papers of 1965 (founded date, tone); **RES-ARG-PASE** the 1965-72 pase fee scale, foreign quota and its date, naturalisation
rule, transfer window; **RES-ARG-MONEY** 1965 wages, star transfer fees, socio dues, admissions in m$n; **RES-ARG-COPA** the
1966-72 Libertadores Argentine entry rules and groups; **RES-ARG-CUP** domestic cups 1965-72.

## 4. Producer questions (one round; recommended first)

**Answered 9 Dec (D87):** Q-1 B (English default; Spanish later in settings), Q-2 A, Q-3 A amended by history (no cap printed in the AFA Crónicas 1961-72; soft labelled placeholder, ARG-QUOTA-SOFT; a per-match limit is researched), Q-4 A. Grounds research comes before presidents (producer).

1. **Language of an Argentine career (ARGD-01, L2).** A: Spanish by default when the career starts in Argentina, English one click
   away. B: English by default (D71 Q7), Spanish through the language setting. C: ask on New Game.
2. **Clasicos (ARGD-04/05).** A: data-only `rivals`, Primera A first, then B and the interior as sourced. B: Primera A only for the
   scored copy. C: the five big clubs only.
3. **Foreign quota until research lands (ARGD-07).** A: keep the labelled stand-in of 3 a club. B: no foreigners from the Argentine
   market until sourced. C: open import like England.
4. **Primera A grounds before research lands (ARGD-02).** A: ship the sourced ones, the rest keep the "generated" label already in use.
   B: wait for all 18. C: use each club's later ground as a stand-in marked `placeholder`.
