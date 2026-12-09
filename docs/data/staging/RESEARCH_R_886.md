# R-886: Mexico 1955-56..1959-60, Paraguay 1956-1960

Every page was read through the fetch tool's summary (no raw page), so a score may be misread; the page text was fetched in blocks of rounds and each round's match count was checked against the table (a skipped round 12 of 1958-59 was found and re-fetched). Each difference between a table and its rows would be filed as an exception, not corrected.

## Mexico (RSSSF mex56..mex60)
- **Rows and tables:** 1955-56 14 clubs, 26 rounds, 182 rows; 1956-57 13 clubs, 26 rounds with a bye each round, 156 rows; 1957-58, 1958-59, 1959-60 14 clubs, 182 rows each. **All five tables equal the rows** (P, W, D, L, GF, GA, points at 2-1-0).
- **Dates:** a round gets its date only when the page prints one date for it (1955-56 round 12, 1959-60 round 1 and others). Otherwise match dates are blank and the note says the match is listed under the date line that precedes it. Years derived from the season (Jul-Dec first year, Jan-Jun second year).
- **Awards (no goals staged, credited side and printed text in the note):** 1955-56 round 4 Atlante v Atlas (originally 1-1, awarded 1-0 to Atlante for undue alignment), round 12 Toluca v Atlas (abandoned at 30 minutes at 0-1, Atlas walked off, awarded 1-0 to Toluca); 1959-60 round 1 Toluca v Atlas (Toluca did not show after its owner's death on Jun 24, 1959; awarded to Atlas, printed 0-1). The tables count each award as 1-0 and 2 points.
- **Postponed matches** are staged once as the later played match with its own printed date (1955-56 round 9 Zacatepec v America, round 13 Oro v Tampico, round 15 Guadalajara v Irapuato; 1956-57 round 2 Oro v Zacatepec; 1957-58 rounds 4, 6, 15, 24 (two); 1958-59 rounds 2, 7, 10, 14; 1959-60 rounds 1, 2). The 1955-56 round 15 and 1959-60 round 2 and 4 matches were suspended and finished the next day.
- **Continuations** (note starts "continuation"): 1955-56 round 10 Tampico v Atlas (suspended at 50 minutes by storm, Tampico 1-0; 42 minutes left played [Dec 11], printed 1-1); 1956-57 round 10 Oro v Necaxa (45 + 45 minutes, 2-1); 1958-59 round 2 Atlas v Leon (1-4 at 65 minutes, 25 minutes left) and Necaxa v Guadalajara (0-0 at 80, 10 minutes left, final 0-1); 1959-60 round 2 Oro v Guadalajara (1-1 at 40, final 1-2) and round 4 America v Toluca (0-0 at 45, final 0-1). 1957-58 round 24 Zacatepec v Guadalajara 3-1 "suspended at 84' by several incidents; result stood" is a single row.
- **Page oddities:** 1958-59 prints "Round 13" twice and the second block holds one match (Atlante v Guadalajara [Oct 12]); 1959-60 prints "Round 13" twice (5 + 2 matches). Both are staged under one round with the date lines in the notes. Venue notes ("In Estadio de la Ciudad Universitaria", 1958-59) are in the row notes.
- **1955-56:** Leon and Oro tied on 37; Leon won the playoff 4-2 on 25 Mar 1956 (`results_1955-56_mexico_playoff.csv`). Zamora relegated, Monterrey promoted (printed).
- **Champions (printed):** Leon 1955-56 (playoff), Guadalajara 1956-57, Zacatepec 1957-58, Guadalajara 1958-59 and 1959-60. Relegated: Zamora, Monterrey, Tampico, Cuautla, Zamora. Promoted (printed): Monterrey, Zamora and Morelia, Celaya, Tampico, Monterrey.
- **Club ids:** existing ids reused (la-piedad is not in these seasons; zamora-fc-mexico, cuautla-mexico from R-880). Morelia reused as atletico-morelia (its record says Club Deportivo Morelia from 1950) and Celaya as celaya-fc (founded 1954), same country and tier, not on the name alone. **Monterrey is a new id `monterrey-mexico-1956`**: the staged monterrey-mexico-1945 club dissolved before 1946-47 per RSSSF and cf-monterrey is a 1945-founded club with no proof it is the same one, so a producer review may merge them (note in its record).
- **Not staged:** Copa Mexico, Campeon de Campeones, second division.

## Paraguay (RSSSF parahist, para60)
- **1956:** 8 clubs, first-phase order only (no points, W-D-L; played 14 from the page note). Olimpia won the 4-match second phase and beat Libertad in the championship playoff (legs printed Olimpia 1-0 and "Olimpia 5-1 Libertad", no dates; `results_1956_paraguay_playoff.csv`). General Genes last, "Relegated".
- **1957:** 8 clubs, 14 played, points only (112 fit 56 matches). Olimpia 17; Cerro Porteno, Sol de America and Guarani 16 all credited runners-up (printed note). Presidente Hayes "Relegated".
- **1958:** 8 clubs, points only (Olimpia 14 8-5-1, 21), 112 points fit. No relegation, top level extended to 10 (printed). Promoted Presidente Hayes (Segunda champions) and General Caballero de Zeballos Cue.
- **1959:** 10 clubs, 18 played, points only (Olimpia 15-3-0, 33). Printed points sum to 178 against 180; the page says Nacional (11) presumably should read 13 (**exception** `table_exceptions_R-886.json`, Nacional and Presidente Hayes). Presidente Hayes "Relegated".
- **1960 (para60):** 10 clubs, 27 rounds, 135 rows staged; the table equals the rows **except the round 3 award**: Tembetary v Libertad printed 2-2, awarded to Libertad (Tembetary used an ineligible player), no goals staged; the table counts it as 2-2 with the win to Libertad (so GF-GA of Libertad and Tembetary read 2 goals more than the staged rows, noted in their table rows). Olimpia champions (printed). General Caballero printed "Demoted" (22 points, same as River Plate), but relegation was suspended after round 21 and all ten clubs were admitted to 1961 (General Caballero excluded for lack of an own ground, printed). Postponed matches with their own dates: round 1 Olimpia v Luqueno [Jul 20], round 9 Sol v Olimpia [Jun 16], round 10 Olimpia v Cerro [Sep 4], round 19 Cerro v Olimpia [Sep 29]. Round 23 Libertad v Olimpia is a continuation (abandoned at 0-2 in 43 minutes, rest played [Dec 1], Libertad did not show, result stood).
- **Club ids:** existing ids reused (river-plate-asuncion as in R-880, general-caballero-zeballos-cue, whose record separates it from the Alto Parana club; Luqueno, Hayes, General Genes). **New: atletico-tembetary-paraguay** (1959 Segunda champions, "Tembetary" in the 1960 table).
- **Positions:** a tie keeps the same position number for each tied club, as printed.

## Gaps
- Paraguay 1956-1959 have no results rows (parahist prints none for those years; es Wikipedia season pages not read in this lane). The 1957 and 1959 interior tournaments (Campeonato Nacional / Interligas) not staged.
- Mexico: dates blank in rounds with several date lines (dates in the notes); matches whose date line the summary may have attached to the wrong match are marked "listed under".

## Fold (R-886, 2026-12-06)
- `incoming/R-886/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955-56/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956-57/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957-58/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1958-59/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1959-60/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
