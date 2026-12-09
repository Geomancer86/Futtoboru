# R-806: Argentina 1895-1900 results + printed tables

Sources: RSSSF arg1895..arg1900 (Gorgazzi), es Wikipedia "Campeonato de Primera División <YYYY> (Argentina)" (cross-check). Files: `results_<YYYY>_argentina.csv`, `league_table_<YYYY>_argentina.csv`, `table_exceptions_R-806.json`. Unscored results (RSSSF "not found", walkovers, awarded, annulled) are rows without goals plus a note.

## Per season
- 1895: 30 rows (22 scored, 7 "not found", 1 walkover); W/D/L equal once the 8 unscored are added; GF/GA of scored rows equal the printed (~) table for all six; exception filed. es Wikipedia agrees on every score; it prints GA 12 for Flores and English High School (RSSSF and rows: 15). Quilmes Rovers 3-1 Flores: RSSSF "Jun 29 to Aug 30", es Wikipedia 30 Aug: date left blank.
- 1896: 20 rows, all scored; table equals rows for all five. es Wikipedia agrees (dates too: round 12 on 13 Jul). RSSSF notes Belgrano-Lomas Athletic as 1-1 in one source (Iwa) vs 2-2 (Buenos Aires Herald); 2-2 kept.
- 1897: 45 rows = 42 league + 3 playoff; table equals the 42 rows. es Wikipedia agrees on all scores.
- 1898: 44 rows = 42 league (36 scored, 2 not played, 4 awarded) + void playoff + replay; table equals the league rows once the 6 unscored are added (exception). es Wikipedia prints only the playoff (same two matches; 28 Aug 1-0 annulled after a Lobos protest) and the same table.
- 1899: 12 rows, 3 forfeits without score; W/D/L equal once added. RSSSF prints two tables (Belgrano GF 10 / Lanus GA 5 versus 8 / 3); kept as printed, first table in the CSV, neither chosen. es Wikipedia prints the first table and agrees on the rows.
- 1900: 12 rows, table equals rows. Disagreement: Lomas v Quilmes RSSSF 4-0 on 8 Sep, es Wikipedia 6-0 on 9 Sep; RSSSF kept (both tables only add up with 4-0), both in the row note.

## Club ids not in season.json
- 1897: Belgrano "B" (second team of Belgrano Athletic, 12 matches). No id exists; rows use the placeholder `belgrano-b-UNMAPPED`, to be replaced or mapped by the PM (a club record needs a decision).
- 1895 `lomas-academy` is the id for RSSSF "Lomas Academicals"; 1900 `quilmes-cricket-club` for "Quilmes" (as season.json says).
