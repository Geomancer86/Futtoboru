# R-898: Peru 1967-1970 (continues R-895)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction. For each club that differed the club's lines were asked for a second time and came back the same; no row was changed to fit a table. Source: es Wikipedia "Campeonato Descentralizado <year>" (the "Campeonato_Peruano_de_Futbol_de_1967" title gives 404). RSSSF tablesp/peru67..69 not read; peru70.html holds only the Copa Presidente 1970 (a cup).

- **1967:** 14 clubs, 182 rows (grid, each match once by home club, no round or date). 2-1-0 points. Universitario champions (41). Municipal and Alfonso Ugarte relegated. Table differs from rows for 5 clubs (Alianza, Defensor Lima, Atletico Grau, Juan Aurich, Centro Iqueno): exception. "Alfonso Ugarte de Chiclin" staged as the R-895 id `alfonso-ugarte-peru` (matched by name and competition, the page prints no link); Porvenir Miraflores = `porvenir-miraflores-lima`, Juan Aurich = `juan-aurich`, by name.
- **1968:** 14 clubs, 182 rows, table equals rows for all 14 clubs. The rules text says 2 points per win, but the printed points fit 3-1-0 (Cristal 15-7 = 52, Aurich 16-5 = 53). Sporting Cristal printed first on 52 with Aurich second on 53: no deduction printed; title play-off Cristal 2-1 Aurich (15 Jan 1969, Estadio Nacional) and relegation play-off Centro Iqueno 1-0 Mariscal Sucre in `results_1968_peru_playoff.csv` (no home side printed, order kept). Mannucci (9th) relegated to the Copa Peru as lowest provincial club. Ids: `carlos-a-mannucci`, `kdt-nacional-lima` (by name).
- **1969:** Apertura (14 clubs, table and grid printed, NOT staged), first stage (single round, 91 rows staged with its printed table; 2-1-0), then Liguilla Final (6) and Liguilla Descenso (8) from the first-stage points. The liguilla grids came back flattened: no score can be paired with its clubs, so the 15 + 28 liguilla matches are not staged (exception, all 14 clubs; final standings in the edition notes). First-stage table differs for Defensor Arica (GA) and Centro Iqueno (GF): exception. Second-place play-off Defensor Arica 2-1 Deportivo Municipal (6 Jan 1970) in `results_1969_peru_playoff.csv`. Universitario champions (25), Centro Iqueno and KDT Nacional relegated.
- **1970:** the page prints standings only, no match result: no results file. The two printed final liguilla tables (32 played) are staged as the league table (Sporting Cristal champions 71, Universitario 70; Deportivo Sima and Atletico Grau relegated, 40 points each). Points mix 2-1-0 (first round) and 4-2-0 (second round and liguillas): exception. New club `deportivo-sima-peru`; `atletico-torino` by name.
- No points deduction printed in any season.

## Left over
Peru 1969 Apertura (table and grid), 1969 liguilla matches (needs a source with a clear grid or another read of the page), 1970 league match results (none printed on the es Wikipedia page; look for another source), RSSSF peru67-69 as second source.

## Fold (R-898, 2026-12-06)
- `incoming/R-898/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
