# R-521: births for Pack B placeholder men 1898-1905, pair decisions

Branch `ws/R-R-521`, 2026-12-04. Sonnet lane.

## Method
- Placeholder men listed by script from staging squads 1898-99 to 1904-05 (1899-1900, 1900-01, 1903-04 hold few Pack B entries): 1,369 men with `born` 1865 (per season: 1898-99 316, 1899-1900 160, 1900-01 206, 1901-02 318, 1902-03 342, 1903-04 251, 1904-05 401). About 640 of them sit in Scottish clubs (Hearts 117, St Bernard's 109, Leith 84, Queen's Park 82, Dundee 77 ...), the rest in English/Welsh league clubs (Ardwick 65, Bolton 43, Port Vale 41, Blackpool 39, Blackburn 37, Newcastle 36, Grimsby 35, Notts County 34, WBA 33, Everton 30 ...).
- Wikidata SPARQL (query.wikidata.org, fetch tool), full statements `p:P54/ps:P54`, per club: exact label `First Last` = the staged name, club label in his statement, statement span (when printed) overlapping 1898-1905, birth P569 with precision, enwiki article cited. Hits keep the staged first name exactly: Jock/Jack, Bob/Robert, Alec/Alex, Dicky/Dick, Billy/Bill-style mismatches were NOT applied (see below).
- Rules used: a statement with no start/end counts only when the age in the staged season is plausible (17-40); year precision (9) writes the year, month precision (10) writes the year; day precision writes the date. Skipped: Wikidata births that conflict with the article title year (John Dick, Archie Gray, William Stewart, Frank Newton, Walter Gadsby, Harry Phillips, Ben Hall), two different Wikidata birth statements for one man (Fred Blackburn, Sam Hardy, George Livingstone), century/error values (Dorrington 1801, Atkinson 1801, Arnott 1850, Pember 1850), ambiguous two-man labels (Jack Parkinson at Liverpool), a cricketer article (William Wilkinson, Sheffield United), no article and month precision (Jack Robertson, Stoke), `c.` births (Fred Thompson).
- Clubs queried: all English/Welsh clubs of the list (Ardwick .. Loughborough, Darwen, Burton Swifts, Tottenham: Darwen/Burton Swifts/Spurs/Loughborough no hit; Port Vale no hit), Hearts (no hit), Celtic (1 hit).

## Result
- `proposed/staging_corrections.json`: 156 men get `born` (old = 1865 by script) plus the placeholder -> unverified confidence rows (160 rows). Men by season in the staged squads: 1898-99 32, 1899-1900 2, 1900-01 2, 1901-02 47, 1902-03 58, 1903-04 1, 1904-05 60 (a man in several seasons counts in each). By club: Grimsby 22, WBA 14, Blackburn 10, Bolton 7, Newcastle/Notts County/Everton/Sheffield United/Lincoln 6, Leicester/Forest/Sunderland/Wolves 5, Derby/Barnsley/Burnley/Gainsborough/Bristol City 4, rest 1-3.
- Not reached: Scottish clubs other than Hearts (0 of 57 names) and Celtic (1 of 22): Rangers, Queen's Park, Dundee, St Bernard's, Leith, Partick, Hibernian, St Mirren, Third Lanark, Kilmarnock, Morton, Port Glasgow, Clyde, Arbroath, Airdrie, Aberdeen, Motherwell, Falkirk, Cowdenbeath and the Vienna/Budapest clubs (about 600 men; Wikidata yield on Hearts was nil). Doncaster Billy Longden (WD 1867, no span) and Gainsborough Matt Moralee (wrong item) not applied.
- Near misses not applied (form of first name differs from Wikidata/article): Alec Downie (Alex, b. 1876-10-08), Jock Peddie (Jack Peddie 1876-03-03), Bob Bonthron (Robert, 1880-07-14), Bobby McRoberts (Bob, 1874-07-12), William Bennett (Billy 1872), James McKie (article James McKee 1871-03-18), Jimmy Blessington (James, 1874-02-28), William Smith (Stockport Smith), Dicky Wombwell (Dick, 1877; see dedupe: he already carries 1877).

## Pair decisions (`proposed/dedupe.json`, mode merge)
- Dicky Wombwell: page https://en.wikipedia.org/wiki/Dick_Wombwell (Richard Wombwell b. 1877 Nottingham; Derby 1899-1902, Bristol City 1902-04, Manchester United 1904-06). Three lfchistory records (Derby 1901-02, Newton Heath 1904-05, Bristol City 1904-05) are merged into `dick-wombwell-1865` (certain); `dick-wombwell-1865-2` (Bristol City list) too. The Bristol City 1904-05 row is certain only because the staged keep side already holds Bristol City 1904-05 from the List of Bristol City players (span 1902-1905), while the article ends Bristol in 1904: the one soft spot.
- Jack Bell (Everton): the article (John Watson Bell, b. 6 Oct 1868 Dumbarton, Scotland; Everton 1892-98 and 1901-02) ties `jack-bell-1869` (staged from the same article with the Wikidata 1869 birth, which the page contradicts) and `jack-bell-everton-1865` (Everton 1901-02 and 1902-03; Wikidata Q3157125 has Everton 1901-1903): both merged into `jack-bell-1868` (born 1868-10-06). The 1902-03 spell is on Wikidata, not on the article's table (1901-02).
- Maurice Parry: `maurice-pryce-parry-1877` merged into `maurice-parry-1865` (born 1877-11-07, page lists Leicester, Loughborough, Liverpool, Partick Thistle 1909-10, Wales caps). The page prints no middle name "Pryce", so that longer name is unconfirmed.
- Also seen, not in the brief: `james-blessington-1865`, `james-blessington-1865-2` (Leicester), `jimmy-blessington-1865` (Preston 1898-99) and `jimmy-blessington-leicester-fosse-1865` look like one man (Wikipedia James_Blessington b. 1874-02-28); `archibald-dunn` at Grimsby and WBA carries one Wikidata item (two ids); `harry-linacre` at Derby and Forest, `andy-gardner` at Newcastle and Grimsby, `william-ross` at Grimsby and Notts County, `billy-langham` and `frank-foxall` at Doncaster and Gainsborough are one man each across two club-suffixed ids (same Wikidata item): dedupe candidates for a later lane.

## Next
1. Scottish clubs 1898-1905 (600 men): Wikidata gives almost nothing; use Wikipedia club season pages / londonhearts player lists for births.
2. A dedupe pass on the cross-club namesakes listed above (one Wikidata item each).
3. Second names for the near-miss list (Downie, Peddie, Bonthron, McRoberts) from the article's full-name line.

## Fold (R-521, 2026-12-04)
- `incoming/R-521/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 149 new, 1 identical, 10 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'george-layton-1865', 'born', '"1865"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'born', '"1874-02-28"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'born', '"1874-11-17"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-crompton-1865', 'born', '"1879-09-26"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-linacre-1865', 'born', '"1880-06-20"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'tommy-davidson-1865', 'born', '"1873-04-30"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-blyth-1865', 'born', '"1869-10-16"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-marshall-1865-2', 'born', '"1872-11-24"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-marshall-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
