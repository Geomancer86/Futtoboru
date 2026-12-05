<!-- develop-side run of R-492 by the D60 PM session, 2026-12-04, folded directly into develop; kept for reference at the research reconcile. Not the research R-492. -->
# R-492 (PACK A): club records for the 31 Scottish cup slugs, and tie dates 1894-98

Branch `ws/R-492`. Sources: English Wikipedia articles read with the fetch tool (each page summarised by a small model, so every fact is `unverified`) and the cup pages already cited in the CSVs. No site refused the fetch tool.

## 1. `clubs.json`: 31 new records (all 31 slugs of RESEARCH_R_489.md, incl. `fairfield`)
id = the CSV slug; no CSV id changed, no club created that was not in the 31.

Sourced from a club article or the minor-entrants list (26): `fairfield` (Govan, Argyle Park, 1884-1894), `cartvale` (Cartvale F.C. 1892, Busby), `blantyre` (= Blantyre Victoria, same 1895-97 results), `duncrub-park` (Dunning, 1885-1910), `paisley-academicals` (Paisley Academical, 1890-1953), `dumfries-hibernians` (1897-1901), `kelso` (1889-1914), `kilwinning-eglinton` (1893-1936), `paisley-celtic` (1890-96), `fraserburgh-wanderers` (ex Buchan Wanderers, 1890-1905), `hawthorn` (Fraserburgh, 1888-96), `dunach` (Oban, 1889-94), `cathcart-volunteers` (1893-95), `barholm-rovers` (Creetown, 1884-1905), `bridge-of-weir` (1887-1902), `kilsyth-hibernians` (title redirects to Smithstone Hibs, Kilsyth, 1889-97), `gaelic` (Coatdyke, Coatbridge, 1894-95), `loch-rangers` (Lassodie renamed Aug 1894, Kingseat), `grasshoppers` (Bonnybridge, 1875-1901), `gordon-highlanders`, `black-watch`, `argyll-and-sutherland-highlanders` (title redirects to 93rd Highland Regiment F.C.), `newton-thistle` (Newtown Thistle, Dumbarton, 1888-99), `6th-galloway-rv` (Dalbeattie, 1892-1908), `rob-roy` (Callander, 1878-1900), `uphall` (the 1890s club; the 1907 club is separate, noted).
Placeholders / identity open (5): `thistle-lochmaben`, `west-end`, `4th-vb-scottish-rifles`, `carfin`, `garlieston`.
`founded` is set only where a page prints it (blantyre unset: 1889 vs 1890 in the same page). Dissolution years and grounds are in the notes (the record shape has no field for them). No `nameHistory` rows (the only printed rename, Buchan Wanderers to Fraserburgh Wanderers 1893, is in the notes).

## Read and rejected as a link (kept as placeholder or noted separate)
- `west-end`: West End F.C. (Dundee) was struck off before 1886-87, so cannot be the 1894-95 walkover side. A West End F.C. (Glasgow) article exists, not read.
- `garlieston`: the Wikipedia Garlieston F.C. is a 1926-39 club; not linked.
- `carfin`: Carfin Emmet (1899-1908) and Carfin Rovers (1897-99) were founded after 1894; Carfin Shamrock is the likely club (Byresknowes Park) but no page says so.
- `uphall`: the Wikipedia Uphall F.C. (1907-09) is the second club of the town; the 1893-94 club is the earlier one.
- `cartvale`: the Cartvale F.C. (1878) of Busby is a separate earlier club.

## Unsure pairs for the PM
- `gordon-highlanders` / `gordon-highlanders-belfast` and `black-watch` / `black-watch-belfast`: Wikipedia has one article each treating the regimental side as one club that moves with the battalion (Gordon Highlanders: Belfast 1889-90, Glasgow 1894-96). Kept as separate records (R-489 decision); a `club_links` row (same club, regiment side) is the PM's call.
- `kilsyth-hibernians` = Smithstone Hibs by the Wikipedia redirect and the Haugh Park ground only; check against any staged `smithston`/`smithstone` placeholder.
- `loch-rangers` = Lassodie by the article's rename sentence; the article lists no 1894-95 tie.
- `grasshoppers`: the page says last Scottish Cup entry 1890-91, the CSV has 1893-94 and 1894-95 ties (ground Longcroft Park matches).
- `6th-galloway-rv`: the page does not mention the 1897-98 first round the CSV lists.

## 2. Tie dates, `docs/data/scottishcup_1894-95.csv` .. `1897-98.csv`
63 rows got a `date` (1894-95 14, 1895-96 14, 1896-97 15, 1897-98 20; only the date and source cells changed; the source cell says "tie date from the club season page" and cites the page, and the stale "round's first-match date, withheld" note is removed on those rows). Each date comes from a Wikipedia club season page (Celtic, Rangers, Heart of Midlothian, Hibernian, Dundee, Dumbarton) that prints the same two teams and the same score; matched in code (unique row per team pair and score, no existing date overwritten, 0 conflicts with the CSV dates). Where a page prints no year, the year is the season's (January-March = second year); the same day-and-month agreed on a second page for every such row. Finals and the 6 Feb 1897 Third Lanark 5-2 Hearts tie now agree with the staged events (R-489 oddity 2 resolved: 6 February).
Not used: the Rangers 1896-97 page prints 1896 for its Jan-Mar 1897 ties (the page's own year slip, its final is 20 March 1896 against the staged 20 March 1897); its five rows are dated 1897 only because Hibernian/Dundee/Dumbarton/Celtic pages (some with 1897 printed) give the same day-and-month. 1894-95 SF Dundee-Renton: the Dundee page prints 1-1 on 16 Feb, the CSV has 1-2 (played as a friendly, per R-489): left undated.
Remaining undated: 80 played rows 1894-98 (1894-95 25, 1895-96 19, 1896-97 22, 1897-98 14; mostly ties not involving these six clubs). Pages for 1895-96 Kilmarnock, St Mirren, Queen's Park, Third Lanark, St Bernard's and 1896-97 Kilmarnock do not exist (404): ceiling for club season pages.

## Gaps
No source read for 5 placeholders; most cup clubs have no founding fact beyond the article's; no club pages for 1894-98 season of Queen's Park, St Mirren, Kilmarnock, Third Lanark, St Bernard's, Renton, Clyde, Raith.

## Next
1. The ~85 remaining dated gaps from newspaper-based sources (Hearts/Hibernian history sites, Scottish Football Historical Archive if reachable).
2. West End (Glasgow) and Carfin Shamrock reads; the Scottish minor-entrants list for 1894-1900 does not exist, so Wikipedia club articles one by one.
3. `club_links` for the two regimental pairs.

## Fold (R-492, 2026-12-04)
- `incoming/R-492/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
