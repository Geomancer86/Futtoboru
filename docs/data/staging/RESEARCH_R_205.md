# R-205 research: Scotland, Wales and Ireland 1978-79 to 1981-82 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-205`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Premier/First/Second Division, League of Ireland, Irish League season pages; Scottish Cup and League Cup final and season pages; List of Welsh Cup finals; FAI Cup; Irish Cup season pages; European Cup, Cup Winners' Cup and UEFA Cup season pages; "1978-79 to 1981-82 in Scottish football"; Wales, Northern Ireland and Republic of Ireland results pages; 1979-80 British Home Championship), londonhearts.com (Scotland match pages with both XIs, 22 matches), and the Wikidata SPARQL endpoint (batches of 5-10 exact names, queries under 350 characters, club lists read in the same query). Pages were read through the fetch tool's summary; where a summary was ambiguous the note says so. England matches, English clubs' European ties, 1982 World Cup matches and qualifiers were skipped, as briefed. The wikipedia pages for Wales XIs (welshsoccerarchive) were not fetched: Wales matches carry XIs only when the Scotland page prints them.

## Counts
- `era/events.json` 155: 20 full tables checked in code (Premier Division x4, First Division x4, Second Division x4, League of Ireland x4, Irish League x4), 12 Scottish Cup and League Cup final matches with XIs (Cup 1979 final + two replays, 1980 with the riot, 1981 + replay, 1982; League Cup 1979, 1979-80 + replay, 1980-81, 1981-82), 4 Welsh Cup, 4 FAI Cup and 4 Irish Cup finals, 55 European ties of Scottish, Welsh and Irish clubs, 56 internationals (22 Scotland matches with both XIs from londonhearts, among them four Wales and four Northern Ireland matches; Wales, Northern Ireland and Republic of Ireland matches with score, attendance and scorers where printed).
- `people.json` 82 new: 78 with a Wikidata birth (exact name, his club list holds a club the pages place him at), 2 placeholders (1865: John O'Neill of Leicester City, Tommy Sloan of Manchester United). About 90 men were reused by unique name and plausible birth year; Gordon Smith (Rangers) reuses `gordon-smith-1954-2`, Jackie McNamara (Hibernian) `jackie-mcnamara-1865`, Willie Davies (Wrexham) `willie-davies-1865`.

## Tables checked in code
All 20 tables: W+D+L = games, 2W+D = points, wins = losses, points descending, unless flagged. Flags (not corrected, each re-fetched where noted): First Division 1980-81 wins 201 v losses 202 and goals 694 v 696 (re-fetched, same); First Division 1979-80 goals 776 v 781; League of Ireland 1978-79 points of five clubs adjusted after head-to-head matches (the page's footnote; 2W+D differs for Drogheda United, Limerick, Finn Harps, Thurles Town, Cork Celtic); League of Ireland 1981-82 trial points system (points column unchecked).

## Conflicts and flags
- Scotland v Austria 1978: printed half-time 0-1 does not fit Pezzey's goal at 26' for Austria. Scotland v Norway 1978: Dalglish's two goals are both printed at 5'. Hungary v Scotland 1980 and Northern Ireland v Scotland 1982: printed half-time scores do not fit the goal minutes.
- Welsh Cup 1979-80 second leg: the list prints "Newport County 0-3 Shrewsbury Town" at Gay Meadow with Newport County in the winner column; Newport are staged as winners (they entered the 1980-81 Cup Winners' Cup) and the aggregate is left unstated.
- Dundee United v Monaco 1981: second-leg venue and date not printed; the score order is as the page's table prints it.
- 1979 Scottish Cup first replay: the XI reading comes from a fetch summary ("same XI with McLean substituted"); not certain.
- League Cup final 1979-80 replay attendance 28,984 (match section) v 28,933 (infobox); Wales v Scotland 1981 attendance 18,985 (londonhearts) v 18,935 (Wales list); Ray Stewart's goal for Scotland v Northern Ireland 1981 at 5', Archibald 50' (londonhearts) v 49' (Northern Ireland list).
- Wikidata label differences: Davie Provan (item "David Provan", the 1956 Celtic man), Malachy Donaghy ("Mal Donaghy"), Jimmy Cleary ("Jim Cleary"), Vic Moreland ("Victor Moreland").
- Probably the same men as existing placeholders (dedupe pass): `john-oneill-1865` (Hibernian 1895-96, a different man) v the new `john-oneill-1865-2`; `tommy-sloan-1925` is another man from the new `tommy-sloan-1865`.

## Gaps
- Dates and venues of many European second legs (1979-80 Cup Winners' Cup, 1980-81 first rounds) are not printed in the part of the pages that the fetch window reads; those ties are staged with month certainty. Later rounds past the fetch window (100,000 characters; offsets were used for the main ones) are not exhaustively checked: Dundee United's and Aberdeen's 1978-79 to 1981-82 UEFA Cup second-round-and-later ties other than those printed, Dundalk v Tottenham and Aberdeen v Liverpool (English, skipped), 1981-82 UEFA Cup second round onward for Scottish clubs.
- Welsh Cup, FAI Cup finals have season placeholders (no dates printed); FAI finals have no scorers. Wales internationals have no XIs, scorers or referees beyond the Scotland pages; Northern Ireland and Republic of Ireland XIs only inside the Scotland pages. Republic of Ireland and Northern Ireland matches v England skipped (and 1982 World Cup).
- The Scottish Cup final 1979 replays' minutes of scorers, substitution times, and the League Cup 1978-79 scoring minutes are not printed.
- Premier Division 1978-79 champions' manager is not printed on the season page (Celtic, Billy McNeill: not staged as fact).
- No squads staged; foreign XIs are in event notes only.

## Next batch ideas
1. Scotland squads 1978-82 (Celtic, Rangers, Aberdeen, Dundee United, Hibernian, St Mirren) from club-season pages; Wales XIs from welshsoccerarchive.co.uk.
2. Second-leg dates and venues of the 1978-82 European ties from UEFA/RSSSF pages; Scottish clubs' later-round UEFA Cup ties.
3. Welsh League and Irish League/Cup rounds before the finals; Cardiff, Wrexham, Swansea and Newport league seasons 1978-82.

## Fold (R-205, 2026-12-02)
- `incoming/R-205/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 155 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 75 new, 0 identical, 7 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alan-brazil-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `allan-evans-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alan-hansen-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ian-rush-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paul-price-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `steve-archibald-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ray-stewart-1959` differs from the top-level record (top-level kept, sources/notes merged)
