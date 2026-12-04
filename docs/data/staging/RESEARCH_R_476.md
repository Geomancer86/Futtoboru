# R-476 1888-93 FACTS: footballsite.co.uk attendance/date fill: nothing to fill, no CSV changed

Result: 0 cells filled in every file. No CSV, table or source cell was touched.

## Counts before starting (empty cells, by script)
| File | Rows | Empty date | Empty attendance |
|---|---|---|---|
| results_1888-89 | 132 | 0 | 0 |
| results_1889-90 | 132 | 0 | 45 |
| results_1890-91 | 132 | 0 | 60 |
| results_1891-92 | 182 | 0 | 1 |
| results_1892-93_first | 240 | 0 | 0 |
| results_1892-93_second | 132 | 0 | 17 |
| facup_1888-89 | 168 | 6 | 147 |
| facup_1889-90 | 152 | 3 | 147 |
| facup_1890-91 | 170 | 0 | 158 |
| facup_1891-92 | 181 | 0 | 167 |
| facup_1892-93 | 198 | 1 | 189 |
| alliance_results_1889-90 | 132 | 73 | 83 |
| alliance_results_1890-91 | 132 | 57 | 66 |
| alliance_results_1891-92 | 132 | 56 | 65 |

## Why nothing could be filled (fetched pages)
- Attendance: footballsite.co.uk prints NO attendance anywhere. Checked: club result page `Statistics/Seasons/1889-90/ClubResults/1889-90.Accrington.html` (Date, Competition, Opponent, Venue, Result, Score), non-league pages `Statistics/NonLeagueTables/SeasonResultsetc/1889-90NewtonHeath.html` and `...1889-90NottinghamForest.html`, and the FA Cup page `Statistics/Seasons/1889-90/F.A.Cup1889-90.html` (date without year, teams, score). So the empty league crowds (123) and FA Cup crowds cannot come from this site.
- Dates, league and FA Cup: all league rows are already dated. The 10 undated FA Cup rows are walkovers, byes or scratches with no match played (1888-89: Q2 Cleethorpes v Netherfield, Q3 Cliftonville v Liverpool Stanley, Q4 Grimsby v Gainsborough, Q4 Sunderland Albion v Sunderland, R1r Forest v Linfield, R2 Blackburn v Swifts; 1889-90: three Q2 byes; 1892-93: Q1r Higher Walton v Ashton-under-Lyne): no date to give.
- Dates, the 186 undated Alliance rows: the footballsite Alliance season page (`NonLeagueTables/FA1889-90.htm`) links only Newton Heath, Small Heath and Nottingham Forest results pages, all already used by R-474 (every Forest game is already dated). Sheffield Wednesday's history page covers 1892-93 onward only; the other undated pairs (Wednesday, Sunderland Albion, Grimsby, Walsall, Crewe, Bootle, Darwen, Lincoln, Burton, St George's, Long Eaton) have no footballsite page for 1889-92.
- No file changed, so the checks in code, validate.py and pytest were not rerun (data identical to origin/research).

## Next
- Alliance dates need a dated source for the clubs without season pages (Wikipedia, footballsite and thecityground are exhausted for Newton Heath, Small Heath, Stoke, Ardwick, Forest).
- Crowds for league and FA Cup rows need club season pages not yet read (R-421 404 list), not footballsite.

## Fold (R-476, 2026-12-03)
- `incoming/R-476/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
