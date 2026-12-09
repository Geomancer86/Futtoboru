# R-826: Argentina 1914 (AFA + FAF) and 1915

Sources: RSSSF arg14.html and arg15.html (Ciullini; arg1914.html not tried), es Wikipedia 1915 (table cross-check only). Files: `results_1914_argentina.csv`, `results_1914_argentina-faf.csv`, `results_1915_argentina.csv`, `results_1915_argentina_playoff.csv`, three `league_table_*` files, `seasons/1914|1915/season.json` (all existing editions and calendars kept, Argentine ones added), `clubs.json` (floresta-buenos-aires, new), `table_exceptions_R-826.json`.

## Per season
- 1914 AFA: 13 clubs + Ferrocarril Sud (dissolved after 7 matches); 87 rows = 78 scored + 7 annulled Sud rows + 2 suspended (replayed). Table equals the rows for all 13 clubs (P, W-D-L, GF, GA, points). No exception needed.
- 1914 FAF: 8 table clubs + Tigre (ejected after 14) and Argentino de Quilmes (lost affiliation after 7); 77 rows: 55 scored (incl. Floresta v Kimberley), 1 award (Floresta lp-wp Independiente), 1 suspended, 20 annulled. Table equals the rows once the award is added; Floresta v Kimberley 2:3 (suspended in 66, Kimberley awarded the points) kept with its score, needed by the table. Exception filed.
- 1915: 25 clubs, 301 rows = 295 scored (3 of them lost-points rows with the printed score) + 5 awards + the annulled Quilmes v Estudiantes (BA) 18 April (replayed 1 Nov); playoff Racing 1-0 San Isidro 6 Jan 1916 in the _playoff file. GF/GA equal the printed table for all clubs; W-D-L need the awards and lost-points rulings. es Wikipedia agrees on P and W-D-L, differs on GF/GA of 7 clubs (recorded, see the exception). Exception filed.

## Notes
- Page text came through a summarising fetch tool in round chunks; every season was re-added club by club against the printed table, which is how dropped or wrong lines would have shown up. 1914 rows were not cross-checked against es Wikipedia (not read in time).
- "Quilmes" in 1915 is mapped to quilmes-cricket-club (as in R-821). New club record: Floresta (no Argentine id existed; floresta-esporte-clube is Brazilian).

## Fold (R-826, 2026-12-05)
- `incoming/R-826/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
