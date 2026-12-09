# R-889: Chile 1961-1965, Peru 1961-1965 (continues R-885)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction. For every club that differed, that club's lines were asked for a second time and came back the same; no row was changed to fit a table.

## Chile (`chile-pro` files)
Source: RSSSF chile61..chile65. No dates printed; each row's note carries its round. Points 2-1-0. Existing club ids only, except one new club (below).
- **1961:** 14 clubs, 26 rounds, 182 rows. Universidad Catolica and Universidad de Chile level on 38 points; the two-leg title play-off (1-1, then Universidad de Chile 2-3 Universidad Catolica) is in `results_1961_chile-pro_playoff.csv` (Universidad Catolica champions). No relegation printed; four clubs promoted. Table differs for Palestino (47 for, rows 49), Ferrobadminton (52 against, rows 53), San Luis (58 against, rows 59): exception.
- **1962:** 18 clubs, 34 rounds, 306 rows. Universidad de Chile and Universidad Catolica level on 50 points; the title final Universidad de Chile 5-3 Universidad Catolica (Santiago de Chile) is in the playoff file; the page prints a marker "3-63" before it, not read as a date, none staged. Green Cross relegated. Unión Calera is staged as `union-la-calera` (the page prints the place "La Calera"; the existing record is the club of La Calera). Table differs for Santiago Wanderers (49 for, 50 against; rows 50, 51) and Palestino (44 for, 59 against; rows 45, 60): exception.
- **1963:** 18 clubs, 306 rows. Colo Colo champions (53), O'Higgins relegated. Table differs for La Serena (64 for, 54 against; rows 63, 53) and O'Higgins (41 for, 58 against; rows 40, 57): exception.
- **1964:** 18 clubs, 306 rows. Universidad de Chile champions (52), Ferrobadminton relegated. Table differs for Colo Colo (52 against, rows 51) and Union San Felipe (51 for, rows 50): exception. (One re-read of the Colo Colo/Union San Felipe lines listed an extra "Universidad de Chile 1-2 Colo Colo" in round 12; the page's other reads and the table do not have it, a second Universidad de Chile-Colo Colo match in a different round already exists, so it was not staged as a duplicate.)
- **1965:** 18 clubs, 306 rows. Universidad de Chile champions (57), Coquimbo Unido relegated (10 points). The table prints "Green Cross-Temuco" (note: Green Cross and Deportes Temuco merged on 22 February 1965) while the round lists print "Green Cross"; staged under the new id `green-cross-temuco` with a record in `clubs.json`, not merged with `green-cross-santiago`. Table differs for Union Espanola (73 for, 65 against; rows 74, 66) and San Luis (45 for, 66 against; rows 46, 67): exception.
- No points deduction printed in any of the five seasons. Copa Chile and Second Division not staged.

## Peru (`peru` files)
Source: es Wikipedia season pages, results grid with no round or date. The printed points fit 2-1-0 in every season (two for a win, one for a draw).
- **1961:** 10 clubs, 90 rows, single round robin; Sporting Cristal and Alianza Lima level on 26 points; title play-off Sporting Cristal 2-0 Alianza Lima (Estadio Nacional, printed 6 January 1962) in `results_1961_peru_playoff.csv`. Mariscal Sucre relegated. Table differs for Alianza Lima (16 against, rows 15) and Centro Iqueno (35 for, rows 34): exception.
- **1962:** 10 clubs, 90 rows; Alianza Lima champions (27), Atletico Chalaco relegated; table equals the rows. New club KDT Nacional.
- **1963:** 10 clubs, 90 rows; Alianza Lima champions (28), Mariscal Sucre relegated. Deportivo Municipal differs (20 for, 30 against; rows 21, 29): exception.
- **1964:** first stage 10 clubs, 90 rows; first-stage table equals the rows. Then a title liguilla (five clubs, 22-game cumulative tables; Universitario champions, 36 points) and a relegation liguilla (the other five; KDT Nacional last, relegated). The page prints the liguilla scores only as two unlabelled cells per row with no opponent, so no liguilla match is staged; the staged table is the first-stage one (position column is the first-stage position) and the row notes carry the liguilla result. The page prints "Defensor Brena" for the club that appears as "Defensor Lima" in 1961-63 and 1965; staged as `defensor-lima` because that club's record lists "Club Deportivo Defensor Brena" among its names (not on the name alone). Carlos Concha (`carlos-concha-lima`) is back in the 1964 grid.
- **1965:** first stage 10 clubs, 90 rows; first-stage table equals the rows. Title liguilla (Alianza Lima champions, 32 points) and relegation liguilla (Ciclista Lima last, relegated). The liguilla "results" the page reading returned as a list were not printed with opponent labels in the tables (only two cells per row), so no liguilla match is staged and the outcome is in the row notes. New club Defensor Arica (printed separately from Defensor Lima); the page's infobox names Mariscal Sucre as promoted, not in the grid, as printed.

## Clubs
- Existing: all Chilean clubs of the five seasons, alianza-lima, universitario-de-deportes, centro-iqueno-lima, atletico-chalaco, sport-boys, ciclista-lima, deportivo-municipal-lima, mariscal-sucre-fc, sporting-cristal, defensor-lima, carlos-concha-lima, union-la-calera, union-san-felipe, coquimbo-unido, green-cross-santiago (1961-64).
- New in `clubs.json`: `kdt-nacional-lima` (1962-64), `defensor-arica-lima` (1965), `green-cross-temuco` (1965).

## Files
`results_<Y>_chile-pro.csv`, `league_table_<Y>_chile-pro.csv` (1961-1965), `results_1961_chile-pro_playoff.csv`, `results_1962_chile-pro_playoff.csv`; `results_<Y>_peru.csv`, `league_table_<Y>_peru.csv` (1961-1965), `results_1961_peru_playoff.csv`; `seasons/1961..1965/season.json` (all existing editions, countries and calendars kept; Chile and Peru added with placeholder calendar bounds); `table_exceptions_R-889.json` (Chile 1961-1965, Peru 1961 and 1963).

## Fold (R-889, 2026-12-06)
- `incoming/R-889/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
