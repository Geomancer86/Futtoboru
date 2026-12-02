# R-125 research: Ireland 1930-40, Scotland 1935-39 and the Irish Cup finals check (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-125`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (Irish Cup list page and the 19 Irish Cup season pages 1921-22 to 1939-40; League of Ireland and Irish League season pages 1930-31 to 1939-40; FAI Cup season pages 1930-31 to 1936-37 and the FAI Cup list page; Scottish Division One and Two season pages 1935-36 to 1938-39; Scottish Cup final pages 1936-39; British Home Championship pages 1935-36 to 1938-39; Northern Ireland results 1930-1959; Irish Free State results; Ireland (FAI) results; Empire Exhibition Trophy; Hampden Park) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool; football-player occupation, birth 1890-1925, filtered on the club's English label and the surname, club list shown). No curl. 404s: FAI Cup season pages 1937-38, 1938-39, 1939-40; "1937 Scotland v England football match"; "Republic of Ireland national football team results (1924-1939)"; "1938-39 in Irish football". The fetch tool restates tables in its own layout, so every table was checked in code (below).

## 1. Irish Cup finals 1921-30 re-read (proposed/staging_corrections.json, 9 rows, field `notes`)
All nine season pages exist and were read one by one. Differences from the R-117 events (which came from the summarised list page):
- 1921-22: **score 2-1** (season page intro and match box), not 2-0; scorers Savage, McCracken (Linfield), Boyd (Glenavon); referee Sam Thompson. The list page still reads 2-0 as summarised: the two Wikipedia pages disagree; the season page is followed.
- 1925-26: venue Solitude (the list page left it blank); Curran's three goals, Andrews, Cooke; referee W. Cowan.
- 1927-28: replay venue Windsor Park now confirmed on the season page; scorers Kimlin 41', Crooks 84', Aiken 30' (pen) in the replay.
- 1928-29 and 1929-30: scorers and referees added (Bambrick four goals in 1930).
- 1922-23, 1923-24, 1924-25, 1926-27: scores, venues, dates and crowds as staged; scorers and referees added.
No crowd or date conflict in the nine, apart from the list-page attendances where the season pages differ for the new finals (1931: 20,000 vs 20,211; 1933: 33,000 vs 27,000).

## 2. Counts (era/events.json 105, people.json 71, squads 9 entries in 4 seasons)
- **28 table events with full tables**: League of Ireland 1930-31 to 1939-40 (10), Irish League 1930-31 to 1939-40 (10), Scottish Division One 1935-36 to 1938-39 (4; Celtic 1936 and 1938, Rangers 1937 and 1939), Division Two 1935-36 to 1938-39 (4; Falkirk, Ayr United, Raith Rovers, Cowdenbeath). All 28 tables balance in code: W+D+L = games, 2W+D = points, goals for = goals against (totals match the pages' own "goals scored" figures where printed). The 1937-38 Irish League title was settled by a test match with Derry City (2-2, 16 Feb 1938, then 3-1 on 25 Apr 1938).
- **10 Irish Cup finals 1930-31 to 1939-40** (scorers, referees, crowds, replays; no XIs exist on the pages) and **10 FAI Cup finals 1930-31 to 1939-40** with semi-finals for 1931-37. FAI Cup 1938, 1939 and 1940 come from the list page only (no season pages exist): scores, venues and crowds, dated month-level (30 April) because no date was read.
- **Scottish Cup finals**: 1936 (Rangers-Third Lanark), 1937 (Celtic-Aberdeen, 147,365), 1938 final + replay (East Fife, a Second Division club, 1-1 and 4-2 aet v Kilmarnock), 1939 (Clyde-Motherwell), each with both XIs.
- **1937 Hampden record**: Scotland 3-1 England, 17 April 1937. Hampden Park page says 149,415 in its lead and history, 149,547 in its infobox and on the 1936-37 Home Championship page; staged 149,415 with the disagreement named. **Empire Exhibition Trophy**: final Celtic 1-0 Everton aet (Crum 95'), Ibrox, 10 June 1938, 82,000, both XIs (the page's team headings are ambiguous, names settle it), the whole bracket in the notes.
- **Internationals**: 24 Home Championship matches 1930-39 involving Northern Ireland or Scotland not yet staged (10 already staged by R-117/R-121 skipped by date; the 17 April 1937 match is the Hampden record event) and 26 Irish Free State/Ireland (FAI) matches 1931-39 incl. the 1934 and 1938 World Cup qualifiers (Moore's four v Belgium 25 Feb 1934) and the unofficial Rhineland XI game. No XIs on the pages read (Wikipedia prints none for these); Scotland v Wales/England 1935-39 events are among the 24.
- **People 71**: 30 with a Wikidata birth (exact name + club, all `unverified`; year-only: Crum, Weir), 41 placeholders (1865): the XI men with no Wikidata match. Reused staged ids: Dawson, Gray, Meiklejohn, Simpson, G. Brown, Venters, J. Smith, McPhail, Bob Hamilton, Kennaway, Hogg, Geatons, McGrory, Wales, Ellis, T. McKenzie, J. Blair, Telfer, Stevenson. Squads (XI only): Rangers and Third Lanark 1935-36, Celtic and Aberdeen 1936-37, East Fife, Kilmarnock and Celtic (Empire Trophy) 1937-38, Clyde and Motherwell 1938-39.

## 3. Conflicts and flags
- Irish Cup 1921-22 score (above). 1930-31 crowd 20,000 vs 20,211; 1932-33 crowd 33,000 vs 27,000 (season page vs list page).
- Home Championship conflicts between the season pages and the Northern Ireland results page, noted in the event notes: 1935 Tilson 66', 69' vs 65', 68'; 29,800 vs 30,000 (Scotland v Ireland, 13 Nov 1935). England v Ireland 18 Nov 1936 (Worrall 75' vs 80', crowd) and 16 Nov 1938 (Lawton/Hall minutes, referee Mortimer vs Craigmyle) are in events staged by R-121 and were not re-written.
- Name variants taken from Wikidata with a flag: Davie Russell (label "Dave Russell"), Johnny Lang (label "John Lang"). Not taken (different first name, club mismatch or no club): William Cheyne (no club), Jim Turnbull ("Jay Turnbull" b. 1911), Bobby Howe ("Robert Howe" b. 1903), Pat Gallacher (Millwall only), Andy Herd ("Sandy Herd"), Benny Thomson ("Bertie Thomson"), Jock Brown, Alex Venters (the Wikidata man is Third Lanark/Raith, not Rangers). The Wikidata Eddie Falloon is one man in the Aberdeen 1937 and Clyde 1939 XIs (staged once, country `ireland` from his Ireland caps).
- The 1938-39 Division Two St Bernard's row prints 39 goals for and against; it keeps the table balanced. 1936-37 Division Two and 1935-36 Division Two have no expunged clubs.
- Ireland nationality: `ireland` for the Free State/Eire and Northern Ireland alike, the note in each event says which; Northern Ireland event ids use `northern-ireland` where the Championship pages say "Ireland".

## 4. Gaps
- XIs of every Irish Cup, FAI Cup and international match (no page prints them); Irish club squads (no page names a squad in the pages read); Irish top-scorer lists beyond the League seasons' infobox lines; Scottish Division One top scorers; Scottish Cup referees (1937, 1938, 1939 not named); dates of the 1938, 1939 and 1940 FAI Cup finals.
- Scotland internationals outside the Home Championship 1935-39 (Austria 1937, Czechoslovakia, Hungary, Netherlands 1938) not read; Home Championship line-ups not on the pages.
- Birth dates for the 41 placeholders.

## 5. Next batch ideas
1. Home Championship and Free State/Ireland XIs 1930-39 (englandfootballonline-style sources are off limits where they bot-check; try Wikipedia player pages' caps tables, the Scottish FA museum pages, FAI/IFA record pages) plus Scotland non-Home internationals 1935-39.
2. Irish club squads 1930-40: Wikipedia Shamrock Rovers, Bohemians, St James's Gate, Belfast Celtic, Linfield, Derry City season pages; coordinates and capacities of Dalymount Park, Windsor Park, The Oval, Solitude, Celtic Park (Belfast) from pages read.
3. Scotland 1939-40 (abandoned season), Scottish Cup 1939-40 not played, wartime Southern/Regional Leagues.

## Fold (R-125, 2026-12-02)
- `incoming/R-125/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 104 new, 0 identical, 1 differing, 0 squads unioned
- `people.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935-36/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - era/events.json: `press-1939-0415-scotland-v-england` differs from the top-level record (top-level kept, sources/notes merged)
