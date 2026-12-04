# R-483 (PACK A): dates for 1893-98 League results

Files changed: `docs/data/results_1893-94_first.csv` .. `results_1897-98_second.csv` (date, attendance, source cells only; no score, team or existing value changed).

## Sources (all fetched pages, fetch tool)
- stevesfootballstats.uk `football_league_division_one_<season>.html` (1895-96 and 1896-97 read in full): date, home team, score, away team, attendance, ground for every First Division match. No Second Division pages exist for 1893-98 (404).
- footballsite.co.uk club season pages `Statistics/Seasons/<season>/ClubResults/<season>.<Club>.html` (weekday, month, day, competition, opponent, H/A, score with the club first; no year, no crowds). Only the clubs linked from the season's `Div1<season>.htm` / `Div2<season>.htm` pages have a page. Year taken from the season, and every weekday-month-day checked in code against that calendar (1 mismatch: Everton "Sat Feb 22" 1898 is a Tuesday; that line was not used, the opponent's page prints Tue 22 Feb).
- Not usable: RSSSF English season pages (no fixture lists; `eng1896/eng1898` 404), Wikipedia League season pages (grid without dates), stevesfootballstats Second Division pages (404).
- Method: a row is dated only when a page prints the same home team, away team and score (orientation checked in code); every page that prints the match must give the same date, and it must equal any date already in the CSV, else the row is left as it was and listed below. Attendance only from stevesfootballstats where the CSV cell is empty. Source URL appended as ` date:<url>`. Club pages were read through the fetch tool; names with typos on the pages (Triniuty, Louhborough, Woolwich Albion, Leicester City, Guisborough) were mapped to the club by the fixture's other page.

## Rows dated now (undated before -> left)
| File | Rows | Dated by R-483 | Attendance added | Undated left |
|---|---|---|---|---|
| results_1893-94_first | 240 | 13 | 0 | 2 |
| results_1893-94_second | 210 | 55 | 0 | 1 |
| results_1894-95_first | 240 | 6 | 0 | 7 |
| results_1894-95_second | 240 | 90 | 0 | 20 |
| results_1895-96_first | 240 | 121 | 207 | 11 |
| results_1895-96_second | 240 | 104 | 0 | 31 |
| results_1896-97_first | 240 | 132 | 239 | 1 |
| results_1896-97_second | 240 | 84 | 0 | 12 |
| results_1897-98_first | 240 | 100 | 0 | 56 |
| results_1897-98_second | 240 | 106 | 0 | 6 |
| Total | 2,370 | 811 of 958 | 446 | 147 |

Where two pages (or a page and an existing CSV date) both covered a row, they agreed everywhere except the conflicts below, so the new pages also confirm the earlier Wikipedia-derived dates (hundreds of matches).

## Conflicts and mismatches (rows left as they were)
- 1893-94 first, Bolton 2-0 Sunderland: CSV 23 Mar 1894, footballsite Sunderland page Mon 23 Apr 1894.
- 1893-94 second, Grimsby 0-0 Newcastle: CSV 24 Mar 1894, footballsite Grimsby page Sat 14 Apr 1894.
- 1893-94 second, Burton Swifts 7-0 Middlesbrough Ironopolis: Burton page Sat 17 Mar 1894, Ironopolis page Wed 7 Mar 1894 (two sources differ): left undated.
- 1894-95 first, Preston 3-1 Forest: CSV 21 Mar 1895, Forest page 23 Mar; Small Heath 1-0 Burnley: CSV 21 Mar 1895, Burnley page 23 Mar.
- 1894-95 second, Leicester 2-1 Port Vale: CSV 26 Mar 1895, Leicester page 23 Mar.
- 1896-97 second, Notts County 3-1 Newcastle: CSV 17 Sep 1896; Notts and Newcastle footballsite pages both Sat 19 Sep 1896.
- 1895-96 first: stevesfootballstats prints nine matches on 21 Feb 1896 (a Friday) where Wikipedia and footballsite print Sat 22 Feb (Aston Villa 5-2 Stoke, Bolton 4-1 Small Heath, Burnley 3-1 Wolves, ...): the page's date for that matchday is not used; 5 rows stay undated unless a second page covers them.
- 1895-96 second, Woolwich Arsenal v Loughborough (4 Jan 1896): CSV score 6-0 (Wikipedia printed, with a note that R-414 derived 5-0); the footballsite Loughborough page prints Arsenal 5-0, and 5-0 is what the printed table needs (`--pack-ready 1895-96` blocker: royal-arsenal GF 58 vs 59). Score NOT changed here (not my cells); the row stays undated. A one-cell fix would clear that blocker.
- 1896-97 first, Sheffield United v Preston (13 Mar 1897): CSV 0-2, stevesfootballstats 0-3 (Wikipedia is the CSV source): left undated.
- 1895-96 first: stevesfootballstats lists Sheffield United 1-2 Preston 9 Nov 1895 and Sunderland 3-0 Blackburn 21 Feb 1896, which are not CSV fixtures (CSV has SU 2-1 Preston 30 Sep, Sunderland 2-1 Blackburn 7 Sep); not used.

## Checks in code
Only date, attendance and source cells changed (columns compared row by row against HEAD: 0 other changes, 0 overwritten values); no row added, removed or reordered; every `--pack-ready` division of 1893-94..1897-98 still reads "table reproduced" except 1895-96 second, which was already "NOT reproduced" before this lane (the Arsenal 6-0/5-0 row above). `python tools/data/validate.py`: 0 errors (PLACEHOLDERS.md side effect reverted); `pytest -q tools/data -k "results or csv or pack_ready"`: 28 passed.

## Gaps and next
- 147 rows still undated: pairs where neither club has a footballsite page and no club season page exists (1897-98 first: Blackburn, Bolton, Bury, Derby, Notts County, Preston, Sheffield Wednesday, West Brom among themselves, 56 rows; 1895-96 second 31 rows incl. Burton clubs, Crewe, Grimsby, Lincoln, Port Vale, Burton Swifts among themselves; others smaller).
- Attendance: only 1895-96 and 1896-97 First Division (446). Not read: stevesfootballstats 1893-94 and 1894-95 first pages (23 and 29 empty crowds), Everton Chronicles 1893-98.

## Fold (R-483, 2026-12-03)
- `incoming/R-483/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
