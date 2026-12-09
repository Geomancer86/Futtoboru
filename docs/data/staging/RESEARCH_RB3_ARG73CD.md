# RB3-ARG73CD: Primera C and Primera D (third and fourth level), Argentina 1973 to 1976

Method and file shapes copy the sister batch RB3-ARG67CD (same CSV columns, stage slugs, `-ar-unresolved` convention). No JSON staged.

## Sources
- es Wikipedia season articles, plain GET with an honest UA (HTTP 200), parsed from the raw HTML with scripts (`.scratch/`, untracked):
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_C_<year>_(Argentina)` for 1973..1976.
  - Fourth level: `.../Campeonato_de_División_Superior_de_Fútbol_Aficionado_1973` ("Primera Aficionados"), then `.../Campeonato_de_Primera_División_D_1974`, `_1975`, `_1976` (the first season under the name Primera D).
  Every score, date, venue, table row and movement is what the page prints. Confidence: medium-high (one printed source per row).
- RSSSF `tablesa/arg73.html`..`arg76.html` (HTTP 200): only `arg76.html` prints "1976 - PRIMERA C" and "1976 - PRIMERA D" (tables, one promotion playoff score). 1973-75 carry no C/D. `arg2-73` (Primera B) is not relevant here.
- Venue is the printed "Estadio" column; `attendance` empty (never printed).

## Files (this folder, 41 incl. this one)
| File family | Count |
|---|---|
| `results_<Y>_argentina-c.csv` (1973 380, 1974 380, 1975 342, 1976 326 rows) | 4 files, 1428 rows |
| `results_1974/1975_argentina-d.csv` (the only D scores printed: 1974 5th-place playoff, 1975 title playoff) | 2 files, 2 rows |
| `league_table_<Y>_argentina-c-<stage>.csv` (1973-75 `league`; 1976 `zona-a`, `zona-b`, `zona-campeonato`, `zona-descenso`) | 7 files |
| `league_table_<Y>_argentina-d-<stage>.csv` (zona-sur/norte or zona-a/b, `decagonal`) | 12 files (228 table rows in all 19) |
| `movements_<Y>_argentina-<c/d>.csv` (infobox, "Ascensos y descensos" tables with club ids, playoff result texts, format and narrative paragraphs as printed) | 8 files, 165 rows |
| `participants_<Y>_argentina-<c/d>.csv` (club, city, ground as printed) | 8 files, 169 rows |

No Primera D results exist on any page for 1973-76 (zone and final-group tables only) apart from the two playoffs. No bracket files (the D finals are round-robin Decagonal tables).
`stage` is the section slug (`league`, `zona-a`, ..., `desempate-por-el-5to-puesto`, `desempate-por-el-segundo-ascenso`, `desempate-por-el-campeonato`); `round` is the matchday number or "Desempate".
Penalty/extra-time text is kept in the row `note` ("printed score: 2 - 2 (9 - 8)", "3 - 1 ( t.s. )").

## Verification
- Every C table was re-summed from the staged results (same stage): all agree except two printed faults, both kept as printed and flagged in the row note: C 1975 Brown de Adrogué (printed 29 points, re-sum 31) and Villa San Carlos (printed 22, re-sum 24); the page gives no reason (deductions plausible, not printed).
- D tables cannot be re-summed (no results). Internal checks: W+D+L = played everywhere; GF = GA in every table; 2W+D = points except D 1974 Zona B Tristán Suárez (printed 4, formula 6; flagged).
- RSSSF cross-check 1976 (C and D, all 7 tables, played/W/D/L/GF/GA/points): identical to the page, including the promotion playoff (Argentino de Quilmes 3-1 Excursionistas, a.e.t.) and the two D promotions (Defensores de Cambaceres, Berazategui). Only difference: order of two clubs level on 17 points in C 1976 Zona B (page: Fénix 5th, Victoriano Arenas 6th; RSSSF: Arenas 5th). Arenas won the playoff for the place (2-2, 9-8 on penalties, 27 Jul 1976), so the page's order is a table-sort artefact; flagged in both rows.
- Dates: the page prints day and month; the year is the season year except 24 Jan 1976 (D 1975 title playoff Tristán Suárez 1-1 Deportivo Merlo, 5-4 on penalties), taken from the page text ("hasta el 24 de enero de 1976"), flagged in the row.

## Ids
Reused from ARG65CD/ARG67CD participants and `clubs.json` (`deportivo-espanol-buenos-aires`, `excursionistas-buenos-aires`, `club-tristan-suarez`, ...).
**`-ar-unresolved` ids (no staged club):** `argentino-de-rosario`, `deportivo-armenio`, `deportivo-merlo`, `ferrocarril-urquiza`, `sportivo-italiano` (Argentine club), `villa-san-carlos` (from ARG67CD), plus new here: `berazategui`, `canuelas`, `central-ballester` (Villa Ballester), `general-belgrano-tapiales`, `puerto-nuevo-campana`, `san-martin-de-burzaco` (the pages' "San Martín" in D 1974-76), `yupanqui` (Villa Lugano), all with suffix `-ar-unresolved`. "Piraña" = `pirana-buenos-aires-1965`; "Atlas" = `atlas-buenos-aires-1965` (assumed same clubs, medium).

## Results in one line
- C 1973: Central Córdoba (R) champion, Dock Sud runner-up, both promoted; no relegation. C 1974: Sportivo Italiano champion, Sarmiento de Junín runner-up, both promoted. C 1975: Villa Dálmine, El Porvenir promoted. C 1976: two zones then Campeonato and Descenso zones; Deportivo Armenio champion, Argentino de Quilmes won the promotion playoff; Brown de Adrogué and Ferrocarril Midland relegated.
- D champions as printed: 1973 Luján (runner-up Villa San Carlos), 1974 Barracas Central (Victoriano Arenas), 1975 Tristán Suárez (Deportivo Merlo, after a playoff), 1976 Defensores de Cambaceres (Berazategui). All four pairs promoted to C.
- Details and "Ascensos y descensos" tables are in `movements_*.csv`.

## Gaps
- No D results 1973-76 (neither Wikipedia nor RSSSF); no attendances, referees or scorers per match; top-scorer tables (Goleadores) not staged (names need birth data).
- RSSSF has nothing for C/D 1973-75; one printed source for those years.
- Seven new `-ar-unresolved` clubs plus the older six need club pages.
- `validate_staging.py` not run (CSV only).

## Next ideas
1. Primera C/D 1977-80 in the same shape (the es Wikipedia series continues), and 1960-64 backwards.
2. Goleadores tables (C 1973-76) as people/squad notes with birth data.
3. Resolve the `-ar-unresolved` clubs (club pages) and fold the duplicates (Talleres RdE).

## Fold (RB3-ARG73CD, 2026-12-09)
- `incoming/RB3-ARG73CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
