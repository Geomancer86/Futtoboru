# R-895: Chile 1966-1970, Peru 1966 (continues R-889); STOPPED at the time limit

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction. For every club that differed (beyond explained bonus points) the club's lines were asked for a second time and came back the same; no row was changed to fit a table.

## Chile (`chile-pro` files, RSSSF chile66..chile70, no dates, round in each row note)
- **1966:** 18 clubs, 34 rounds, 306 rows, table equals rows for all 18. Universidad Catolica champions (48), Ferrobadminton relegated, Huachipato promoted. Round lists print "Green Cross", the table "Green Cross-Temuco": staged as `green-cross-temuco` as in R-889. 2-1-0 points.
- **1967:** 18 clubs, 34 rounds, 306 rows, table equals rows. Universidad de Chile champions (56), San Luis relegated, Concepcion promoted. 2-1-0.
- **1968:** multi-stage season (Metropolitano 14 rounds + Provincial 18, Promocional, Serie A/B, then the Torneo Nacional of 10 clubs, 18 rounds). Only the Torneo Nacional is staged (10 clubs, 90 rows; table equals rows; Santiago Wanderers champions, 25 points, 2-1-0). The earlier stages (tables and scores are printed) are NOT staged: left over. The second-place play-off Universidad Catolica v Universidad de Chile has no printed score (in the table row note). Edition participants are the 10 clubs; the other 8 first-division clubs played the earlier stages only.
- **1969:** Torneo Nacional of 18 clubs in Series A and B (18 rounds, interseries games), 162 rows, staged as the league table. Printed points include first-phase bonus points (5 to 1 for the top five of each first-phase table; the page names them), so they do not fit 2-1-0: exception for 10 clubs. La Serena and Magallanes goals differ: exception. Final stage (6 clubs, 5 rounds, 15 rows; Universidad de Chile champions) in `results_1969_chile-pro_playoff.csv`. Relegation play-off Magallanes beat Santiago Morning (4-1, 2-1, home sides not printed): not staged, in the Magallanes table note; Santiago Morning relegated. First phase not staged.
- **1970:** same format, 162 rows, two exceptions (bonus points; goals/results of four clubs). Final stage (8 clubs, 7 rounds, 28 rows), the championship play-off (Colo Colo 2-1 Union Espanola, Santiago, home side not printed) and the three-match relegation play-off Union Calera/Palestino (Palestino relegated; first match listed home as printed) are in `results_1970_chile-pro_playoff.csv`. Union San Felipe promoted. First phase not staged.
- No points deduction printed in any season. Ids: Concepcion = existing `deportes-concepcion`, `cd-antofagasta`, `club-de-deportes-lota-schwager`, `huachipato-talcahuano`, `club-deportivo-ferrobadminton`.

## Peru
- **1966:** es Wikipedia, first Campeonato Descentralizado, 14 clubs (provincial clubs added), 182 rows (grid, no round or date). The printed points fit 2-1-0 (two for a win, one for a draw). Universitario champions (41). Melgar, Alfonso Ugarte, Octavio Espinosa and Carlos Concha relegated. Table differs for five clubs (Defensor Arica, Mariscal Sucre, Deportivo Municipal, Octavio Espinosa, Carlos Concha): exception. Atletico Grau = existing `club-atletico-grau` (its record lists Primera Division 1966-70). New clubs: `melgar-1966-peru` (not merged with the Arequipa record on name alone), `alfonso-ugarte-peru`, `octavio-espinosa-peru`.
- **1967-1970: NOT DONE (time limit).**

## Left over
Peru 1967-1970 (es Wikipedia); Chile 1968-1970 first-phase and 1968 Promocional/Serie stages.

## Fold (R-895, 2026-12-06)
- `incoming/R-895/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1967/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1968/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1969/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1970/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
