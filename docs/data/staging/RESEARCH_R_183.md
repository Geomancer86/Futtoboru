# R-183 research: Scotland, Wales and Ireland 1966-67 to 1969-70 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-183`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division One/Two, League of Ireland and Irish League season pages 1966-70; Scottish Cup and League Cup final pages; 1967 and 1970 European Cup finals, 1966-67 and 1969-70 European Cup, Celtic and Rangers season pages, 1967 Cup Winners' Cup final and the 1966-69 Cup Winners' Cup and Fairs Cup season pages; Cardiff City 1967-68 season page; List of Welsh Cup finals; Irish Cup; FAI Cup; Scotland / Wales / Northern Ireland / Republic of Ireland results pages 1960-79), londonhearts.com `scotland/games/<date>.html` (17 Scotland matches with XIs), welshsoccerarchive.co.uk `international_details.php?id=275..291` (Wales XIs), query.wikidata.org SPARQL (births, 4 batches, each URL under 2000 characters; the club must be in the man's Wikidata club list). Skipped on instruction: every match v England, every 1970 World Cup match and qualifier (Scotland v Austria, Cyprus, West Germany; Wales v Italy, East Germany; Northern Ireland v Turkey, Soviet Union; Republic of Ireland v Denmark, Czechoslovakia, Hungary). Euro 1968 qualifiers inside the British Championship are not World Cup matches and are staged.

## Counts
- `era/events.json` 114: 16 full tables (Scottish Division One and Two, League of Ireland, Irish League, 1966-67 to 1969-70), 8 Scottish Cup and League Cup finals with both XIs, the Celtic 1966-67 European Cup run (four ties plus the Lisbon final with both XIs) and 1969-70 run (four ties plus the Milan final with both XIs), Rangers' 1966-67 Cup Winners' Cup ties and the Nuremberg final with XIs, Cardiff City's 1967-68 run (four ties) and three 1968-69 first-round ties, Waterford v Galatasaray, 22 Fairs Cup events, 21 internationals (17 with at least one XI), 10 Republic of Ireland matches (scores and scorers), 4 Welsh Cup finals, 4 Irish Cup and 4 FAI Cup finals.
- `people.json` 117 new: 101 with a Wikidata birth, 16 placeholders (1865). About 90 men were reused from staging.

## Tables checked in code
All 16 tables: W+D+L = games, 2W+D = points, goals for = goals against, wins = losses, points descending (goal totals: Division One 1034, 1037, 956, 944; Division Two 1383, 1137, 1156, 1136; League of Ireland 459, 410, 469, 554; Irish League 593, 637, 478, 440). The pages print no totals; the totals are the sums. Level-points orders follow the pages.

## Conflicts and flags
- Scottish Cup 1967: Aberdeen's page rows are goalkeeper, four defenders, four midfielders, two forwards; staged in that order.
- Celtic's Lisbon XI and the Milan XI are as the finals pages print them; no page read states where the Lisbon Lions were born, so no birthplace note is made.
- Attendances differ between pages (Scotland v Australia 28 May 1967 34,972 v 34,792; v Australia 31 May 1967 20,000 v 12,500; Scotland v Wales 22 Nov 1967 56,438 v 57,472; Scotland v NI 6 May 1969 7,455 v 7,483; Wales v NI 12 Apr 1967 17,770 v 17,643; Northern Ireland v Scotland 21 Oct 1967 55,000 v 46,300 and Clements 67' v 69'); each event keeps the londonhearts or archive figure and names the other.
- Scotland v Northern Ireland 16 Nov 1966: the page prints half-time 2-1 though the goal times give 1-1 (flagged). Scotland v Canada 13 June 1967: the londonhearts page is garbled (Joe Harper's five goals carry minutes 30', 32', 30'; Willie Morgan appears at 7 and 11); the XI lists ten clean rows.
- Welsh Cup finals: the pages print the two legs without dates and without saying which was first; event dates are season placeholders. Irish Cup and FAI Cup events are season placeholders except the 1969 Irish Cup replay (23 April 1969).
- Celtic League Cup final 1966 attendance 94,532 (final page) v 94,492 (Celtic season page). The 1967 League Cup final prints five Celtic goals with four scorers named.
- Rangers v Real Zaragoza (1967): level 2-2 on aggregate; the pages read do not say how it was decided. Rangers v Glentoran: the tie page prints "Glentoran 0-4 Rangers" for the second leg, the Rangers season page prints Rangers 4-0 at home.
- Fairs Cup events with no leg dates read are month or season placeholders; Dunfermline v Dinamo Zagreb legs (4-2, 0-2) are printed from Dunfermline's side only, order unclear.
- Dunfermline's APOEL tie and the Porto/Cardiff tie are staged as 1968-69 Cup Winners' Cup first-round events.
- Not staged: the 1968-69 Cup Winners' Cup beyond the first round and the Rangers and Aberdeen Cup Winners' Cup 1968-70 runs; Fairs Cup 1968-69 ties other than Morton and Dundalk (the page read was cut off); Kilmarnock/Dundee/Hibernian runs of 1968-69.
- Wikidata: Willie Wallace, Q719869, b. 1940-06-23, has Celtic and Hearts in his club list: the older placeholder `willie-wallace-1865` (R-171, Hearts) is probably the same man (certain enough for a dedupe pass); likewise `willie-hunter-1865-2` v `willie-hunter-1865`. Several shared names resolved to one man by club: Jim Forrest (Aberdeen, b. 1944-09-22), Jimmy Smith (Aberdeen, 1947-01-20), Tommy McLean (Kilmarnock, 1947-06-02), Billy Campbell (Dundee/Linfield, NI, 1944-07-02, `billy-campbell-1944`). The R-111 men `tommy-mclean-1908`, `jimmy-smith-1911`, `jim-forrest-1927`, `billy-campbell-1920` are different men.
- Reused without a club check by unique name and birth year 1905-1952: about 90 men (e.g. `jimmy-wilson-1942`, `tommy-callaghan-1945` for both Celtic and Dunfermline, `sammy-wilson-1931`, `george-mclean-1943` for Rangers and Dundee); a dedupe pass should look at any wrong pair. Existing `barrie-hole-1942` (Wales), `willie-irvine-1943`, `graham-williams-1938`, `alwyn-burton-1865`, `barrie-jones-1865` reused by id.

## Gaps
- Scottish Cup 1967-70 and League Cup finals: scorer minutes mostly missing for the League Cup; referees missing for four League Cup finals.
- Northern Ireland XIs only where londonhearts prints them; Wales v Northern Ireland 25 April 1970 and Wales scorers rest on Wikipedia's Wales page (the archive prints none).
- 16 placeholder men (no Wikidata record by the printed name with a fitting club): Alex Gordon (St Johnstone), Bent Martin (Dunfermline, goalkeeper), Bill McCarry, Billy McKeag (Northern Ireland), Dandy McLean (Dundee), Dave Powell (Wales), Dougie Fraser, Fred Aitken, George Stewart (Dundee; two Dundee men of that name in Wikidata), Gordon Whitelaw, Ian McPhee (St Johnstone), Jim Donaldson, John Arroll, John McGarty, Willie Hunter, Willie O'Kane. Several are well known (Dave Powell, Bent Martin, Dougie Fraser) for a later infobox pass.
- Managers other than Jock Stein are named in event notes only, not staged as men.
- Foreign XIs are in event notes only, not staged as men.

## Next batch ideas
1. Scottish clubs 1966-70 squads from club history pages (Celtic 1967, Rangers 1966-67, Kilmarnock 1964-67, Dundee United 1969-70).
2. 1968-70 Cup Winners' Cup (Rangers 1968-69, Dunfermline) and Fairs Cup 1968-70 ties with dates, from the full pages (offsets beyond 100,000 characters).
3. Fill the 16 placeholder men by Wikipedia infoboxes; Northern Ireland and Republic of Ireland XIs from a results source that prints them.

## Fold (R-183, 2026-12-02)
- `incoming/R-183/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 114 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 117 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
