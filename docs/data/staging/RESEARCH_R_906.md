# R-906: Colombia and Ecuador national 1971 (continues R-902); Mexico and the 1972 seasons not reached

Sources: es Wikipedia `Campeonato_colombiano_1971`, `Campeonato_Ecuatoriano_de_Futbol_1971`, read through the fetch tool's page summary (fechas 1-9, 10-17, 18-26 in separate reads); fecha text was parsed by script, every Apertura table compared with the rows by script. RSSSF not used for these two. No Wikidata. Points 2-1-0. Time limit reached before Colombia/Ecuador 1972 and Mexico 1970-71 / 1971-72 were staged (see Left).

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1971 | 14 | sum of the two printed tournament tables (no aggregate printed) | 181 of 182 Apertura (+12 cuadrangular grid, +3 desempate) | Apertura 10/14 -> 10/14 | 2 entries (America, Santa Fe; Cartagena, Tolima) |
| Ecuador national 1971 | 16 | the two octagonal tables as printed (second-stage matches only) | 0 (+2 promotion playoff) | - (no rows) | 0 |

## Colombia 1971
- Apertura (fechas 1-26, dated Sundays 7 Feb to 11 Jul 1971) is printed fecha by fecha; Finalizacion is a grid only (no fecha, no date), so no Finalizacion match is staged. The staged table is the club-by-club sum of both printed tables (order by points, goal difference, goals for); the rows cover the Apertura only.
- Fecha 23 prints "Santa Fe 0-1 Santa Fe" and nothing for America: the line is not staged (re-read verbatim once, same). Apertura rows vs printed table: America and Santa Fe each one match short; Cartagena and Tolima differ because fecha 24 prints Cartagena 1-0 Tolima (re-read once, same) while the printed table implies a draw. No row changed; exceptions filed.
- Cuadrangular final: grid of 12 matches (no dates) staged in the playoff csv with the stage label; the printed cuadrangular table equals the grid for all four clubs (Santa Fe and Atletico Nacional 7, Millonarios 6, Cali 4). Desempate: Nacional 0-0 Santa Fe (Medellin, 30 Jan), Santa Fe 0-0 Nacional (Bogota, 3 Feb), Santa Fe 3-2 Nacional (Cali, 10 Feb). The page prints the year 1972 only for the last match; the first two are dated 1972 as well (same series). Santa Fe champions (5th title).
- New club `oro-negro-colombia`; Real Cartagena = existing `real-cartagena-futbol-club` (founded 1971).

## Ecuador national 1971
- 16 clubs, two first-stage groups of eight, then octagonal final and octagonal del no descenso (14 matches each). Barcelona champions (18), America de Quito runners-up (17). The page prints results as grids without rounds or dates: no league match staged. Table = the two octagonal tables as printed, points all equal 2W+D. First-stage group tables are not staged.
- Juegos de Promocion (Pichincha): Aucas 0-0 Politecnico (12 Dec 1971), Politecnico 2-0 Aucas (19 Dec): staged in the playoff csv (read from the fetch summary, venue blank). The Manabi, Tungurahua, Chimborazo, Azuay and Guayas series (Green Cross, America de Ambato, Palestino, LDU Cuenca, Guayaquil Sport are outside the league and have no club record) are not staged.
- New club `brasil-ambato-ecuador`.

## Left
- Colombia 1972, Ecuador national 1972, Mexico 1970-71 (RSSSF `tablesm/mex71.html`: 18 clubs in two groups of nine, 34 rounds; printed group tables read: Toluca 43 and America 44 group winners, America champions over Toluca in the final; Atlas relegated after the play-off against Pachuca) and Mexico 1971-72 (`mex72.html`): no rows staged.
- Seasons: `seasons/1971/season.json` (all existing content kept, countries colombia and ecuador added, two editions added). `clubs.json`: 2 new. `table_exceptions_R-906.json`: 2 entries, kind conflict.

## Fold (R-906, 2026-12-06)
- `incoming/R-906/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
