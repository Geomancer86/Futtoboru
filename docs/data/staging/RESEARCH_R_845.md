# R-845: Peru, Bolivia (La Paz), Venezuela, Ecuador (Guayaquil) 1921-1930

Sources: RSSSF `tablesp/peru1921.html`, `tablesp/peruhist.html`, `tablesb/boldeptchamp.html`; es Wikipedia "Campeonato Peruano de Futbol de 1921, 1926-1930", "Primera Division de Peru", "Competiciones oficiales del futbol paceno", "Campeonato de Primera Division 1922..1930 (Venezuela)", "Campeonato Amateur de Guayaquil" (read through the fetch tool's summariser). Files: `league_table_<YYYY>_<country>.csv` (31), `clubs.json` (37 new), `seasons/<YYYY>/season.json` for 1921-1930 (every existing edition, country and calendar kept, ours added), `table_exceptions_R-845.json` (6). No results CSVs: scores printed only for finals/playoffs are in the edition notes.

## Peru (peruvian-primera-division)
- **1921** (11 clubs; Sport Progreso): es Wikipedia order, played 20 each; RSSSF only top 2, rest unordered. No W-D-L/goals/points. Conflict on the runner-up name.
- **1922-1925**: no tournament (es Wikipedia Primera Division; RSSSF "no data", FPF founded 23 Aug 1922). Nothing staged. The 1926 page nevertheless says "second consecutive title" for Progreso: exception.
- **1926** (11; Sport Progreso): suspended standing (La Prensa, 11 Nov), P/W/D/L/points, goals printed as 0 = left empty. Rows check.
- **1927** (8; Alianza Lima): 3 of 7 rounds, full figures, goals 40-40, rows check.
- **1928** (19 clubs; Alianza Lima after playoffs): final liguilla staged (5 rows, full figures, balanced); group tables, promotion liguilla and playoffs in the notes.
- **1929** (12 + Alianza Lima disqualified; Federacion Universitaria = universitario-de-deportes): 13 rows full figures; Alianza row has no position and breaks the goal balance (exception).
- **1930** (12; Atletico Chalaco): title liguilla staged (3 rows); groups in the note; runner-up/playoff conflict (exception).
## Bolivia (la-paz-football-association-championship)
1918-1921 and 1926 not held (RSSSF and es Wikipedia agree). 1922-25 The Strongest over Universitario; 1927 Nimbles over Bolivar; 1928 Deportivo Militar over Universitario; 1929 Universitario over The Strongest; 1930 The Strongest over Bolivar. Placings only (2 rows each, 8 seasons).
## Venezuela (venezuelan-primera-division), 1922-1930
Champion/runner-up only, 2 rows each: 1922 Centro Atletico/Americas, 1923 Americas/Centro, 1924 Centro/Atletico Vargas, 1925 Loyola/Venzoleo, 1926 Centro/Venzoleo, 1927 Venzoleo/Centro, 1928 Deportivo Venezuela/Centro (final 4-1), 1929 Deportivo Venezuela/Union SC, 1930 Centro/Union SC (final 2-0, 25 May). Participants only as the pages name them. 1925 "last amateur" vs 1926-30 amateur: exception.
## Ecuador (guayaquil-amateur-championship), 1923-1930
Placings of the results table (1923-24 two rows; 1925-30 four rows). 1925 two co-champions: exception. 1922 already staged (R-816), unchanged.
## Colombia
Nothing staged: es Wikipedia "Futbol en Colombia" names no regional championship with a champion between 1921 and 1930 (only the 1924 founding of the Liga del Atlantico); the Antioquia, Colombia history and national-championship pages tried returned 404. No competition record added.

## Rules kept
Club ids only from printed names; not merged on name alone (new ids: sportivo-tarapaca-lima vs sportivo-tarapaca-ferrocarril-lima, jorge-chavez-unnumbered-lima / jorge-chavez-callao, barcelona-guayaquil-amateur, panama-guayaquil-amateur, ldu-guayaquil, deportivo-militar-la-paz). Merged by printed identity: "Sport Alianza" = alianza-lima (as R-831), "Federacion Universitaria (Club Universitario de Deportes)" = universitario-de-deportes (page names it), Chalaco, Ciclista Lima, Sporting Tabaco, Universitario (La Paz), Bolivar, Nimbles. Calendar bounds: printed periods `unverified`, others `placeholder`.

## Gaps
All match results (finals, playoffs, liguillas printed only in notes); Peru 1921 W-D-L/goals/points; Peru 1926 goals; full group and promotion tables of 1928 and 1930 as tables; Bolivia, Venezuela and Ecuador participant lists, formats, tables; Peru 1922-25 (no tournament; Division Intermedia / Primera B not staged); Colombia before 1948; DeChalaca, federation and Bolivian history sites not searched.

## Fold (R-845, 2026-12-05)
- `incoming/R-845/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
