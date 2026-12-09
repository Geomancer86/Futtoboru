# R-833: Uruguayan Primera Division 1916-1920 (tables, 1916 full scores, Penarol rows 1917-1920)

Sources read: RSSSF tablesu/uruhist.html (tables 1916-1920, no match rows), es Wikipedia season pages 1916-1920, en Wikipedia 1917 (table), 1891.uy `campeonatos/1/<year>/partidos` (Penarol/CURCC rows, 1920 on two pages). Dead or absent: RSSSF `tablesu/uru16.html` and `uru1916.html` (404). Nacional's club database not reachable (R-822: filters client-side), so no union of the two clubs' rows.

## What the rows are
- **1916: full season.** The es Wikipedia page prints a 9x9 results grid (row club at home, column club away), so all 72 scores are printed: `results_1916_uruguay.csv`. The grid prints no dates; the 16 Penarol matches carry the 1891.uy date (score and orientation checked against the grid), the other 56 rows have a blank date. Two orientation conflicts: 1891.uy lists Penarol first (Las Acacias) for 3 Dec v Dublin 2-2 and 23 Apr v Defensor 1-1, the grid has the other club at home for those 1891.uy-dated draws; the grid orientation is kept and the row notes it. The grid reproduces the es Wikipedia table exactly.
- **1917-1920: Penarol rows only** (`results_<year>_uruguay_curcc.csv`), orientation and dates as printed on 1891.uy; no page prints the other clubs' matches (es Wikipedia 1917-1920 and RSSSF print tables only).
  - 1917: 18 rows; 15-2-1, 33-10 = es Wikipedia, not RSSSF.
  - 1918: 19 rows: one annulled (9 May Wanderers, printed 1-0 in the note, replayed 7 Jul: a "replay" row), two matches printed as suspended with the rest played later behind closed doors (scores kept); 18 played = 15-2-1, 43-5 = print.
  - 1919: 18 rows: 17 scored (11-3-3, 27-6) and one printed walkover (6 Jul Universal, awarded to Penarol, printed on 1891.uy and es Wikipedia; no goals entered).
  - 1920: 23 rows: 21 scored (16-4-1, 47-6), one annulled (19 Jun Dublin, printed 0-2 in the note, replaced by 26 Dec 5-0), one walkover (25 May Universal; the note does not name the winner). The 22nd league match is dated 1 Jan 1921.

## Per season (clubs / table / results / exceptions)
- 1916: 9 clubs; RSSSF table staged (Nacional champions); full 72 rows; table check against rows: Nacional, Penarol, Central, Dublin, Defensor equal; Wanderers, River Plate, Universal, Reformers differ (the grid equals es Wikipedia); 1 exception (4 clubs).
- 1917: 10 clubs (Charley new, Defensor relegated after); RSSSF table; 18 Penarol rows; exceptions: Penarol (RSSSF v es Wikipedia and rows) and Wanderers (19 pts for 6-5-7, "2 bonus points?").
- 1918: 10 clubs (Misiones new; Belgrano promoted for 1919); RSSSF = es Wikipedia; 19 Penarol rows equal the print; none.
- 1919: 10 clubs (Belgrano new, Misiones gone); RSSSF table; 18 Penarol rows; exception Penarol and Universal (RSSSF counts the awarded match differently from es Wikipedia; rows equal es Wikipedia).
- 1920: 12 clubs (Liverpool, Uruguay Onward new); RSSSF table; 23 Penarol rows; exception Penarol GF (45 RSSSF, 47 es Wikipedia and rows).
- Table CSVs are RSSSF as printed with the es Wikipedia season page as second source; all five sum GF = GA.

## Records
New clubs (`clubs.json`): `misiones-football-club-montevideo`, `belgrano-montevideo`, `uruguay-onward-montevideo`. Existing ids used for the rest (Penarol = `curcc`, Charley, Liverpool, Dublin, Defensor...). No ids assigned (assign_ids.py is the PM's fold step). No squads, people or grounds added.

## Files
`seasons/1916..1920/season.json`: existing Argentine/Brazilian editions, countries and countryCalendars kept; the Uruguayan edition, country `uruguay` and a Uruguay calendar added (first and last printed Penarol date, weekday computed, unverified). They differ from the top-level files only by these additions (the fold reports "differing": merge by hand or replace the top-level files). Calendar bounds: 1916 04-16..12-08, 1917 04-19..11-11, 1918 04-28..12-29, 1919 06-22..12-25, 1920 04-18..12-26.

## Not found / next
Dates for the 56 non-Penarol 1916 matches; any printed fixture list for 1917-1920 (Nacional's database; el Siglo/La Manana press scans). 1904 still has no source.

## Fold (R-833, 2026-12-05)
- `incoming/R-833/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
