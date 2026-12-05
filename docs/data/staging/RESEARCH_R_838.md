# R-838: Argentina 1923 AAF play-offs, 1924 and 1925 (continues R-835), PARTIAL

Sources: RSSSF arg23.html, arg24.html, arg25.html (Ciullini), read through the summarising fetch tool. es Wikipedia was NOT read. Every table was checked against the rows club by club (P, W-D-L, GF, GA, points). Rules as R-832/R-835: awards (wp-lp / lp-wp) and matches suspended and decided on points are rows without goals; suspended then continued or played again = a row without goals plus the later row; suspended, not continued keeps the printed score; scores never taken from a table.

## Per season
- 1923 AAF play-offs (1924): Boca Juniors v Huracan, 4 matches (3-0, 0-2, 0-0, 2-0 after extra time), results_1923_argentina_playoff.csv.
- 1924 AAF Copa Campeonato: 22 clubs, 226 rows (equals the table's 452 appearances). Table equals rows for 20 clubs; Sportivo Barracas (GA 27 v 26) and Progresista (GF 23 v 21) differ by goals no printed match explains. Five matches never disputed (no rows). New club: sportsman-buenos-aires.
- 1924 Amateurs: 24 clubs, 278 rows (276 matches + 2 suspended-then-continued rows). Table equals rows for 19 clubs; goals of two matches decided on points (Independiente, Estudiantil Porteno, Argentino del Sud) and +1 goal for Atlanta (GF) and Ferro Carril Oeste (GA) differ. Argentino del Sud 2 points deducted. Relegation play-off Jan-Feb 1925 (6 rows, results_1924_argentina-aam_playoff.csv). Sportivo Almagro = hispano-argentino (as R-832).
- 1925 Amateurs: 25 clubs, 303 rows (300 matches + 3 suspended-then-continued/replayed rows). Table equals rows for 21 clubs; goals of two matches decided on points differ (Independiente, Velez Sarsfield, Lanus, Gimnasia y Esgrima LP). New club: excursionistas-buenos-aires.
- NOT DONE (time): 1925 AAF Copa Campeonato (23 clubs; table read: Huracan and Nueva Chicago level on 38, play-off 22 Aug 1926 1-1 awarded to Huracan; Boca Juniors 7 matches only; 3 fixtures never played, 18 not disputed; Boca Alumni 0-0 Sportivo Barracas abandoned at 65, result stood).
- Exceptions in table_exceptions_R-838.json (3). seasons/1924 and 1925 season.json hold all existing editions plus the Argentine ones (1925 has Amateurs only).

## Fold (R-838, 2026-12-05)
- `incoming/R-838/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
