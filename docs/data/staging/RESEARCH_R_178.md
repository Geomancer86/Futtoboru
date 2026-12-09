# R-178 research: Scotland, Wales and Ireland 1962-63 to 1965-66 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-178`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division One/Two season pages 1962-66, Scottish Cup and League Cup final pages, Jock Stein, George Best, League of Ireland and Irish League season pages, Welsh Cup season pages and list of finals, Irish Cup, FAI Cup, Scotland / Wales / Northern Ireland / Republic of Ireland results pages 1960-79), londonhearts.com `scotland/games/<date>.html` (18 Scotland matches with both XIs), welshsoccerarchive.co.uk `international_details.php?id=249..272` (Wales XIs), query.wikidata.org SPARQL (births, 5 label batches plus 2 alias batches, each URL under 2000 characters; the club must be in the man's Wikidata club list). Skipped on instruction: every match v England, every World Cup qualifier (1966 qualifiers: Scotland v Finland, Poland, Italy; Wales v Denmark, Greece, USSR; Northern Ireland v Switzerland, Netherlands, Albania; Republic of Ireland v Spain) and every European club tie. Euro 1964 qualifiers (Wales v Hungary, Northern Ireland v Poland and Spain, Republic of Ireland v Iceland, Austria, Spain) are not World Cup matches and are staged.

## Counts
- `era/events.json` 87: 8 Scottish tables (Division One and Two, FULL tables checked in code), 8 Irish tables (League of Ireland and Irish League), 6 Scottish Cup final matches (1963 and 1966 with replays) and 4 League Cup finals with both XIs, Stein's appointment at Celtic (9 March 1965), 4 Welsh Cup finals, 4 Irish Cup finals, 4 FAI Cup finals, 18 Scotland internationals (XIs of both sides where londonhearts prints them; eight of them are also Wales or Northern Ireland matches), 10 further Wales matches (Wales XI from the archive; scorers from Wikipedia's Wales page for most), 7 Northern Ireland and 13 Republic of Ireland matches (scores, scorers, attendances; no XI printed by any page read).
- `people.json` 102 new: 85 with a Wikidata birth, 17 placeholders (1865). About 100 men were reused from staging. Opposition XIs of foreign sides are in the event notes only, not staged as men.
- No squads: the XIs are in the event notes (the R-171 convention of final-only squads was not repeated).

## Tables checked in code
All 16 tables: W+D+L = games, 2W+D = points, goals for = goals against, wins = losses, points descending, goal totals match the printed totals (433, 467, 527, 553, 564 where the page prints one). One exception, flagged in its event: Scottish Division Two 1965-66 (page goals-for column sums to 1264, goals-against to 1267; every row's printed goal difference matches its own GF/GA, so the page has a 3-goal slip somewhere that no row shows). The page tags the Division Two tables as needing a citation. Level-points orders: 1964-65 Division One Kilmarnock over Hearts on goal average (1.879 v 1.837; prose says 1.878 and 1.836), the page notes Hearts would have won on goal difference; 1963-64 order follows goal ratio; the Irish tables follow goal difference, no rule printed.

## Conflicts and flags
- Welsh Cup finals: the pages print legs and a replay without saying which is which and print season labels only (no dates); event dates are season placeholders. 1964-65: Cardiff 5-1 Wrexham, Wrexham 1-0 Cardiff, replay Cardiff 3-0 at Shrewsbury as printed.
- Wales v Scotland 3 Oct 1964: referee Howley (londonhearts) v Dagnall (archive); Ronnie Rees at Coventry (archive) or West Bromwich Albion (londonhearts). Wales v Scotland 24 Nov 1965 attendance 49,889 v 49,888. Archive Wales XI for 20 Nov 1963 uses short names; londonhearts the full given names.
- Scotland v Austria 8 May 1963: two Austrians sent off and the match abandoned after 79 minutes (londonhearts). Republic of Ireland v Scotland 9 June 1963: half-time 0-1 printed with only an Ireland goal (flagged). Norway v Scotland 4 June 1963: Frank McLintock marked captain and also listed as the substitute for Mackay (ambiguous).
- Wikipedia's Scotland results page lists the 25 June 1966 Brazil match at Hampden; londonhearts agrees (Servilio's goal at 15', Stevie Chalmers at 1').
- Wikidata double births: Alex Stuart (1940-08-08 / 1941-01-01, first staged), Pat Jennings (1945-06-12 / 1945-07-12, first staged). Hugh Robertson, Willie Callaghan: several same-name men with a Dundee / Dunfermline club, the plausible one staged. Alex Stuart's list holds Dundee United as well as Dundee.
- Matched with care: Graham Williams (West Bromwich Albion 1938), Hugh Brown (Kilmarnock 1940), Willie Bingham = Billy Bingham (Wikidata, b. 1931-08-05, Everton and Port Vale), Davie Holt = David Holt, Barry Hole = Barrie Hole, Billy Irvine = Willie Irvine, Bob Irvine = Bobby Irvine. Existing 1865 placeholders reused only when R-171 printed the same club (Jim Richmond, Matt Watson, Willie Wallace); Jim Reilly (printed Third Lanark in R-171, Morton here), Alex Brown, David Smith, John Sinclair got new suffixed ids. Reuse of existing men was by unique name with a birth year 1912-1950 (not checked club by club): a dedupe pass should look at any wrong pair.
- George Best: the Wikipedia article says his debut was the 3-2 win over Wales at Swansea on 15 April 1964 (noted in that event); his later caps are only the ones in the XIs printed here (25 Nov 1964, 2 Oct 1965; his Wikidata birth 1946-05-22).
- Stein: the page's infobox gives 9 March 1965; Hibernian announced on 31 January 1965 that he would leave at the season's end. Only the first 100,000 characters of the Stein article were read.

## Gaps
- Northern Ireland XIs only where londonhearts prints them (five Scotland matches); Republic of Ireland XI only v Scotland 9 June 1963. NI and Ireland matches elsewhere are scores and scorers.
- Welsh, Irish and FAI Cup scorers and XIs; Scotland B and Scottish League XI matches; the Wales v Hungary and Wales v NI scorers rest on Wikipedia's Wales page (the archive prints none).
- 17 placeholder men (no Wikidata record by the printed name and club): Alex Brown (Morton), Alwyn Burton, Ambrose Fogarty, Barrie Jones (Wales), Bobby Adamson, Bobby Campbell (Morton), Brian McIlroy, David Smith (Aberdeen), Jim Kiernan, Jim MacLean, Jim Reilly, Jim Thomson, Jimmy Magill, John Sinclair (Leicester City), Mick McEvoy, Mike Johnson, Pat Turner. Several are well known (Barrie Jones, Jimmy Magill, Brian McIlroy, Mick McEvoy, Pat Turner) for a later Wikipedia-infobox pass.
- League of Ireland 1962-63 to 1965-66 and Irish League cup results other than finals; Division One match scorers.

## Next batch ideas
1. Scottish clubs 1962-66: squads from club history pages (Rangers 1963-64 treble, Kilmarnock 1964-65, Celtic 1965-66 under Stein, Dundee 1963-64).
2. Northern Ireland / Republic of Ireland XIs 1962-66 from a results source that prints them; Wales scorers.
3. Fill the 17 placeholder men by Wikipedia infoboxes.

## Fold (R-178, 2026-12-02)
- `incoming/R-178/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 87 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 102 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
