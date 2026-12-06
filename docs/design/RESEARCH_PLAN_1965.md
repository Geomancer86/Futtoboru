# Research plan for the 1965-66 era (DSN-1965-RES, D72)

Status: **design only, nothing researched or built.** Written 2026-12-06 against develop `69227b26a` and research
`a8d0f0781`; the data and tools named below were read, nothing was run. Gap analysis: the local PM page
`futtoboru-private/modern-era/1965-66.html` (§6 "Data: what research has to produce"). Read with ROADMAP D72 (tiers,
Q1-Q6), D61 (manifest, gates G0-G6, levels L1-L3), D62 + [RATINGS_FROM_EVIDENCE.md](RATINGS_FROM_EVIDENCE.md), D65/D67
(generated fill counts at L1/L2), D30 (placeholder data allowed), D57 (free sources only), D17 (results are reference).

Siblings written in parallel, referenced and not repeated here: COMPETITIONS_V2 (pyramids, cup formats, qualification),
WORLD_1965 (country list, historical states, calendars, currencies), CONTINENTAL_CUPS (EC, CWC, Fairs, Mitropa,
Libertadores, Intercontinental), TRANSFERS_ABROAD, ERA_RULES_1946_1966, MANAGER_CAREER, NATIONAL_SIDES, ECONOMY_1965.
This page says **what research must deliver for them, in which order, from which sources, to which gate**.

Producer's priority, D72: **gameplay > research.** The 1965 research covers teams, players and results (so strength can be
measured and calculated) plus whatever a rule or a gameplay element needs. Wherever a randomised `placeholder` (D30) or a
`generated` value (D65) lets gameplay land sooner, it is used, labelled, and replaced later by sourced values.

Facts marked *(verify)* are from general reference or the gap page and go to a research card before any data is staged.

## 1. What exists today (the starting point)

| Piece | Where | State | Limit |
|---|---|---|---|
| 1965-66 season shell | `docs/data/staging/seasons/1965-66/season.json` | `countries: ["england"]`; 5 editions (League Div 1-4, FA Cup 1965-66); `calendar` with opening day `unverified` | England only; no League Cup, Charity Shield, Scotland, Argentina, Europe |
| 1965-66 squads | `docs/data/staging/seasons/1965-66/squads.json` | 19 clubs: 11 English League squads from Wikipedia/club season tables (R-809, R-810: Liverpool 15, Everton 27, Stoke 24, Northampton 29, West Ham 24, Arsenal 22, Villa 21, Man Utd 20, Man City 21, Huddersfield 21, Birmingham 22); 8 cup-final XIs only (Sheffield Wednesday, Real Madrid, Partizan, Independiente, Inter, Zaragoza, Athletic, Dortmund) | 80 of 92 League clubs have no squad (Sheffield Wednesday a final XI only); no evidence rows (apps/goals), no positions, no ratings |
| England 1965-66 tables | `docs/data/league_table_1965-66_{first,second,third,fourth}.csv` | all four divisions | the strongest strength input we have |
| England 1965-66 results | `docs/data/results_1965-66_{first,second}.csv` | 462 + 462 rows, undated, Wikipedia grid | Div 3-4 results missing |
| Neighbouring squads | `staging/seasons/1964-65/` (9 cup XIs), `1965/` (Independiente, Peñarol `curcc`, Santos, Vasco), `1960-61`..`1962-63` (research branch) | final XIs only | never copied into 1965-66 (lane-brief rule: a squad lists only men a source places there) |
| Argentina Primera | `docs/data/{league_table,results}_<YYYY>_argentina*.csv` | develop to 1950; **research to 1960** (R-873, R-879); R-883 (1961-65) running | Primera only; no Primera B/C/D, no interior leagues; `tools/data/build_foreign.py` turns them into `foreign/argentina.csv` |
| Other LATAM | Rio, São Paulo, Uruguay, Chile, Peru, Paraguay, Mexico, Colombia, Ecuador, Bolivia, Venezuela | research to 1950-60 (R-864..R-882) | the chronological loop reaches 1965 in a few days at its current pace |
| Scotland | `scottish_results_*`, `scottishcup_*` | to 1938-39 | 1939-65 empty |
| Europe outside Britain | staged clubs: Germany 119, France 96, Spain 76, Italy 72, Netherlands 70 (of 4,935 staged clubs) | founding-era clubs, champions to ~1914 | no 1965 club lists, tables or squads |
| People | `staging/people.json` 48,836 men | mostly 1888-1939 | 1965 men: a few hundred |
| Workflow | `docs/data/staging/PLAN.md` (loop, lane brief, queue), `tools/data/staging.py` (fold, corrections, dedupe, validate, status, promote) | proven over ~880 batches | every 1965 batch uses it unchanged |
| Gates and fill | `tools/data/pack_gate.py` (G1-G3 thresholds L1-L3), `gen_fill.py` (D65 `generated` men, births, ratings), `ratings_from_evidence.py`, `rating_review.py`, `build_start_pack.py`, `promote_season.py` | built for one English pyramid | no tier profiles, no AI-league level, no strength file |

Not a source: `docs/archive/pm-research/project-management/ANALYSIS_TOTAL_FOOTBALL_ERA_1960_1969.md` (pop history with
errors, e.g. cards in 1966; the gap page already rejected it).

## 2. Scope per tier (what "done" means for research)

| Tier | Countries (D72 Q1) | Research delivers | Generated fill (D65) allowed for |
|---|---|---|---|
| **T1** | England (Div 1-4, 92 clubs), Scotland (Div One 18, Div Two 19 *(verify)*), **Argentina at England depth**: Primera (18 in 1965, 20 in 1966 *(verify)*), Primera B, Primera C, Primera D / aficionados and the affiliated interior leagues as research finds them | every club, ground, capacity; full squads (20-30 men) with evidence rows; every result of 1965-66 (Argentina: 1965 and 1966 calendar seasons); cups; managers and chairmen; non-League/feeder clubs as names | births, positions and ratings of men a source names but does not describe; squad top-up to 11 only where no source exists (lower Argentine divisions most likely) |
| **T2** | Italy, Spain, West Germany, France, Netherlands, Portugal | top flight: clubs, grounds, squads (sourced), full results and tables; second tier: club list + final table | second-tier squads entirely; top-flight births/positions/ratings |
| **T3** | rest of UEFA, CONMEBOL 9 (Brazil as state leagues + Taça Brasil), Mexico | club list + final table (results where RSSSF prints them); 3-6 sourced stars per club (internationals, cup-final XIs) | the whole squad around the sourced stars, banded by club strength (§4) |
| **T4** | rest of FIFA | national side: 1965-66 results (World Cup qualifying, friendlies), a squad of names where a free source prints one | everything else; strength from results only |

History 1939-65 (Q5): per country of T1-T3, **final tables, champions and cup winners only**, no squads. T4: none beyond
what NATIONAL_SIDES needs (World Cup results). The chronological loop (D56) keeps producing earlier seasons; 1939-65 is
covered by it for LATAM and by the history batches of §3.4 for Britain and Europe.

## 3. Batches per tier, in priority order

Order rule: **strength inputs first** (clubs, then results/tables, then squads with evidence), then **rules research**,
then **grounds and finances**, then history. Inside a tier, the cheapest batch that unblocks a gameplay lane goes first.
Card ids are in §8; the PM gives each card its `R-<n>` id when it enters the PLAN.md queue.

### 3.1 T1 (England, Scotland, Argentina)

1. **England Div 3-4 results 1965-66** (the only missing English results). Wikipedia grid pages, RSSSF; files
   `results_1965-66_third.csv`, `results_1965-66_fourth.csv` in the existing column shape.
2. **England squads + evidence, Div 1-2** (44 clubs, 33 without a full squad, and evidence for the 11 that have one): club
   season pages (squad statistics table = apps and goals, i.e. the R-702 evidence row directly), Neil Brown's post-war
   League players database *(verify fetch)*. One row per man: `{person, season, club, leagueApps, leagueGoals, cupApps,
   caps, honours, captain, source}`; position per man (R-701 shape). Batches of ~8 clubs.
3. **England squads + evidence, Div 3-4** (48 clubs), same method; thinner sources, expect generated births.
4. **Scotland 1965-66 structure**: club list, Div One/Two tables and results, Scottish Cup and League Cup (sections then
   knockout) results; new files `scottish_results_1965-66.csv` / `league_table_1965-66_scottish-*.csv` (names to match
   the COMPETITIONS_V2 ids). RSSSF, Wikipedia, londonhearts.com (proven source) for Hearts and opponents.
5. **Scotland squads + evidence** (37 clubs): club season pages, fitbastats-type club sites *(verify which are free)*,
   Neil Brown's Scottish list *(verify)*.
6. **Argentina Primera 1965 + 1966**: R-883 delivers 1965 tables/results; add 1966 (20 clubs) and the squads of both
   seasons. es Wikipedia season pages, RSSSF, Historia y Fútbol, club pages; Boca 1965, Racing 1966 *(verify)*.
7. **Argentina Primera B 1965 + 1966**: club list, tables, results, promotion. RSSSF "Argentina second level" pages,
   es Wikipedia `Campeonato de Primera B 1965` *(verify page names)*; file `results_1965_argentina-b.csv` (the
   `argentina-aaaf` naming precedent).
8. **Argentina Primera C and D / aficionados 1965-66**: clubs and tables first, results where printed, squads only where
   printed (expect none: generated squads, labelled). Then **interior leagues** (Rosario, Córdoba, Santa Fe, Mendoza,
   Tucumán *(verify which existed and were affiliated)*): names + champions first, depth as found.
9. **T1 cups**: FA Cup 1965-66 rounds (staged edition exists; check rows), League Cup 1965-66 (two-legged final,
   WBA *(verify)*), Charity Shield 1965 (Man Utd v Liverpool shared *(verify)*), Scottish cups, Argentine cups
   (none in 1965 per the gap page *(verify)*).
10. **T1 managers, chairmen, staff** (MANAGER_CAREER needs one manager per club and a board): club season pages and
    club history sites; secretaries kept where printed.
11. **T1 rules research** (feeds ERA_RULES_1946_1966): Scotland's substitutes 1965-66 *(unverified on the gap page)*,
    the League's 1965 injury-only substitute rule wording, re-election votes 1966, transfer deadline, Argentine rules
    1965 (substitutes, no relegation 1965-66, foreign-player rule, promotion from B) *(verify all)*.
12. **T1 grounds**: capacity in 1965, floodlights (date installed), record attendance to date; most English grounds are
    staged with an earlier capacity, so this is mostly a dated capacity row per ground.
13. **T1 finances** (feeds ECONOMY_1965): wage bands after the 1961 abolition, admission prices, pools/fixture copyright
    money, typical fees; one sourced value per band is enough (D67: inherited/generated counts at L1/L2).

### 3.2 T2 (Italy, Spain, West Germany, France, Netherlands, Portugal)

1. **Top-flight club lists, final tables and full results 1965-66**, one country per batch: it/es/de/fr/nl/pt Wikipedia
   season pages and RSSSF. Files `results_1965-66_<country>.csv`, `league_table_1965-66_<country>.csv` (the
   `league_table_1940-41_mexico.csv` precedent).
2. **Second-tier club list + final table** (Serie B 20, Segunda 2×16, the five Regionalligen, Division 2, Eerste
   Divisie, Segunda zones *(verify sizes)*), no results needed beyond what the table gives.
3. **Top-flight squads + evidence**: national-team and club pages, it Wikipedia season pages (`rosa` tables),
   bdfutbol.com (Spain, apps per season) *(verify fetch)*, fussballdaten/weltfussball-type sites only if they pass
   the fetch tool without a bot check (D57; the lane brief bans circumvention). ~102 clubs, batches of ~6.
4. **Domestic cups 1965-66**: Coppa Italia, Copa del Generalísimo, DFB-Pokal, Coupe de France, KNVB Cup, Taça de
   Portugal: rounds where printed, finals with XIs (the European entry list depends on them).
5. **T2 rules**: foreign-player rules (Italy closing in 1966, Spain closed except oriundos, FRG 2 per club, Portugal
   colonial players, France *(verify all; France and Portugal unverified on the gap page)*), FRG salary and fee caps
   *(verify)*, substitutes per league (Italy: injured keeper only *(verify)*). Hand to ERA_RULES / TRANSFERS_ABROAD.
6. **T2 grounds** (capacity 1965) and one wage/price anchor per country (ECONOMY_1965).

### 3.3 T3 (AI top flights) and T4 (national sides)

1. **T3 club list + final table 1965-66** (or calendar 1965 for USSR, Nordics, LATAM), one region per batch (Nordic,
   Central, East bloc, Balkans, LATAM 1-2, Mexico). RSSSF first; results only where RSSSF prints a grid.
2. **T3 sourced stars**: men in the 1965-66 internationals and the continental-cup XIs (CONTINENTAL_CUPS lists the
   ties). 3-6 per club; everything else generated by strength band.
3. **T3 domestic cup winners** (qualify for the CWC / Libertadores) and champions (qualify for the EC).
4. **T4 national-side results 1965-66** (World Cup 1966 qualifying and finals, friendlies, Home Championship) and squads
   of names where printed; NATIONAL_SIDES owns the format, this plan only fetches results and names.

### 3.4 History 1939-65 (Q5: tables, champions, cup winners)

| Scope | Content | Source | Notes |
|---|---|---|---|
| England 1939-65 | wartime regional champions 1939-46, League tables 1946-65 (4 divisions incl. 3N/3S to 1958), FA Cup winners, League Cup 1961-65 | Wikipedia season pages, RSSSF | ~20 seasons × 4 tables; no results, no squads |
| Scotland 1939-65 | wartime leagues, tables 1946-65, Scottish Cup, League Cup winners | as above | |
| Argentina 1961-64 | already in R-883 (results too, chronological loop) | RSSSF | Primera B/C history: champions 1939-64 only |
| T2 countries | champions, cup winners, final top-flight tables 1946-65 (wartime gaps written as such) | RSSSF, Wikipedia | Bundesliga starts 1963; Oberliga champions 1947-63 *(verify)* |
| T3 countries | champions and cup winners 1946-65 | RSSSF | one line per season |

## 4. How strength is calculated from results

Strength has **two consumers** and two different rules.

**Men with evidence (T1, T2 top flights, T3 stars):** the D62 method unchanged
([RATINGS_FROM_EVIDENCE.md](RATINGS_FROM_EVIDENCE.md) §3): sub-scores availability, output, caps and honours as
percentiles in the season's position pool, confidence c, shrinkage toward the club-and-position prior
(`clubMean(position) - 0.15`, §3.2/§3.4), key centre `9 + 10 R`, age split §3.5. Club finish is never an input, only a
review flag (D62 Q7, D39). Two 1965 adaptations, both for the build card, not decided here: (a) the pool is **per
country** (an Italian cap and a Scottish cap are not one pool), then countries are aligned by the club-strength anchor
below; (b) the honours list gains the League Cup and the continental cups (weights at the D62 Q3 review).

**Clubs and generated men (T1 lower Argentine divisions, T2 second tiers, T3 whole squads):** a **club strength** file
computed from 1965-66 results, used **only** to set the band of generated men and the AI's team level, never to move a
man with c >= 0.5:

1. **Within a league:** an Elo-style pass over the season's results in date order (undated rows: round order, else grid
   order with home/away symmetry), start 1500, K tuned once on England 1965-66 where full squads exist; leagues with
   only a final table use points per game and goal difference (a least-squares rating from the table: goals for and
   against per game, home advantage removed).
2. **Across divisions of one country:** promoted/relegated clubs carry their rating; the gap between divisions is the
   mean rating change of movers in their first season (1962-66 tables, from the chronological history).
3. **Across countries:** anchor on the 1962-66 European Cup, CWC and Fairs Cup ties and the Libertadores 1962-66
   (results from CONTINENTAL_CUPS research), plus 1965-66 internationals for T4. A country's offset = mean residual of
   its clubs' ties; countries without ties take their confederation's mean minus a small step.
4. **Output:** `docs/data/staging/proposed/club_strength_1965-66.json`: `{club, league, rating, percentile_world,
   percentile_league, games, method: results|table|anchor|placeholder, sources}`. Percentile maps to the generated band
   (tier 1-5 of RAT-02, key centre `9 + 10 * percentile`), so a generated Real Madrid reserve is better than a generated
   Malta starter.
5. **Check:** for T1 England, the strength from results and the mean R of the evidence-rated XI must rank the 92 clubs
   similarly (Spearman ≥ 0.7 as a review flag, not a gate); disagreements go to the D62 hand review list.

D17 is kept: results are reference data. They calibrate generated strength (the E-05 calibration use), they never
script a played match. Whether this use is inside D17/D62 is open question Q1.

## 5. Sources (free only, D57)

| Source | Use | Note |
|---|---|---|
| RSSSF (rsssf.org) | tables and results for nearly every country, Argentina's lower divisions, cups, continental cups, internationals | first choice for structure; the proven LATAM source of R-864..R-883 |
| Wikipedia (en, es, it, de, fr, nl, pt, sv, pl...) | season pages (tables, grids), club season pages (squad statistics = evidence), player articles (births, positions) | cross-check every table against RSSSF, as R-870 did |
| Wikidata SPARQL | births by name + club (lane brief method, `p:P54/ps:P54`) | best for the living, who have dated articles |
| Club history sites (evertonresults.com and similar), londonhearts.com | squads, apps, line-ups | only if they pass the fetch tool without a bot check |
| Neil Brown's post-war English and Scottish League player database *(verify site and fetch)* | apps/goals per man per club per season | would cover T1 Britain evidence in a few batches |
| bdfutbol.com (Spain), it Wikipedia `rosa` tables, Historia y Fútbol, albicelestes.com (Argentina) | T2/T1 squads and apps | *(verify fetch for each)* |
| National archives and libraries, free: Delpher (Netherlands newspapers), Gallica (France), Hemeroteca Mundo Deportivo, La Stampa archive, Biblioteca Nacional de Maestros / BN Argentina digital press *(verify what is online for 1965)* | rules, wages, prices, attendances, line-ups the web lacks | slow; use for rules and finances, not squads |
| Dead or excluded | paid archives (British Newspaper Archive and similar), any site behind a bot check or paywall, spoofed headers, mirrors around a block (R-11 and R-31 precedents) | listed in each batch RESEARCH.md when hit |

Rule from the lane brief applies unchanged: a web search summary is not a source; stage only what a fetched page prints.

## 6. Labelling: sourced, placeholder, generated

| Label | Where | Meaning | Counts toward |
|---|---|---|---|
| `verified` / `unverified` confidence + `sources` | every staged record (D14) | a page printed it | all gates |
| `inherited` (source line names the sourced earlier record) | ground capacity, wage band, prices (D67) | a sourced value from the nearest earlier year carried forward | L1/L2, not L3 |
| `placeholder` (D30) | a gameplay value with no source yet, e.g. a missing opening date, a club colour | made up by hand to unblock a lane, listed in `docs/data/PLACEHOLDERS.md` | L1 only (G2.placeholder caps: 10% / 3% / 0%) |
| `generated: true` on a person, `source: "generated D65 ..."` on a rating (`tools/data/gen_fill.py`) | men, births, ratings the generator makes | seeded, deterministic, never overwrites a sourced value; UI shows it (`Provenance.madeUp`) | L1/L2 (D65), not L3 |
| `method` in `club_strength_1965-66.json` | club strength | results / table / anchor / placeholder | review only |

Real names (Q3) come only from sources, the living included; a generated man gets a generated name, never a real
player's. A squad is never copied from another season; a man found in 1964-65 and 1966-67 but not printed for 1965-66
stays out (or goes to the RESEARCH.md as a lead).

## 7. Gates per tier (D61 G0-G6, levels L1-L3)

| Gate | T1 England / Scotland | T1 Argentina | T2 top flight | T2 second tier, T3 | T4 |
|---|---|---|---|---|---|
| G0 scope | manifest: 8 layers, Div 1-4 + Scotland 1-2, cups | Primera + B + C + D + interior as found | 6 top flights | club list + table | national sides list |
| G1 completeness | L2: 100% clubs, grounds, capacity, towns; men11 100% sourced; L3 men14 | L2 for Primera + B; L1 for C, D, interior (generator fills squads) | L2: men11 sourced 100% | "AI level" *(new, Q2)*: clubs + table 100%, generated squads | names + results |
| G2 accuracy | births ≥ 70%, positions ≥ 90%, placeholders ≤ 3%, ratings ≥ 80% (generated counts, D65) | same at L2 for Primera; L1 numbers below | L1 numbers (births 50%, positions 60%) at first, L2 later | sourced stars tagged; strength method present | n/a |
| G3 rules | substitutes, re-election, goal average, League Cup, max-wage gone (ERA_RULES events coded) | 1965/1966 no relegation, promotion from B *(verify)*, amateur/pro status | foreign rules, caps (TRANSFERS_ABROAD) | qualification fields for continental entry | n/a |
| G4 build | `build_start_pack.py` / `promote_season.py` dry run clean, `validate.py` 0 errors | same | same | same | same |
| G5 fun | playtest: a 1965-66 career in England, one in Argentina | | | | |
| G6 release | tag with the manifest page | | | | |

Target for the first 1965 release: **T1 at L2, T2 at L1, T3 at the AI level, T4 names + results.** L3 (sourced share,
hand-reviewed top 30 per country, D62 Q6) is later work and never blocks a release.

## 8. Cards (~45 min each, dependency order)

Research cards follow the PLAN.md loop (incoming folder, fold, validate). Build cards are code lanes and wait for the
design approval (D72 Q6: engine generalisation first). "Dep" lists the cards that must be merged first.

| Card | Kind | Content | Dep | Size |
|---|---|---|---|---|
| RP-00 | build | `season.json` 1965-66 widened: countries list (T1-T4 from WORLD_1965), editions per COMPETITIONS_V2 ids; staging only | WORLD_1965, COMPETITIONS_V2 approved | 1 |
| RP-01 | research | England Div 3-4 results 1965-66 | - | 1 |
| RP-02 | research | England Div 1 squads + evidence + positions (11 clubs) | - | 2 |
| RP-03 | research | England Div 1 remaining 11 clubs | RP-02 | 2 |
| RP-04 | research | England Div 2 squads + evidence (22 clubs) | RP-02 (method) | 3 |
| RP-05 | research | England Div 3-4 squads + evidence (48 clubs) | RP-04 | 5 |
| RP-06 | research | Scotland 1965-66: clubs, tables, results, cups | RP-00 | 2 |
| RP-07 | research | Scotland squads + evidence (37 clubs) | RP-06 | 4 |
| RP-08 | research | Argentina Primera 1966 tables/results (1965 = R-883) | R-883 merged | 1 |
| RP-09 | research | Argentina Primera 1965 + 1966 squads + evidence (18-20 clubs) | RP-08 | 3 |
| RP-10 | research | Argentina Primera B 1965 + 1966: clubs, tables, results | R-883 | 2 |
| RP-11 | research | Argentina Primera C, D / aficionados 1965-66: clubs, tables | RP-10 | 2 |
| RP-12 | research | Argentina interior leagues 1965: names, champions, affiliation | RP-11 | 2 |
| RP-13 | research | Argentina Primera B squads (where printed) | RP-10 | 2 |
| RP-14 | build | `tools/data/club_strength.py` + tests: §4 steps 1-2, output proposed file; England first | RP-01 | 2 |
| RP-15 | build | pack_gate tier profiles (T1 L2, T2 L1, AI level) + gen_fill banded by club strength | RP-14, Q2 | 2 |
| RP-16 | research | T1 cups 1965-66: League Cup, Charity Shield, FA Cup check, Scottish cups | RP-06 | 1 |
| RP-17 | research | T1 managers, chairmen, staff (England, Scotland, Argentina Primera) | RP-05, RP-07, RP-09 | 3 |
| RP-18 | research | T1 rules 1965-66 (substitutes, re-election, Argentine format), handed to ERA_RULES | - | 1 |
| RP-19 | research | T2 tables + results, one country per card (ITA, ESP, FRG, FRA, NED, POR) | RP-00 | 6 |
| RP-20 | research | T2 second tiers: club lists + tables | RP-19 | 2 |
| RP-21 | research | T2 top-flight squads + evidence (~102 clubs, ~6 per card) | RP-19 | 17 |
| RP-22 | research | T2 domestic cups 1965-66 (rounds, finals with XIs) | RP-19 | 2 |
| RP-23 | research | T2 rules: foreign players, FRG caps, substitutes | - | 1 |
| RP-24 | research | T3 club lists + tables, one region per card | RP-00 | 6 |
| RP-25 | research | T3 champions + cup winners (continental entry) | RP-24 | 1 |
| RP-26 | research | continental-cup ties 1962-66 results (strength anchor; shares CONTINENTAL_CUPS data) | CONTINENTAL_CUPS | 2 |
| RP-27 | build | club_strength step 3 (cross-country anchor) + world percentile | RP-14, RP-26 | 1 |
| RP-28 | research | T3 sourced stars (internationals, cup XIs) | RP-24 | 4 |
| RP-29 | research | T4 national-side results + names 1965-66 | NATIONAL_SIDES | 2 |
| RP-30 | research | T1 grounds: 1965 capacities, floodlights, records | RP-00 | 3 |
| RP-31 | research | T1 finances: wages, prices, pools money anchors (ECONOMY_1965) | ECONOMY_1965 | 2 |
| RP-32 | research | T2 grounds + money anchors | RP-19 | 2 |
| RP-33 | research | history 1939-65 England + Scotland: tables, champions, cups | - | 3 |
| RP-34 | research | history 1946-65 T2 + T3: champions, cup winners, T2 tables | - | 3 |
| RP-35 | research | births/positions sweep for T1 men without them (Wikidata) | RP-05, RP-07, RP-09 | 4 |
| RP-36 | build | 1965-66 start-pack dry run + pack_gate report per tier | RP-15, RP-35 | 1 |

Rough totals: ~105 research cards (~80 hours of lane time; at 3-5 research lanes, D61, about 3-5 working days of the
loop, interleaved with the chronological queue) and ~7 build cards. Data volume: T1 ~5,000 men (England 92 × 25 ≈
2,300, Scotland 37 × 22 ≈ 800, Argentina ~90 clubs *(verify count)* with ~1,500 sourced and the rest generated),
T2 ~2,500 sourced men, T3 ~2,000 sourced stars around ~450 clubs, T4 ~70 sides. Results: England 1,848 League matches,
Scotland ~650, Argentina ~1,500 a year across divisions *(estimate)*, T2 ~1,700, T3 tables only where no grid exists.

**Gameplay-first shortcut:** RP-01, RP-14, RP-15 and RP-36 with England's existing tables and generated squads give a
playable England 1965-66 career at L1 before a single new squad is researched; every later card raises the sourced share.

## 9. Open questions (recommended answer first)

**Decided (D73, producer 2026-12-06):** all seven as recommended.


| # | Question | Recommended | Alternatives |
|---|---|---|---|
| Q1 | May 1965-66 results set the **band of generated men and AI team level** (club strength, §4)? | **A** yes: calibration use of D17, never applied to a man with c >= 0.5, never scripts a match | B: generated men stay flat RAT-02 bands per league (Real Madrid's generated reserves = Malta's) |
| Q2 | Add an **"AI level"** below L1 to pack_gate for T2 second tiers and T3 (clubs + table + generated squads)? | **A** yes, named `AI`, shown in the gate report | B: T3 must reach L1 (sourced 11 per club: ~450 clubs, weeks of research) |
| Q3 | Which Argentine season is the 1965-66 start state? | **A** both researched: 1965 complete (strength, history) and 1966 squads in play; WORLD_1965 picks the start date | B: 1965 only; C: 1966 only |
| Q4 | Where do the 1965 batches run? | **A** a separate `RP` queue in PLAN.md, 2 of the 5 research lanes, folding to `research` like the rest | B: replace the chronological queue; C: wait until the loop reaches 1965 |
| Q5 | Evidence pool for ratings across countries | **A** per-country pools aligned by club strength (§4) | B: one world pool (caps dominate unevenly) |
| Q6 | Lower Argentine divisions with no printed squads | **A** generated squads at L1, labelled, research continues | B: hold Primera C/D out of the first release |
| Q7 | Neil Brown's database and similar per-player sites: one card to test fetch and terms before RP-02 | **A** yes, 15 minutes inside RP-02 | B: club season pages only |

## 10. Unverified facts on this page (to a card before staging)

Scotland's division sizes and substitutes rule; Argentina's 1965/1966 Primera sizes, champions and no-relegation rule,
the lower-division names and the interior leagues' affiliation; League Cup 1965-66 winner and Charity Shield 1965;
T2 second-tier sizes; Italy, Spain, FRG, France, Portugal foreign-player rules and the FRG caps; Oberliga champions
1947-63; Neil Brown's site, bdfutbol.com and the national press archives' 1965 coverage and fetchability; all counts
marked *(estimate)*.
