# R-873: Argentina and Uruguay 1951-1955

Sources: RSSSF `tablesa/arg51..arg55.html` (rounds and results, no table), `tablesa/arghist-pro1950s.html` (the printed final tables), `tablesu/uru51..uru55.html` (Primera A only; round lists carry no dates). Files: `results_<YYYY>_<country>.csv`, `league_table_<YYYY>_<country>.csv`, `_playoff` files, `seasons/<YYYY>/season.json`, `table_exceptions_R-873.json`. Not read: es Wikipedia season pages, Primera B.

## Argentina (AFA Primera Division)
- 1951: 17 clubs, 272 rows + 2-leg playoff (Racing Club v Banfield, 0-0 and 1-0, 1 and 5 Dec) in `_playoff`; table equals the rows for every club. New club id `quilmes-cricket-club` (page prints "Quilmes"; not merged with the 1890s Quilmes ids).
- 1952: 16 clubs, 240 rows (1 decided on points: Newell's v River Plate, suspended at 60 minutes, printed 0-1, no goals in the row); table counts that match: exception for River Plate and Newell's.
- 1953: 16 clubs, 240 rows; table equals the rows. Three matches abandoned on 13 Sep with the printed final score kept (the page says the rest was played on 16 Sep).
- 1954: 16 clubs, 240 rows; table equals the rows. Eleven matches suspended and continued 6 and 18 Oct; row date is the first day, final score kept.
- 1955: 16 clubs, 243 rows (3 abandoned without goals, 2 awarded without goals and without a credited side, 1 continuation row 10 Aug); the printed table counts both awards: exception for River Plate, San Lorenzo, Estudiantes.
- Estudiantes and Gimnasia are printed with "Eva Peron" (La Plata renamed) in 1953-55 and mapped to `estudiantes-la-plata` / `gimnasia-y-esgrima-la-plata`; Banfield maps to `banfield-athletic-club`.

## Uruguay (Primera A)
- 1951: 10 clubs, 90 rows; Nacional and Danubio differ from the printed table (exception, no cause printed). New ids none: `cerro-montevideo`, `danubio-montevideo` exist.
- 1952: 10 clubs, 90 rows + playoff 25 Feb 1953 (Nacional 4-2 Penarol); table equals the rows.
- 1953, 1954: 90 rows each; table equals the rows. "CS Miramar" (1954) maps to the existing `sportivo-miramar-montevideo` (Club Sportivo Miramar).
- 1955: 90 rows; Sud America and Liverpool printed points do not match W/D (exception).

Season packs hold the argentina and uruguay editions, countries and countryCalendars only; Uruguay calendar bounds are placeholders as in 1945.

## Fold (R-873, 2026-12-06)
- `incoming/R-873/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1951/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
