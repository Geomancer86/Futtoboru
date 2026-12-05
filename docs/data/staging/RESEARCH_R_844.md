# R-844: Argentina 1927-1930 (continues R-841), PARTIAL: 1927 and 1928 done

Sources: RSSSF arg27.html, arg28.html, read through the summarising fetch tool (structured-extraction prompts, one request at a time). es Wikipedia was NOT read. Every table was checked against the rows club by club (P, W-D-L, GF, GA, points). Rules as R-832/R-835/R-838/R-841: awards (wp-lp / lp-wp, lp-lp = both lost) and matches decided on points are rows without goals; suspended then continued or played again = a row without goals plus the later row (later row note starts "continuation of"/"replay of"); suspended, not continued keeps the printed score; scores never taken from a table. One unified league per year (argentine-primera-division); the 1926 awards dated January 1927 are in the 1926 files and are not repeated.

## Per season
- 1927 Primera Division: 34 clubs, 565 rows (561 matches = the table's 1122 appearances, plus 4 suspended-then-continued first parts), plus 2 rows of the play-off for 31st place (Defensores de Belgrano v Tigre, 5 and 8 April 1928) in results_1927_argentina_playoff.csv. Table equals rows for 32 clubs; Talleres RE and Banfield differ by the 2 goals of a match decided on points, Talleres RE also by the printed 2-point deduction. Almagro = club-almagro (printed "Almagro", not the 1926 Sportivo Almagro = hispano-argentino); Porteno = porteno-athletic-club. No new club ids.
- 1928 Primera Division: 36 clubs, 637 rows (630 matches = the table's 1260 appearances, plus 7 suspended-then-continued first parts); runs 15 April 1928 to 7 July 1929 (postponed matches carry their printed dates). Table equals rows for 34 clubs; Tigre and San Lorenzo differ by the goals of the match decided on points (printed 1-1). club-el-porvenir and argentino-de-banfield are existing records.
- NOT DONE (time): 1929, 1930 (RSSSF arg29.html, arg30.html).
- Exceptions in table_exceptions_R-844.json (2). seasons/1927 and 1928 season.json hold all existing editions plus the Argentine ones (country argentina added).

## Fold (R-844, 2026-12-05)
- `incoming/R-844/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
