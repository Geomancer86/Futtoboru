# R-854: Uruguayan Primera Division 1936-1940 (continues R-848)

Sources read: RSSSF tablesu/uru36..uru40.html (final table + round lists with a bye per round from 1938, playoffs), tablesu/uruhist.html cited for the tables. The pages were read through the fetch tool's page summariser (no raw HTML); the one disagreement found (1940 round 12) was re-read verbatim. All five seasons staged under `uruguayan-primera-division` (`seasons/1936..1940/season.json` are new; only squads.json existed).

## Per season
- **1936:** 10 clubs, 18 rounds, Penarol champions. All 90 matches, undated (`results_1936_uruguay.csv`); reproduces the printed table exactly (287 goals). River Plate = `ca-river-plate-montevideo`. No exception.
- **1937:** 10 clubs, 18 rounds, Penarol champions. All 90 matches; table reproduced exactly (328 goals). `results_1937_uruguay_playoff.csv`: Liverpool (Intermedia champions) v Racing 4-1, 4-1 (Racing home), 1-0 playoff; printed outcome Liverpool promoted, Racing stayed. The page also lists a "Defensor 4-1 Racing relegation playoff" line that the summary did not make clear (Defensor finished last on 10 points, Racing 7th): not staged. Liverpool = `liverpool-montevideo`. No exception.
- **1938:** 11 clubs (Liverpool up), 22 rounds, 110 matches with one bye a round; Penarol champions; table reproduced exactly (380 goals). Playoff file: Liverpool v Progreso 3-1, 2-3 (Progreso home), 2-1 playoff; Liverpool stayed. No exception.
- **1939:** 11 clubs, 22 rounds, 110 matches; Nacional and Penarol level on 28, Nacional won the championship playoff 3-2 a.e.t. on 28 Apr 1940 (43,000, Centenario). Round 13 Nacional v Racing is an award to Racing (originally 6-1, ineligible player): row without goals, note quotes the print. Table counts the 6-1: exception (Nacional, Racing). Playoff file also holds Progreso v Bella Vista 2-1, 2-0, 0-3 playoff (Bella Vista stayed; Progreso = `progreso-montevideo`).
- **1940:** 11 clubs, 22 rounds, 110 matches; Nacional champions. Round 12 prints Wanderers 3-9 Penarol (verbatim); the table fits a 3-0: exception (Wanderers, Penarol), row kept as printed. Playoff: Bella Vista v Cerro 2-0, 4-0 (Bella Vista printed first in both; kept as printed); Bella Vista stayed. Cerro = `cerro-montevideo`.

## Records
No new clubs: every id exists in staging clubs.json (Penarol = `curcc`). No ids assigned. Calendars are placeholders (no dates printed), as in 1935.

## Not found / next
Dates for every round 1936-40 (club pages, es Wikipedia season pages); the 1937 Defensor-Racing line; the 1940 round-12 score from a second source; the intermedia/Segunda tables for these seasons.

## Fold (R-854, 2026-12-05)
- `incoming/R-854/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1936/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
