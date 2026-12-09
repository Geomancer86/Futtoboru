# RB3-ARG77CD: Primera C and Primera D (third and fourth level), Argentina 1977 to 1980

Method, file names and CSV shapes copy the sister batch RB3-ARG73CD (itself a copy of RB3-ARG67CD). CSV only, no JSON.

## Sources
- es Wikipedia season articles, plain GET with an honest UA (HTTP 200), parsed from the raw HTML with scripts (`.scratch/`, untracked):
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_C_<year>_(Argentina)` for 1977..1980.
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_D_<year>` for 1977..1980 (these pages DO print every D result, unlike 1973-76).
  Every score, date, venue, table row and movement is what the page prints. Confidence: medium-high (one printed source per row).
- RSSSF `tablesa/arg77.html`..`arg80.html` (HTTP 200): only `arg77.html` has "1977 - PRIMERA C" and "1977 - PRIMERA D" (tables only). arg78/79/80 carry no C/D. No `arg3-*` page exists (404). RSSSF cross-check 1977: C order and points identical to the page for all 19 clubs; D Group A, Group B and Final Group order and points identical. Difference: RSSSF Group B lists 11 clubs with 20 games each and omits Brown de Adrogué; the page has 12 clubs, 22 games, same points for the others.
- Venue is the printed "Estadio" column; `attendance` empty (never printed).

## Files (this folder, 44 incl. this one)
| File family | Count |
|---|---|
| `results_<Y>_argentina-c.csv` (1977 342, 1978 380, 1979 380, 1980 381 incl. 1 playoff) | 4 files, 1483 rows |
| `results_<Y>_argentina-d.csv` (1977 287, 1978 377, 1979 395, 1980 416; zone games, final-round games, playoffs) | 4 files, 1475 rows |
| `league_table_<Y>_argentina-c-league.csv` | 4 files, 79 rows |
| `league_table_<Y>_argentina-d-<stage>.csv` (1977 zona-norte/zona-sur/decagonal; 1978-79 zona-norte/centro/sur + `ronda-final-por-el-ascenso`; 1980 zona-a/b/c + ronda final) | 15 files, 171 rows |
| `movements_<Y>_argentina-<c/d>.csv` (infobox, "Ascensos y descensos" tables with club ids, new "Equipos afiliados" rows, playoff result texts, format paragraphs) | 8 files, 174 rows |
| `participants_<Y>_argentina-<c/d>.csv` | 8 files, 195 rows |

Same columns as ARG73CD, with one addition: `participants_*` carries a trailing `capacity` column (printed only on the C 1979 and 1980 pages; empty elsewhere). `stage` is the section slug (`league`, `zona-norte`, `decagonal`, `ronda-final-por-el-ascenso`, `desempate-por-el-5-puesto`, `desempate-por-el-ascenso`, `desempate-por-el-descenso`...); `round` is the matchday or "Desempate". Penalty/extra-time text would sit in `note` (none occurred).

## Verification
- Every table with complete results was re-summed from the staged results of its stage (2 points a win): all agree except printed faults, kept as printed and flagged in the row note: C 1978 Tristán Suárez (printed 40 points, re-sum 42); D 1978 Zona Norte Centro Español (printed 0, re-sum 6) and Zona Sur Sportivo Barracas (13, 15); D 1979 Zona Centro Acassuso (30, 32); D 1980 Zona B Fénix (7, 9) and Ronda Final Deportivo Laferrere (5, 7). The pages give no reason (point deductions plausible, not printed).
- D 1978 Ronda Final: 16 of the 105 matches are printed "PP - PP" (28 Oct, 4 Nov, 11 Nov); they are staged with empty goals and a note, so that table cannot be re-summed (the table counts 14 games for every club). Formula checks only: Sacachispas (2W+D = 18, printed 12), San Martín de Burzaco (12 / 10), Victoriano Arenas (7 / 5), General Belgrano (1 / 0) are printed faults, flagged; GF total 362 vs GA total 394 in that table.
- D 1980 Zona A: the page lists the 5th-place playoff (Ferrocarril Midland 1-0 Puerto Nuevo, 9 Aug) as an extra "Fecha 19" in the zone results too; staged once, under `desempate-por-el-5to-puesto`. The zone table counts 18 games for both clubs, as the zone results without it.
- Other tables: W+D+L = played everywhere; GF = GA in every table but D 1978 Ronda Final.
- Dates: the page prints day and month; the year is the season year, except D 1978 title playoff Piraña 4-1 J. J. Urquiza (6 Jan, taken as 1979 because the season started in March 1978), flagged in the row. One venue cell (D 1978 Ronda Final) prints a raw link target ("Club_Social_y_Deportivo_Central_Ballester#Estadio" and one similar); kept as printed, flagged.

## Ids
Reused from `participants_*` of ARG67CD/ARG73CD (now in staging) and `clubs.json`: Deportivo Morón `club-deportivo-moron`, Lanús `club-atletico-lanus`, San Telmo `club-atletico-san-telmo`, San Miguel `club-atletico-san-miguel`, Defensa y Justicia `defensa-y-justicia`, Sarmiento de Junín `club-atletico-sarmiento-junin`, Flandria `flandria-1965`, Talleres (RE) `talleres-remedios-de-escalada` (as RB3-ARG77B). Page spellings mapped: "Argentino (R)" = Argentino de Rosario, "Sarmiento (J)", "Brown" (D 1977-80, Adrogué) = Brown de Adrogué, "Justo José de Urquiza" (same Caseros ground, Kelsey y Bonifacini) = `jj-urquiza-1965` (medium: the D 1978-80 pages use the full name, the C pages "J.J. Urquiza").
**`-ar-unresolved` ids (no staged club):** reused `argentino-de-rosario`, `berazategui`, `canuelas`, `central-ballester`, `deportivo-merlo`, `ferrocarril-urquiza`, `general-belgrano-tapiales`, `puerto-nuevo-campana`, `san-martin-de-burzaco`, `sportivo-italiano`, `villa-san-carlos`, `yupanqui`; new here: `argentino-de-merlo`, `claypole`, `deportivo-laferrere`, `muniz` (Muñiz, José C. Paz), all with suffix `-ar-unresolved`.

## Results in one line
- C 1977: Sarmiento de Junín champion and promoted (Deportivo Español runner-up); J.J. Urquiza, Victoriano Arenas, Villa San Carlos relegated. C 1978: Talleres (RE) champion (Deportivo Morón runner-up), both promoted; Fénix and Liniers relegated. C 1979: Deportivo Español champion, Deportivo Morón runner-up, both promoted; Piraña relegated. C 1980: Deportivo Morón champion and promoted (Central Córdoba (R) runner-up); Barracas Central relegated after losing the relegation playoff 1-2 to Flandria (13 Dec).
- D champions as printed: 1977 General Lamadrid (Decagonal; runner-up Ferrocarril Midland), 1978 Piraña (title playoff 4-1 against J. J. Urquiza, 6 Jan 1979), 1979 San Miguel (runner-up Brown de Adrogué), 1980 Brown de Adrogué (runner-up Juventud Unida). Each promoted one club.
- D 1978 and 1980 pages list newly affiliated clubs ("Equipos afiliados": Argentino de Merlo, Claypole, Defensa y Justicia, Deportivo Laferrere, San Miguel in 1978; Muñiz in 1980) in `movements_*` with context "Equipos afiliados".

## Gaps
- C 1978 page prints no "Equipos participantes" table: `participants_1978_argentina-c.csv` has names from the standings only, city/ground empty.
- D 1978 Ronda Final: 16 matches without a printed score (see above).
- No attendances, referees or scorers per match; top-scorer tables (Goleadores, present on every page) not staged (names need birth data). Capacities only for C 1979-80.
- RSSSF has nothing for C/D in 1978-80; one printed source for those years.
- Four new plus twelve older `-ar-unresolved` clubs still need club pages.
- `validate_staging.py` not run (CSV only).

## Next ideas
1. Primera C/D 1981-84 in the same shape (the es Wikipedia series continues), and 1960-64 backwards.
2. Goleadores tables (C and D 1977-80) as people/squad notes with birth data.
3. Resolve the `-ar-unresolved` clubs (club pages) and fold the duplicates; find a source for the 16 unplayed-or-unprinted D 1978 Ronda Final scores.

## Fold (RB3-ARG77CD, 2026-12-09)
- `incoming/RB3-ARG77CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
