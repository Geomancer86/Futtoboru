# R-905: Peru and Uruguay 1971-1972 (continues R-898 and R-901)

Sources: es Wikipedia "Campeonato Descentralizado 1971" and "1972", "Campeonato Uruguayo de Primera Division 1971" and "1972". RSSSF `tablesp/peru71.html` and `peru72.html` are 404; RSSSF `tablesu/uru71`/`uru72` were not tried (es Wikipedia prints every round). Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction, and for each club that differed the lines were asked for a second time (came back the same). Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`).

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1971 | 16 | table only (0 rows) | no rows to check; every printed row arithmetically consistent | 0 |
| Peru 1972 | 16 | table only (0 rows) + 16 playoff | Liguilla 6/6 -> 6/6; Descentralizado no rows | 1 (Atletico Grau) |
| Uruguay 1971 | 12 | 132 (+30 playoff) | 12/12 -> 12/12 (groups A and B 6/6, 6/6) | 0 |
| Uruguay 1972 | 12 | 132 (+2 playoff) | 11/12 -> 11/12 | 1 (Penarol) |

## Peru
- **Points system:** the printed points fit 2-1-0 in both seasons (Universitario 1971: 18 W 10 D = 46; Alianza 1972: 17 W 7 D = 41), with one printed row off (below). No points deduction printed.
- **1971:** one stage of 16 clubs, 30 matchdays (30 May 1971 to 8 Jan 1972). The page prints no match result at all (240 matches, 634 goals; the staged table's goals sum to 634), so only the printed table is staged. Universitario champions; Atletico Deportivo Olimpico, Octavio Espinosa and Porvenir Miraflores relegated. New clubs `jose-galvez-chimbote`, `union-tuman`, `atletico-deportivo-olimpico-callao`; `foot-ball-club-melgar` (Arequipa, promoted 1971) is used, not `melgar-1966-peru`.
- **1972:** Torneo Preliminar (two zones of 8, tables printed, not staged: no results), Torneo Descentralizado (16 clubs, 30 played, the staged table), Liguilla Final (six clubs, 15 matches staged in `results_1972_peru_playoff.csv`, equal to the printed Liguilla table; dates only as a range per fecha, in the notes) and the Regional play-off Jose Galvez 1-0 Union Tuman (3 Aug 1972). Sporting Cristal champions (8 points), not first in the staged table. The staged table covers the Descentralizado only; the Preliminar and Descentralizado rounds are not printed as matches, so there is no row check for it.
- **Exception, Peru 1972:** Atletico Grau's printed row is 11 W 7 D 12 L with 31 points (29 under 2-1-0); no rows to settle it.

## Uruguay
- **1971:** Stage 1, 22 rounds of 6 (132 rows, undated), equal to the printed table for all 12 clubs. Nacional and Penarol 32 points each, Nacional champion. The second stage (points reset) is in the playoff file: Grupo A / Ronda por el Campeonato (15 matches) and Grupo B / Ronda de Descenso (15 matches), each equal to its printed group table. The page does not explain the group assignment (Cerro 6th is in B, Huracan Buceo 9th in A): kept as printed. New club `central-espanol-montevideo` (printed "Central" in the group table).
- **1972:** 22 rounds of 6 (132 rows, undated). Round 22 Huracan Buceo v Penarol is printed W.O.-Aus.: staged with no goals, note carries the printed score and reason; the printed table counts it. Table equals rows for 11 clubs. **Penarol exception:** printed 29 points for 10 W 8 D (28); rows and the page's cumulative table give 28. Repechaje (Sud America, Central Espanol, Racing, Fenix): only the two Central Espanol v Sud America matches (1-1, tiebreak 1-0) are staged; the other eight matches involve Racing and Fenix, who are not participants. Rentistas = existing `club-atletico-rentistas`.
- Home side = the side printed first (the round lists repeat some home/away orders, so the printed order may not be the real venue). Ids by name: Penarol = `curcc`, Huracan Buceo = `club-huracan-buceo`, River Plate = `river-plate-fc-montevideo`; Danubio = `danubio-montevideo`, Racing = `racing-club-montevideo`.

## Files and exceptions
- `seasons/1971`, `seasons/1972`: existing content kept (Brazil, Chile); Peru and Uruguay added to `countries`, `countryCalendars` (Peru dates from the pages, closes and Uruguay bounds placeholder, D30) and `editions` (participants = clubs of the staged table).
- `table_exceptions_R-905.json`: Uruguay 1972 (Penarol), Peru 1972 (Atletico Grau).
- `clubs.json`: 4 new clubs.

## Left over
Peru 1971 and 1972 match results (the es Wikipedia pages print none; the Preliminar zone tables of 1972 are in the edition note only), a second source for both Peru seasons (RSSSF 404), RSSSF `uru71`/`uru72` as a second source for Uruguay.

## Fold (R-905, 2026-12-06)
- `incoming/R-905/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
