# Argentina 1967: the regions, the Nacional and a 1967 start (ARG67-DSN, D85)

Producer, 8 Dec: "the 1967 Nacional needs to be spot on, and maybe the 1967 season pickable too, so players can do e.g.
Talleres de Cordoba or Belgrano or Newell's or Colon or Rosario Central, if historically correct". This page covers
what exists, the data shape (D80: data only), the start card, the research we need, the build cards and the questions.
Read it with [ERA_RULES_1966_1972](ERA_RULES_1966_1972.md) §5 (ER66-06..06c), [COMPETITIONS_V2](COMPETITIONS_V2.md) §2.5
and §3, [START_1965](START_1965.md) (track ARG65) and [WORLD_1965](WORLD_1965.md) §3.2. **No history on this page is a
fact for the game.** Every club, year and route is "to be sourced" until research verifies it (§4). Nobody may assume that
a club played in the 1967 Nacional.

## 1. What the code does today

| # | Where | What it does | Problem |
|---|---|---|---|
| A1 | `ForeignLeagues.java:805` `SPLITS` | `argentine-primera-division` splits from 1967 into `argentine-metropolitano` + `argentine-nacional`, default openings 3 Mar / 8 Sep, Nacional of 16 | **D80 breach**: competition ids and the year are Java literals (3 of the file's ratchet count) |
| A2 | `ForeignLeagues.java:814` `SPLIT_DATES` | printed openings 1967-72 per competition | **D80 breach**: dated data in Java, not seen by the ratchet (int arrays, not `LocalDate.of`) |
| A3 | `ForeignLeagues.second()` (AI digest, careers without Argentina) | Nacional = the Metropolitano's top 16; the javadoc says "no interior club is in the game yet" | wrong field, and the note is stale |
| A4 | `ArgentineSplitYear.java:380` `INTERIOR` | interior clubs of each Nacional 1967-72 by club id (1967: Central Córdoba SdE, Chaco For Ever, San Lorenzo MdP, San Martín Mendoza, from es Wikipedia) put straight into the Nacional | **D80 breach**: club ids per year in Java; they never earn the place; the ratchet does not count club ids, so it misses this |
| A5 | `ArgentineSplitYear.java:395` `METRO_PLACES` + `ZONES`, `NACIONAL_PER_ZONE`, `NACIONAL_CLUBS`, `FINAL_GROUND_CLUB` | 6 per zone (13 in 1969), 16 clubs, final at San Lorenzo's ground | **D80 breach**: one country's format in a class named after it |
| A6 | `PyramidRollover` | generic: reads `auto` up/down counts; the Argentine counts 1965-72 come from `season-1893/pyramids.json` `argentina-afa` links | fine; it does not play Reclasificatorio/`promocion` (placeholder) |
| A7 | `season-1893/pyramids.json` `argentina-afa` | levels 1-4 (Primera, B, C, D) from 1965 | no regional pyramid, no feeder, no link from any region to the Nacional |
| A8 | `foreign/leagues.json` + `tools/data/build_foreign.py` | Argentina's AI seasons from `foreign/argentina.csv`; the builder knows the `_metropolitano`/`_nacional` file names | `ARGENTINA` constant in the builder too; no regional league entry |
| A9 | `season-1965` pack | 94 clubs: Primera A 18 + B 23 + C 18 + D 21, and 12 interior clubs (Talleres, Belgrano, San Martín Tucumán, Central Córdoba SdE, Independiente Rivadavia, Gimnasia Mendoza, Chaco For Ever, San Martín Mendoza, San Lorenzo MdP, Kimberley, Desamparados, Huracán I. White) | the interior clubs are **in no league**: idle until a Nacional calls them; grounds are generated (START-89, placeholder D67); Instituto, Racing (Córdoba), General Paz Juniors, Atlético Tucumán, Sportivo Guzmán, Olimpo and Central Norte are missing |
| A10 | `season-1965/qualification.json` | one row: the Libertadores 1966 (CONT-16a) | `Qualification` (C2-13) is already read by the engine, but no row targets the Nacional; `LEAGUE_PLACE` has no zone selector |

Missing pieces: **regional leagues** (bodies, pyramids, editions, fixtures), **the Torneo Regional** (the interior's
qualifier; staging RP-ARG65REG reads it as 21 league winners in 4 groups, with the group winners going to the Nacional;
unverified), **a qualification link** from Metropolitano zone places and from Regional results into the Nacional,
**interior grounds**, and a **1967 start pack**.

## 2. Data model (D80: data only, nothing per country in Java)

1. **Regional bodies and leagues.** Each provincial league is an `authorities.json` body with `kind: "regional"` (the
   kind already exists) and dated `nameHistory` (staging: Tucumán's body in 1965 was the Federación Tucumana, and the
   Liga Tucumana only dates from 1977). One `pyramids.json` pyramid per body (COMPETITIONS_V2 §3: separate pyramids, no
   link to the AFA pyramid), with dated `levels` (`from`/`until`) and competitions such as `liga-cordobesa-primera`.
   Membership per year comes from season-pack editions, like the AFA divisions. A league with no sourced club list is
   `feeders` (names only) for that year.
2. **The split as data.** The manifest entry `argentine-primera-division` gets a dated `split` block
   (`from`, `first`, `second`); the competitions `argentine-metropolitano`/`argentine-nacional` get dated `format` blocks
   with `opening` MM-DD per year (A2), `stages` (zones, semi-finals, final, `finalGround`), and `table`. `ArgentineSplitYear`
   becomes a generic `SplitYear` that reads them (a later card).
3. **Nacional entry = `qualification.json` rows** (the existing graph, `engine/cup/Qualification`), dated per year:

```json
{ "to": "argentine-nacional", "from": "1967", "until": "1967", "count": 16, "qualificationDay": "08-20",
  "edges": [
    { "source": "LEAGUE_PLACE", "competition": "argentine-metropolitano", "perSection": true, "places": [1,2,3,4,5,6] },
    { "source": "STAGE", "competition": "argentine-torneo-regional", "stage": "GW" } ],
  "fallback": "NEXT_PLACE", "sources": ["(to be sourced)"], "confidence": "placeholder" }
{ "to": "argentine-torneo-regional", "from": "1967", "until": "1967",
  "edges": [ { "source": "LEAGUE_PLACE", "pyramid": "argentina-liga-cordobesa", "level": 1, "places": [1],
               "season": "previous" } ] }
```

   New fields: `perSection` (places in each zone), `season` (`current`|`previous`: which league season feeds the entry;
   to be sourced per league), and `GW` (group winners) as a `STAGE` value. Then a club **earns** its place, and the
   interior ids leave Java (A4). Until the Regional is played (ARG67-05), an interim `INVITATION` edge with the sourced
   `clubs` keeps today's behaviour (no change to seeded runs).
4. **The Torneo Regional** is a competition record (`argentine-torneo-regional`) with dated `format`/`stages` (groups,
   then finals, venues): data like any cup. The Promocional (staging: losing finalists) is the same shape, if Q-ARG67-5
   says so.
5. **AI runs every regional league** in every career whose world holds Argentina at full depth (1965 and 1967 starts),
   at the depth Q-ARG67-2 picks, on the regional body's calendar. The digest path (A3) reads the same qualification rows,
   so Argentina outside Argentine careers gets the right 16 names.
6. **Interior grounds**: sourced `grounds.json` rows replace the START-89 generated ones, with dated capacity where
   research has it.

## 3. The 1967 Argentina start card

- New Game season step: a card **"1967 (Argentina)"**, from a new pack `season-1967` (`startSeasons ["1967"]`,
  calendar year, `startAt: "opening"`, D82: opening day by default; for which opening, see Q-ARG67-4).
- **Every sourced club is pickable**: the Metropolitano clubs, Primera B/C/D as sourced, and each interior club whose 1967
  membership of a regional league is sourced. A club with no sourced 1967 league is not offered (Q-ARG67-6). Whether
  Talleres, Belgrano, Newell's, Colón or Rosario Central fit, and where, is for research to say. The 1966 rollover of
  the 1965 pack has Colón promoted, but 1967 still needs its own source.
- An **interior club starts in its regional league**. Its season goal is the real route of that year as the data gives
  it ("win the league, then your Regional group, to reach the Nacional"). The board's objective and the news read the
  same qualification rows. AI interior clubs chase the same route (D31).
- **Explainer line**, built from the qualification graph (not one text per club), on the New Career club card and on
  the league detail screen. For example: "Talleres play the Liga Cordobesa. Its champion goes to the Torneo Regional; the
  group winners join the Nacional in September." Keys go in `mods/language/fragments/en_uk/ARG67-08.properties`.
- A 1965 career reaches 1967 with the same structure: its regional leagues have been running since 1965.

## 4. What research must give (per club and per year, 1965-1970, verified = two reads that agree)

Research lanes are on it now (staging `RP-ARG65REG`, unmerged and mostly single reads). Everything below is **to be
sourced**:

1. **Regional leagues per year**: body name by date, first-division club list, final table (or champion at least),
   season dates, and how the league is affiliated to the AFA.
2. **The feed**: which league season (current or previous) put a club into the Torneo Regional of year Y, how many places
   each league had, and any eliminatoria before the Regional.
3. **Torneo Regional per year**: entrants, groups, rounds, dates, venues, results, who went to the Nacional and who went
   to the Promocional.
4. **Metropolitano 1967**: zones (in the code already), final tables, the 12 Nacional places by zone; **Nacional 1967**:
   the 16 clubs with the route of each (two reads), fixtures and dates.
5. **Per pickable club**: the 1967 league, ground (name, city, dated capacity), colours, president, director técnico,
   and sourced men for the 1967 squad (the rest are generated fill, D65).
6. **AFA clubs' reserve sides in local leagues** (staging: "Unión (Reserva)" won Santa Fe 1963-66, and Newell's won
   Rosario in 1965, one read): what played, and whether it could qualify.
7. **Missing interior clubs** (Instituto, Racing, General Paz Juniors, Atlético Tucumán, Sportivo Guzmán, Olimpo,
   Central Norte, ...): club records, founded dates, grounds.

## 5. Cards in build order (each under 45 min; Sonnet unless marked)

| Card | Goal | Size | Deps | Done when |
|---|---|---|---|---|
| ARG67-01 SPLIT-DATA | `SPLITS` + `SPLIT_DATES` into the manifest `split` block and the competitions' dated `format` openings; `ForeignLeagues` reads them; lower `hardcode-baseline.json` | S | - | ratchet lower for `ForeignLeagues`; same openings in a unit test |
| ARG67-01b NAC-QUAL (**Opus**: seeded order) | `METRO_PLACES` + `INTERIOR` into `qualification.json` (interim `INVITATION` edge); `Qualification` gains `perSection`; `openNacional` calls `Qualification.resolve` | M | 01 | same 16 clubs in the same order for 1967-72 on a fixed seed; constants gone |
| ARG67-02 SPLIT-GENERIC | `ArgentineSplitYear` → `SplitYear` reading `stages`/`finalGround` from data; `PRIMERA`/`FINAL_GROUND_CLUB` gone | M | 01b | the class has no country literal; split tests green |
| ARG67-03 REG-SCHEMA | `regional` bodies + per-body pyramids + `season` field in loader and `validate.py`; no behaviour | S | - | validate passes a sample regional pyramid; pytest by file |
| ARG67-04 REG-RUN (**Opus**: saves) | world builder plays every regional pyramid of a full-depth country (generic, by `kind: regional`); a 1965 save without them gains them on load | M | 03 | headless: a 1965 world has regional leagues with fixtures; an old save loads |
| ARG67-05 REGIONAL-CUP | `argentine-torneo-regional` record + stages; qualification rows league → Regional → Nacional replace the interim edge | M | 01b, 04 | an interior club that wins its league and group plays the Nacional; AI the same |
| ARG67-06 DIGEST-NAC | `ForeignLeagues.second()` reads the Nacional rows (names from the data) | S | 01b | digest Nacional lists the sourced interior names |
| ARG67-07 REG-DATA-65 | promote the verified regional leagues, clubs and grounds for 1965-66 (data card, `assign_ids.py`) | M | 03, research | validate + touched pytest; PLACEHOLDERS left to PM |
| ARG67-08 PACK-1967 | `season-1967` pack: season.json (calendars, opening), editions, sourced squads + fill (generalise `fill_arg65.py` by year) | M | 07, research | New Game lists "1967 (Argentina)"; layout count +1 |
| ARG67-09 START-UI | New Career: interior clubs grouped by league, explainer line from the graph; league detail line | S | 05, 08 | headless New Career + league detail layout tests |
| ARG67-10 ROUTE-GOAL | board objective, news and inbox for "reach the Nacional" from the graph; AI parity | S | 05 | unit test: objective text and outcome from a qualification row |
| ARG67-11 KICKOFF-67 | `NewGame1967ArgentinaHeadlessTest`: Talleres-like interior pick to its first regional match, instant + ECS | S | 08-10 | test green |

## 6. Producer questions (recommended option first)

**Round 1**
1. **Q-ARG67-1: how the Nacional is entered.** A: rows in `qualification.json` (the existing graph: zone places + Regional
   group winners). B: a new pyramid link kind `entersTournament`. C: both, with the pyramid link as the readable view.
2. **Q-ARG67-2: depth of the regional leagues in Argentine careers.** A: full (fixtures, squads, instant result) where
   the club list is sourced, names-only where it is not. B: quick (results and tables, no squads). C: digest (a seeded
   table only).
3. **Q-ARG67-3: which regional leagues.** A: every league that fed the Torneo Regional 1965-70, as sourced. B: the big
   five first (Córdoba, Tucumán, Mendoza, Santa Fe, Rosario), then the rest. C: only the leagues of the clubs you named.
4. **Q-ARG67-4: start day of a 1967 career.** A: the Metropolitano's opening for every club; an interior club's league
   opens on its own sourced day. B: each club's own competition opening. C: 1 January.

**Round 2**
5. **Q-ARG67-5: the Torneo Regional.** A: played in full (groups and finals); the Promocional comes later. B: played,
   with the Promocional too. C: entrants only, with a digest result.
6. **Q-ARG67-6: clubs with no sourced 1967 league.** A: not pickable; pickable clubs get generated fill (D65) where
   their men are not sourced. B: every club in the world pickable, with a "generated" label. C: Metropolitano and
   interior clubs only.
7. **Q-ARG67-7: AFA reserve sides in local leagues.** A: an AI-only reserve entry that cannot qualify. B: left out. C: a
   full second team of the AFA club.
8. **Q-ARG67-8: the later formats.** A: 1967 first, then the 1968-69 Nacional, then the zoned 1970-72 formats as
   later cards. B: all of 1967-72 now. C: 1967 only.
