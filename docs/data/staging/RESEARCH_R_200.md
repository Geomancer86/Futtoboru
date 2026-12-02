# R-200 research: Scotland, Wales and Ireland 1974-75 to 1977-78 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-200`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division One/Premier Division/First/Second Division season pages 1974-78; League of Ireland and Irish League season pages; Scottish Cup and League Cup final pages; "1974-75 to 1977-78 in Scottish football"; List of Welsh Cup finals; FAI Cup; Irish Cup season pages; European Cup, Cup Winners' Cup and UEFA Cup season pages; Wales, Northern Ireland and Republic of Ireland results pages), londonhearts.com (Scotland match pages with both XIs), welshsoccerarchive.co.uk (Wales matches), and the Wikidata SPARQL endpoint (batches of 8-12 exact names, queries under 450 characters). England matches, all 1978 World Cup matches and 1978 World Cup qualifiers were skipped, as briefed.

## Counts
- `era/events.json` 166: 19 full tables checked in code (Scottish Division One 1974-75, Premier Division x3, First Division x3, Second Division x4, League of Ireland x4, Irish League x4), 8 Scottish Cup and League Cup finals with both XIs, 4 Welsh Cup finals (two legs each), 4 FAI Cup and 4 Irish Cup finals, 61 European ties of Scottish, Welsh and Irish clubs (European Cup, Cup Winners' Cup incl. Wrexham v Anderlecht and Celtic v Zwickau quarter-finals, UEFA Cup), 66 internationals (Scotland with both XIs from londonhearts incl. the 1976 and 1977 Home Championships; Wales matches from the archive with score, attendance and half-time; Northern Ireland and Republic of Ireland from the Wikipedia results pages, no XIs).
- `people.json` 90 new: 77 with a Wikidata birth (exact name, club list holds a club the pages place him at), 13 placeholders (1865). About 100 men were reused by unique name and plausible birth year.

## Tables checked in code
All 19 tables: W+D+L = games, 2W+D = points, wins = losses, points descending. Two goal totals disagree and are flagged, not corrected: 1977-78 Premier Division (GF 508, GA 506, re-fetched, same) and 1975-76 First Division (GF 572, GA 569, re-fetched, same).

## Conflicts and flags
- Scottish Division One 1974-75: the page's relegation line lists eight clubs, which fits the 14-club First Division of 1975-76 (8 + 6 promoted); stated as a restructure.
- Premier Division 1976-77 and 1977-78: UEFA Cup places differ between table column and infobox; both stated.
- Scotland v Romania 1 June 1975 and Sweden v Scotland 16 April 1975: the page's half-time score does not match the goal times. East Germany v Scotland 1977: half-time printed 0-0 and (0-1). Wales v Scotland 17 May 1975: the londonhearts half-time reads 0-2, the goal times give 2-0 to Wales.
- Scotland v Denmark 29 Oct 1975: the substitute table contradicts itself on Parlane and MacDougall.
- Wales 1978 v Northern Ireland: Wikipedia lists Deacy 70' pen. as a Northern Ireland scorer in a Wales 1-0 win. Wales v Kuwait away 1977: venue name differs between archive and Wikipedia.
- Scottish Cup 1976 final attendance 83,354 (infobox) v 85,354 (match section).
- Cup Winners' Cup 1976-77: Lokomotive Leipzig v Hearts staged with Hearts winning 5-1 in the second leg (the page prints legs 2-0 and 1-5).
- Wikidata: Willie McCulloch (Airdrieonians) taken as the 1948-01-07 item (the only one of three whose club list holds Airdrie and who is of playing age in 1975); Jim Brown is the Sheffield United/Cardiff goalkeeper (Q6193871); Graham Shaw and Johnny Hamilton existing records (b. 1934, 1935) are other men, new records created (1951, 1949).
- Probably the same men as existing placeholders (dedupe pass): `john-brownlie-1865` v `john-brownlie-1952` (reused), `jim-platt-1865` (england) v `jim-platt-1952`, `willie-miller-1924`, `graham-shaw-1934`, `johnny-hamilton-1935`, `john-mcmaster-1865` (b. 1893 in core, wrong man) v the new records, `alfie-conn-1865-2` (Rangers/Spurs man) reused, `andy-gray-1955` reused though labelled england, `gordon-smith-1954` (england, Spurs) is a different man from new `gordon-smith-1954-2` (Rangers).

## Gaps
- Dates and venues of many second legs (first-round Cup Winners' Cup and UEFA Cup ties) are not printed in the part of the pages that the fetch window reads; these ties are staged with month certainty or the first-leg date. Hibernian/Dundee United/Aberdeen UEFA Cup rounds after the second round are not on the pages' read portions (none found for them).
- Welsh Cup, FAI Cup finals have season placeholders (no dates printed). FAI Cup season pages 404, only the list page was read, so FAI finals have no scorers.
- Wales internationals have no XIs, scorers or referees on the archive; Northern Ireland and Republic of Ireland XIs are staged only inside the Scotland and Wales matches that print them. Republic of Ireland results for mid-1976 are partly missing from the page window (Poland 26 May 1976 is the last before October).
- 13 placeholder men (Dai Roberts, Tom Cassidy, Willie Davies of Wrexham/Everton, Dave McWilliams, Paul Jonquin, Mark Cowan, Kevin McCann, Billy Wilson, Tommy Reynolds, Steve Ritchie, Jackie McNamara senior, Billy Williamson, Johannes Edvaldsson) have no matching Wikidata item by printed name and club.
- Foreign XIs are in event notes only, not staged as men.

## Next batch ideas
1. Scotland squads 1974-78 (Celtic, Rangers, Hibernian, Aberdeen, Dundee United, Hearts) from club-history pages; Wales and Northern Ireland match XIs from a source that prints them.
2. Second-leg dates and venues of the 1974-78 European ties from UEFA/RSSSF pages; Scotland's 1978 World Cup squad and qualifiers (the later lane).
3. Welsh League and Irish League/Cup rounds before the finals; Cardiff and Wrexham league seasons.

## Fold (R-200, 2026-12-02)
- `incoming/R-200/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 166 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 89 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `nick-deacy-1953` differs from the top-level record (top-level kept, sources/notes merged)
