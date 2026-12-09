# RB3-ARG67CD: Primera C and Primera D (third and fourth level), Argentina 1967 to 1972

Method and file shapes copy the sister batch RB3-ARG65CD (origin/research). No JSON staged (no page prints line-ups).

## Sources
- es Wikipedia season articles, plain GET with an honest UA (HTTP 200), parsed from the raw HTML with scripts (`.scratch/`, untracked):
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_C_<year>_(Argentina)` for 1967..1972
  - `https://es.wikipedia.org/wiki/Campeonato_de_División_Superior_de_Fútbol_Aficionado_<year>` for 1967..1972 (the 4th level, "Primera Aficionados" / Primera D)
  Every score, date, venue, table row and movement below is what the page prints. Confidence: medium-high (one printed source per row; every C table re-summed).
- RSSSF (plain GET, HTTP 200): `tablesa/arg67.html` .. `arg72.html` and `arg2-67.html` .. `arg2-72.html`. They print **no Primera C or D** for 1967-70 and 1972; only
  `arg71.html` prints "1971 - PRIMERA C" (positions + points) and "1971 - PRIMERA D" (zones, final group, playoff 3-1, points only). `arg2-NN` (Primera B) carry the
  B reclassification tournaments that C clubs played; not staged here (Primera B batch). RSSSF is used as a cross-check only.
- Venue is the printed "Estadio" column (often the home club's own name; kept as printed). `attendance` empty (never printed).

## Files (this folder)
| File family | Count |
|---|---|
| `results_<Y>_argentina-c.csv` (1967 265, 1968 278, 1969 317, 1970 366, 1971 463, 1972 381 rows) | 6 files, 2070 rows |
| `results_1971_argentina-d.csv` (title playoff, Acassuso 3-1 Central Argentino, 21 Dec 1971) | 1 file, 1 row |
| `league_table_<Y>_argentina-c-<stage>.csv` (zones, Campeonato, Permanencia, reclassification and promotional tournaments; 1971-72 one league table) | 26 files |
| `league_table_<Y>_argentina-d-<stage>.csv` (zona-sur/norte, octogonal/decagonal, 1972 desempate) | 16 files (378 table rows in all 42 files) |
| `bracket_1967/68/69_argentina-d-octogonal.csv` (knock-out Octogonal, 7 pairings each) | 3 files, 21 rows |
| `movements_<Y>_argentina-<c/d>.csv` (infobox champion/runner-up/promoted/relegated, the "Ascensos y descensos" tables with club ids, format and narrative paragraphs as printed, notes) | 12 files, ~350 rows |
| `participants_<Y>_argentina-<c/d>.csv` (club, city, ground as printed) | 12 files, 248 rows |

Results shape = ARG65CD (`date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`). `stage` is the section slug (`zona-a`, `zona-b`,
`campeonato`, `permanencia-zona-a`, `reclasificacion-de-primera-b`, `promocional-zona-a`, `promocional-semifinales`, `promocional-final`, `desempate-*`, `league`); table
files carry the same slug. Tables are written as printed with the printed colour legend as `note` (promotion/relegation/qualification as printed).
The reclassification tournaments include Primera B clubs (ids of develop's 1966 B table). Awarded matches ("GP - PP") are rows with empty goals and a note.
Primera D 1967-72 pages print **no results** (zone tables, final-stage tables and the 1967-69 knock-out bracket only); the only D scores are the 1969 C/D reclassification
(staged once, in the C files; the D page prints the same 3 matches) and the 1971 title playoff.

## Verification (re-sum of printed results vs printed table)
- 1971 C (22 clubs, 463 league matches), 1972 C (20 clubs, 380), 1967-70 zone, Campeonato and reclassification tables: re-summed; all agree except the faults listed here (kept as printed, each flagged in the table row `note`):
  - C 1967 promocional-zona-b: J.J. Urquiza and Leandro N. Alem tables count the awarded match J.J. Urquiza v Leandro N. Alem (2 Sep 1967, "GP - PP", no score).
  - C 1968 zona-b: Arsenal de Llavallol v Barracas Central (22 Jun 1968, "PP - GP"); the table also gives Talleres (RE) 14 points on 6-6-4 (re-sum 18; a printed fault, no source for a deduction).
  - C 1970 permanencia-zona-a: El Porvenir played 13 (zone clubs play 12) and Barracas Central 11; zone-b: awarded match J.J. Urquiza v Argentino de Rosario (12 Dec 1970, "GP - PP").
  - C 1971: the page prints the tie-break Leandro N. Alem 3-2 Liniers (11 Dec 1971) twice, as "Fecha 43" and as "Desempate por el descenso"; staged once. The table lists Liniers 20th and Alem 21st on 28 points each although Alem won the playoff and Liniers went down (RSSSF has Alem 20th, Liniers 21st).
  - C 1972: printed points differ from the re-sum for Sportivo Italiano (52 v 54), Central Córdoba (R) (32 v 48) and Acassuso (7 v 19); the page gives no reason (deductions are plausible but not printed).
- Primera D zone tables cannot be re-summed (no results). Internal checks (W/D/L = played, 2W+D = points): clean except goals for/against not equal inside 1967 Zona Sur (518/514), 1969 Zona Sur (318/302), 1970 Octogonal (165/164), 1970 Zona Norte (214/219), 1971 Zona Norte/Sur, 1972 Decagonal (148/157): printed.
- RSSSF cross-check 1971: C positions/points agree for all 22 clubs except the two tied pairs (Midland/Defensores Unidos 18th-19th and Liniers/Alem 20th-21st swapped); D agrees except the page's Zona Norte row for **Central Argentino: 16 played / 16 points (page) vs 20 / 24 (RSSSF)**, a printed fault kept as printed.
- 1972 D: the desempate table (Deportivo Armenio, Liniers, Barracas Central; 2 matches each) is printed with no results.

## Ids
Reused from ARG65CD (the 1965/66 page tables aligned row by row with its CSV ids) and from staging/develop `clubs.json`: `all-boys`, `club-almagro`, `argentino-de-quilmes`,
`central-cordoba-rosario`, `club-atletico-defensores-de-belgrano`, `sportivo-dock-sud`, `club-el-porvenir`, `nueva-chicago`, `club-atletico-san-telmo`,
`club-atletico-sarmiento-junin`, `sportivo-barracas`, `talleres-remedios-de-escalada` (staging also has the duplicate `club-atletico-talleres-remedios-de-escalada`; develop's 1966 B table uses the first), `club-atletico-tigre`, `villa-dalmine`.
"Atletico Pilar" (1967-71 pages) = `pilar-1965` ("Pilar" in 1965-66): assumed same club (medium).
**`-ar-unresolved` ids (no staged club):** `argentino-de-rosario-ar-unresolved`, `deportivo-armenio-ar-unresolved`, `deportivo-merlo-ar-unresolved`, `ferrocarril-urquiza-ar-unresolved`
(1971 RSSSF "F.C. Urquiza"; not `sportivo-villa-urquiza`), `sportivo-italiano-ar-unresolved` (Argentine club; staged `sportivo-italiano-lima` is Peru), `villa-san-carlos-ar-unresolved`.

## Results in one line
- C 1967: no champion/runner-up printed ("No hubo"); Liniers the only promotion (won the Primera B reclassification); relegated Porteño AC, Luján, Sacachispas (Reclasificación C); Colegiales won the Torneo Promocional (2-1 J.J. Urquiza, 21 Oct). Luz y Fuerza up from D, General Mitre disaffiliated.
- C 1968: Comunicaciones champion (final over J.J. Urquiza), no champion promotion; El Porvenir promoted via reclassification; "descendidos: No hubo" in the infobox; Macabi up from D.
- C 1969: Comunicaciones champion, Central Córdoba (R) runner-up, Torneo Campeonato (8) and Reclasificación (10), Comunicaciones promoted (page); Ferrocarril Midland up from D; Arsenal de Llavallol and Macabi disaffiliated.
- C 1970: Talleres (RE) champion, Argentino de Quilmes runner-up; one promotion (Talleres via the 4-club B-C reclassification); Defensores de Cambaceres, Barracas Central, Sportivo Palermo relegated (Torneo Permanencia); Defensores Unidos up from D; Argentino de Rosario newly affiliated.
- C 1971: single league of 22; Almagro champion, Tigre runner-up (both promoted); Liniers and Defensores de Almagro relegated; Acassuso and Central Argentino promoted from D (1972 page).
- C 1972: league of 20; Defensores de Belgrano champion, Flandria runner-up, Defensores de Belgrano and Flandria promoted (infobox); relegated per infobox Leandro N. Alem and Acassuso; Luz y Fuerza disaffiliated.
- D champions as printed: 1967 Macabi (runner-up Central Argentino), 1968 Ferrocarril Midland (Sportivo Barracas), 1969 Defensores Unidos (Sportivo Barracas), 1970 Defensores de Almagro (Sportivo Barracas), 1971 Acassuso (Central Argentino), 1972 Deportivo Armenio (Liniers).
  Details and the "Ascensos y descensos" tables are in `movements_*.csv`.

## Gaps
- No D results 1967-72 (neither Wikipedia nor RSSSF); D brackets 1967-69 print single or two numbers per team without saying leg/aggregate (staged verbatim, not interpreted).
- No attendances, referees or scorers per match; top-scorer tables (Goleadores, with player names) not staged: `people` need birth data.
- RSSSF has nothing for C/D except 1971; no second source for 1967-70 and 1972 (Yametti, *El libro de la C*, is print).
- Pairs of awarded matches carry no score (4 rows); the printed tables still count goals for some of them.
- `validate_staging.py` not run: no JSON staged.

## Next ideas
1. Primera C/D 1973-1976 in the same shape (the es Wikipedia series continues), and Primera C/D 1960-64 backwards.
2. Goleadores tables (C 1967-72) as people/squad notes, with birth data from es Wikipedia player pages.
3. Resolve the six `-ar-unresolved` clubs (club pages: Argentino de Rosario, Deportivo Armenio, Deportivo Merlo, Ferrocarril Urquiza, Sportivo Italiano, Villa San Carlos) and fold the Talleres RdE duplicate.

## Fold (RB3-ARG67CD, 2026-12-09)
- `incoming/RB3-ARG67CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
