# R-832: Argentina 1921-1922 (AAF and Asociacion Amateurs; continues R-828), PARTIAL

Sources: RSSSF arg21.html and arg22.html (Ciullini, from La Nacion), read through the summarising fetch tool in round chunks (each chunk came back as a quoted block). es Wikipedia was NOT read, so no cross-check against it; every table was checked against the rows club by club (P, W-D-L, GF, GA, points).
Files: `results_*` and `league_table_*` for 1921 (AAF `argentina`, Amateurs `argentina-aam`) and 1922 AAF (`argentina`); `seasons/1921`, `seasons/1922` season.json (1922 keeps the existing Ecuador edition and calendar); `clubs.json` (2 new); `table_exceptions_R-832.json`.
NOT DONE (time): 1922 Asociacion Amateurs (21 clubs, 57 rounds), and 1923, 1924, 1925 both leagues. Nothing of them is staged.

## Per season
- 1921 AAF Copa Campeonato: 10 clubs (+ Platense, 7 annulled rows, not in the table), 99 rows. Table equals rows for 8 clubs; Del Plata and Nueva Chicago have one game and one draw more in the rows (0-0 in round 1 and 1-1 in round 11, one of them is not in the table; not decided). Exception (2 clubs).
- 1921 Amateurs: 20 clubs (+ General Mitre, annulled rows, no table row), 408 rows. Table equals rows for 16 clubs. Exceptions: Independiente / Quilmes (Independiente 3-0 Quilmes and an award wp-lp both printed in round 44), Atlanta / Ferro Carril Oeste (a goal: printed GF 22 / GA 44 against 21 / 43 from the rows).
- 1922 AAF Copa Campeonato: 17 clubs, 137 rows. Table equals rows for games, W-D-L and points for all 17; GF/GA differ for 4 clubs because the printed table counts the goals of two suspended matches decided on points. Exception (4 clubs).
- Suspended matches: "continued" or "played again" are a row without goals (printed score at suspension in the note) plus the later row; "not continued" keeps the printed score (the table counts it). "won points" after a suspension: row without goals.

## Notes
- Mapping: Sportivo Almagro = hispano-argentino (as R-828); Estudiantes BA = estudiantes-buenos-aires (not merged with estudiantes-c-buenos-aires, 1920); Platense in the AAF 1921 = platense; El Porvenir = club-el-porvenir; "Platense II" (AAF 1922) = new record, identity with platense not decided. New clubs: general-mitre-buenos-aires, platense-ii-buenos-aires.
- The RSSSF match lists are incomplete or the page text came through the fetch tool partly; the tables match the rows, so no rows were added from a table.
- Undated rows: none (every round prints a date; the round 25 AAF 1921 line was printed on 16 Dec).

## Fold (R-832, 2026-12-05)
- `incoming/R-832/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
