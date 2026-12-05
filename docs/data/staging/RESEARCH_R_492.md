# R-492 Scottish Cup club records for the 31 slugs + Fairfield (Govan); 1894-98 tie dates

Branch `ws/R-R-492`. Sources: English Wikipedia club articles, the "List of minor Scottish Cup entrants (1873-1894)" page and the club season pages, all through the fetch tool (a small model summarises each page, so every fact is `unverified`).

## Clubs (`clubs.json`, 31 records for the 31 slugs + `fairfield`, 32 CSV slugs)
- Article read and linked by name + ground/town: barholm-rovers (1884), black-watch (1876, regiment), bridge-of-weir (1887), cathcart-volunteers (list: 1893), dumfries-hibernians (1897), dunach (list: 1889), duncrub-park (1885), fairfield (Govan, 1884-94), fraserburgh-wanderers (list: 1890), gaelic (1894, Coatdyke), gordon-highlanders (1884), kelso (1889), kilwinning-eglinton (1893), paisley-academicals (Paisley Academical, 1890), paisley-celtic (1890), argyll-and-sutherland-highlanders (redirect to 93rd Highland Regiment F.C., link by redirect only), carfin (the merged side of Carfin Shamrock + Hibernians).
- Dated ids (a later club holds the name): `cartvale-1892` (the 1892 Busby Victoria club; the 1878 club wound up by 1890), `uphall-1892` (the 1907-09 Uphall exists). Slugs `cartvale` and `uphall` repointed in `scottishcup_1893-94/1894-95/1897-98.csv` (10 id cells, only home_id/away_id changed).
- Not the club the Wikipedia title suggests, so kept as placeholders: `garlieston` (article is a 1926 club), `rob-roy` (article is a Callander club, the cup ground is Perth), `hawthorn` (not the Melbourne club; list entry 1888-96 not proved the same), `kilsyth-hibernians` (title returned Smithstone Hibs, not stated same), `loch-rangers` (Lassodie renamed Loch Rangers Aug 1894 per the Lassodie page; staged `lassodie` stays separate).
- Pure placeholders (no article): 4th-vb-scottish-rifles, 6th-galloway-rv, blantyre, grasshoppers, newton-thistle, thistle-lochmaben, west-end.
- `fairfield`: the Govan club withdrew from the cup 1891-92 to 1893-94, so the 1892-93 and 1893-94 rows are walkovers; the English `fairfield-droylsden` is a different club (R-489 note 10; the 1892-93 file already points away from it).

## Dates (`scottishcup_1894-95` to `1897-98`)
64 empty date cells filled from the season pages of Celtic, Rangers, Heart of Midlothian, Hibernian, Dundee and Dumbarton (1894-95 16, 1895-96 14, 1896-97 16, 1897-98 18). Rule: a cell is filled only where the page's round, teams and score equal the CSV row; each filled source cell gets ` date:<season page>` and the stale "round first-match date withheld" note is dropped on those rows. Years are not printed on some pages (Dundee, Hibernian): January-March of the season = the second year. Where two pages list the tie they agree (Celtic/Hibernian R2 and replay 1894, Celtic/Dundee QF 1895, Rangers/Hibernian QF 1896 and R2 1897, Rangers/Dundee QF 1897, Dundee/Hearts and Hibernian/Third Lanark QF 5 Feb 1898). Others rest on one club page.
- 1896-97 R2 Third Lanark 5-2 Hearts: 6 Feb 1897 (Hearts page = the staged event), resolving R-489 oddity 2.
- 1896-97 R2 Dundee-King's Park: the page prints only the 5-0 game (30 Jan); the CSV's 4-2 first game is not on the page, so only the replay row is dated.
- 1894-95 SF Dundee 1-2 Renton NOT filled: the Dundee page prints 1-1 (16 Feb); score disagrees. Its replay (23 Feb) and second replay (9 Mar) are filled.
- The Rangers 1896-97 page prints "1896" for every date (typo against its own final line 20 March 1897); the day/month fit the CSV, year taken from the season.
- Not reached (no page read): Kilmarnock, St Bernard's, Third Lanark, Renton, Queen's Park, St Mirren, Raith, Morton, Abercorn pages; rows only involving those clubs remain undated.

## Fold (R-492, 2026-12-04)
- `incoming/R-492/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
