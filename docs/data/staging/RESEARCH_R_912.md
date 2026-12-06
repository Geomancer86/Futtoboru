# R-912: Peru and Uruguay 1975-1976 (continues R-909)

Sources: es Wikipedia "Campeonato Descentralizado 1975" and "1976", "Campeonato Uruguayo de Primera Division 1975" and "1976". RSSSF `tablesp/peru75.html` was read (first-stage table equals es Wikipedia); `tablesp/peru76.html` and `tablesu/uru75.html` are 404, `tablesu/uru76.html` not tried. Every page was read through the fetch tool's summary (a small model), so a score may be misread. Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). No new clubs: every id already exists (`clubs.json` not needed).

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1975 | 18 | 306 (+1 playoff) | 9/18 -> 9/18 | 9 |
| Peru 1976 | 16 | table only (0 rows) + 1 playoff | no rows to check; every printed row consistent | 0 |
| Uruguay 1975 | 12 | table only (0 rows) + 1 playoff | no rows to check; every row consistent | 0 |
| Uruguay 1976 | 12 | table only (0 rows) + 1 playoff | no rows to check; every row consistent | 0 |

## Peru
- **Points system:** the printed points fit 2-1-0 for every club in all staged tables (1975: Alianza Lima 19 W 12 D = 50; 1976: Union Huaral 15 W 9 D = 39); played = W+D+L everywhere and goals for equal goals against in total (762 in 1975, 630 in 1976). No points deduction printed.
- **1975:** the staged table is the first stage (18 clubs, 34 each; es Wikipedia and RSSSF equal). The 306 rows come from the page's first-stage "Local x Visitante" grid (row club = home, column = away, no dates; the diagonal is empty in every row, 306 distinct pairs). Nine clubs differ from the printed table (Universitario, Melgar, Juan Aurich, Deportivo Junin, Sport Boys, Deportivo Municipal, Union Tuman, Leon de Huanuco, Atletico Grau; the other nine are equal). Each of those clubs' home and away lines were read a second time and gave the same cells, so no row was changed and the 9 clubs are one `conflict` exception (details in `table_exceptions_R-912.json`). The Liguilla Final (top six, points carried over, 39 played; Alianza Lima 57, Alfonso Ugarte 51, Universitario 51, Melgar 42, Juan Aurich 46, Deportivo Junin 37 on es Wikipedia) is table only and in the edition note; es Wikipedia and RSSSF differ there (Melgar GA 45 v 47, Juan Aurich 17-12-10 / 46 v 14-13-12 / 41) and es Wikipedia lists Melgar above Juan Aurich; no Liguilla Final result is printed in a mappable form. Playoff file: second-place play-off Alfonso Ugarte 0-0 Universitario, 29 Feb 1976 (RSSSF prints 1 March; the page date used), Alfonso Ugarte won 5-4 on penalties (in the note, row has no goals beyond 0-0). Alianza Lima champions; Union Tuman and Atletico Grau to Copa Peru 1976. "Colegio Nacional (Iquitos)" on RSSSF is the page's CNI (`cni-peru`).
- **1976:** 16 clubs, 30 rounds, the staged table is the single league phase (table only: the page has no results grid). Union Huaral and Sport Boys level on 39; the single final of 5 Jan 1977 (Estadio Nacional, 43,672) is in the playoff file as Sport Boys 0-2 Union Huaral (half-time 0-1). The page contradicts itself: the prose says "Sport Boys venciendo por 2-0" while the score box prints 0:2 and names Huaral champion (first title); the score box was kept and the conflict is in the row note. Carlos Mannucci relegated to Copa Peru 1977.

## Uruguay
- **1975:** 12 clubs, 22 rounds, 2-1-0 points, table only (the page prints no round list or grid). Penarol champions unbeaten (38). Liguilla Pre-Libertadores table only (Penarol 9, Danubio 7, Huracan Buceo 6, Nacional 6, River Plate 2, Liverpool 0); desempate Nacional 3-1 Danubio in the playoff file (no date printed; home = first printed). The page does not name the relegated club.
- **1976:** 12 clubs, 22 rounds, table only. Defensor champions (32, first title) by winning the Liguilla Pre-Libertadores title play-off 4-1 v Penarol (27 Dec 1976, Estadio Centenario, 48,000, half-time 2-0; playoff file). Liguilla table only (Defensor 8, Penarol 8, Nacional 6, Wanderers 5, Huracan Buceo 3, Danubio 0). Fenix relegated by the two-season aggregate, Bella Vista promoted. Fenix, Rentistas and Sud America all finished on 18 as printed (order as printed).
- Ids: Penarol = `curcc`, Defensor = `defensor-montevideo`, Rentistas = `club-atletico-rentistas`, Racing = `racing-club-montevideo`, Sud America = `sud-america-montevideo`, others as in R-909.

## Files
- `seasons/1975/season.json`: existing Chile content kept; Peru and Uruguay added to `countries`, `countryCalendars` (Peru opens 11 Jan 1975 as printed, closes and Uruguay bounds placeholder, D30), `editions` and `sources`.
- `seasons/1976/season.json`: new (no 1976 season.json existed), Peru and Uruguay editions and calendars (Peru opens 30 May 1976 as printed).
- `table_exceptions_R-912.json`: 1 conflict entry (Peru 1975, 9 clubs).

## Left over
Peru 1976 and Uruguay 1975-76 match results (not printed on es Wikipedia), Peru 1975 Liguilla Final results and the cause of the 9-club grid/table conflict (needs a direct read of the grid), a second source for Uruguay 1975-76 and Peru 1976.

## Fold (R-912, 2026-12-06)
- `incoming/R-912/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1976/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
