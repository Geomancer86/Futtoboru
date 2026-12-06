# R-928: Peru and Uruguay 1981-1982 (continues R-927)

Sources: es Wikipedia "Campeonato Descentralizado 1981" / "1982" and "Campeonato Uruguayo de Primera Division 1981" / "1982", read through the fetch tool's summary (a small model), so facts are unverified; the Peru 1981 grid was read twice with identical cells. RSSSF not tried. Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). No Wikidata. All club ids already exist (no new club, no incoming clubs.json). Club-name notes: Penarol = `curcc`, Miramar Misiones = `club-sportivo-miramar-misiones`, Liverpool = `liverpool-montevideo`, UTC = `utc-cajamarca`, Progreso = `progreso-montevideo`, Fenix = `centro-atletico-fenix`.

| League, season | Clubs | Rows | Clean before / after | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1981 | 16 | table 16 (printed); 0 grid rows; 40 rows in `_playoff` | grid reproduces only 8 of 16 printed rows after a second read: NOT staged (table only) | 0 (no staged row conflicts) |
| Peru 1982 | 16 | table 16 (sum of stage tables); 175 results | every printed stage row reproduces from its grid: 6/6 Centro, 5/5 Norte, 5/5 Sur, 5/5 Segunda A, 5/5 Segunda B, 6/6 permanencia; Liguilla Final 4/4 | 0 |
| Uruguay 1981 | 15 | table only | goals 555 = sums of rows (printed matches 209, rows give 210) | 0 |
| Uruguay 1982 | 14 | table only | 182 matches and 454 goals = sums of rows | 0 |

## Peru 1981
- 16 clubs, 30 rounds, one table (Torneo Descentralizado). Points system 2-1-0: 2W+D fits every printed row. Staged table = the printed table (Melgar champions, first title; Universitario second; Atletico Torino last, relegated).
- The page prints a 16x16 grid (Local \ Visitante, home = row). Summed over the 240 cells, 8 clubs do not equal their printed row: Universitario (GF 47 GA 29 against 48-30), Alianza Lima (50-31 against 51-33), Alfonso Ugarte (W-D-L 14-9-7 against 14-8-8), Sporting Cristal (7-12-11 against 8-12-10), Municipal (GF 32 against 33), Coronel Bolognesi (GF 28 against 29), Union Huaral (GF 29 against 28), Torino (10-4-16 against 10-3-17). A second read of the grid gave the same cells, and the printed rows were re-read for six of the clubs (unchanged). Half of the clubs do not reproduce, so the grid rows are NOT staged (table only), per the reliability bar. The differing sums are recorded in each row note.
- Not counted in the printed table, staged in `results_1981_peru_playoff.csv` (40 rows, goals as printed): Torneo Regional Grupo Metropolitano grid (30 matches, home = row; the printed GF and GA of all 6 clubs reproduce from it; the printed points include penalty-shoot-out and reserve-tournament bonuses so they are not checked), the Regional semifinals (ida 23-24 May, which tie on which day is not clear, date blank; vuelta 27 May 1981) and final (30 May, 6 June, 10 June: year not printed, dates blank) and the three Copa Libertadores play-off matches Municipal v Universitario (3, 7, 10 Feb 1982, outside the calendar year, dates blank; Estadio Nacional, neutral; first-named side taken as home as listed). Not staged: Regional Norte/Central/Sur results and the Final Provincial (the page does not mark home and away).
- Last matchday 31 Jan 1982 (Melgar 1-1 Sporting Cristal, Universitario 3-1 Union Huaral) is inside the grid; date only in this note.

## Peru 1982
- 16 clubs (UTC promoted, Torino relegated). Five stages, each with a printed table: Primera fase groups (Centro 6 clubs, Norte 5, Sur 5), Segunda fase Grupos A and B, Tercera fase Liguilla Final (4 clubs), Liguilla por la permanencia (6 clubs). 2-1-0 points; every printed row fits 2W+D.
- Staged table = the SUM of each club's printed stage tables (stage breakdown in each row note). Position: 1-4 Liguilla Final order, 5-10 the six other Segunda fase clubs by summed points then goal difference (no overall order is printed), 11-16 the permanencia order (Junin last, promocion). Champion Universitario (16th title as printed), Alianza Lima second (both Copa Libertadores 1983).
- Staged results (175): the three first-phase groups (grids in two blocks, "Fecha 1 a la 10" and "11 a la 20" for Centro, "1 a la 8" and "9 a la 16" for Norte and Sur; 140 cells), the Liguilla por la permanencia matrix (29) and the six Liguilla Final matches (Feb 1983, outside the calendar year, dates blank, Estadio Nacional for the first two days). Every grid reproduces W, D, L, GF, GA and points of every printed stage row of its table (checked by script; the Liguilla Final rows by hand).
- Not staged: the 40 Segunda fase matches. Their cells sit in the standings tables and the page prints no home/away legend for them (the fetch summary assumed home = row); both stage tables reproduce from them, but the side is not printed. They are inside the summed rows, so the staged table's played (e.g. 31 for Universitario) exceeds that club's staged matches. Also not staged: the promocion Deportivo Junin v Ramon Castilla (La Oroya) 2-1 away, 5-0 home (23 and 27 Feb 1983; Ramon Castilla is not a participant).
- Liguilla por la permanencia: the matrix has "n.p." in the row of Leon de Huanuco, in the column of Atletico Chalaco; the page footnote says the unplayed match was Leon de Huanuco v Alfonso Ugarte. The matrix reproduces every printed row (Leon 9 played, Chalaco 9, Ugarte 10) with the match against Chalaco unplayed, so the footnote is taken as misprinted and the matrix followed (28 + 1 = 29 matches).

## Uruguay 1981 and 1982 (table only)
- 1981: 15 clubs, 28 rounds, Penarol champions (35th AUF title as printed), Fenix relegated. The rows sum to 555 goals as printed; the page prints 209 matches while 15 clubs x 28 played / 2 = 210 (printed total kept in the note, nothing changed). Play-off for the sixth Liguilla place Defensor 2-1 Miramar Misiones; Liguilla Pre-Libertadores won by Defensor (7 points), then Penarol 6, Bella Vista 6, Nacional 5, Wanderers 3, River Plate 3; Penarol 4-0 Bella Vista (1 Feb 1982) for the second Copa Libertadores place; Rampla Juniors v Liverpool relegation play-off (0-1, 2-1, 0-0 and 4-5 on penalties as printed), Liverpool stays. All in row/edition notes only.
- 1982: 14 clubs, 26 rounds, 182 matches and 454 goals equal the sums of the rows; Penarol champions (36th title as printed). Liguilla Pre-Libertadores: Nacional 8, Wanderers 6, Bella Vista 5, Defensor 4, Sud America 4, Danubio 3; Wanderers 1-1 Defensor (4-1 on penalties) for the second place. Liverpool relegated after the repechaje (Fenix 7 points, Liverpool 7, El Tanque Sisley 6, Racing 4; Liverpool 2-0 Fenix play-off), as printed; no club promoted. Notes only.
- 2-1-0 points fit every row of both tables. No match list printed.

## Files
- `league_table_1981_peru.csv`, `league_table_1982_peru.csv`, `results_1981_peru_playoff.csv`, `results_1982_peru.csv`, `league_table_1981_uruguay.csv`, `league_table_1982_uruguay.csv`.
- `seasons/1981/season.json`, `seasons/1982/season.json` (new, with countries, countryCalendars and both editions; calendar bounds placeholders D30).
- `table_exceptions_R-928.json`: empty list (no staged row conflicts; the unstaged Peru 1981 grid differences are in this note).

## Fold (R-928, 2026-12-06)
- `incoming/R-928/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1981/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
