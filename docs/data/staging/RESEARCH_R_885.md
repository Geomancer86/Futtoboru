# R-885: Chile 1959-1960, Peru 1956-1960 (continues R-882, R-878)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction. Where a table differed, the disputed grid cells were asked for a second time and came back the same.

## Chile (`chile-pro` files)
Source: RSSSF chile59, chile60. No dates printed; each row's note carries its round. Points 2-1-0. Existing ids only (Rangers = `rangers-talca`, San Luis = `san-luis-quillota`, O'Higgins = `cd-ohiggins`, La Serena = `deportes-la-serena`, Santiago Morning = `santiago-morning`); no new Chile club.
- **1959:** 14 clubs, 26 rounds, 182 rows; table equals the rows for all 14. Universidad de Chile and Colo Colo level on 38 points; the title play-off Universidad de Chile 2-1 Colo Colo (Santiago, no date) is in `results_1959_chile-pro_playoff.csv`. La Serena relegated. Copa Chile (Santiago Wanderers 5-1 La Serena in the final) and the Second Division (Santiago Morning promoted) are not staged.
- **1960:** 14 clubs, 182 rows; table equals the rows for all 14. Colo Colo champions (35). The page prints Magallanes relegated and Green Cross promoted although Universidad Catolica and Ferrobadminton also finished on 18 points; the page's three-season average table has Magallanes last (21.67). Copa Chile (La Serena 4-1 Santiago Wanderers) and Second Division not staged.

## Peru (`peru` files)
Source: es Wikipedia season pages, results grid with no round or date. The printed points fit 2-1-0 in every season (two for a win, one for a draw). Each grid has 90 first-stage matches, 18 per club.
- **1956:** 10 clubs, 90 rows, a single round robin; table equals the rows. Sporting Cristal champions; Carlos Concha (`carlos-concha-lima`) relegated.
- **1957:** 10 clubs, 90 first-stage rows; first-stage table equals the rows. The page then has a title liguilla (Alianza Lima, Atletico Chalaco, Sporting Cristal, Centro Iqueno, Universitario) and a relegation liguilla (the other five), 22-game cumulative tables. Centro Iqueno champions; Porvenir Miraflores relegated. The page prints the liguilla scores only as two unlabelled cells per row with no opponent, so no liguilla match is staged (never an unprinted pairing); the staged table is the first-stage one, and the row notes carry the liguilla result.
- **1958:** same format, first-stage table staged. Sport Boys champions (26 points after the liguilla), Mariscal Sucre relegated. Sport Boys goals against (22 printed, 23 rows), Deportivo Municipal goals for (28 and 27) and Alianza Lima goals (32 and 25 printed, 33 and 24 rows) differ: exception.
- **1959:** same format. Universitario champions (33), Union America relegated. Centro Iqueno goals for (34 printed, 32 rows), Sport Boys goals against (18 and 17) and Mariscal Castilla goals against (34 and 33) differ: exception. The page's own "ascensos y descensos" section names Mariscal Sucre as relegated that year; Mariscal Sucre is not in the 1959 grid, as printed.
- **1960:** single round robin, 90 rows. Universitario champions; Mariscal Castilla relegated. Six clubs differ in goals (wins, draws, losses and points all equal the rows): exception listing all six. The page's promotion table is inconsistent with the grid (names Mariscal Sucre as promoted and Union America as the relegated club; the infobox names Defensor Lima); not staged, not read further.
- **Table form of 1957-59:** the league table file is the 18-game first-stage table, so the position column is the first-stage position, not the final one; the champion and the relegated club are in the row notes.

## Clubs
- Existing: alianza-lima, universitario-de-deportes, centro-iqueno-lima, atletico-chalaco, sport-boys, ciclista-lima, deportivo-municipal-lima, mariscal-sucre-fc, sporting-cristal, carlos-concha-lima.
- New in `clubs.json`: `porvenir-miraflores-lima` (1957), `mariscal-castilla` (1958 to 1960), `union-america-lima` (1959). None merged with another club on name alone.

## Files
`results_<Y>_peru.csv`, `league_table_<Y>_peru.csv` for 1956 to 1960; `results_<Y>_chile-pro.csv`, `league_table_<Y>_chile-pro.csv` and `results_1959_chile-pro_playoff.csv` for Chile; `seasons/1956..1960/season.json` (all existing editions, countries and calendars kept; Peru added to each, Chile added to 1959 and 1960); `table_exceptions_R-885.json` (1958, 1959, 1960 Peru).

## Fold (R-885, 2026-12-06)
- `incoming/R-885/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
