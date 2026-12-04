# R-421 research: 1888-93 crowds written into the results/FA Cup CSVs (D57)

Only the `attendance` and `source` columns changed (checked by script against origin/research: blank attendance only,
source = old source + ` att:<URL>`). All figures are Wikipedia club-season tables (modern compilation, unverified).
R-418's crowd rows carry no score, so they were matched on date + home/away (the two neutral semi-final rows unordered);
the new rows were matched on date + teams + score.

## Crowds added per file
| File | Added |
|---|---|
| results_1889-90.csv | 71 (38 from R-418, 33 from the Stoke and Notts County 1889-90 season pages) |
| results_1890-91.csv | 72 (R-418) |
| facup_1888-89.csv | 0 (every R-418 crowd already in the CSV) |
| facup_1889-90.csv | 5 (R-418) |
| facup_1890-91.csv | 12 (R-418, incl. the two semi-final crowds, whose home/away order differs from the page) |
| facup_1891-92.csv | 13 (Sunderland, Everton, Burnley, WBA season pages) |
| facup_1892-93.csv | 8 (Sunderland, Everton season pages) |

## Not matched (left out)
- Stoke v Everton FA Cup R2: page 3 Feb 1890 7,000; CSV 1 Feb 1890 (date conflict).
- Everton v Preston semi-final: page 14 Mar 1893 (30,000); CSV has it 4 Mar 1893 (2-2): date conflict.
- R-418 `excludedForDateConflict` (4 Burnley 1890-91 rows) stay out; Sunderland 14 Feb 1891 semi-final 17,500 (page date wrong) not written.
- 1888 FA Cup final (19,000): season 1887-88, no CSV here.
- Sunderland v Notts County 16 Jan 1892 void match: no crowd printed.

## Conflicts (CSV keeps the first-sourced value)
- Everton v Burnley 14 Sep 1889: 12,000 (CSV, Burnley page) v 11,000 (Everton page). Burnley v Everton 8 Feb 1890: 6,500 (CSV) v 6,000.
- Everton v Burnley 27 Dec 1890: 8,000 (Burnley page, written) v 12,000 (Everton page). Sunderland v Burnley 13 Sep 1890: 5,000 (Burnley page, written) v 6,500 (Sunderland page). Burnley v Sunderland 27 Sep 1890: 8,000 (Burnley page, written) v 10,000. WBA v Sunderland 20 Sep 1890: 8,537 (Sunderland page, written) v 8,557 (WBA page). Sunderland v WBA 8 Nov 1890: 3,400 (Sunderland page, written) v 6,000 (WBA page).
- 1889 FA Cup final: CSV 27,000 (earlier source) v 25,000 (Preston page) v 22,000 (List of FA Cup finals).
- 1892 FA Cup final: CSV kept; WBA page 32,710 v FA Cup page 32,810. 1893 final: Everton page 45,067 v FA Cup page 45,000 (CSV kept).
- Everton v Burnley FA Cup 23 Jan 1892: 8,000 (Everton page, written) v 10,000 (Burnley page, which dates it 1891).
- Notts County 1889-90 page against the CSV (CSV kept): 21 Sep WBA 6,200 v 4,000; 2 Nov Burnley 1,000 v 4,000; 7 Dec Everton 5,000 v 8,000; 4 Jan 1890 WBA 4,700 v 4,200; 24 Mar 1890 Stoke 2,500 v 3,000.
- Everton v Burnley 2 Jan 1892: Everton page 4,000, Burnley page 8,000; Burnley v Everton 13 Feb 1892: 7,000 v 8,000 (1891-92 league CSV already had its crowds: not touched).

## Not found
Season pages 404: Wolves, Blackburn, Bolton, Accrington 1889-90; Preston, Bolton, Notts County, Wolves 1890-91; Burnley 1892-93.
Derby County pages are all-seasons summaries with no match rows.

## Next
Blue Correspondent for Everton away crowds; other FA Cup rounds 1889-90 to 1892-93 (most still blank); Aston Villa/Preston pages print no crowd column.

## Fold (R-421, 2026-12-03)
- `incoming/R-421/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
