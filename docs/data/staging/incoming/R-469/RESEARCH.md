# R-469: scorers, Football Alliance 1889-92 and Scottish League 1890-93

File: `proposed/scorers_1888-93_R-469.json` (R-464 row shape). 793 goal rows: Football Alliance 208 goals in 74 matches (1889-90 44/17, 1890-91 115/39, 1891-92 49/18); Scottish League 585 goals in 152 matches (1890-91 179/48, 1891-92 239/59, 1892-93 167/45). Extra fields on rows: Alliance `csvMatched: true`; Scottish `unmatched: true`, `scoreHome`, `scoreAway` (no reference CSV yet). No personId anywhere; names as printed; no row is matched by surname.

## Method and caveat
Wikipedia: `action=parse&prop=wikitext` of the season page through the fetch tool (same method and caveat as R-467: the tool returns a model-rebuilt table of the cells, not raw text; scores and home/away labels come from that rebuild). londonhearts.com match pages `/scores/games/<YYYYMMDD>1.html` (one fetch each, 59 Hearts League matches 1890-93): print both sides' scorers with full names, some minutes, `og`. A bracketed number after a name on those pages (`Faulds [1]`) is the page's own count and is dropped; names in square brackets with no number are kept without the brackets and noted.
Alliance matching: `alliance_results_*.csv` carry NO dates (all 399 rows empty `date`), so matching is teams + home/away + score; the date on the row is the one printed on the club page (note on each row). Home/away from the page's H/A column.
Scottish: per match and side one source is used, priority londonhearts > the side's own club page (Rangers, Dumbarton) > the other club's page. A list longer than the goals drops the side; shorter keeps names with a `note` ("page lists n of m goals"). "Unknown", "Untraced" and unnamed `{{goal}}` cells are not scorers (counted as unlisted). Own goal: the name printed is the opponent who put it in, `teamId` is the side credited; unnamed own goals are `nameAsPrinted: "own goal"`. Penalties are kept as scorers with note "penalty as printed". "Scrimmage" kept as printed with a note. Minutes: only a single numeric `{{goal|n}}` / londonhearts minute; Dumbarton templates with two numbers (`{{goal|10||11||15}}`) not read as minutes.

## Matches per club-season (pages read)
Football Alliance: Small Heath 1889-90, 1890-91, 1891-92 (22 League-table rows each, all matched to the CSV on teams and score except the two below); Stoke 1890-91 (22). Small Heath v Stoke (1 Nov 1890, 27 Dec 1890) carries both sides' lists, from the two pages.
Scottish League: Rangers 1890-91 (18), 1891-92 (19 with scorers), 1892-93 (15 with scorers); Dumbarton 1890-91 (18), 1891-92 (22 entered), 1892-93 (18); londonhearts Hearts 1890-91 (18 League matches, all fetched), 1891-92 (23), 1892-93 (18). The lists overlap on the Hearts, Rangers and Dumbarton fixtures.

## Pages that 404 or carry no scorers
- 404 (`missingtitle`): Alliance season pages for Newton Heath 1890-91 and 1891-92, Sheffield Wednesday 1889-90..1891-92, Nottingham Forest 1889-90..1891-92, Sunderland Albion 1890-91, Manchester City 1891-92, Manchester United 1891-92; Scottish: St Mirren 1891-92, Third Lanark 1892-93.
- Present but every scorers cell empty: Celtic 1890-91, 1891-92, 1892-93; Hearts 1890-91, 1891-92, 1892-93 (all 18-23 League rows). Celtic's home/away scorers come only from the Hearts, Rangers and Dumbarton matches (londonhearts, the two club pages). thecelticwiki not tried (403 in R-09).
- Football Alliance clubs with no scorers anywhere: Newton Heath, Wednesday, Forest, Sunderland Albion, Walsall, Grimsby, Darwen, Crewe, Bootle, Birmingham St George's (opponents' goals are listed on no page read, only Small Heath's and Stoke's own).

## Conflicts and oddities
Alliance (not entered): Small Heath v Burton Swifts 19 Sep 1891, page 3-6 marked `H` (the CSV has Small Heath 3-1 at home, the 5 Sep game); the page's 3-6 does not equal the CSV score for that pairing: skipped, not inferred. Nottingham Forest v Small Heath 16 Apr 1892: page Forest 2-1 SH (SH page "1-2"), CSV 2-0: skipped. Page result `Not known og` (Small Heath 5-4 Forest 26 Feb 1891) kept as the name printed.
Scottish, one source v another (the first is the one used):
- 16 Aug 1890 Rangers 5-2 Hearts, Rangers: londonhearts Jimmy Adams og, McCreadie, Cairns James og, Kerr 2; Rangers page Kerr 2, H.McCreadie, McPherson, Adams og.
- 30 Aug 1890 Dumbarton 3-1 Hearts: Hearts scorer John McPherson (LH) v MacPherson (Dumbarton page); same man by the page, spelling differs.
- 25 Apr 1891 Rangers 4-2 Dumbarton: Rangers page Kerr; Dumbarton page `Keir {{goal|35|OG}}` (own goal by Keir, Dumbarton) for the same fourth goal.
- 29 Aug 1891 Hearts 3-1 Dumbarton: londonhearts Taylor, Baird, Ross / Galbraith; Dumbarton page Taylor, Baird, McLeod og / Fairbairn og.
- 8 Oct 1892 Hearts 1-3 Dumbarton: londonhearts Lawrence Bell, Hartley x2; Dumbarton page Bell L, Hartley, McNaught.
- 1 Apr 1893 Dumbarton 5-1 Hearts: londonhearts Scrimmage, L Bell x2, J Bell x2; Dumbarton page Fairbairn og, J Bell x2, L Bell x2.
- 6 May 1893 Rangers 2-1 Hearts: same men (full names v initials).
Date differences between sources: none found within a match (the Wikipedia and londonhearts dates agree for all overlaps).
Entries I left out: Hearts 4-0 St Mirren 24 Sep 1892: londonhearts lists Taylor (2), Chambers, Taylor, Baird = 5 names for 4 goals (list too long, side dropped, the page's "(2)" notation unclear). Dumbarton page 9 Apr 1892 Dumbarton 4-1 Rangers is marked VOID (replay 4 May 1892 6-0 entered). Dumbarton 22 Aug 1891 8-1 Abercorn: only Bell named, seven goals unnamed (cell `{{goal|}}` x7). Rangers 12 Sep 1891 `Unknown (6)`, Rangers 7 Mar 1891 `Untraced (3)`: no names. The Renton 16 Aug 1890 Celtic match voided by the Celtic page is not in any list used. Hearts v Vale of Leven 7 Nov 1891 is labelled "Division 1 Abandoned" on londonhearts (score 6-1 equals the Hearts Wikipedia row) and is entered with that note; a second Hearts v Vale (19 Mar 1892 7-0) is a separate match. St Mirren 18 Feb 1893: londonhearts prints James L Morrison under Hearts (a St Mirren name, no og mark): entered as printed with a note. Gallagher's minute "0:55" (27 Aug 1892) not entered.

## Next
1. When R-470's `scottish_results_*.csv` lands: match the `unmatched: true` rows on teams/date/score and drop the flag (dates here are the printed ones; Wikipedia Hearts and londonhearts dates agree).
2. Celtic, Third Lanark, St Mirren, Renton, Vale of Leven, Abercorn, Leith, Clyde, Cambuslang goals in matches against clubs other than Hearts/Rangers/Dumbarton: no free page found; try londonhearts pages of Celtic or Rangers sources, Scottish Sport History, RSSSF match lists.
3. Football Alliance: Newton Heath (MUFC history sites), Sheffield Wednesday and Forest histories for 1889-92 goals; the Football Alliance season pages print results only.
