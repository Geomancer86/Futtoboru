# R-901: Uruguay 1966-1970, Paraguay 1966-1967 (continues R-883 and R-897)

Sources: es Wikipedia "Campeonato Uruguayo de Primera Division 1966" to "1970" (RSSSF `tablesu/uru66` and `uru67` are 404; `uru68` to `uru70` were not tried after that), RSSSF `tablesp/para66.html` and `para67.html`. Every page was read through the fetch tool's summary (a small model, which will not quote verbatim); each season's rows were compared with the printed table by script. Competitions `uruguayan-primera-division` (`_uruguay`) and `paraguayan-primera-division` (`_paraguay`); points 2-1-0. No new clubs (every id exists: Penarol = `curcc`, Fenix = `centro-atletico-fenix`, Defensor = `defensor-montevideo`, Liverpool = `liverpool-montevideo`, River Plate = `river-plate-fc-montevideo`, Bella Vista = `bella-vista-montevideo`, Huracan Buceo = `club-huracan-buceo`; Paraguay ids of R-897), so no clubs.json.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Uruguay 1966 | 10 | 90 | 10/10 -> 10/10 | 0 |
| Uruguay 1967 | 10 | 90 | 8/10 -> 8/10 | 2 (Nacional, Fenix) |
| Uruguay 1968 | 10 | 90 | 10/10 -> 10/10 | 0 |
| Uruguay 1969 | 11 | 125 | 10/11 -> 10/11 | 1 (Cerro) |
| Uruguay 1970 | 11 | 110 (+26 playoff) | 11/11 -> 11/11 | 0 |
| Paraguay 1966 | 9 | 72 | 9/9 -> 9/9 | 0 |
| Paraguay 1967 | 9 | 108 (+2 playoff) | 9/9 -> 9/9 | 0 |
| Paraguay 1968-1970 | - | not staged | - | - |

## Uruguay
- **1966-1968:** 10 clubs, 18 rounds, undated (es Wikipedia round lists carry no dates). 1966 Nacional champions; 1967 Penarol champions unbeaten; 1968 Penarol champions unbeaten, Danubio last but stayed up (reached the Torneo de Copa final). 1967: the es Wikipedia table row for Sud America reads relegated while its aggregate table has it 9th and the page text names Montevideo Wanderers as relegated; kept as printed in the note.
- **1967 exception:** fecha 11 Fenix v Nacional is printed 1-0 (both clubs' lines re-read verbatim once, equal to the staged rows); the printed table fits a 1-1 draw (Nacional 5 D, 26 GF; Fenix 5 D, 29 GA, 3 W). Nothing changed.
- **1969:** Primera Fase (11 clubs, 22 rounds with a rest each round, 110 rows) then a Fase de Campeonato of the top six (5 rounds, 15 rows). The printed championship table carries the Primera Fase, so positions 1-6 are 25 played; positions 7-11 are the other five clubs from the printed Primera Fase table in its order (20 played). The planned relegation round was not played; Danubio relegated on the aggregate table. **Cerro exception:** the table row prints 25 GF with Dif -16 (which fits 15 GF); the staged rows (Cerro's 25 lines re-read verbatim once) give 15 and the Primera Fase table prints 12 GF. Rows and printed row kept.
- **1970:** Fase regular, 11 clubs, 22 rounds, 20 played each (110 rows), equal to the printed table. The later Ronda de Campeonato (Grupo A, 15 matches) and Ronda de Descenso (Grupo B, 10 matches) are not in the printed main table and are in `results_1970_uruguay_playoff.csv` (each equals its printed group table). Of the Ronda de Ascenso y Descenso (Defensor, Central, Progreso, Rampla Juniors) only Defensor 5-0 Rampla Juniors is staged (also in the playoff file); the other five matches involve Central and Progreso, not season participants, and are not staged.

## Paraguay
- **1966:** 9 clubs, 18 rounds of 4 matches with a bye each (72 rows), Cerro Porteno champions; relegation suspended, no promotion. Rounds with one printed date carry it (year derived from the season); rounds with several dates have blank dates and the printed date range in the round note. The Torneo de Honor and the Copa Republica match on the page are not staged.
- **1967:** 27 rounds of 4 matches (108 rows), Guarani champions; Libertad and Olimpia tied on 33 points, second place playoff (Dec 15 and 22) in the playoff file. The printed per-match date blocks are in the row notes. The San Lorenzo v Presidente Hayes promotion/relegation playoff is not staged (Presidente Hayes not a participant). Round 19 prints Guarani v San Lorenzo "at Nacional" and Olimpia v Rubio Nu "at Libertad", kept in the notes.
- **1968, 1969, 1970 not staged:** RSSSF `para68` prints one match (Cerro Porteno 1-1 Guarani, Dec 20; Olimpia champions without playing it), `para69` prints the top three with points (Guarani 36, Olimpia 31, Cerro Porteno 28) and 11 scattered matches with a duplicated pairing and no table, `para70` only the final. es Wikipedia has no article for 1966-1969 (red links) and the 1970 article has no table or results (it gives Cerro Porteno champions, 24 played, 16 W, 7 D, 1 L, 38-12, 39 points, and a title-deciding match that contradicts RSSSF's opponent). Nothing was staged.

## Seasons and exceptions
- `seasons/1966`..`1970`: all existing editions, countries and calendars kept; Uruguay edition and calendar added to each, and the Paraguay edition and calendar added to 1966 and 1967 (placeholder calendar bounds, 1 Apr to 31 Dec, no date printed for the season edges).
- `table_exceptions_R-901.json`: Uruguay 1967 (Nacional, Fenix), Uruguay 1969 (Cerro).

## Left
- Paraguay 1968-1970 need another source (not available through RSSSF or es Wikipedia); Uruguay RSSSF cross-check not done (RSSSF pages missing), Segunda divisions and cups not staged.

## Fold (R-901, 2026-12-06)
- `incoming/R-901/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
