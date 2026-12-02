# R-114 research: Scotland 1925-26 to 1929-30 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-114`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (Scottish Division One and Two season pages 1925-26 to 1929-30, Scottish Cup final pages 1926-30, British Home Championship pages 1925-26 to 1929-30, Wembley Wizards, Jimmy McGrory, Alan Morton, Alex James, Rangers and Celtic 1927-28 season pages) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool; per club label, players with that club in P54, born 1880-1912). No curl. One 404 (londonhearts.com/scotland/1920s.html, not retried). Wikidata timed out twice on whole-database name scans; per-club queries worked. Nothing copied from another season.

## Counts
- era/events.json 31: 5 Division One champion events (Celtic 1926; Rangers 1927, 1928, 1929, 1930) and 5 Division Two (Dunfermline 1926, Bo'ness 1927, Ayr United 1928, Dundee United 1929, Leith Athletic 1930), each with the full table in the note (all rows checked: W+D+L = games, 2W+D = points; goal-total flags below); 6 Scottish Cup events (finals 1926, 1927, 1928, 1929, 1930 and the 1930 replay, both XIs, semi-finals, routes where printed); the Wembley Wizards (both XIs with clubs, scorers, selection row); 14 other Scotland Home Championship matches 1925-30 (scorers, venues, crowds, referees).
- people.json 79 new: 46 with a Wikidata birth (Jimmy McGrory, Alan Morton, Alex James among them; 6 are 1 January year-only), 33 placeholders (1865). Reused staged: Gallacher, Alex Jackson, Nelson, McMullan, Hufton, Goodall, Herbert Jones, Healless, Hulme, Kelly, Dean, Billy Smith (`billy-smith-1865-2`), Tom Wilson (`tom-wilson-1865-2`), Willie McStay (`william-mcstay-1865`, same birth), Andy Cunningham, Jock Gilfillan.
- seasons squads 10, XI only (not full squads): 1925-26 St Mirren + Celtic, 1926-27 Celtic + East Fife, 1927-28 Rangers + Celtic, 1928-29 Kilmarnock + Rangers, 1929-30 Rangers (12 men, final + replay) + Partick Thistle. No `ground` (the clubs' ground ids are not staged on the club record).
- text/en/history.json 3 person bios (McGrory, Morton, James); proposed/staging_corrections.json 2 (not applied).
- No new clubs, grounds or places: all clubs already staged.

## Flags and conflicts
- Tables: 1925-26 Division One goals for 1,338 vs against 1,337 (one figure off); 1928-29 Division One 1,421 vs 1,411 (page marks citation needed). Division Two 1926-27, 1927-28, 1929-30 marked citation needed. Division Two 1928-29: 19 rows (Bathgate expunged, Arthurlie resigned on 32 games, four clubs on 35). Division Two 1929-30: Leith and East Fife both 57; tie-break by my goal-average arithmetic, not printed.
- Wizards: Jackson's third goal 85' (Wembley Wizards page) vs 86' (Championship page); James 74' vs 67'. Kick-off "12:30" is as listed on the page (odd). Scotland XI "FB" positions: the page lists Nelson and Law as full-backs only, so no left/right.
- 1927 final: the Wikipedia page's team headings match the scorers (Robertson own goal), no swap; same for 1928, 1929. 1930 replay changes are from the page text (McDonald, Morton in; Buchanan, Nicholson out).
- Andy Cunningham: staged birth 1891-01-31 (R-88) vs Wikidata 1890-01-30: correction proposed, not applied. Jimmy Nelson staged england, plays in Scotland's XI: correction proposed.
- Wikidata matches that rest on exact name + club only, no second check: Jock Aitken = "John Aitken" Q175030 (Kilmarnock/St Mirren list), Whitey McDonald, Tully Craig, Tom Morrison (St Mirren list; Wikidata's St. Mirren query also returned other clubs' men, only exact XI names used), George Paterson (East Fife list, year only), Joe Nibloe, Hugh Morton. Wikidata labels that differ: Paddy Connolly = "Patrick Connolly", Tom/Bob Hamilton = "Thomas/Robert Hamilton" (year-only births 1906, 1907), Jock Buchanan = "John Buchanan", Davie Meiklejohn = "David Meiklejohn", Jimmy Dunn = "James Dunn". Not matched (placeholders): Jimmy Brown (East Fife; a Wikidata "James Brown" b. 1907 was not taken), Willie Nicholson, Eddie McLeod (only "Archie McLeod" in Partick's list).
- Nationality of all Scottish club men is Scotland by club, not printed on the final pages (Celtic's Irish-born men, if any, are not checked).
- Rangers 1927-28 and Celtic 1927-28 Wikipedia season pages name no squad (managers Struth and Maley only): so no Rangers/Celtic season squads beyond the XIs.

## Unsure id pairs
- `jimmy-mcgrory-1904` (new) vs staged `bob-mcgrory-1891` (different man). `davie-meiklejohn-1900` new. `john-thomson-1909` (Celtic goalkeeper) vs staged `david-thomson-1865`/`ernest-thomson-1865`: different men. `jimmy-dunn-1900` (Hibernian, Wizards): no other Jimmy Dunn checked. `james-marshall-1908` (Rangers) vs `harry-marshall-1865` (older). `john-torbet-1903`, `john-jackson-1906` (Partick goalkeeper) vs staged `alex-jackson-1905` (Huddersfield).

## Gaps
- Scotland XIs for the other 14 Championship matches 1925-30: none of the five Championship pages, the Wikipedia results list or londonhearts.com (404) gave them; only scorers and the 1925-26 winning-squad table (names and caps, in the 1926-04-17 event).
- Referees and managers of all five Scottish Cup finals, goal minutes of the finals; semi-final venues for 1927 and 1929 (partly); the Cup earlier rounds.
- Division Three 1926-27 onwards (abandoned 1926: see R-105), Scottish top scorers, title-clinching dates; Rangers' and Celtic's season squads (pages hold no squad); Celtic 1925-26 title clinch, Rangers' unbeaten spells. Alan Morton's profession as engineer (bio) is from his page only.

## Next batch ideas
1. Scotland internationals 1925-30 with XIs from another source (englandfootballonline or a Scottish national team archive; Wikipedia results lists have none), plus Scotland v Wales/Ireland 1930-33.
2. Scottish club squads 1925-30: Rangers, Celtic, Motherwell, Airdrie, Hearts from club history pages other than Wikipedia, and the people missing a birth (33 placeholders listed in people.json notes).
3. Scottish Cup finals 1931-35 (Celtic 1931 replay, Rangers 1932, 1934, 1935) and League 1930-35 tables.

## Fold (R-114, 2026-12-02)
- `incoming/R-114/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
