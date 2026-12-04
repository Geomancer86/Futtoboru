# R-528: scorers, Scottish League 1898-99..1904-05

File: `proposed/scorers_scottish_1898-1905.json` (R-464 row shape, competition `scottish-league`, `personId` null, names as printed). 1092 goal rows (18 own goals, 117 with a minute), every row on a match of `scottish_results_<season>.csv` with the same home, away and score (and the same date wherever both the page and the CSV print one); a side whose listed scorers exceed the CSV goals is dropped.

| Season | goal rows | matches with rows (either side) |
|---|---|---|
| 1898-99 | 169 | 44 |
| 1899-1900 | 158 | 43 |
| 1900-01 | 129 | 44 |
| 1901-02 | 95 | 37 |
| 1902-03 | 148 | 48 |
| 1903-04 | 201 | 61 |
| 1904-05 | 192 | 61 |

## Method
As R-495. Per match and side one source: londonhearts (`/scores/games/<YYYYMMDD>1.html`, both sides) > the side's own club page (Rangers, Dundee) as fallback for a side londonhearts leaves empty. Wikipedia pages read with `action=raw` through the fetch tool (returns a model-rebuilt table, R-467 caveat). A single number after a name is a minute; `1H`/`2H`, `2:00`, `0:55`, `44:50` are not read as minutes; `pen` marks and `(n)` counts: `Name (3)` is three rows, pen not assigned. `[John [11] Walker]` bracket number dropped. Own goal: `ownGoal` true, `nameAsPrinted` the opponent man, `teamId` the side credited (18 rows). `Scrimmage`, `Unknown`, `Untraced` are not scorers (side left short). Dundee page dates have no year: season start year added, checked against the CSV. Rangers/Dundee pages print initials ("A.Smith", "J. Robertson") as printed; londonhearts prints full names.
All 18+ Hearts League matches per season fetched on londonhearts for 1898-99..1904-05 (126 pages less one, see below).

## Matches per club-season (pages read)
- londonhearts match pages: 18 (1898-99), 17 (1899-1900), 20 (1900-01), 18, 22, 26, 26 fetched; matches with rows (side-wise): 33, 29, 24, 29, 36, 44, 38 match-sides.
- Rangers season pages 1898-99..1904-05: all 7 exist with scorers (no minutes); match-sides entered 15, 16, 16, 13, 14, 18, 23.
- Dundee season pages 1898-99..1904-05: all 7 exist, Dundee scorers only; match-sides entered 12, 11, 13, 6, 14, 19, 14.
- Celtic (1900-01, 1902-03, 1904-05 read) and Hibernian (1900-01, 1902-03 read): pages exist, every scorer cell empty; other seasons not fetched.
- 404 (`missingtitle`): Third Lanark 1902-03, 1904-05; St Mirren 1902-03, 1904-05; Dumbarton 1902-03 (not in Division One anyway). Other seasons of these three not tried.

## Conflicts and skipped
Skipped because page and CSV disagree on score, orientation or date (nothing inferred):
- Rangers page: 17 Dec 1898 Rangers 9-0 Dundee (CSV 7-0); Rangers v Celtic 5 Oct 1901 (page 3-2, CSV 2-2); 29 Sep 1900 Rangers 3-2 Queen's Park (CSV 29 Dec 1900); 1 Nov 1900 v Partick (CSV 3 Nov); 29 Jan 1902 v Dundee 3-1 (CSV 29 Mar); 27 Oct, 29 Oct 1902, 3 Feb, 17 Feb 1903 (CSV months earlier or later by one: 27 Sep, 29 Sep, 3 Jan, 17 Jan); 16 Mar 1904 v Airdrieonians (CSV 26 Mar). Dundee's 1899-1900 and Rangers' 1899-1900 pages mis-order the Hearts-Rangers home/away of 2 Sep and 18 Sep 1899 (page H/A flags differ from the CSV); the londonhearts rows are used for both.
- Dundee page: 18 Nov 1899 Hibernian (page "H", CSV Hibernian home); 3 Nov 1900 St Mirren (CSV 2 Feb 1901; page dates "30 February"); 7 Sep 1901 Morton (page H, CSV Morton home); 29 Mar 1902 Rangers (page H, CSV Rangers home); 12 Sep 1903 Port Glasgow (page Dundee away 3-1, CSV Port Glasgow home 1-0 on 26 Mar); 24 Oct 1903 St Mirren; 26 Sep 1904 Kilmarnock (CSV 24 Sep); 1 Oct 1904 Motherwell (page H, CSV Motherwell home).
- Dropped, listed above goals: Greenock Morton 1-3 Rangers 24 Oct 1903 (Rangers page names 5 for CSV 3); Hearts v Port Glasgow Athletic 19 Nov 1904 (londonhearts prints Hearts 5-0, five names; CSV scottish_results says 2-0): Hearts side dropped, both sources disagree with the CSV score.
- Name disagreements between londonhearts (used) and the club page: Dundee 16 Dec 1899 (lh McDermott; Dundee page Steven); Hearts 0-4 Dundee 8 Sep 1900 (lh Stevens x2, David McKay, McGeoch; Dundee page McGeoch, Steven x2, Mackay); Dundee 7 Dec 1901 (lh Peter Robertson, David McKay; page Robertson, Mackay); Dundee 17 Oct 1903 (lh Morgan, McWattie og; Dundee page Morgan, Wilson); Rangers 19 Sep 1903 and 5 Nov 1904 and 24 Sep 1900 differ only in spelling/initials.
- Not located: Hibernian 1-0 Hearts, 1899-1900 (CSV date 21 Oct 1899 clashes with Clyde v Hearts the same day; londonhearts page date not found). Hearts 0-0 draws (1900-01 x3, 1902-03) print no scorers.
- Rangers 16 Jan 1904 v Kilmarnock (page "Mackie  Hamilton, Donaghy", double space) not entered.

## Next
1. Third Lanark, St Mirren, Clyde, Queen's Park, Kilmarnock, Morton goals against clubs other than Hearts/Rangers/Dundee: no free season page found (404); Scottish Sport History untried.
2. Celtic/Hibernian scorers only through opponents' pages (done); Celtic 1898-99..1899-1901 and 1901-02/1903-04 pages not read, expected empty.
3. A pass that dates the 1898-99 CSV rows from the Rangers/Dundee/Hearts pages (dates printed there) would let the 1898-99 date check apply.
