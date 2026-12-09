# R-77 research: Scotland 1900-01 to 1913-14 (lane, 2026-12-01)

Validated with `python tools/data/staging.py validate --incoming R-77`: 0 errors. Model: Sonnet. Normal fetch tool only, English Wikipedia pages (read through the fetch tool's summarising model, so numbers are as that summary printed them); no bot check or refusal met.
Already staged and not duplicated: champions 1900-01 (Rangers), 1901-02 (Rangers), 1902-03 (Hibernian), 1903-04 (Third Lanark); Scottish Cup finals 1900-04; Division Two champion 1899-1900; the Ibrox 5 Apr 1902 match (press-1902-scotland-v-england-ibrox-void); Aberdeen, Falkirk, Raith, Motherwell, Hamilton, Dundee, Airdrieonians, Cowdenbeath, Dunfermline clubs, grounds Pittodrie, Brockville, Somerset, Celtic Park 1892, Tynecastle, Hampden 1884.

## Counts
- era/events.json 48 (news-only): Division One champions 1905-1914 (10), Division Two champions 1901-1914 (14), League structure and election events (9), Scottish Cup finals 1905-1914 (11, the 1909 drawn final and the Hampden riot as two events, XIs in the notes), ground events (4: Ibrox 1899, Hampden 1903, Firhill 1909, Tannadice 1909).
- clubs 6 (ayr-united, ayr-parkhouse, st-johnstone, dundee-hibernian, albion-rovers, arthurlie), grounds 13, places 6 (no coordinates/census read), text/en and text/es histories for the 6 new clubs plus raith-rovers, motherwell, hamilton-academical, dundee (the 4 that had none).
- proposed/staging_corrections.json 23 rows: club notes (linking clubs to grounds and honours; 17 clubs) and ground notes (5) plus Pittodrie opened 1899.
- No people and no squads: the cup-final XIs are in the event notes only (names as printed, no ids, no births), because squad entries need one man = one id and most XIs repeat men staged under placeholder ids; a squad pass would need the dedupe lane first.

## Division One tables, 1900-01 to 1913-14 (P W D L GF GA Pts; top and bottom as read; 2 points a win)
- 1900-01 (11 clubs, 20 games): Rangers 17-1-2 60-25 35; Celtic 13-3-4 49-28 29; Hibernian 25; ... St Mirren 16; Hearts 14; Partick Thistle 10 (relegated).
- 1901-02 (10, 18): Rangers 13-2-3 43-29 28; Celtic 11-4-3 38-28 26; Hearts 22; ... Queen's Park 14; Dundee 13; Morton 7 (no relegation listed).
- 1902-03 (12, 22): Hibernian 16-5-1 48-18 37; Dundee 31 (31-12); Rangers 29 (56 goals); ... Queen's Park 15; Port Glasgow 11; Morton 9. Top scorer David Reid (Hibernian) 14.
- 1903-04 (14, 26): Third Lanark 20-3-3 61-26 43; Hearts 39; Celtic 38; Rangers 38; Dundee 28; St Mirren 27, Partick 27; Queen's Park 21; Port Glasgow 20; Hibernian 19; Morton 18, Airdrie 18; Motherwell 15; Kilmarnock 13. (The page prints Celtic third and Rangers fourth with equal points, 68-27 v 80-33.)
- 1904-05 (14, 26): Celtic 18-5-3 68-31 41 and Rangers 19-3-4 83-28 41 level, Celtic won the play-off 2-1 (6 May 1905, Hampden, 30,000, referee Kirkham); Third Lanark 35; Airdrie 27; Hibernian 26; Partick 26; Hearts 25; Dundee 25; Kilmarnock 23; St Mirren 22; Port Glasgow 21; Queen's Park 20; Morton 18; Motherwell 14.
- 1905-06 (16, 30): Celtic 24-1-5 76-19 49; Hearts 43; Airdrie 38; ... Port Glasgow 20 (14th), Kilmarnock 20, Queen's Park 14.
- 1906-07 (18, 34): Celtic 23-9-2 80-30 55; Dundee 48; Rangers 45; ... Port Glasgow 21, Kilmarnock 21, Hamilton 21.
- 1907-08 (18, 34): Celtic 24-7-3 86-27 55; Falkirk 51 (103 goals); Rangers 50; ... Queen's Park 22, Clyde 18, Port Glasgow 17.
- 1908-09 (18, 34): Celtic 23-5-6 71-24 51; Dundee 50; Clyde 48; ... Hamilton 24, Morton 23, Partick Thistle 8.
- 1909-10 (18, 34): Celtic 24-6-4 63-22 54; Falkirk 52; Rangers 46; ... Partick 26, Morton 25, Port Glasgow 11 (relegated).
- 1910-11 (18, 34): Rangers 23-6-5 90-34 52; Aberdeen 48; Falkirk 44; ... Hamilton 21, Motherwell 20, Queen's Park 14.
- 1911-12 (18, 34): Rangers 24-3-7 86-34 51; Celtic 45; Clyde 42; ... Kilmarnock 26, Queen's Park 25, St Mirren 24.
- 1912-13 (18, 34): Rangers 24-5-5 76-41 53; Celtic 49; Hearts 41 = Airdrie 41; ... Raith 26, Partick 24, Queen's Park 13.
- 1913-14 (20, 38): Celtic 30-5-3 81-14 65; Rangers 59; Hearts 54; ... Hamilton 28, Dumbarton 27, St Mirren 22.
Only the champions, runners-up, third and the bottom three were read for most seasons; the middle of each table is not staged (the 1900-01 and 1903-04 tables are not complete in the 1900-01 row). Titles per the pages: Celtic 5th (1905), 6th (1906), 7th (1907).

## Division Two champions (P W D L GF GA Pts)
1900-01 St Bernard's 18-11-4-3 42-26 26 (10 clubs); 1901-02 Port Glasgow Athletic 14-4-4 75-31 32 (12); 1902-03 Airdrieonians 15-5-2 43-19 35; 1903-04 Hamilton Academical 16-5-1 56-19 37; 1904-05 Clyde 13-6-3 38-22 32; 1905-06 Leith Athletic 15-4-3 46-22 34; 1906-07 St Bernard's 14-4-4 41-24 32; 1907-08 Raith Rovers 14-2-6 37-23 30; 1908-09 Abercorn 13-5-4 39-17 31; 1909-10 Leith 13-7-2 44-19 33 = Raith 14-5-3 36-21 33 (joint); 1910-11 Dumbarton 15-1-6 52-30 31; 1911-12 Ayr United 16-3-3 54-24 35; 1912-13 Ayr United 13-8-5 45-19 34 (14 clubs, 26 games); 1913-14 Cowdenbeath 13-5-4 34-17 31 (12 clubs).

## Gaps, conflicts and unsure items
- Title-clinching dates, AGM dates and vote counts are not on any page read: champion events use 1 April (month) as in R-59/R-64; the 1904-05 play-off date (6 May) and the 1909 cup dates are exact.
- The 1911-12, 1912-13 and 1913-14 Division Two tables are surprising together (Ayr United champions twice running with a 14-club table in the middle year, then 12 clubs again); read through a summary tool; check against a second table.
- Scottish League election votes: 1903 (Ayr Parkhouse, Albion Rovers), 1904 (Aberdeen), 1910 (Dundee Hibernian), 1911 (St Johnstone) are stated without day, ballot or votes. Aberdeen merger date: 14 April 1903 (staged R-66) v 18 April (Pittodrie page). St Johnstone: the Division Two 1910-11 extract shows Port Glasgow 8= on 19 points, the club page says "next to bottom": left as a conflict in the events.
- 1910 final: the page's intro says the second replay was 2-0, its match table 2-1 (table used). 1905 final scorers: Hughie Wilson's two goals are by the goal icons only. 1913 final: the page does not label the two XIs; the first was assigned to Falkirk because it contains both scorers (Raith's XI may be mis-assigned).
- Grounds not reached: Celtic Park 1892 and Tynecastle and Brockville need no new records here; Cappielow, Station Park, Shawfield, Broomfield capacities, Cathkin Park (third Lanark's, `cathkin-park-old` exists), Ochilview, Recreation Grounds (Perth), Carolina Port (Dundee), Cliftonhill (1919, after the span).
- Scottish Cup finals 1905-1914: referees missing for 1910 (all three games), 1913 and 1914. Cup semi-finals not read.
- No people were staged: XIs are plain text in the events; no births. Hearts/Celtic/Rangers rosters and second-tier clubs (Leith, St Bernard's, Abercorn) have no squads for 1904-14 (R-59 covered Hearts to 1903-04).

## Next batch ideas
1. Scotland 1904-14 squads: londonhearts.com season indexes for 1904-05 to 1913-14 (the R-59 method) with the cup-final XIs here reused for ids; then dedupe.
2. Scottish Cup 1905-14 semi-finals and earlier rounds, Glasgow Cup and Charity Cup finals, the Qualifying Cup finals (Albion Rovers 1914 v Dundee Hibernian, Tynecastle).
3. Scottish internationals 1906-1914 (Home Championship, same method as R-67) and the missing grounds listed above.

## Fold (R-77, 2026-12-01)
- `incoming/R-77/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
