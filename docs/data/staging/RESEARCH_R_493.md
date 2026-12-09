# R-493 research: third-source review of 1888-93 conflicts (D57)

Further printed source used: stevesfootballstats.uk season pages (`football_league_1888-89.html` .. `football_league_1891-92.html`,
`football_league_division_one_1892-93.html`, `fa_cup_1888-89/1889-90/1891-92/1892-93.html`); each prints a crowd per match.
Rule: a CSV crowd changes only where this page equals the figure of the other source(s) and differs from the CSV. A third,
different figure leaves the conflict open. Caveat: the Wikipedia season pages may themselves draw on the same compilation, so the pages are not proven independent.
Checked in code (`.scratch/fix.py`, git diff): only the `attendance` and `source` cells of the 6 rows changed.

## Settled (CSV changed, source += ` att:<stevesfootballstats page>`)
| Row | Old | New | Evidence |
|---|---|---|---|
| results_1889-90 1889-09-14 Everton v Burnley | 12000 | 11000 | stevesfootballstats 11,000 = Everton page |
| results_1889-90 1889-09-21 Notts County v WBA | 6200 | 4000 | stevesfootballstats 4,000 = Notts County page |
| results_1889-90 1890-02-08 Burnley v Everton | 6500 | 6000 | stevesfootballstats 6,000 = Everton page |
| results_1890-91 1890-09-13 Sunderland v Burnley | 5000 | 6500 | stevesfootballstats 6,500 = Sunderland page |
| results_1890-91 1890-11-08 Sunderland v WBA | 3400 | 6000 | stevesfootballstats 6,000 = WBA page |
| facup_1892-93 F 1893-03-25 Wolves v Everton | 45000 | 45067 | stevesfootballstats 45,067 = Everton page |

## Settled, CSV already right (stevesfootballstats equals the CSV; the Blue Correspondent / other page figure loses)
R-478 conflicts: 1888-10-20 Derby v Everton 2000; 1888-12-15 Stoke v Everton 1500; 1889-09-16 Wolves v Everton 2000; 1889-09-30 Everton v Wolves 4000;
1890-12-27 Everton v Burnley 8000; 1892-10-19 Newton Heath v Everton 4000; 1891-09-26 Accrington v Everton 3500; 1891-10-24 Derby v Everton 6000;
1891-12-12 Everton v Wolves 10000. R-421 pairs: 1890-09-27 Burnley v Sunderland 8000; 1889-12-07 Everton v Notts 5000 (CSV already 5000);
1889-11-02 Notts v Burnley 1000; 1890-03-24 Stoke v Notts 2500; 1892-01-02 Everton v Burnley 4000; 1892-02-13 Burnley v Everton 7000;
1889 FA Cup final 27000 (stevesfootballstats 27,000; the other printed figures 25,000, 22,000 and the Wolves page's 22,250 are not supported); 1892 final 32810 (stevesfootballstats 32,810; WBA and Aston Villa pages print 32,710).

## Still open (stevesfootballstats prints a third figure or no figure)
- 1891-01-03 Everton v Notts County: CSV 12,000 (Everton page), Blue Correspondent 11,000, stevesfootballstats 13,000.
- 1890-09-20 WBA v Sunderland: 8,537 / 8,557 / stevesfootballstats 7,000.
- 1890-01-04 WBA v Notts County: 4,700 / 4,200 / stevesfootballstats 1,500.
- FA Cup 1891-92 R1 replay Everton v Burnley 23 Jan 1892: 8,000 v 10,000; stevesfootballstats prints no crowd.
- FA Cup 1889-90 R2 Stoke v Everton 1 Feb 1890: date agrees with stevesfootballstats (the 3 Feb of the Everton page is wrong); crowd 5,000 kept (stevesfootballstats prints none).
- FA Cup 1892-93 semi-final Everton v Preston: stevesfootballstats prints 4 Mar 1893 (as the CSV), no crowd; the 14 Mar crowd of 30,000 stays unmatched.
Side finding: stevesfootballstats prints a crowd for every 1890-91 match and often differs from the CSV where the CSV took Wikipedia figures
(e.g. 1890-09-13 Everton v Wolves: CSV 8,000, page 10,000); those cells were not on this lane's list.

## R-473 Irish one-goal conflicts: still open
Wikipedia grid re-read (1890-91): cells unchanged (Distillery v Ulster 3-5, Ulster v Glentoran 5-2); table GF/GA unchanged. RSSSF nilhist.html prints tables only; irishleaguearchive.org is dead (script-loaded); no per-match source reached.

## R-466 cup-final sides 1889-93: still open (partly supported)
Wikipedia's 1890 final page now heads the blocks correctly (Blackburn first), as the staged rows have it. The 1891 page still heads the Blackburn XI "Notts County" (the scorers on the same page decide it). 1889: the Preston season page lists the same 11 men as the staged Preston XI in its cup appearance table (supports, does not print the match XI). Everton 1892-93, Aston Villa 1891-92 and Wolves 1888-89 season pages print no final XI; Notts County 1890-91 page 404. No second printed XI source found.

## Held rows: still open
- Lancashire Cup 1891 date (held 25 Apr): Wikipedia Lancashire Senior Cup and the Everton 1890-91 page print no date; Bolton 1890-91 page 404.
- Northumberland 1889: Wikipedia prints only the winner; nufc.com prints three East End v Elswick lines (23 Mar 0-0, 6 Apr void, 13 Apr 3-2, last in bold, never the word "final"); East End 1888-89 Wikipedia page 404.
- Durham 1891-93: Wikipedia Durham Challenge Cup prints winners only; no second source for the forum dates and scores.
- stevesfootballstats has no county-cup pages; footballsite and Everton Chronicles were not reached for these rows.

## Fold (R-493, 2026-12-04)
- `incoming/R-493/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
