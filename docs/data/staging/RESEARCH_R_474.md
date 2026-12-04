# R-474 Football Alliance 1889-92: dates, attendances, two venue conflicts settled

Files changed: `docs/data/alliance_results_1889-90.csv`, `_1890-91.csv`, `_1891-92.csv` (date, attendance, source cells only; no score changed).

## Sources (all fetched pages)
- RSSSF `engfootalliancehist.html`, royalsrecord `cups/fall.html`, fchd.info `fall1892.htm`: season tables only, NO dated fixture list (RSSSF dates nothing here). The Wikipedia Alliance season pages: score grid without dates.
- Wikipedia club season pages (date, H/A, score, attendance): Small Heath 1889-90, 1890-91, 1891-92; Newton Heath 1889-90, 1890-91, 1891-92; Stoke 1890-91; Ardwick 1891-92. Sheffield Wednesday and Nottingham Forest season pages 404; no Wikipedia page for the other clubs.
- footballsite.co.uk `SeasonResultsetc/<season><Club>.html` (date with weekday, no year, H/A, score, no attendance): Newton Heath 1889-92, Small Heath 1889-92, Ardwick 1891-92. Year taken from the season; every weekday checked in code (0 mismatches).
- thecityground.com `season_details.php?season_id=<season>` (Nottingham Forest's full Alliance seasons 1889-90 to 1891-92: date, H/A, score Forest first, attendance). This dates Forest's games against clubs with no page of their own.
- Dead or not used: englishfootballleaguetables.co.uk (403), web.archive.org, 11v11 (dead per brief). Web search results were used only to find URLs.
- Method: a row is dated only when a page prints the same home team, away team and score (orientation checked in code); pages are read through the fetch tool's summary, so a mis-read score simply fails to match. All sources that match one row must give the same date, else the row stays undated; attendance is filled only when the sources that print one agree. Source URL appended as ` date:<url>` per matching source.

## Rows dated
| Season | Rows | Dated now | With attendance | Undated |
|---|---|---|---|---|
| 1889-90 | 132 | 59 | 49 | 73 |
| 1890-91 | 132 | 75 | 66 | 57 |
| 1891-92 | 132 | 76 | 67 | 56 |

(1889-90 has one void row with no score, left as is.) The undated rows are games between clubs for which no free dated page was found (Wednesday, Sunderland Albion, Grimsby, Walsall, Crewe, Bootle, Darwen, Lincoln, Burton, St George's, Long Eaton among themselves).

## Checks in code
Only date, attendance and source cells changed; no existing date or attendance overwritten; team and score columns identical to HEAD; every season still reproduces `alliance_table_<season>.csv` (played, won, drawn, lost, gf, ga: 0 mismatches).

## The two Small Heath "score conflicts": settled, no score changed
Both were venue (H/A) conflicts, not score conflicts; the CSV (Wikipedia grid) was right in both.
- 19 Sep 1891 Burton Swifts 6-3 Small Heath: the Small Heath Wikipedia table marks the game H; footballsite prints it Away (3-6). The 5 Sep game (Small Heath 3-1 Burton) is the home one. Dated 1891-09-19 (2,000, Wikipedia).
- 16 Apr 1892 Small Heath 1-2 Nottingham Forest: Wikipedia marks it A; footballsite prints Home 1-2 and thecityground prints Forest "A" 2-1 (3,500). Two independent sources agree it was at Small Heath. 8 Oct 1891 Forest 2-0 Small Heath is the Forest home game (all three sources). Dated 1892-04-16 (3,500).
The R-469 note compared two different matches (the 8 Oct and 16 Apr games).

## Conflicts left undated or without attendance
- Long Eaton Rangers v Small Heath (1889-90, 0-2): Wikipedia 25 Jan 1890 (500), footballsite Tue 25 Feb 1890. Undated.
- Small Heath v Crewe Alexandra (1890-91, 4-3): Wikipedia 2 Feb 1891 (2,000), footballsite Sat 7 Feb 1891. Undated.
- Attendance differs (date agrees, attendance left empty): Newton Heath v Forest 20 Sep 1890 (5,000 / 4,000), Newton Heath v Stoke 5 Jan 1891 (3,000 / 2,000), Stoke v Forest 3 Oct 1890 (2,000 / 3,000) and 29 Nov 1890 (2,000 / 3,000), Ardwick v Newton Heath 19 Dec 1891 (10,000 / 13,000), Ardwick v Forest 14 Nov 1891 (8,000 / 11,000), Ardwick v Small Heath 2 Jan 1892 (5,000 / 3,000), Newton Heath v Forest 1 Jan 1892 (12,000 / 16,000), Forest v Newton Heath 19 Mar 1892 (9,000 / 8,000), Small Heath v Ardwick 20 Feb 1892 (1,000 / 2,000).
- Wikipedia Newton Heath 1889-90 rows with no matching CSV game: 21 Dec 1889 Walsall H 3-0, 4 Jan 1890 Grimsby H 4-1, 22 Mar 1890 Long Eaton A 3-1. footballsite lists neither of the first two and prints Long Eaton 3-0 on 22 Mar (matches the CSV; dated). Not used otherwise.

## Next
- Date the remaining 186 rows (Wednesday, Sunderland Albion, Grimsby, Walsall, Crewe, Bootle, Darwen, Lincoln, Burton, St George's against each other): club histories; Owl Football Historian is archive-only.
- Forest match scorers from thecityground for the R-469 Alliance list.

## Fold (R-474, 2026-12-03)
- `incoming/R-474/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
