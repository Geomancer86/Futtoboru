# R-902: Colombia and Ecuador national 1967-1970 (continues R-900)

Sources: es Wikipedia "Campeonato colombiano 1967..1970" and "Campeonato Ecuatoriano de Futbol 1967..1970", read through the fetch tool's page summary in blocks of fechas; fecha text was transcribed into scratch files and parsed by script (club codes mapped to ids, unknown code = stop); every printed table compared with the rows by script. RSSSF not fetched (the es pages cite it as their source). No Wikidata. Points 2-1-0.

| Country, season | Clubs | Table staged | Rows | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1967 | 14 | single table, 52 fechas | 364 of 364 | 14/14 -> 14/14 | 0 |
| Colombia 1968 | 14 | sum of the two printed tournament tables | 363 of 364 (+4 final/third-place legs in playoff csv) | Apertura 14/14, Finalizacion 12/14 -> 12/14 | 2 |
| Colombia 1969 | 14 | sum of the two printed tables, unchecked | 0 league (+9 in playoff csv: desempate and triangular) | - | 0 |
| Colombia 1970 | 14 | sum of the two printed tables, unchecked | 0 league (+12 in playoff csv: cuadrangular) | - | 2 (page's own table oddities) |
| Ecuador national 1967 | 10 | printed final table, unchecked | 0 (+1 relegation playoff) | - | 0 |
| Ecuador national 1968 | 12 | the two final group tables (first-stage points carried) | 182 grid rows | 9/12 -> 9/12 | 3 |
| Ecuador national 1969 | 14 | printed final table, unchecked | 0 | - | 0 |
| Ecuador national 1970 | 13 | the two final group tables as printed, unchecked | 0 (+2 promotion playoff legs) | - | 2 |

## Colombia
- 1967: Deportivo Cali champions (73 pts), Millonarios second; all 52 fechas print 7 matches with dates (fecha 8 "26-27 March", staged 1967-03-26). Printed table equals the rows for every club.
- 1968: Apertura (fechas 1-26) and Finalizacion (27-52) tables are both printed, no aggregate. The staged `league_table_1968_colombia.csv` is the club-by-club sum of the two (not a printed table; order by points then goal difference). Apertura equals its rows for 14 clubs; Finalizacion differs for Bucaramanga and Union Magdalena because fecha 50 prints 6 of 7 matches (Bucaramanga v Union Magdalena absent; Bucaramanga's 25 printed matches re-read once). The final (Union Magdalena 3-2 Deportivo Cali on aggregate, 12 and 15 December) and the third-place playoff (Millonarios 6-5 Junior) are in `results_1968_colombia_playoff.csv`.
- 1969 and 1970: es Wikipedia prints league results only as grids with no fecha numbers or dates; no league match staged (a grid match has no round). The two printed tables are summed into the staged table (unchecked). 1969 desempate (3 matches, Millonarios won the shootout 5-0) and triangular final (6 grid matches, no dates) and 1970 cuadrangular final (12 grid matches, no dates) are staged in the playoff csv with their stage label. 1969: Deportivo Cali champions, America de Cali runners-up; 1970: Deportivo Cali champions, Junior runners-up.
- Existing ids only.

## Ecuador national
- 1967: 10 clubs, results section empty, final table staged; El Nacional (first title) champions, Emelec second; Manta Sport 2-1 Patria relegation playoff (Cuenca); Espanol relegated. `manta-sport-club` (existing id) is Manta Sport, not America de Manta.
- 1968: grids staged by stage label (primera etapa 132, grupo 1 30, grupo 2 20; Estibadores Navales' s/j cells not staged). Deportivo Quito champions, Barcelona second.
- 1969: results empty, table staged; LDU Quito champions. New club `inecel-ecuador` (clubs.json).
- 1970: Barcelona champions (4th title). The grid cells were read once and 9 of 13 clubs disagreed with the printed first-stage table, so no grid row is staged; a second cell-by-cell read was refused by the fetch tool. The Aucas v Politecnico promotion playoff (1-2, 1-1, January 1971) is staged.
- Guayaquil professional league (guayaquil-professional-championship) 1967-1970: not checked.

## Left
- Colombia 1969 and 1970 league matches (need a source with fechas, e.g. RSSSF, or a reliable grid read), Ecuador 1967 and 1969 league matches (page results empty), Ecuador 1970 grids, Guayaquil league 1967-1970 if still separate.

## Fold (R-902, 2026-12-06)
- `incoming/R-902/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
