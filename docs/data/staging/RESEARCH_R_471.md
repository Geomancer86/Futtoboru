# R-471 Scottish League 1890-93: dates, attendances, two conflicts settled

Files changed: `docs/data/scottish_results_1890-91.csv`, `_1891-92.csv`, `_1892-93.csv` (date, attendance, source cells; 3 scores, see below).

## Sources (all fetched pages)
- RSSSF (Kevin Reyes) season pages with a dated fixture list, home team first: https://www.rsssf.org/tabless/scot1891.html (1890-91, includes the annulled Renton games, left out), https://www.rsssf.org/tabless/scot1892.html (1891-92, 132 results), https://www.rsssf.org/tabless/scot1893.html (1892-93, 90 results). Also https://www.rsssf.org/tabless/scothist.html (home/away splits of the tables).
- Wikipedia club season pages (dates and attendances): `<season>_Celtic_F.C._season`, `_Rangers_F.C._season`, `_Dumbarton_F.C._season`, `_Heart_of_Midlothian_F.C._season` for 1890-91, 1891-92, 1892-93 (12 pages). No Wikipedia season page exists for St Mirren or Third Lanark (404).
- Not reached: londonhearts.com (home page has no season index, only per-match pages), cairterscorner.co.uk (host does not resolve), spfl.co.uk archive 1892-93 ("no results from this season").
- Method: a row is dated only when a page prints the same home team, away team and score (orientation checked in code); the source URL is appended to the row's source cell (`date:<url>`). Attendance is filled only when the sources that print one agree (RSSSF prints none). Club pages were read through the fetch tool's summary; every record was matched to the CSV in code, so a mis-read score simply fails to match.

## Rows dated
| Season | Rows | Dated now | With attendance | Left undated |
|---|---|---|---|---|
| 1890-91 | 91 (90 + play-off) | 91 | 30 | 0 |
| 1891-92 | 132 | 132 | 55 | 0 |
| 1892-93 | 90 | 88 | 42 | 2 (date conflict, below) |

The RSSSF list prints each match under a date heading; those dates are used as printed. All club-page dates that matched a row agree with RSSSF except the two rows below.

## Conflicts
1. 1892-93 Celtic 2-5 Third Lanark: Celtic page says 9 May 1893 (3,000), RSSSF says 18 May 1893. Left undated.
2. 1892-93 Rangers 3-2 Leith Athletic: Rangers page 22 Aug 1892 (5,000), RSSSF 27 Aug 1892. Left undated.
3. Club pages list games not in the league grid or with another score: Celtic 2-2 at Leith Athletic 5 Dec 1891 (grid/RSSSF Leith 2-1 Celtic, 18 Apr 1892 on both), Celtic 5-1 Cowlairs 3 Jan 1891 (grid 2-0), Rangers 4-1 Clyde 22 Oct 1892 (RSSSF 4-2), Hearts 6-1 Vale of Leven 7 Nov 1891 (only a 7-0 league game on 19 Mar). Not used.
4. Dumbarton 4-1 Rangers 9 Apr 1892 is marked VOID on the Dumbarton page; it is not a league fixture (replayed 4 May, 6-0). Not in the CSV.

## Score corrections (3, all decided by RSSSF)
The R-470 note put the 1892-93 conflict on Third Lanark v Clyde 4-1; the RSSSF list shows the 4-1 (28 Jan 1893) is right and the grid error is the other fixture.
- 1891-92 Clyde v Abercorn (30 Jan 1892): grid 7-3, RSSSF 7-2.
- 1891-92 St Mirren v Abercorn (27 Feb 1892): grid 2-1, RSSSF 0-3. (Abercorn 1-1 St Mirren, 19 Sep 1891, was right.)
- 1892-93 Clyde v Third Lanark (3 Sep 1892): grid 2-4, RSSSF 1-4.
Why RSSSF decides: its own fixture list, summed in code, reproduces its printed final table row for row in all three seasons (1890-91 P/W/D/L/GF/GA; 1891-92 incl. Abercorn 6-5-11 44-59 and St Mirren 5-5-12 43-60; 1892-93 incl. Third Lanark 53-39 and Clyde 25-55), and the corrected CSVs equal that table. This also resolves the R-470 table mismatch of Abercorn/St Mirren (1891-92) and Third Lanark GA / Clyde GF (1892-93). The score change is recorded in each row's source cell (`score:old->new per url`).

## Checks in code
Only date, attendance and source cells changed except the three scores above; no existing date or attendance was overwritten; team columns unchanged; all 90/132/90 league fixtures match RSSSF pair for pair.

## Next
- Date the 2 open rows from a third source (Hearts/Rangers match reports).
- Attendances for rows without one (St Mirren, Third Lanark, Clyde, Renton and Leith pages).
- Gate or crowd cross-check against Cairter's Corner if it comes back.

## Fold (R-471, 2026-12-03)
- `incoming/R-471/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
