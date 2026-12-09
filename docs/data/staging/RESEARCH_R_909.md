# R-909: Peru and Uruguay 1973-1974 (continues R-905)

Sources: es Wikipedia "Campeonato Descentralizado 1973" and "1974", "Campeonato Uruguayo de Primera Division 1973" and "1974". RSSSF `tablesp/peru73.html`, `tablesu/uru73.html` and `tablesu/uru74.html` are 404 (peru74 not tried), so every season has one source. Every page was read through the fetch tool's summary (a small model), so a score may be misread; the Uruguay round lists were fetched in chunks of seven or eight rounds. Every table was checked against the rows by script. Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`).

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1973 | 18 | table only (0 rows) + 1 playoff | no rows to check; every printed row arithmetically consistent | 0 |
| Peru 1974 | 22 | table only (0 rows) + 3 playoff | no rows to check; every printed row consistent | 0 |
| Uruguay 1973 | 12 | 132 (+1 playoff) | 12/12 -> 12/12 (no club differed, no re-read needed) | 0 |
| Uruguay 1974 | 12 | 132 (+16 playoff) | 12/12 -> 12/12 | 0 |

## Peru
- **Points system:** the printed points fit 2-1-0 for every club in both Primera Etapa tables (1973: Sporting Cristal 18 W 9 D = 45; 1974: Universitario 25 W 15 D = 65); played = W+D+L everywhere and goals for equal goals against in total (767 in 1973, 1308 in 1974). No points deduction printed.
- **1973:** Primera Etapa of 18 clubs (34 each) is the staged table. The Grupo Final (six clubs, 39 played each, cumulative with the first stage: Defensor Lima 51, Sporting Cristal 50, Universitario 49, Alianza 47, Municipal 46, Melgar 44) is table only, in the edition note, since no result is printed. Defensor Lima champions, Sporting Cristal first in the staged table. Playoff file: Melgar 2-0 Sportivo Huracan (Region 9 play-off, no date, home = first printed). Not staged: Sport Boys v Deportivo Helvetico (Helvetico not a participant), Triangular de Permanencia (no scores printed). The page prints "Ley presidencial" next to CNI (kept in the row note). Players list Dagoberto Lavalle twice (two clubs): not used.
- **1974:** Primera Etapa of 22 clubs (42 each) is the staged table; four clubs carry a "(D)" mark that the page does not explain (kept in the row notes). Grupo Final (cumulative, 47 played: Universitario 71, Union Huaral 65, Defensor Lima 60, Alianza 59, Union Tuman 57, CNI 56) is table only; the page has a results grid but the fetch summary could not map scores to pairings, so nothing is staged from it. Playoff file: the three Triangular de Revalidacion matches (5, 7, 9 May 1975, with attendances and the printed home side), equal to the printed triangular table (Juan Aurich 4, Pierola 2, Walter Ormeno 0).
- New clubs (record each in `clubs.json`): `sportivo-huracan-peru`, `cni-peru` (not `club-deportivo-estudiantil-cni`, founded 1996), `deportivo-junin-peru`, `walter-ormeno-peru`, `foot-ball-club-pierola-peru`, `atletico-barrio-frigorifico-peru`, `union-pesquero-peru`. Existing ids used: `atletico-chalaco`, `union-huaral`, `alfonso-ugarte-peru`, `club-cienciano-cusco`, `foot-ball-club-melgar`, and the 1972 ids.

## Uruguay
- **1973:** 22 rounds of 6 (132 rows, undated), equal to the printed table for all 12 clubs on the first pass. Penarol champions (35), Nacional 29. The page repeats several pairings in the same home/away order with different scores (as noted in R-905); each pairing occurs exactly twice and the table matches, so all 132 are kept as printed. Repechaje (Bella Vista 5, Central Espanol 4, Colon 3, Rampla Juniors 0): only Bella Vista 1-1 Central Espanol staged; Central Espanol relegated. Montevideo Wanderers' 1973 points are doubled in the accumulated table only (the staged table is the plain one).
- **1974:** 132 rows, undated, equal to the printed table for all 12 clubs. Penarol champions (36); Nacional and Liverpool on 31 (Nacional second as printed). Liguilla Pre-Libertadores: 15 matches of the six clubs (Penarol, Wanderers, Nacional, Danubio, Liverpool, Cerro), equal to the printed liguilla table. Repechaje: only Bella Vista 1-1 Huracan Buceo staged (the other five involve Central Espanol or Colon).
- New ids: none (Fenix = `centro-atletico-fenix`, Wanderers = `montevideo-wanderers-uruguay`, others as in R-905). Home side = the side printed first.

## Files and exceptions
- `seasons/1973`, `seasons/1974`: existing content kept (Brazil, Chile); Peru and Uruguay added to `countries`, `countryCalendars` (Peru opening dates from the pages, closes and Uruguay bounds placeholder, D30), `editions` (participants = clubs of the staged table) and `sources`.
- `table_exceptions_R-909.json`: empty list, no exceptions.
- `clubs.json`: 7 new clubs.

## Left over
Peru 1973 and 1974 match results (es Wikipedia prints none for the stage rounds; the 1974 Grupo Final grid needs a direct read), a second source for every season (RSSSF peru74 untried), the meaning of the 1974 "(D)" marks.

## Fold (R-909, 2026-12-06)
- `incoming/R-909/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
