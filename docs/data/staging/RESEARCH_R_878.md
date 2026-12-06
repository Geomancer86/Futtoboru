# R-878: Chile, Peru 1951-1955, Mexico 1950-51..1951-52 (written by the PM from the lane's report)

The lane wrote no RESEARCH.md. Every page was read through the fetch tool's summary, so a score may be misread. Each difference between a table and its rows is filed as an exception, not corrected.

## Chile
- **Source:** RSSSF chile51..chile55. No dates are printed. The aggregate final table is staged as printed, at 2 points a win.
- **1951:** 12 clubs, 162 rows covering the first stage, the championship group and the relegation group. The final, Unión Española 1-0 Audax Italiano on 13 Dec 1951, is in the `_playoff` file. Colo Colo's goals against and Santiago Wanderers' goals for differ from the rows (exception).
- **1952:** 12 clubs, 198 rows. The table equals the rows.
- **1953:** 14 clubs, 182 rows. Green Cross, Unión Española and Magallanes differ (exception). Round 19 prints Magallanes twice and no Unión Española match. "Universidad de Chile 2-2 Magallanes" is staged as printed, with a note.
- **1954 and 1955:** 14 clubs and 225 rows each. Both tables equal the rows.
- **Club ids:** existing ids reused, including palestino, rangers-talca and cd-ohiggins. Ferrobádminton's non-relegation is noted as the page's rule, which the page does not confirm.

## Peru
- **Source:** es Wikipedia results grids, with no round or date per match. Each season has 10 clubs and 90 rows. The printed points fit 2-1-0.
- **1951:** Sport Boys' goals against, Mariscal Sucre's goals for and Unión Callao's goals against differ (exception).
- **1952-1954:** the tables equal the rows.
- **1955:** Alianza Lima and Universitario finished level on 25 points. Their tie-break, 2-1 on 27 May 1956, is in the `_playoff` file.
- **Club ids:**
  - Mariscal Sucre is the existing mariscal-sucre-fc. Its record says the club was renamed from Sucre FC in 1951, and it is not merged with sucre-fbc-lima.
  - Unión Callao is club-union-callao.
  - New: association-chorrillos-lima (1952) and carlos-concha-lima (1954).

## Mexico
- **Source:** RSSSF mex51 and mex52. Each season has 12 clubs, 22 rounds and 132 rows, and both tables equal the rows.
- **Dates:** a round that prints one date gives it to its matches. Rounds that print several dates leave the match date blank, with the dates in the note.
- **Postponed matches:** each is staged once, as the later played match, with its own printed date. Two matches the page marks "postponed by storm", America v Leon (round 6) and Oro v Veracruz (round 14), were replayed inside their own round. The replayed line is staged, and the note says this is the lane's reading.
- **1951-52:** Veracruz 2-3 Necaxa keeps its printed score; the page says it was suspended at 85 minutes and the result stood.

## Not done (goes to the next lane)
- Mexico 1952-53, 1953-54 and 1954-55.
- Paraguay 1951-1955.

## Fold (R-878, 2026-12-06)
- `incoming/R-878/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
