# R-500 (PACK A): truncated parts of stevesfootballstats pages re-read, 2026-12-04

Result: 0 cells filled in every results_*_first/second.csv (no CSV changed). Empty cells counted by script (date / crowd): 1893-94 first 2/22, second 0/18; 1894-95 first 7/28, second 2/58; 1895-96 first 11/31, second 6/55; 1896-97 first 1/1, second 8/122; 1897-98 first 56/221, second 5/240.

## What the pages contain (WebFetch with offset; the tool reads 100,000 characters per call)
- `division_two_1894-95.html` (103,642 chars): offset 100000 gives only 23 Mar 1895 matches (Burton Wanderers 2-2 Darwen and Crewe 0-0 Woolwich Arsenal: no crowd printed; Leicester 2-1 Port Vale 3,000 dated 23 Mar vs CSV 26 Mar, left as in R-497; the rest already filled). No match after 23 Mar 1895 in the page text.
- `division_two_1895-96.html`: offsets 95000/100000/101000: only Rotherham 2-2 Lincoln 16 Mar 1896 (300, already in CSV), then the standings table; no match after 16 Mar 1896.
- `division_two_1896-97.html` (114,081 chars): 1896-97 matches end 26 Dec 1896; the rest is 1895-96 material (16 Nov 1895 to 7 Mar 1896, read at offsets 50000 and 100000). All those rows (15 Feb to 7 Mar 1896, incl. Grimsby 2-0 Crewe and Crewe 0-1 Grimsby with blank crowd) are already filled or print no crowd; no empty CSV cell is covered. No 1897 match line on the page.
- `football_league_division_one_1893-94.html`: no match lines for 1-13 Jan 1894 or 5-12 Mar 1894 (page jumps 3 Jan to 15 Jan, 3 Mar to 15 Mar); only the "highest scoring draw" records mention Darwen 3-3 Everton (1 Jan) and Darwen 3-3 Sheffield United (6 Jan), no crowd.
- `football_league_division_one_1894-95.html` (100,515 chars): match text stops after 25 Mar 1895, then standings; nothing from 30 Mar 1895.
- `football_league_division_one_1895-96.html` (100,588 chars): 21 Feb 1896 block (date differs from CSV 22 Feb, as in R-497: not used) and 3 Apr 1896 block (Blackburn 3-1 Stoke, Bolton 4-1 Sheffield United, Burnley 1-1 Small Heath, Everton 2-2 Derby, Forest 0-2 Villa, Preston 0-0 WBA: all already filled); then standings. Bury 1-2 Sunderland 3 Apr is not printed.

## Conclusion
The cut-off is in the site's page text itself (late-season rows missing or replaced by other seasons' material), not only the fetch summary. Gaps need another source: Second Division Mar-Apr 1895/1896 and Jan-Apr 1897; First Division Jan/Mar 1894, Mar-Apr 1895, Apr 1896; 1897-98 (no page).

## Differences from filled cells
None new. Date differences from R-497 stand (Leicester v Port Vale 23 vs 26 Mar 1895; 21 vs 22 Feb 1896 block).

## Checks
No CSV changed, so `--pack-ready` output for 1893-94..1897-98 is unchanged by construction.

## Fold (R-500, 2026-12-04)
- `incoming/R-500/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
