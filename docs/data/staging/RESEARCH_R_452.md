# R-452: county and local cup finals 1893-94..1897-98 (PACK A, D56/D57)

Branch `ws/R-R-452`, 2026-12-03. 76 press events in `era/events.json` (id `press-<year>-r452-<cup>-final`, `newsOnly`,
confidence `unverified`; `<year>` = the season's second year). Method of R-442/R-448. Source for every list: the cup's
Wikipedia article (finals table); extra pages are named in each event. Fetch tool only; a web search summary was not used.
No clubs created; no event duplicates an existing id (grepped staged `era/events.json`: no county cup finals for 1894-98 existed;
the Scottish/Irish/Welsh Cup, Durand and IFA Shield finals were already staged and are not repeated).

## Finals staged per cup (seasons 1893-94, 94-95, 95-96, 96-97, 97-98)
- Lancashire Senior Cup: 5 (1895-96 draw + replay in one event; crowds 13,000 / 17,529).
- Birmingham Senior Cup: 5 (1893-94 3-3 "trophy shared" Wolves/WBA, no runner-up).
- Staffordshire Senior Cup: 5 (1893-94 score printed "2 1").
- Sheffield Challenge Cup: 5 (scores blank for 1893-94 to 1895-96, "League format" years).
- Wharncliffe Charity Cup: 3 (1893-94 and 1897-98 "Not played"; 1894-95 to 1896-97 league format, no scores).
- Liverpool Senior Cup: 5. Manchester Senior Cup: 5 (all printed dates; 1894-95 replay and 1897-98 void game + replay in one event each).
- Nottinghamshire Senior Cup: 5. Cheshire Senior Cup: 5.
- Derbyshire Senior Cup: 2 (1894-95, 1895-96). 1893-94 is a league table (Heanor Town), not a final; 1896-97 and 1897-98 have no row.
- Durham Challenge Cup: 5 winners only. Northumberland Senior Cup: 6 (years 1893-1898; the page lists single years, R-442 staged 1888-1892,
  so 1893 is new; 1898 may belong to 1898-99, unknown).
- Glasgow Cup: 5 (1896-97 draw + replay). Glasgow Charity Cup (Merchants): 5. East of Scotland Shield: 5 (not all Hearts: Bo'ness,
  Mossend, St Bernard's won in 1895-97). County Antrim Shield: 5 (1896-97 draw + replay).
- "Manchester Premier Cup" is not the same cup (page starts 1934-35); the cup is `Manchester_Senior_Cup`.

## Dates (day staged, `dateCertainty: day`)
- Manchester: 7 Apr 1894, 8 Apr 1895 (replay; first game 30 Mar), 11 Apr 1896, 3 Apr 1897, 18 Apr 1898 (replay; void game 9 Apr) - all printed on the cup page.
- Glasgow Cup: 9 Dec 1893, 16 Nov 1895, 14 Nov 1896 (first game), 27 Nov 1897 - Wikipedia citation titles only (two of them playupliverpool titles, a
  dead site, not fetched; the QPFC.com ones are titles too, qpfc.com itself redirects away and was not fetched).
- Glasgow Charity Cup: 12 May 1894, 16 May 1896 (QPFC.com citation titles).
- East of Scotland Shield: 12 May 1894 (Hearts 1893-94 season page), 19 Mar 1898 replay (Hearts 1897-98 page; first game 26 Feb 2-2).
- Liverpool Cup: 29 Apr 1895 (Daily Post 20 Apr 1895 announcement "on Monday, the 29th inst", report 30 Apr; Everton Chronicles),
  23 Apr 1898 (Football Echo report headed 23 April, "today at Goodison Park").
- Every other event is `dateCertainty: year` with 1 January of the second year as a marker. Report dates were NOT turned into match dates:
  Lancashire 1894 (report 16 Apr, "on Saturday"), Lancashire 1895 (report 1 Apr, "on Saturday"), Liverpool 1894 (report 1 May, "last evening"),
  1896 (4 Apr, "on Saturday"), 1897 (30 Apr, "last evening"), Glasgow Charity 1895 (Courier 27 May).

## Gaps
- No dates, venues or crowds on the cup pages for Birmingham, Staffordshire, Notts (venue only), Derbyshire, Cheshire, Durham, Northumberland, East of Scotland
  (1895-97), County Antrim (no date or crowd), Sheffield/Wharncliffe (no dates). Durham and Northumberland: winner only.
- Lancashire 1896, 1897, 1898 dates and crowds beyond the cup page: Everton Chronicles April 1897 and 1898 pages did not carry the final
  (1897 Everton v City, 1898 Newton Heath v Blackburn); 1896 final lies outside the pages read; no Wikipedia season page for Blackburn 1895-96 or Sheffield United 1897-98 (404).
- Liverpool Cup 1895 score and crowd not read (Daily Post report cut off); 1896 and 1898 crowds are Everton Reserves' sides.
- Wharncliffe 1893-94 and 1897-98 "Not played"; no events. Antrim Shield, Derbyshire 1896-97/1897-98: not in the sources.
- Not attempted: Lanarkshire, Fife, Renfrewshire, Stirlingshire cups, Rosebery Charity Cup (Hearts pages carry dates: 1894 31 May Hibs 4-2 Hearts,
  15/29 May 1895 Hearts won, 11 May 1897 Hibs 3-0 Hearts, 21 May 1898 Hibs 1-6 Hearts; not staged here, a candidate batch), Birmingham Charity Cup (Villa 5-3 Small Heath, 1895).
- Wolverhampton/Walsall/Stoke history sites (Birmingham and Staffordshire dates) were not re-tried; wolvescompletehistory.co.uk refused in R-448.

## Conflicts (kept, not resolved)
- Liverpool Cup 1894: cup page Everton 4-0 Liverpool; Courier prints Everton Combination 3-0 Liverpool Reserves, crowd 4,000, Police Athletic ground.
  The crowd of the cup page is blank.
- Liverpool Cup 1897: report names Everton Reserves (1-2 Rock Ferry); Liverpool Cup 1898: Mercury says Everton Reserves 3-0 NBT, crowd 2,000.
- Lancashire 1894 crowd 7,000 (cup page) vs "about 8,000" (Mercury); 1895 8,000 vs Yorkshire Herald 10,000.
- Glasgow Cup 1894-95: a first fetch summary listed 17 Nov 1894 among reference-title dates; a second read showed only "Glasgow Cup Final." (Dundee Courier,
  thecelticwiki), so no day is staged.
- Cup page oddity: Glasgow Cup 1896-97 is listed twice (draw "Rangers 1-1 Celtic", then "(R)" 2-1); the Daily Post 1895 report is dated "1892" (typo).
- Everton Chronicles 1894-95 Daily Post Lancashire report is headed "Monday, April 1, 1892" (typo for 1895).

## Clubs with no staged record (printed name kept, not created)
Blackwell (Derbyshire 1895, 1896), Bo'ness and Adventurers (East of Scotland 1895), Polton Vale (East of Scotland 1896).
Unchecked pairings flagged in the events: Manchester City = `ardwick` (Lancashire 1897, Manchester 1896-98), `chesterfield-town` vs `chesterfield-fc`
(Wharncliffe 1895), `barnsley` for Barnsley St. Peters (1896), `wath-upon-dearne`, `newark-fc`, `ilkeston-town-1882`, `nantwich-town`,
`macclesfield-town`, `mossend-swifts` for "Mossend", `belfast-celtic` for Celtic (Antrim 1894, 1895), `walsall` for Walsall, reserve sides under the parent club
(`sheffield-united`, `sheffield-wednesday`, `notts-county`, `nottingham-forest`, `sunderland`, `newcastle-united`).

## Next
1. Rosebery Charity Cup finals 1894-98 from the Hearts season pages (dates printed), plus Birmingham Charity Cup and Lanarkshire/Fife/Renfrewshire cups.
2. Lancashire Cup 1896-98 and Liverpool Cup 1895/1897 reports from Everton Chronicles April/May pages beyond offset 100000, and Newton Heath/Bury club histories.
3. Wolves/Villa/Stoke/Derby/Crewe club histories for Birmingham, Staffordshire, Derbyshire and Cheshire finals (dates and venues).

## Fold (R-452, 2026-12-03)
- `incoming/R-452/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 76 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
