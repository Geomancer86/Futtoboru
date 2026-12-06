# Continental cups: club competitions across borders, as data (DSN-1965-CONT, D72)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a` (D72 + the Argentina-in-T1
amendment); the code and data named below were read, nothing was run. Read with: ROADMAP D72 (Q1 tiers, Q4 money,
Q6 engine first), the gap analysis `futtoboru-private/modern-era/1965-66.html` §3 and §5 (rows 2, 3, 5), and the
sibling designs written in parallel: [COMPETITIONS_V2.md](COMPETITIONS_V2.md) (formats, tie primitives, the
qualification graph), [WORLD_1965.md](WORLD_1965.md) (tiers, AI leagues, squads), [ERA_RULES_1946_1966.md](ERA_RULES_1946_1966.md)
(substitutes, away goals as rules), [ECONOMY_1965.md](ECONOMY_1965.md) (gates, currencies, exchange rates),
[NATIONAL_SIDES.md](NATIONAL_SIDES.md) (call-ups, the World Cup), [MANAGER_CAREER.md](MANAGER_CAREER.md),
[TRANSFERS_ABROAD.md](TRANSFERS_ABROAD.md), [RESEARCH_PLAN_1965.md](RESEARCH_PLAN_1965.md), and
[GOVERNING_BODIES.md](GOVERNING_BODIES.md) (confederations as `kind: confederation`).

Scope: this page owns **what the cross-border club competitions are** (entries, formats as data, dates, who
organises them, money, travel, news, records) and **how a club from any tier ends up playing one**. It does not
re-design generic cup mechanics (two legs, groups, play-offs: COMPETITIONS_V2), the AI-league generaliser (WORLD_1965)
or currencies (ECONOMY_1965); it names the hooks it needs from them.

Facts marked *(verify)* are from general reference and go to research (§8) before any core edit. Nothing here is
sourced yet; every number is `placeholder` (D30) until R-rows land.

## 1. What exists today (the starting point)

Expected: nothing. Found: nothing continental, a few reusable pieces, and one forgotten stub.

| Piece | Where | What it gives / what it lacks |
|---|---|---|
| Competition has one country | `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/data/Competition.java:51` (`countryId`), `:50` (`authorityId`) | no continent, no confederation; a cross-border cup cannot be described |
| Domestic cup entry rule | `.../system/data/CupFormat.java:15` | qualifying rounds + exempt rule from last season's run; no "entered by a place in another competition" |
| Tie resolution | `.../engine/cup/CupBracketManager.java:84-87` | single match, one replay, then a **random winner**; no legs, aggregate, away goals, neutral play-off, coin toss, groups |
| Neutral grounds per round | `.../engine/cup/NeutralVenues.java:38` (rules from `season.json` `neutralVenues`) | reusable for the European Cup play-off and the one-match final, but the grounds are all domestic |
| Stub | `.../engine/temporal/CompetitionScheduler.java:25-33` | `initializeCompetitions()` is empty; its comment already lists "Existing Continent Cups" |
| Continents | `futtoboru-core/src/main/resources/gamedata/core/continents.json:3-23` | the six ids exist (`europe`, `south-america`, `africa`, `north-america`...); no body, no competition points at them |
| AI league abroad | `.../engine/foreign/ForeignLeagues.java:40,48` | Argentina only, one CSV, **scores and tables, no squads**: an AI club there cannot play a real match against the player |
| Match kinds | `.../data/Match.java:248-250` | FRIENDLY, LEAGUE, CUP; a continental tie would be a CUP_MATCH with no way to tell it apart |
| Fixture tags | `.../engine/schedule/FixtureTags.java:16-19` | DERBY, CUP; no "Europe" badge |
| Travel abroad | `.../engine/travel/Tours.java:28-37`, `.../engine/travel/Travel.java:90` (`SeaLeg`) | close-season South America tour by sea, guarantee + gate share; the right shape for "an away leg abroad", but sea only, no air legs |
| Money in other currencies | `.../engine/finances/CareerCurrency.java:20-24` | display-only m$n at a fixed era rate; the engine counts in £ |
| Early cross-border club cups, staged | `docs/data/staging/era/events.json:2587` (Copa de Honor Cusenier, Nacional 3-2 Alumni), `:2612` (Tie Cup final, Rosario A.C. 4-3 CURCC), `:3482` (Tie Cup 1900) | research already holds Argentina-Uruguay club finals from 1900; nothing reads them as a competition |
| Archive analyses | `docs/archive/pm-research/project-management/ANALYSIS_GLOBAL_COVERAGE_GAPS.md:110` and siblings | pop history, not a source (the gap page says the same of the 1960s file) |

Hard-coded limits that block this page (from the gap analysis §5): `Leagues.FOOTBALL_LEAGUE`
(`.../engine/season/Leagues.java:27`), CupEntry 1888 constants, ForeignLeagues one country.

## 2. The model: a continental competition is data

### 2.1 One record per competition, one per edition

`gamedata/core/continental/<id>.json` (new folder; the pack's `continental/` overrides per start season):

| Field | Meaning |
|---|---|
| `id` | stable (`european-cup`, `cup-winners-cup`, `fairs-cup`, `mitropa-cup`, `copa-libertadores`, `intercontinental-cup`, `african-champions-cup`, `concacaf-champions-cup`, `copa-aldao`, `tie-cup`, `copa-cusenier`, `latin-cup`, `sudamericano-campeones`) |
| `organiser` | a body id (GOVERNING_BODIES §2.1 `confederation`: `uefa`, `conmebol`, `caf`, `concacaf`; or an ad hoc committee: the Fairs Cup's own organising committee, the Mitropa committee, the two national associations for the Aldao) |
| `scope` | `continent` list, or explicit `countries` (Mitropa, Aldao), or `holders-of` (Intercontinental) |
| `kind` | `playable` (the engine can play it), `ai` (simulated in the background, history and news), `news` (one line, history row; T4 and void editions) |
| `editions[]` | `{season, start, end, entries[], format, rules, final, confidence, sources}` |

`season` follows the competition, not the domestic year: `1965-66` for UEFA, `1966` for CONMEBOL. The
qualification graph (COMPETITIONS_V2) maps a domestic season key to the edition it feeds (§3.2).

### 2.2 Format as data (primitives owned by COMPETITIONS_V2)

Each round names its primitives; this page only lists the values the 1965-66 world needs.

| Primitive | Values used here |
|---|---|
| `legs` | 1 (finals of EC and CWC, Mitropa *(verify)*), 2 (all other ties) |
| `level` (how a level tie is broken, in order) | EC 1965-66: `aggregate → play-off(neutral) → coin-toss`. CWC 1965-66: `aggregate → away-goals → play-off(neutral) → coin-toss` *(verify that a play-off still followed level away goals)*. Intercontinental: `points → play-off(neutral)` (goal difference not used before 1969 *(verify)*). Libertadores final: `points → play-off(neutral)` |
| `extraTime` | in a play-off and a one-match final: yes; after the second leg: no (EC 1965-66 *(verify)*) |
| `groups` | Libertadores 1966: first-round groups, then semi-final groups with the holders joining, then a final |
| `draw` | open draw, no seeding (UEFA 1965-66 *(verify)*); regional pots where they existed (Libertadores groups by country pairing *(verify)*) |
| `final.venue` | a named neutral ground: EC 1966 Heysel, Brussels; CWC 1966 Hampden Park, Glasgow *(verify both)* |

The coin toss is a real event, not a random number: the two captains, the referee, a news line (Liverpool v Köln,
1964-65 quarter-final, decided by a toss after a 2-2 play-off in Rotterdam *(verify)*, is the template headline).

### 2.3 Rules by competition (ERA_RULES_1946_1966 owns the rule events)

| Rule | 1965-66 value | Note |
|---|---|---|
| Substitutes | none in UEFA club cups (allowed from 1967-68 *(verify)*); domestic England 1 for injury | a club that plays Saturday with a sub and Wednesday without: the team sheet reads the rule by competition, not country |
| Away goals | CWC only (first season ever); EC from 1966-67 *(verify)*; Fairs Cup *(verify)* | |
| Foreign players | no limit in the cup itself; the domestic registration decides who is eligible *(verify UEFA's registration rule)* | TRANSFERS_ABROAD owns the domestic rules |
| Points | 2 for a win in groups and the Intercontinental | `CompetitionRules` already has points |

## 3. Who plays: entry through the qualification graph

### 3.1 The edges (vocabulary from COMPETITIONS_V2; the kinds this page needs)

| Edge | From | Example 1965-66 |
|---|---|---|
| `champion` | a league, place 1 | Manchester United (England 1964-65), Kilmarnock (Scotland 1964-65) to the EC *(verify)* |
| `holder` | the edition before, winner | Internazionale, holders and Italian champions at once *(verify)*: the country's champion slot is not doubled |
| `cup-winner` (fallback `cup-runner-up` when the winner is also champion) | a domestic cup | West Ham (holders), Liverpool (FA Cup 1965) to the CWC *(verify)* |
| `runner-up` | a league, place 2 | River Plate (Argentina 1965) to the Libertadores 1966, the first year runners-up entered *(verify)* |
| `invitation` | an organiser's list with a rule: **one club per city**, the city must hold a Fairs entry (trade fair) | Leeds United, Chelsea, Barcelona, Real Zaragoza *(verify)* |
| `regional` | the organiser's member countries, places by its own rule | Mitropa: Austria, Hungary, Czechoslovakia, Yugoslavia, Italy *(verify)* |
| `winner-of` | another continental edition | Intercontinental: EC winner + Libertadores winner |
| `withdrawal` | a dated data row that empties a slot | Brazil out of the Libertadores 1966 *(verify)*; East bloc clubs withdrawing from the 1968-69 EC (later packs) |

Collision rules, in order: a club qualifies for one UEFA cup only (EC > CWC > Fairs); the slot it leaves falls to
the next edge in its country (cup runner-up for the CWC; next league place for the Fairs invitation). Each fallback is
a data field on the edge, not code.

### 3.2 Season keys across calendars

The domestic season key and the edition key differ, and both directions occur:

| Domestic season | Feeds | Played |
|---|---|---|
| England / Scotland / T2 Europe 1964-65 (Aug-May) | UEFA 1965-66 | Sep 1965 - May 1966 |
| Argentina 1965 (Mar-Dec), T3 CONMEBOL 1965 (calendar year) | Libertadores 1966 | Feb - May 1966 *(verify)*, i.e. at the start of their own 1966 season |
| USSR, Nordics 1964 and 1965 (calendar year) | UEFA 1965-66 | the 1964 season's champion enters 1965-66 *(verify the cut-off per country)* |
| EC 1965-66 + Libertadores 1966 | Intercontinental 1966 | Oct 1966 *(verify)* |

The graph stores each edge as `{fromCompetition, fromSeasonKey, place, toCompetition, toEditionKey}`; the resolver
runs when the feeding season closes, so an Argentine club knows in December it plays the Libertadores in February.

### 3.3 The player's club and AI clubs, same path (D31)

The player's club is entered exactly as any club is: the edge fires, the entry list gets the club id, an inbox
letter arrives (§6). Nothing is offered or declined in 1965 (entry was obligatory for champions *(verify: Chelsea
had withdrawn in 1955 under League pressure, the precedent)*). An optional `pressure` hook lets a body forbid entry
in a Living world; Historical follows the record.

- **England / Scotland career (T1):** EC, CWC, Fairs. Never the Libertadores.
- **Argentina career (T1, D72 amendment):** a playable Argentine club that finishes first or second in the
  calendar-year Primera plays the Libertadores the following February, then possibly the Intercontinental. In
  Historical 1966 the entrants are Boca Juniors (champions 1965) and River Plate *(verify)*; Racing win the 1966 league
  and so play (and historically win) the 1967 Libertadores and the 1967 Intercontinental against Celtic *(verify)*: a
  playable Argentine career can meet a playable Scottish club in October 1967.
- **T2 clubs:** play all UEFA cups with full squads (WORLD_1965 gives them squads).
- **T3 clubs:** see §5.
- **T4 countries:** `kind: news` competitions only; their entrants are names on a history row.

## 4. Calendar: continental slots against domestic fixtures

| Rule | Detail |
|---|---|
| Reserved dates | each edition carries round windows (`round → [first-leg week, second-leg week]`); UEFA ties on Wednesdays (some Tuesdays/Thursdays) *(verify)*; the domestic fixture generator treats a reserved week as midweek-busy for entrants only, never moves Saturday league games |
| The real dates as a target | the edition's windows come from the record; a tie's exact day is agreed by the two clubs (an inbox choice for the player, a rule for AI: the home club picks inside the window) |
| Clash with a domestic replay or a postponed match | the continental tie wins the date; the domestic game is re-fixed (the existing postponement path) |
| Calendar-year South America | Libertadores rounds sit in Feb-May; the Argentine Primera generator reads them as reserved midweeks in its own March start. A Libertadores semi-final group against Argentine league rounds is the 1966 crunch the player should feel |
| Intercontinental | two legs plus play-off in Sep-Oct; for a European entrant it falls in the autumn of the next domestic season |
| National sides | NATIONAL_SIDES owns call-ups; a continental tie and an international in the same week: the international wins for T4/T2 call-ups in 1965 *(verify)*, a news line explains the weakened side |
| Fixture badge | a new `CONTINENTAL` tag beside DERBY and CUP (`FixtureTags.java:23`), word from the competition's short name |

## 5. How a T3 AI club is strong enough to play

A T3 country has an AI top flight with generated squads around sourced stars (WORLD_1965). For a continental tie
against a playable club that is not enough on its own: today an AI abroad has scores only (`ForeignLeagues.java:40`).

1. **Squad on entry, not on draw.** When an edge puts a T3 club in an edition, the club gets a full match squad
   (WORLD_1965 generator: sourced stars first, generated fill labelled `placeholder`, D65). Done once at entry, saved
   with the club; the squad then ages and plays its own league like any AI squad.
2. **Strength from the record, not from tier.** The squad's mean rating is pulled toward a target from
   `strength = country base + league position + continental record`. Country base comes from results in the
   competitions themselves 1955-65 (Benfica, Partizan, Dukla, Vasas are strong; Luxembourg and Malta champions are not
   *(verify the list)*); research supplies one number per country-season, calibrated against real aggregates (D17:
   results to measure strength only, never replayed). This is the same calibration WORLD_1965 needs for transfers.
3. **AI vs AI ties** run on the cheap result model (the one ForeignLeagues uses for its generated seasons), seeded
   per tie (`seed.fork("cont:<edition>:<tie>")`); a tie with a playable club uses the full match engine.
4. **T2 clubs** are already squads; no step 1.
5. **Generated label.** A tie whose AI side is mostly generated players shows the D65 mark on the fixture card, so
   the player knows "Vasas" is Vasas in name, results and strength, not yet in names of men.

Divergence: entries follow the game's own league tables once the world diverges (WORLD_DIVERGENCE); the real winners
remain as history rows. In Historical, AI-vs-AI ties may be pinned to their real results while no playable club is
involved *(open question 2)*.

## 6. Travel, money, press

### 6.1 Travel

| Item | 1965-66 |
|---|---|
| Mode | air for most European legs (charter; Munich 1958 still in memory), rail/sea for short ones; air within South America; the existing `Travel` grows an `air` leg beside `SeaLeg` (`Travel.java:90`) |
| Days away | from distance and mode; an away leg costs the club the preceding league fixture's rest (fatigue as in `Tours`) |
| Who pays | each club pays its own travel *(verify for UEFA 1965-66)*; Libertadores travel heavy, part met by CONMEBOL *(verify)* |
| Hosts | away hotel and training ground as flavour lines; hostile receptions in South America (Libertadores and the 1967 Intercontinental) as news, never as engine modifiers in the first build |

### 6.2 Money (ECONOMY_1965 owns the numbers and the currency engine)

- **Gates:** the home club keeps its home leg's gate *(verify)*; play-off and final gates split by the organiser's rule
  (data field `gate` as in `NeutralVenues.Gate`), minus the organiser's percentage *(verify UEFA's levy)*.
- **Currency:** a gate in Lisbon is in escudos, a Libertadores gate in Montevideo in Uruguayan pesos; the ledger books
  the club's own currency at the dated rate (Q4: real multi-currency accounts). Until ECONOMY_1965 lands, the
  `CareerCurrency` display path (`CareerCurrency.java:20-24`) shows them and the engine counts in £.
- **Bonuses:** the board's "Europe bonus" to players and the wage clause as MANAGER_CAREER / ECONOMY_1965 define them.
- **TV and floodlights:** first-leg evening kick-offs need floodlights (gap analysis §4); TV fees are ECONOMY_1965.

### 6.3 Press and inbox

| When | What the player gets |
|---|---|
| Feeding season closes | letter from the organiser: "entered in the European Champion Clubs' Cup 1965-66", dates of the draw |
| Draw | draw letter + headline; the opponent's card: country, league place, strength stars (STARS.md), generated mark |
| A month before | travel arrangements choice (fly the day before / two days before; cost vs fatigue); the opponent's scouting note if the club has a scout (MANAGER_CAREER) |
| Match | continental match report; foreign press line in the opponent's paper (English text, D71 rule) |
| Level after two legs | play-off venue letter; on a toss, a coin-toss scene: the player calls (flavour only, same seeded result) |
| AI rounds | one-line results in the paper's "Abroad" column; the rest of the bracket on the competition screen |
| News-only competitions | African Cup of Champions 1966 final, CONCACAF 1965 declared void: one line each, on the real date |

## 7. History records

- **Competition history rows** (Q5 style, no squads): winners, runners-up, score of the final, venue, per edition,
  from the first edition to the start season. They load as history, never as fixtures.
- **Club honours:** an honour row per win and per final; the club page lists "European Cup: winners 1966".
- **Records the game keeps live:** biggest win, top scorer per edition (sourced where research has it, generated
  otherwise with the mark), first club of a country to reach a final, the player's career continental record.
- **Coefficients are not 1965:** UEFA coefficients start 1979 *(verify)*; no ranking table in this era, only the record.

### 7.1 Earlier eras as data (for the 1888-1939 packs and history)

| Competition | Years | Entry | Use in the game |
|---|---|---|---|
| Tie Cup (Copa de Competencia Chevallier Boutell) | 1900-1919 *(verify)* | Argentine clubs + Rosario + Montevideo clubs | staged finals (`events.json:2612`, `:3482`); **playable** for an Argentine career that reaches 1900, as a cup with a cross-border final |
| Copa de Honor Cusenier | 1905-1920 *(verify)* | Argentine and Uruguayan cup winners | staged final (`events.json:2587`); playable final for the Argentine winner |
| Copa Aldao (Copa Río de la Plata) | 1913, 1916-1920s, then irregular to 1955 *(verify all)* | Argentine champion v Uruguayan champion | one-match or two-match final, playable for the Argentine champion; history rows otherwise |
| Mitropa Cup | 1927-1940, then from 1955 *(verify)* | Central European clubs by country slots | `ai` + history: no T1 country is a member; an Italian T2 club in the 1960s can enter |
| Coupe des Nations | 1930, Geneva *(verify)* | invited champions | history row |
| Sudamericano de Campeones | 1948, Santiago *(verify)* | South American champions; Vasco da Gama won, River Plate took part *(verify)* | history row; a playable Argentine champion of 1947 in a Living world may be invited (open question 7) |
| Latin Cup | 1949-1957 *(verify)* | champions of Spain, Italy, France, Portugal | history row |
| European Cup, CWC, Fairs Cup | 1955-56, 1960-61, 1955-58 first edition *(verify)* | as §3 | history rows before the start season |
| Copa Libertadores | 1960 *(verify)* | champions (runners-up from 1966) | history rows 1960-65 |
| Intercontinental Cup | 1960 *(verify)* | as §3 | history rows 1960-65 |

The early cups are exactly the same data shape as 1965 (edges, editions, format), which is why Q6 (engine first)
pays twice: the Tie Cup is the first cross-border competition a player can meet, in an Argentine 1893 career.

## 8. Research rows (to RESEARCH_PLAN_1965; batch ids from the research loop)

| Row | Content |
|---|---|
| CONT-R1 | 1965-66 entry lists, rounds, dates, results of EC, CWC, Fairs, Mitropa 1966; the play-off and coin-toss rule text |
| CONT-R2 | Libertadores 1966: entrants, groups, dates, venues, the Brazilian withdrawal; Intercontinental 1966 rule text |
| CONT-R3 | winners tables 1913-1965 for every row of §7.1, with finals' scores and venues |
| CONT-R4 | country strength base 1955-65 from continental results (§5 step 2), one number per country-season |
| CONT-R5 | money: who kept the gate, organiser levy, who paid travel, prize money if any (UEFA, CONMEBOL) |
| CONT-R6 | the African 1966 and CONCACAF 1965 news lines with dates |

## 9. Build cards (45-minute lanes, dependency order)

Sizes: S one session, M a long one, L must be split. Every card keeps current saves loading and the domestic tests
green; new numbers are `placeholder` (D30). Prerequisites from siblings are named in Depends.

| # | Card | Size | Depends | Content |
|---|---|---|---|---|
| CONT-01 | Continental schema + loader | S | none | `gamedata/core/continental/*.json` per §2.1; `tools/data/validate.py` checks organiser, scope, edition keys; no gameplay; one file (`european-cup`, history only) |
| CONT-02 | History rows + screen | S | CONT-01, CONT-R3 | winners tables load as history; a read-only Continental tab on the Competitions screen; club honours rows; headless layout test (D46) |
| CONT-03 | Confederations as bodies | S | CONT-01, GBH-02 | `uefa`, `conmebol`, `caf`, `concacaf` (+ Fairs and Mitropa committees) as `kind: confederation`; `organiser` resolves |
| CONT-04 | Edition season keys | S | CONT-01, COMPETITIONS_V2 graph card | domestic season key ↔ edition key mapping incl. calendar-year countries (§3.2); unit tests per row of the table |
| CONT-05 | Entry edges | M | CONT-04 | `champion`, `holder`, `cup-winner` + fallback, `runner-up`, `winner-of`, `withdrawal`; the one-UEFA-cup collision rule; seeded test builds the 1965-66 EC list from staged 1964-65 tables |
| CONT-06 | Fairs invitation + Mitropa regional | S | CONT-05 | `invitation` with the one-club-per-city rule and a city list; `regional` slots |
| CONT-07 | Match kind + badge | S | CONT-01 | continental ties distinguishable from domestic CUP ties (a competition-kind field, no new save version if avoidable); CONTINENTAL fixture tag |
| CONT-08 | Calendar slots | M | CONT-04, COMPETITIONS_V2 scheduler card | reserved weeks per round; domestic generator avoids them for entrants; clash re-fix path; calendar-year Argentine test |
| CONT-09 | Tie rules wired (EC/CWC) | M | CONT-05, COMPETITIONS_V2 two-leg + play-off + coin-toss cards | `level` chains of §2.2 read from data; neutral play-off via NeutralVenues with foreign grounds; coin-toss event + news |
| CONT-10 | Squad on entry for T3 | M | CONT-05, WORLD_1965 squad generator | §5 step 1-2: squad at entry, strength target from CONT-R4; generated mark on the fixture card |
| CONT-11 | AI-vs-AI ties | S | CONT-09 | seeded result model per tie; whole bracket runs in the background; paper "Abroad" lines |
| CONT-12 | Rules per competition | S | CONT-09, ERA_RULES card for subs | no subs in UEFA cups 1965-66, away goals CWC only; team sheet reads the competition |
| CONT-13 | Travel abroad by air | S | CONT-09 | `air` leg beside `SeaLeg`; days away, fatigue, cost; travel-choice inbox letter |
| CONT-14 | Gates and foreign currency | M | CONT-09, ECONOMY_1965 currency card | home gate, neutral split, levy; bookings in the club's currency at the dated rate |
| CONT-15 | Inbox and press | S | CONT-09 | entry letter, draw letter + opponent card, match report, foreign press line, news-only competitions (African, CONCACAF void) |
| CONT-16 | Libertadores 1966 | M | CONT-05, CONT-08, COMPETITIONS_V2 groups card | groups, semi-final groups with the holders, final + play-off; Argentine career test: Boca/River enter in Feb 1966 |
| CONT-17 | Intercontinental | S | CONT-16, CONT-09 | `winner-of` both; points then play-off; autumn slot |
| CONT-18 | Live records | S | CONT-11, CONT-02 | edition winners appended to history at the final; club honours; career continental record on the manager page |
| CONT-19 | Early Argentina-Uruguay cups | M | CONT-09, Argentine packs | Tie Cup, Cusenier, Aldao as playable for an Argentine career (staged rows `events.json:2587/2612/3482` promoted); history rows for Mitropa, Latin Cup, Sudamericano |
| CONT-20 | Headless season test | S | CONT-05..15 | bot plays a 1965-66 English champion's season through the EC (D46 auto test; "play the real game" after) |

Order: CONT-01, then 02/03/04/07 in parallel; CONT-05 after the COMPETITIONS_V2 graph; 06, 08, 09 next; 10-15 in
parallel once 09 is in; 16-17 for the Argentine career; 18-20 last. CONT-19 can start as soon as CONT-09 lands
and serves the 1888-1939 Argentine packs before the 1965 pack exists. Research CONT-R1..R3 runs beside CONT-01..05.

## 10. Open questions for the producer (recommended answer first)

**Decided (D73, producer 2026-12-06):** all nine as recommended.


1. **Which cups are playable in the first 1965 build?** *Recommended: EC, CWC, Fairs, Libertadores, Intercontinental
   playable; Mitropa `ai`; African and CONCACAF `news`.* Alternative: EC + Libertadores first, the rest `ai`.
2. **Historical AI-vs-AI ties: real results or simulated?** *Recommended: simulated from the start season (D17,
   results measure strength only); real winners stay as history before it.* Alternative: pin real results while no
   playable club is in the tie, until the bracket diverges.
3. **T3 squads: at entry or for all T3 clubs?** *Recommended: at entry (§5), so a few dozen clubs a season get full
   squads.* Alternative: every T3 club gets a squad at start (heavier pack, simpler code).
4. **Historical withdrawals (Brazil 1966, later East bloc 1968):** honour as dated data? *Recommended: yes in
   Historical; rolled in Living.* Alternative: never withdraw anyone.
5. **Coin toss as a scene the player calls?** *Recommended: yes, flavour only, the result is the seeded draw.*
   Alternative: a news line only.
6. **Fairs Cup invitation rule for a diverged world:** *Recommended: the highest-placed club of a Fairs city not in
   the EC or CWC, one per city, the city list as data.* Alternative: fixed real invitees only.
7. **Invitations to one-off tournaments (Sudamericano 1948, Coupe des Nations 1930) in a Living world:**
   *Recommended: history rows only in the first build; a playable invitation later.* Alternative: invite the player's
   champion club when its country took part.
8. **Early Argentine cross-border cups (Tie Cup 1900+, Cusenier, Aldao) in the Argentine packs before 1965:**
   *Recommended: yes, CONT-19 right after CONT-09.* Alternative: history rows only until the 1965 pack ships.
9. **Prize money and TV abroad:** *Recommended: gates only until CONT-R5 finds a source.* Alternative: placeholder
   prize money now.
