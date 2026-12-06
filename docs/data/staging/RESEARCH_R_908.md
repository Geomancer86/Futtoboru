# R-908: Mexico 1970-71 and 1971-72, Colombia 1972, Ecuador national 1972 (the part R-906 did not reach)

Sources: RSSSF `tablesm/mex71.html` and `mex72.html` (read through the fetch tool's page summary, by rounds, every round's match count checked: 34 rounds x 9); es Wikipedia `Campeonato_colombiano_1972` and `Campeonato_Ecuatoriano_de_Fútbol_1972` (grids read through the fetch tool). Goalscorer lines not staged. No Wikidata. Points 2-1-0. Dates: the RSSSF round lists print month and day only, so Mexico match dates are blank (years not printed).

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Mexico 1970-71 | 18 | two printed group tables as one table | 306 (+5) | 18/18 -> 18/18 | 0 |
| Mexico 1971-72 | 18 | two printed group tables as one table | 306 (+11) | 18/18 -> 18/18 | 0 |
| Colombia 1972 | 14 | sum of the two printed tournament tables (no aggregate printed) | 364 (+12) | 28/28 tournament rows -> same | 0 |
| Ecuador national 1972 | 10 | sum of the two printed stage tables | 112 (+10) | 14/16 stage rows -> 14/16 | 1 entry (El Nacional, LDU Quito) |

## Mexico
- 1970-71: groups "Corsairs" and "Pirates" (nine clubs each), 34 rounds, printed [Nov 25] to [Jul 25]; the group in each row note. America champions over Toluca (0-0, 2-0); Pachuca beat Atlas in the relegation play-off (2-2, 1-1, 0-2). Round 23 America 2-0 Atlante was "suspended at 68' ... Atlante finished with 6 players" and the page keeps the 2-0: staged as printed with the note in the source column; the printed table counts it.
- 1971-72: "Group A" and "Group 1", 34 rounds. Round 22 Cruz Azul v Irapuato was printed postponed with no score and then "Rescheduled match Round 22 [May 3] Cruz Azul 2-0 Irapuato": staged once, as the later played match. Cruz Azul champions (single-leg final 4-1 v America after semi-finals Guadalajara and Monterrey); relegation play-offs: Atletico Espanol and Veracruz won their semi-final series (Torreon 1-1, 2-3; Irapuato 1-3, 0-0), Torreon beat Irapuato 1-0 in the final, Irapuato relegated, Atlas promoted. Home sides in the play-offs are not printed (first-listed club as home, venue in the note).
- Both seasons: every computed row (P, W, D, L, GF, GA, points) equals the printed row for all 18 clubs. Home sides in the rounds are the first-listed club.
- Club ids, none new: Jalisco = `cd-oro-guadalajara` (its club record: Oro sold and renamed Jalisco in 1970; the page prints no origin); Atletico Espanol = `necaxa-mexico-city` (the 1970-71 page prints "Necaxa was sold and changes its name to Atletico Espanol (October 22)"); Monterrey = `monterrey-mexico-1956` (as in the 1969-70 files), Laguna = `cd-laguna-torreon`, Torreon = `cd-torreon-mexico`, San Luis = `san-luis-de-potosi`.
- The 1970-71 relegation play-off line prints Estadio Revolucion Mexicana, Jalisco and Leon; the second-leg aggregate is not printed.

## Colombia 1972
- 14 clubs, Apertura and Finalizacion (26 matches per club each), printed as home-versus-away grids only (no fecha, no date). The 364 cells are staged with home = row (stated in each source note); both grids reproduce the printed tournament tables for all 14 clubs (script check). Table = club-by-club sum (order points, goal difference, goals for).
- Desempate Finalizacion (Cali, Millonarios, Nacional tied on 36): 6 matches from the grid; triangular final (Cali, Junior, Millonarios): 6 matches from the grid; both equal their printed tables. Millonarios champions (5 points), Cali runners-up. No club outside the 1971 league; no promotion or relegation printed.

## Ecuador national 1972
- Primera etapa (8 clubs) and Segunda etapa (8 clubs; LDU Portoviejo and Deportivo Quito promoted in mid-season replace Universidad Catolica and Olmedo): 14-match round robins printed as grids (the Fecha blocks are empty), 56 cells each, home = row. Primera etapa grid equals its table; Segunda etapa differs for El Nacional and LDU(Q) (grid cell LDU(Q) v El Nacional 2-1 against a table that fits 0-1; re-read twice, same): exception filed, the staged table rows are the printed ones.
- Table = sum of the two printed stage tables (10 clubs: games differ, 28 or 14). Barcelona 1-0 Emelec (desempate for second place, no date); triangular final grid (6 matches): Emelec champions 5, El Nacional 4, Barcelona 3, equal to its printed table.
- Promotion games with dates (Jan-Feb 1973): Pichincha first phase Universidad Catolica v LDU Quito (3 matches) staged in the playoff csv. Not staged: series with clubs outside the league (Aucas, Guayaquil Sport, Everest, America de Ambato, San Antonio, Atletico Riobamba) and Chimborazo (no scores printed).
- "LDU(P)" = `liga-deportiva-universitaria-de-portoviejo` (printed Portoviejo, Manabi); "Dep.Quito" = `deportivo-quito` (Sociedad Deportivo Quito).

## Files
- Seasons: `seasons/1970-71`, `seasons/1971-72` (new, minimal, edition each); `seasons/1972/season.json` (all existing content kept; countries colombia and ecuador added with placeholder countryCalendars; two editions added). No new clubs, so no `clubs.json`. `table_exceptions_R-908.json`: 1 entry, kind conflict.

## Fold (R-908, 2026-12-06)
- `incoming/R-908/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1970-71/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971-72/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
