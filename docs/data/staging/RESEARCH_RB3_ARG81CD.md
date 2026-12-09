# RB3-ARG81CD: Primera C and Primera D (third and fourth level), Argentina 1981 to 1984

Method, file names and CSV shapes copy the sister batch RB3-ARG77CD (same columns, `participants_*` with the trailing `capacity` column). CSV only, no JSON.

## Sources
- es Wikipedia season articles, plain GET with an honest UA (HTTP 200, no rate limit hit), parsed from the raw HTML with scripts (`.scratch/`, untracked):
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_C_<year>_(Argentina)` for 1981..1984.
  - `https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_D_<year>` for 1981..1984.
  Every score, date, venue, table row and movement is what the page prints. Confidence: medium-high (one printed source per row).
- RSSSF `tablesa/arg81.html`..`arg84.html` (HTTP 200): no Primera C or D section in any of them (only Metropolitano/Nacional). No cross-check possible; one printed source for every row.
- Venue is the printed "Estadio" column; `attendance` empty (never printed). C 1984 prints a locality instead of a ground in that column (Rosario, Burzaco, Zárate...), kept as printed.

## Files (this folder, 52 incl. this one)
| File family | Count |
|---|---|
| `results_<Y>_argentina-c.csv` (1981 380; 1982-84 394 each = 380 league + 14 Torneo Reducido legs) | 4 files, 1562 rows |
| `results_<Y>_argentina-d.csv` (1981 433: two zones 210+210, Ronda Final 12, playoff 1; 1983 18 and 1984 19: final, Reducido playoff and Torneo Reducido legs only) | 3 files, 470 rows |
| `league_table_<Y>_argentina-c-league.csv` (general table) and `-zona-a/b/c/d` (1982-84, the five best clubs of each zone, as printed) | 4 + 12 files, 140 rows |
| `league_table_<Y>_argentina-d-<stage>.csv` (1981 zona-a/b + ronda-final; 1982 zona-a/b + ronda-final; 1983-84 zona-a/b) | 10 files, 126 rows |
| `relegation_table_<Y>_argentina-c.csv` (1983, 1984 "Tabla de descenso" with averages; new family, not in ARG77CD) | 2 files, 40 rows |
| `movements_<Y>_argentina-<c/d>.csv` (infobox, "Ascensos y descensos" with club ids, afiliados/desafiliados, format paragraphs, playoff result texts, page footnotes as `footnote`) | 8 files, 229 rows |
| `participants_<Y>_argentina-<c/d>.csv` | 8 files, 196 rows |

`stage` is the section slug (`league`, `zona-a`, `ronda-final`, `desempate-por-el-5to-puesto`, `final-por-el-campeonato`, `desempate-para-el-reducido`, `torneo-reducido-cuartos-de-final`/`-semifinales`/`-final`); `round` is the matchday, or Ida/Vuelta/Desempate for playoffs. D 1982 prints no results at all (tables only), so it has no results file.

## Verification
- Every table whose results are staged was re-summed from them (2 points a win): C 1981-84 general tables, D 1981 zonas and Ronda Final. All agree except one printed fault, kept as printed and flagged: **C 1981 San Telmo** (printed 54 points, W-D-L 25-6-7 and the results give 56).
- Tables without results (D 1982-84): formula check only (W+D+L = played, points = 2W+D): **D 1982 Zona A Puerto Nuevo** printed 18 points, 2W+D = 20, flagged (a deduction is plausible, not printed).
- C 1982-84 zone tables list only five clubs each (the page's "zones" group the 20 clubs for the Reducido; every club plays all 38 matches); each zone row equals the general-table row (checked). W+D+L = played and GF = GA in every full table. Match counts equal the infobox "partidos" (C 380; D 1981 433).
- `relegation_table_*`: printed averages (decimal comma kept), season columns and totals re-checked (sum of the season points = total; average = total / seasons; current-year column = the league table). No faults.
- Torneo Reducido (C 1982-84, D 1983-84): the page prints a bracket with each club's goals in leg 1, leg 2 and the aggregate (penalty shoot-out figures in brackets, e.g. `3 (6)` against `3 (7)`, kept in the row note). The page note says the club on the first line "defined the series as local"; I read that as hosting the second leg, so each row's home/away is inferred (flagged in the note, confidence medium); venues are not printed; the dates are the two printed round dates (leg 1 / leg 2). Leg goals add up to the printed aggregates in all 35 ties (checked).
- D 1983/84: the Final por el Campeonato and the 5th-place playoff are printed as full match tables (venue, date) and staged with those venues; D 1984 final needed a third match (Dock Sud 1-0 Argentino de Merlo, 7 Oct, at Ferro Carril Oeste); the D 1983 playoff went to penalties (Argentino de Merlo won 3-0), in `movements_*` as `result-text`.
- Dates: C 1981-83 print day and month (year = season year); C 1984 prints the full date.

## Ids
Reused from ARG67CD/73CD/77CD `participants_*` and `clubs.json`: Almagro `club-almagro`, Chacarita Juniors `chacarita-juniors` (staged), Lanús `club-atletico-lanus`, San Miguel `club-atletico-san-miguel`, San Telmo `club-atletico-san-telmo`, Defensa y Justicia `defensa-y-justicia`, Talleres (RE) `talleres-remedios-de-escalada`, Villa Dálmine `villa-dalmine`, Dock Sud `sportivo-dock-sud`, Argentino de Quilmes `argentino-de-quilmes`, Muñiz `muniz-ar-unresolved`, etc. Page spellings mapped: "Cambaceres"/"Def. de Cambaceres" = `defensores-de-cambaceres-1965`; "San Martín (B)"/"San Martín (Burzaco)"/"San Martín" = `san-martin-de-burzaco-ar-unresolved`; "Justo José de Urquiza" = `jj-urquiza-1965` (as in ARG77CD); "Central Córdoba (R)" = `central-cordoba-rosario`.
**New `-ar-unresolved` id:** `puerto-italiano-ar-unresolved` (D 1984 Zona A, 9th). All other `-ar-unresolved` ids already existed in the earlier batches (argentino-de-merlo, argentino-de-rosario, berazategui, canuelas, central-ballester, claypole, deportivo-laferrere, deportivo-merlo, ferrocarril-urquiza, general-belgrano-tapiales, muniz, puerto-nuevo-campana, san-martin-de-burzaco, villa-san-carlos, yupanqui).

## Results in one line
- C 1981: Lanús champion (first title), Chacarita Juniors runner-up, both promoted; Deportivo Riestra and Brown de Adrogué relegated. C 1982: Villa Dálmine champion; Central Córdoba (R) won the Torneo Reducido (final v Almagro, 4-0 and 3-2 for Central Córdoba, as the inferred legs read) and was promoted; General Lamadrid and Luján relegated. C 1983: Argentino de Rosario champion; Talleres (RE) won the Reducido; Dock Sud and Defensores de Cambaceres relegated on the averages table (Almagro runner-up). C 1984: San Miguel champion (Almagro runner-up); Villa Dálmine won the Reducido; Muñiz and General Lamadrid relegated on the averages table.
- D 1981: Barracas Central champion (Ronda Final), Muñiz runner-up after beating Ituzaingó 4-2 in the 5th-place playoff (19 Dec). D 1982: Defensa y Justicia champion, Ituzaingó runner-up. D 1983: San Martín de Burzaco champion (final v Leandro N. Alem 2-2, 1-0); General Lamadrid won the Reducido. D 1984: Dock Sud champion (final v Argentino de Merlo 1-1, 2-2, 1-0 playoff); Defensores de Cambaceres won the Reducido.

## Gaps
- D 1982 prints no results; D 1983 and 1984 print only playoff matches, not the zone matches. Their zone tables cannot be re-summed (formula check only).
- Reducido legs: home/away order inferred (see above), no venues.
- No attendances, referees or scorers per match; Goleadores tables not staged. Capacities only for C pages (printed as on the page, e.g. `12.500`).
- Page footnotes ("Hacía de local en el estadio de ...", suspended/continued matches, last season of a ground) are staged as `footnote` rows in `movements_*` and not applied to individual result rows; C 1983 has five (suspensions), read them before using those dates.
- RSSSF has nothing for C/D 1981-84; one printed source per row.
- `Puerto Italiano` and the older `-ar-unresolved` clubs still need club pages. `validate_staging.py` not run (CSV only).

## Next ideas
1. Primera C/D 1985-88 in the same shape (the es Wikipedia series continues), and 1960-64 backwards.
2. Goleadores tables (C and D 1977-84) as people/squad notes with birth data.
3. Resolve the `-ar-unresolved` clubs (club pages) and fold the duplicates; find zone-match sources for D 1982-84 (Biblioteca del Fútbol Argentino "Resultados de 198x" is cited by every page).

## Fold (RB3-ARG81CD, 2026-12-09)
- `incoming/RB3-ARG81CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
