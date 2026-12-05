# R-822: Uruguayan Primera Division 1911-1915 + match rows for the table-only years 1902-1910

Sources read: RSSSF tablesu/uruhist.html (tables 1911-1915), es Wikipedia season pages 1911-1915 (table only, no fixtures; 1914 playoff dates), en Wikipedia 1911 (table only), 1891.uy club database `campeonatos/1/<year>/partidos` for 1902, 1903, 1906, 1907, 1909-1915. Dead: futbol-uruguay fandom (402). atilio.uy (Nacional database) filters client-side, no per-season list reachable.

## What the rows are
No free page prints the whole fixture list of any of these years. The only source with match rows is the CURCC/Penarol club database (1891.uy): each results CSV holds **only the CURCC/Penarol matches** of the season (14-20 rows), orientation as printed (local/visitante), one row per printed match. Other clubs' matches are not staged. Walkovers (printed WO) and annulled matches are rows without goals (notes in the source field); the 1913 annulled matches print 2-3 and 1-1 before annulment, not entered.

## Per season (clubs / rows / table check / exceptions)
- 1911: 8 clubs; 14 rows; CURCC 12-1-1, 29-9 = RSSSF = es Wikipedia; none.
- 1912: 8 clubs; 14 rows (1 walkover); W-D-L 8-3-3 and GA 13 equal print; GF 24 v RSSSF 21 / es 22; exception.
- 1913: 8 clubs; 16 rows (13 scored, 1 walkover, 2 annulled); rows equal the es Wikipedia CURCC/Penarol line (5-3-6, 17-15, 13) not RSSSF (5-4-5, 20-16, 14); exception (also Central order).
- 1914: 8 clubs; 14 rows + 3 playoff rows (`results_1914_uruguay_playoff.csv`: 1-1, 1-1, River Plate 1-0; third date 31 Jan (1891.uy) v 1 Feb 1915 (es Wikipedia): blank); Penarol 9-4-1, 22-8 = print; none.
- 1915: 10 clubs; 18 rows; Penarol 12-3-3, 37-8 = print; none.
- Table CSVs are RSSSF as printed; RSSSF and es Wikipedia agree except 1912 (CURCC GF 21/22) and 1913 (above). Penarol: club id `curcc` kept (no nameHistory in the model); 1913 RSSSF prints Penarol, es Wikipedia CURCC.

## Table-only years gaining rows (CURCC rows only)
1902 (10 rows, check 8-0-2, 34-7 = print), 1903 (12 rows, 1 walkover; 9-2 + walkover win, 52-3 = print), 1906 (11 rows: 7 scored, 3 walkovers, 1 annulled; W-D-L and GA = print, GF 16 v 18: exception), 1907 (10 rows, 1 walkover; 7-3-0, 29-8 = print), 1909 (20 rows, 2 walkovers; 15-4-1, 34-16 = print), 1910 (16 rows; W-D-L and GA = print, GF 33 v 32: exception).
Nacional 1906: the page ties 29 Jul to Nacional B (id nacional-b-montevideo) and its note on 2 Sep to Nacional B, which the row keeps as printed "Nacional" (nacional-uruguay); 7 Oct unspecified. Teutonia/Montevideo = teutonia-montevideo.
Not found: any source for 1904 and for rows of other clubs. 1891.uy page text is summarised by the fetch tool; scores were checked against the printed tables as above.

## Files
`seasons/1911..1915/season.json`: 1912 and 1914 keep their existing Peruvian/Bolivian edition and calendar, Uruguay added; 1911, 1913, 1915 are new files with the Uruguay edition only (merge of editions on fold if another batch's file appears). Calendars use the first and last printed CURCC date (weekday computed, unverified). Existing season files of 1902-1910 not touched.

## Fold (R-822, 2026-12-05)
- `incoming/R-822/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1911/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
