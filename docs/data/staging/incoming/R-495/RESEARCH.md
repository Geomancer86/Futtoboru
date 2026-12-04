# R-495: scorers, Scottish League 1893-94..1897-98

File: `proposed/scorers_scottish_1893-98.json` (R-464 row shape, competition `scottish-league`, `personId` null, names as printed). 976 goal rows, all matched to a row of `scottish_results_*.csv` on home, away and date, with the listed scorers never above the CSV goals.

| Season | goal rows | matches with rows |
|---|---|---|
| 1893-94 | 198 | 52 |
| 1894-95 | 191 | 54 |
| 1895-96 | 252 | 57 |
| 1896-97 | 159 | 48 |
| 1897-98 | 176 | 39 |

27 own-goal rows, 11 penalties (as printed). Division Two 1893-95: no page read prints Division Two scorers (no Division Two row entered).

## Method
Same as R-469. Per match and side one source, priority londonhearts > the side's own club page (Rangers, Dumbarton, Dundee) > the other club's page (Dumbarton and Dundee pages for opponents' goals). Wikipedia pages read with `action=raw` through the fetch tool, which returns a model-rebuilt table, not raw text (R-467 caveat). londonhearts `/scores/games/<YYYYMMDD>1.html`: one fetch per Hearts League match. A bracketed number after a name (`William [19] Thomson`) is dropped; bracketed names kept without brackets. Own goal: name printed is the opponent, `teamId` the side credited; unnamed own goals are `own goal`. "Unknown", "Untraced" and empty `{{goal|}}` cells are not scorers (side gets note "page lists n of m goals"). Minutes only from a single number; `0:55` and Dumbarton templates with two numbers (`{{goal|4||46}}`) are not read as minutes. Pen marks kept as note. Rangers 1897-98 "Hyslop (3, 1 pen)": three rows, pen not assigned to one.

## Matches per club-season (pages read)
- londonhearts: all 90 Hearts League matches fetched (18 per season); two list no scorers at all (Hearts 0-0 Rangers 19 Jan 1895, Hearts 0-0 Celtic 11 Sep 1897). Dumbarton 1896-97 and 1897-98 pages carry no Division One matches. Dundee page dates carry no year; the season start year was added and checked by the CSV match. Dundee pages print Dundee's scorers only, no minutes.
- londonhearts, match-sides entered: 1893-94 34, 1894-95 26, 1895-96 29, 1896-97 28, 1897-98 32
- Rangers page, match-sides entered: 1893-94 11, 1894-95 13, 1895-96 15, 1896-97 16, 1897-98 12
- Dumbarton page, match-sides entered: 1893-94 23, 1894-95 22, 1895-96 26
- Dundee page, match-sides entered: 1893-94 12, 1894-95 12, 1895-96 13, 1896-97 16, 1897-98 11
- Celtic 1893-94..1897-98 and Hibernian 1895-96..1897-98: pages exist, every scorer cell empty.

## Pages that 404 or carry no scorers
404 (`missingtitle`): St Bernard's 1893-94 and 1895-96, St Mirren 1895-96, Third Lanark 1895-96 (also tried: none exist under these titles). No scorers: Celtic 1893-98, Hibernian 1895-98, `1893-94 Scottish Division One` (results only). Dumbarton 1896-97 and 1897-98: no Division One matches.

## Conflicts and skipped
Skipped because the page date differs from the CSV date for the same pairing (not inferred): Rangers 19 Aug 1893 Rangers 5-3 Renton (CSV 23 Aug); Rangers 21 May 1894 Rangers 5-0 St Mirren (CSV 21 Apr); Rangers 22 Dec 1894 Rangers 4-1 Clyde (CSV 22 Feb 1895); Dundee 14 Oct 1893 v Third Lanark 3-4; Dundee 1 Nov 1893 Celtic 3-1 Dundee (CSV 4 Nov); Dundee 10 May 1894 Rangers 7-2 Dundee (CSV 10 Mar); Dundee 18 Jan 1896 v Hibernian 1-3; Dumbarton 14 Jan 1896 Rangers 3-1 (Rangers page and CSV 4 Jan).
Dropped, listed above goals: Rangers 7-1 Partick Thistle 3 Jan 1898: Rangers page names 7 scorers, CSV score is 6-1.
Dundee page v Dumbarton page for Dundee's goals (Dundee page used): 9 Dec 1893 (Dundee page Dundas x2, Keillor, Thomson; Dumbarton page Thomson, Dundas x2, Keiler); 8 Sep 1894 (Gilligan v scrimmage); 13 Oct 1894 (Sawers v scrimmage); 24 Aug 1895 (same names, Dumbarton page marks a pen).
Rangers 23 Sep 1893 Rangers 4-0 Dumbarton: Rangers page H.McCreadie x2, Marshall, Unknown; Dumbarton page McCreadie, Marshall, Smith og, Steel (Rangers page used, 3 of 4 goals named).
Dundee page lists "16 March" Rangers H 1-3 (Keillor) with no CSV match; not assigned to any other date.
Dumbarton page unnamed goals (`{{goal|}}` with no name) are counted as unlisted. Scorer names such as `Hogg Willie og` on londonhearts were normalised to `Willie Hogg`.

## Next
1. Third Lanark, St Mirren, Clyde, Leith, Renton, St Bernard's goals against clubs other than Hearts/Rangers/Dumbarton/Dundee: no free season page; Scottish Sport History / RSSSF match lists untried.
2. Celtic and Hibernian scorers: only through opponents' londonhearts/Rangers/Dundee pages (done where they exist).
3. Division Two 1893-95 scorers: no source found.
