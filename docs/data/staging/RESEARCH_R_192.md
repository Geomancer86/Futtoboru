# R-192 research: Scotland, Wales and Ireland 1970-71 to 1973-74 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-192`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division One/Two, League of Ireland and Irish League season pages 1970-74; Scottish Cup and League Cup final pages; Rangers and Celtic and Cardiff season pages; European Cup, Cup Winners' Cup, Fairs/UEFA Cup season pages; 1972 Cup Winners' Cup final; 1971 Ibrox disaster; List of Welsh Cup finals; FAI Cup; Irish Cup; Scotland, Wales and Republic of Ireland results pages), londonhearts.com (Scotland match pages with both XIs), welshsoccerarchive.co.uk (Wales matches), and the Wikidata SPARQL endpoint (batches of 8-10 exact names, queries under 400 characters). England matches and English clubs were skipped (R-191).

## Counts
- `era/events.json` 134: 16 full tables (Scottish Division One and Two, League of Ireland, Irish League, 1970-71 to 1973-74, Celtic titles 6-9 of nine in a row), the Ibrox disaster (2 Jan 1971), 4 Scottish Cup finals (the 1971 replay included) and 4 League Cup finals with both XIs where printed (Partick Thistle 4-1 Celtic, 23 Oct 1971), Rangers' 1971-72 Cup Winners' Cup (Rennes, Sporting, Torino, Bayern, final v Dynamo Moscow with both XIs), Celtic's 1970-71 to 1973-74 European Cup ties (14 events incl. both semi-finals), 6 other European ties (Cork Hibs, Linfield, Waterford, Crusaders, Cardiff, Fairs/UEFA Cup rounds), 4 Welsh Cup finals, 4 FAI Cup and 4 Irish Cup finals, 33 Scotland internationals (all but the five v England) with XIs, including the three 1974 World Cup matches and the qualifiers v Czechoslovakia and Denmark, 12 Wales matches (archive: score, attendance, half-time only), 22 Republic of Ireland matches (scores and scorers).
- `people.json` 95 new: 82 with a Wikidata birth (exact name, club list holds a club the pages place him at), 13 placeholders (1865).

## Tables checked in code
All 16 tables: W+D+L = games, 2W+D = points, goals for = goals against, wins = losses, points descending, except as flagged. Goal totals: Division One 889 (flag), 951, 932, 872; Division Two 1159, 1085, 1089, 1133; League of Ireland 535, 590, 551, 534; Irish League 447, 475, 446, 438.

## Conflicts and flags
- 1970-71 Scottish Division One: the page table (confirmed on a second read) has goals for 889 and goals against 881; not corrected.
- League of Ireland 1971-72 (Shelbourne 22, Athlone 21) and 1972-73 (Limerick and Sligo Rovers 20): points differ from 2W+D because results were awarded; as the pages note.
- The brief's "Partick Thistle 4-1 Celtic, 1971 League Cup" is the final of 23 October 1971 (1971-72 season); the 1970-71 final (24 Oct 1970) was Rangers 1-0 Celtic.
- Scottish Cup 1974 final page prints twelve rows per side with a blank name in each; staged as printed.
- Belgium v Scotland 1971 and Netherlands v Scotland 1971: half-time score printed does not match the goal times. Soviet Union v Scotland 1971: the page rows for shirts 10 and 11 are garbled.
- Wales v Finland 13 Oct 1971: the archive says Ninian Park, Wikipedia says Vetch Field.
- Rangers v Sporting 1971 is level 6-6 on aggregate; the pages read do not state how it was decided (away goals inferred, flagged).
- Cardiff v Real Madrid 1971: only the first leg and the aggregate are printed in the part of the page read.
- Fairs/UEFA Cup bracket pages are flattened; only legible ties are staged (1970-71 Fairs R1 (five ties), 1973-74 UEFA R1 (four), Bohemians-Koln 1972, and a note listing the unreadable 1971-72 ties). Aberdeen/Hibs/Dundee later rounds not reached.
- Wikidata: Lou Macari has two birth dates (7 and 4 June 1949); 7 June taken. Danny McGrain has a second Wikidata item (b. 1953, Clyde): not him. Andy Rolland's Wikidata date is 1 January 1943: year only staged.
- Existing placeholders probably the same men as new records (dedupe pass): `john-brownlie-1865`, `alex-miller-1865` and `-2`, `doug-smith-1865`, `willie-wallace-1865` (already paired with `willie-wallace-1940` by R-183). `alfie-conn-1865` is Alfie Conn Snr of Hearts and is NOT the Rangers man (placeholder `alfie-conn-1865-2`). Men reused without a Wikidata check by unique name and plausible birth year (about 90, e.g. Jim Cruickshank, Davie Hay, John Greig, Billy Bremner) are not staged again; a dedupe pass should look at any wrong pair (an existing `john-hansen-1924` is the Danish Juventus player, not Partick's John Hansen).

## Gaps
- Scotland/Wales/Ireland European ties after the first round for Aberdeen, Hibernian, Dundee, Dundee United, Kilmarnock (1970-74) not read (pages exceed the 100,000-character fetch window).
- Wales matches have no XIs, scorers or referees on the archive; Northern Ireland matches v other countries (no results page by the fetched URLs) and Northern Ireland and Republic of Ireland XIs are staged only where Scotland pages print them.
- Welsh Cup, FAI Cup finals have season placeholders (no dates printed); Cardiff 1971-72 Cup Winners' Cup tie not read.
- 13 placeholder men (Dixie Deans, Andy Gray, Ian Scott, Gerry Neef, Gareth Sprake, Harry England, David Roberts, Leslie Cartwright, Dan Hegan, Bill O'Kane, Roy McGrath, Alfie Conn, George Stewart); several are well known (Dixie Deans, Sprake, Mike England is probably 'Harry England') for an infobox pass.
- Foreign XIs are in event notes only, not staged as men.

## Next batch ideas
1. European ties 1970-74 for Aberdeen, Hibernian, Dundee, Dundee United, Kilmarnock, Dunfermline, Ards, Glentoran, Coleraine from the season pages beyond offset 100,000.
2. Northern Ireland and Wales internationals 1970-74 with XIs from a source that prints them (nifootball blog; Wales programmes).
3. Scotland squads 1971-74 from club history pages (Celtic, Rangers, Hibernian, Dundee United).

## Fold (R-192, 2026-12-02)
- `incoming/R-192/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 134 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 95 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
