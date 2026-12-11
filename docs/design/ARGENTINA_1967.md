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
3. **Nacional entry = whatever history did, per year (D85 Q-1).** Each year from 1967 to 1972 gets its own dated rows
   in `qualification.json` (the existing graph, `engine/cup/Qualification`). Where a sourced rule does not fit the
   rows, the rows are extended: zone places, Torneo Regional winners, invitations / *plazas fijas*, play-offs and ties.
   The sourced rule per year:

   Status (11 Dec, rows in `season-1965/qualification.json`; merged = in the game, placeholder = in the game at D30 or
   one-read confidence, unknown = no source read). The liga column is how a regional league chose its Regional entrant
   (RB3-ARG-PLAZAS/PLAZAS2, `docs/data/staging/regional_plazas_1967-72_RB3-ARG-PLAZAS.csv`).

| Year | Nacional entry | Regional entrants by liga (ARG67-20/22) | Status |
|---|---|---|---|
| 1967 | 6 per Metropolitano zone + 4 Regional group winners (RSSSF, en Wikipedia) | Mendoza: previous year's champion, `LEAGUE_PLACE` season previous (RSSSF, medium); every other liga invited | merged; Mendoza edge placeholder (medium); Cordoba's two places unknown |
| 1968 | 12 Metropolitano + 4 Regional | Mendoza: Torneo de los 4 (top 4 after round 15 bar the 1967 champion, knockout) winner v the 1967 champion over two legs, a `PLAYOFF` edge to group C (RSSSF arg-mendoza68, sourced: IR beat Argentino); Cordoba: its own Torneo Clasificacion | merged (Metropolitano places placeholder); Mendoza played in the world (ARG67-23); Cordoba invited (Clasificacion not in the world) |
| 1969 | 13 Metropolitano + 5 Regional (fifth-place phase) | Mendoza: same route (San Martin beat Godoy Cruz on kicks) | merged (placeholder places); Mendoza played (ARG67-23) |
| 1970 | Metropolitano + 4 plazas fijas + 2 Regional | Mendoza: Torneo de los 4 (round robin; printed top 2 of each zone, the world's one table gives its top 4, placeholder) winner v the 1969 champion for the Nacional plaza (Gimnasia); Cordoba champion place (medium) | merged; Mendoza plaza played (ARG67-23); Regional groups placeholder |
| 1971 | plazas fijas + 7 Regional group winners | Mendoza: Torneo de los 4 (top 4 after round 18, round robin) winner v the 1970 champion to group C; Gimnasia (M) by Nacional 1970 record; Cordoba champion place | merged; Mendoza played (ARG67-23); other liga entrants invited |
| 1972 | plazas fijas + Regional + repechaje | Mendoza: the second Torneo of 1971 (places 2-5 of the final table) winner v the 1971 champion for the Nacional plaza (San Martin); direct place to the Cordoba champion; Independiente (Trelew) by Liga del Valle title | merged; Mendoza plaza played (ARG67-23); Trelew placeholder; others invited |

   ARG67-23: a league mini-tournament is a competition record's dated `miniTournaments` block (league, round or
   final table, places, which champion waits, knockout or round robin, the final's legs, history's champion);
   `LeagueMiniTournaments` plays it in the world (midweek cup matches that count in no table) and a `PLAYOFF` edge
   with that `competition` and no places reads its winner (`season` previous for the next year's place). While it
   is to be played the Regional group waits and the Nacional waits; a world that plays none sends the edge's
   `clubs` (history's winner, D17). Left: the 1968/69 second Torneos for the Copa Argentina.

   Other ligas (Jujuy, Del Sur, Tucuman, Salta, San Juan...): previous-year champion is a pattern in the tables, not a
   printed rule (unknown), so they stay invited. A `LEAGUE_PLACE` season edge may name `clubs`: history's holders, used
   only where the world holds no table of that season (before the career's start, D17).

   The row shape (1967 shown; the values are placeholders until research lands):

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
   to be sourced per league), and `GW` (group winners) as a `STAGE` value. Two more come only if a year's source needs
   them: `FIXED` (a dated plaza fija for a named club) and `PLAYOFF` (a deciding match between named outcomes, with its
   tie rule). Then a club **earns** its place, and the
   interior ids leave Java (A4). Until the Regional is played (ARG67-05a), an interim `INVITATION` edge with the sourced
   `clubs` keeps today's behaviour (no change to seeded runs).
4. **The Torneo Regional** is a competition record (`argentine-torneo-regional`) with one dated `format`/`stages` block
   per year 1967-72, each in its sourced format (D85 Q-5): data like any cup. The Promocional (staging: losing finalists)
   comes later.
4b. **The split formats 1967-72** (D85 Q-8): `argentine-metropolitano` and `argentine-nacional` each get one dated
   `stages` block per year (zones or one table, semi-finals, finals, the zoned Nacional and its knock-out), as sourced.
5. **AI runs every regional league** in every career whose world holds Argentina at full depth (1965 and 1967 starts),
   at full depth where the club list is sourced and names-only where it is not (D85 Q-2), on the regional body's
   calendar. The digest path (A3) reads the same qualification rows,
   so Argentina outside Argentine careers gets the right 16 names.
6. **Interior grounds**: sourced `grounds.json` rows replace the START-89 generated ones, with dated capacity where
   research has it.

## 3. The 1967 Argentina start card

- New Game season step: a card **"1967 (Argentina)"**, from a new pack `season-1967` (`startSeasons ["1967"]`,
  calendar year, `startAt: "opening"`, D82: every club starts on the Metropolitano's opening; an interior league opens
  on its own sourced day, D85 Q-4).
- **Every sourced club is pickable**: the Metropolitano clubs, Primera B/C/D as sourced, and each interior club whose 1967
  membership of a regional league is sourced. A club with no sourced 1967 league is not offered. A pickable club's
  unsourced men are generated fill (D85 Q-6, D65). Whether
  Talleres, Belgrano, Newell's, Colón or Rosario Central fit, and where, is for research to say. The 1966 rollover of
  the 1965 pack has Colón promoted, but 1967 still needs its own source.
- An **interior club starts in its regional league**. Its season goal is the real route of that year as the data gives
  it ("win the league, then your Regional group, to reach the Nacional"). The board's objective and the news read the
  same qualification rows. AI interior clubs chase the same route (D31).
- **Explainer line**, built from the qualification graph (not one text per club), on the New Career club card and on
  the league detail screen. For example: "Talleres play the Liga Cordobesa. Its champion goes to the Torneo Regional; the
  group winners join the Nacional in September." Keys go in `mods/language/fragments/en_uk/ARG67-08.properties`.
- A 1965 career reaches 1967 with the same structure: its regional leagues have been running since 1965.

## 4. What research must give (per club and per year, 1965-1972, verified = two reads that agree)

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
6. **AFA clubs' reserve or third sides in local leagues** (staging: "Unión (Reserva)" won Santa Fe 1963-66, and
   Newell's won Rosario in 1965, one read): what played, and whether it could qualify. These sides are modelled only
   where a source shows them (D85 Q-7).
7. **Missing interior clubs** (Instituto, Racing, General Paz Juniors, Atlético Tucumán, Sportivo Guzmán, Olimpo,
   Central Norte, ...): club records, founded dates, grounds.
8. **Formats 1967-72**: for each year, the Metropolitano's and the Nacional's format (zones or one table, stages, ties,
   finals, grounds), the qualification rule (the table in §2.3) and the Torneo Regional's format, each with a citation.

## 5. Cards in build order (each under 45 min; Sonnet unless marked)

ARG67-01 is running; its scope is unchanged. All of 1967-72 is built in this round (D85 Q-8). A format or rule card
ships its data rows as `placeholder` marked "to be sourced" until research lands (D30). History never comes from the
code.

| Card | Goal | Size | Deps | Done when |
|---|---|---|---|---|
| ARG67-01 SPLIT-DATA | `SPLITS` + `SPLIT_DATES` into the manifest `split` block and the competitions' dated `format` openings; `ForeignLeagues` reads them; lower `hardcode-baseline.json` | S | - | ratchet lower for `ForeignLeagues`; same openings in a unit test |
| ARG67-01b NAC-QUAL (**Opus**: seeded order) | `METRO_PLACES` + `INTERIOR` into per-year `qualification.json` rows 1967-72 (interim `INVITATION` edge); `Qualification` gains `perSection`; `openNacional` calls `Qualification.resolve` | M | 01 | same 16 clubs in the same order for 1967-72 on a fixed seed; constants gone |
| ARG67-02 SPLIT-GENERIC | `ArgentineSplitYear` → `SplitYear` reading dated `stages`/`finalGround` from data; `PRIMERA`/`FINAL_GROUND_CLUB` gone | M | 01b | the class has no country literal; split tests green |
| ARG67-03 REG-SCHEMA | `regional` bodies + per-body pyramids + qualification `season` field in loader and `validate.py`; no behaviour | S | - | validate passes a sample regional pyramid; pytest by file |
| ARG67-04 REG-RUN (**Opus**: saves) | world builder plays every regional pyramid of a full-depth country (generic, by `kind: regional`): full where sourced, names-only otherwise; a 1965 save without them gains them on load | M | 03 | headless: a 1965 world has regional leagues with fixtures; an old save loads |
| ARG67-12 QUAL-EXT | `FIXED` (plaza fija) and `PLAYOFF` (deciding match, tie rule) edges in `Qualification` and the validator | M | 01b | unit tests: a fixed place and a deciding match resolve from rows |
| ARG67-05a REGIONAL-67 | `argentine-torneo-regional` record and its 1967 stages block; rows league → Regional → Nacional replace the interim 1967 edge | M | 01b, 04 | an interior club that wins its league and group plays the 1967 Nacional; AI the same |
| ARG67-05b REGIONAL-68-72 | the Regional's dated stages blocks 1968-72, each in its sourced format (stage kinds `CupStructure` already has) | S | 05a | one unit test per format shape |
| ARG67-06 DIGEST-NAC | `ForeignLeagues.second()` reads the Nacional rows (names from the data) | S | 01b | digest Nacional lists the sourced interior names |
| ARG67-13 FMT-68-69 | Metropolitano and Nacional 1968 and 1969 as dated stages blocks (1969's places as sourced); `SplitYear` plays them | M | 02, 12 | per-year headless: editions match the blocks |
| ARG67-14 MET-70-72 | the 1970-72 Metropolitano from dated blocks (as sourced; the code's note says one table) | M | 02 | edition crowned and feeding the pyramid moves |
| ARG67-15 NAC-70-72a | the zoned Nacional 1970-72: zones from the qualification rows, group play | M | 12, 14 | zones built from rows, one table each |
| ARG67-16 NAC-70-72b | the 1970-72 Nacional's knock-out and final from the zones, ties as sourced | S | 15 | champion crowned; tie rule read from data |
| ARG67-07 REG-DATA-65 | promote the verified regional leagues, clubs and grounds for 1965-66 (data card, `assign_ids.py`) | M | 03, research | validate + touched pytest; PLACEHOLDERS left to PM |
| ARG67-17 REG-DATA-67-72 | promote the verified regional editions, Regional entrants and per-year qualification rows 1967-72 | M | 07, research | validate + touched pytest |
| ARG67-18 RESERVES | AFA reserve or third sides in interior leagues, AI-only, for the sourced cases only (none if nothing is sourced) | S | 04, research | a sourced reserve entry plays; it qualifies only where its source says it could | STATUS 2026-12-09: no data; reserve cases (Union Reserva 1963-67, Colon II 1968-69) are only champion rows of the Liga Santafesina, which has no club list; see docs/data/staging/RESEARCH_ARG67-18_RESERVES.md
| ARG67-19 COPA-ARG | the Copa Argentina as history has it: none 1965-68 and 1971-72; 1969 (32 clubs, two legs, Libertadores clubs out, Almagro + 12 invited interior clubs); 1970 (Primera less three + Ferro + 13 invitees) abandoned after the final's first leg with no champion; the 25 invitees as labelled club records | M | research (RES-ARG-CUP, COPA-ARG-R) | a 1969 world crowns a winner; 1970 ends with none; no cup 1965-68 |
| ARG67-08 PACK-1967 | `season-1967` pack: season.json (calendars, Metropolitano opening), editions, sourced squads + fill (generalise `fill_arg65.py` by year) | M | 07, research | New Game lists "1967 (Argentina)"; layout count +1 |
| ARG67-09 START-UI | New Career: interior clubs grouped by league, explainer line from the graph; league detail line | S | 05a, 08 | headless New Career + league detail layout tests |
| ARG67-10 ROUTE-GOAL | board objective, news and inbox for "reach the Nacional" from the graph, any year 1967-72; AI parity | S | 05a | unit test: objective text and outcome from a qualification row |
| ARG67-11 KICKOFF-67 | `NewGame1967ArgentinaHeadlessTest`: an interior pick to its first regional match, instant + ECS | S | 08-10 | test green |

Order:
1. 01 → 01b; then 02 and 03 in parallel.
2. 04 and 12; then 05a, 06, 13 and 14; then 05b and 15; then 16.
3. Data cards as research lands: 07 → 17 → 18.
4. 08; then 09 and 10; then 11.

The Promocional and the Reclasificatorio are later cards.

## 6. Producer decisions (D85, 8 Dec, about 23:55): history decides

The principle: no mechanism choice where the real answer is a sourced fact.

| Q | Decided |
|---|---|
| Q-ARG67-1 | The qualification is whatever is sourced per year 1967-72: zone places, Regional winners, invitations, play-offs, ties. The data states it exactly: qualification rows where they fit, extended (`FIXED`, `PLAYOFF`) where they do not. See the table in §2.3: each year stays "to be sourced" until research lands |
| Q-ARG67-2 | A: full where the club list is sourced, names-only where it is not |
| Q-ARG67-3 | A: every league that fed the Torneo Regional 1965-72 |
| Q-ARG67-4 | A: every club starts on the Metropolitano's opening; interior leagues open on their own sourced day |
| Q-ARG67-5 | A: the Torneo Regional in full, in its sourced format per year; the Promocional later |
| Q-ARG67-6 | A: a club with no sourced 1967 league is not pickable; unsourced men are generated fill (D65) |
| Q-ARG67-7 | AFA reserve or third sides in interior leagues only where sourced; otherwise left out |
| Q-ARG67-8 | B: all of 1967-72 now (the 1968-69 formats and the zoned 1970-72), as cards in this round |

The questions as asked:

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
