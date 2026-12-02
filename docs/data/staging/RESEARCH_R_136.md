# R-136 research: England 1946-47 to 1949-50 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-136`: 0 errors (93 new warnings, the usual no-position / XI-only / placeholder kinds). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1946-47 to 1950-51, "in English football" pages 1946-47 to 1949-50, FA Cup final pages 1947-50, 1949-50 British Home Championship, 1950 FIFA World Cup qualification, England national football team, History of FIFA, British Home Championship, club pages for Colchester, Scunthorpe, Shrewsbury, Gillingham, John Aston Sr.), rsssf.org `tablese/eng-intres40.html` and `eng-intres50.html` (England XIs with clubs, captain, referee, crowd) and the Wikidata SPARQL endpoint (exact en label, footballer; births). No curl. Dead (404): Wikipedia `Great_Britain_v_Rest_of_Europe_(1947)`, `Bill_Watson_(footballer,_born_1920)`.

## Counts
- `era/events.json` 53 new: 16 champion events (First, Second, Third North, Third South for 1946-47 to 1949-50), each with the FULL 22-row table; 4 FA Cup finals 1947-50 with both XIs, captains, managers, scorers; 29 official England internationals 28 Sep 1946 to 18 May 1950 with the full England XI (RSSSF); British associations rejoin FIFA (1946); Great Britain v Rest of Europe (10 May 1947, proceeds to FIFA); 1950 World Cup qualifying through the 1949-50 Home Championship (Scotland's refusal); the 1950 expansion of the Third Divisions to 24 clubs.
- `people.json` 75 new (73 with a sourced birth: 72 Wikidata, John Aston from his Wikipedia page; Hugh Kelly 1865 placeholder, see flags).
- `clubs.json` 2 new (Colchester United, Scunthorpe & Lindsey United); `grounds.json` 3 new (Layer Road, Old Show Ground, Gay Meadow). Gillingham = staged `new-brompton`; Shrewsbury Town already staged.
- `seasons/1946-47..1949-50/squads.json` 8 squads: the XIs of the four finals (marked XI only), with grounds (the Valley, Turf Moor, Bloomfield Road, Molineux, Filbert Street, Highbury, Anfield).

## Tables checked in code
All 16 tables (22 rows, W+D+L = 42 for every row, 2W+D = points, goals for = goals against over the division, wins = losses, points descending) pass with no exceptions, unlike 1945-46. Goal-average finishes: 1949-50 First Portsmouth 74/38 = 1.947 over Wolves 76/49 = 1.551 (both 53); 1949-50 Second Sheffield Wednesday 67/48 = 1.396 over Sheffield United 68/49 = 1.388 (0.008, the page's figure).

## Conflicts and flags
- Liverpool 1947: settled on 14 June (Sheffield United 2-1 Stoke City, Stoke's delayed last match), not 31 May (season page). Other champion dates are not on the pages read: staged as `season` (30 April or 1 May of the year).
- 1947 final: the page's headings are mislabelled (both blocks under "Burnley"); assigned by the scorer Duffy, Bartram, captains and managers. 1948, 1949 and 1950 finals: headings swapped; assigned by scorers/captains/managers. The 1949 page prints shirt numbers only.
- Scotland v England 15 Apr 1950: attendance 133,300 (RSSSF) v 138,000 (Wikipedia); Bentley 64' v 63'; referee Ellis v Reginald Leafe. England 9-2 Ireland 16 Nov 1949: minutes differ between RSSSF and Wikipedia (noted in the event). Wales v England 15 Oct 1949: same referee on both.
- 2 Dec 1948 England 6-0 Switzerland: the RSSSF text as read prints "Johnny Haynes (West Bromwich Albion)"; staged as Jack Haines (Q6112871, West Bromwich Albion, England). Name check; review.
- 18 May 1950 Brussels: the XI as read has twelve names (Mullen "sub 11'"), no man named as replaced.
- Hugh Kelly (Blackpool 1948): the Wikidata Hugh Kelly (Q5931346) lists no Blackpool, so `hugh-kelly-1865` is a placeholder.
- Wikidata with more than one birth value: Tim Ward (1917-09-17 or 10-17: year), Jimmy Dickinson (1925-04-24 or 25: month), Bill Eckersley (not staged).
- Staging club ids: Manchester United = `newton-heath`, Leicester City = `leicester-fosse`, Arsenal = `royal-arsenal` (no later-name ids exist; earlier seasons do the same). A club split would fix it.
- Gillingham 1950 is staged only as the event text and `new-brompton` (the 1912 rename is in its notes); no `gillingham` id.
- Name = different man: Jimmy Dunn (Wolves, `jimmy-dunn-1923`) is not `jimmy-dunn-1900` (Everton); John Anderson (Man Utd 1948, `john-anderson-1921`) is not `john-anderson-1915`; Billy Morris (Burnley, `billy-morris-1918`) is not `bill-morris-1913`.
- RSSSF names printed differ: Horatio = Raich Carter, Lawrence = Laurie Scott, Philip = Phil Taylor, Timothy = Tim Ward, John = Jack Howe/Rowley, Edmund Shimwill = Eddie Shimwell, William Jones = Bill Jones. Staged ids already reused (Swift, Lawton, Mannion, Hardwick, Franklin, Finney, Carter, Wright, Matthews, Mortensen, Mullen, Williams, Hagan, Shackleton, Ditchburn, Howe, Joe Smith `joe-smith-1889-2`, Kay `george-kay-1891` etc.).

## Gaps
- Bill Watson (Sunderland, England Nov 1949) has no person record (only a Carlisle man of the same name on Wikidata; his Wikipedia page 404). Named in the event notes.
- The 1950 AGM date and vote counts; FA Cup semi-final and earlier-round XIs; Third Division squads; the Burma-born Mitten's nationality (England used).
- Old Show Ground, Layer Road and Gay Meadow: no coordinates or capacities read. Man Utd's ground (Maine Road after the bombing) was not read, so the 1948 squad has no ground.
- 1950 World Cup finals (not staged by brief); England's autumn 1950 matches (1950-51).

## Next batch ideas
1. England 1950-51 to 1953-54: Tottenham 1951, Manchester United 1952, Arsenal 1953, Wolves 1954, FA Cup finals 1951-54 with XIs, England v Hungary (Wembley 1953, Budapest 1954), the Home Championship XIs.
2. Scotland and Wales 1946-50: the Scottish League (Rangers, Hibernian), Scottish Cup finals, official Scotland/Wales XIs (RSSSF).
3. The 1950 World Cup finals and the England squad (Brazil), the Maracana crowd, the US match.

## Fold (R-136, 2026-12-02)
- `incoming/R-136/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 53 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 75 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946-47/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947-48/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948-49/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949-50/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
