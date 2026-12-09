# R-557: births for the 1865-placeholder men of 1905-06, 1914-15 and the Scottish clubs 1905-15

Branch `ws/R-R-557`, 2026-12-04. Sonnet lane. Method of R-536/R-553.

## Method
- Placeholder men listed by script (people.json `born` = 1865, in a squad of 1905-06 or 1914-15 at any club, or of 1905-06..1914-15 at the 19 Scottish clubs of the brief): 1498 men in 71 clubs. Scottish clubs hold 718 of them (Hearts 86, Queen's Park 54, St Mirren 50, Kilmarnock 48, Morton 47, Partick 46, Hamilton 46, Airdrie 44, Hibernian 40, Raith 39, Clyde 37, Motherwell 34, Dundee 33, Falkirk 30, Third Lanark 29, Rangers 27, Aberdeen 19, Ayr 12, Celtic 11); plus Port Glasgow 16 and St Bernard's 11 (1905-06). English/Welsh clubs of 1905-06/1914-15: Leeds City 32, Stockport 32, Preston 30, Blackpool 29, Forest 28, Hull 27, Clapton Orient 26, Ardwick 24, Wolves 24, Chelsea 22, Bury 22, Glossop 22, Derby 20, Barnsley 20, WBA 19, Grimsby 19 ... foreign clubs 38 (Wiener AC 11, Pforzheim 8, Milan 8, Genoa 6, Leipzig 5).
- Wikidata SPARQL (fetch tool): for each club label (`rdfs:label` of the club item, several clubs per query where the lists are short) and the exact staged names (`VALUES ?l`), full statements `p:P54/ps:P54` (not `wdt:P54`) and `p:P569/ps:P569`, birth 1855-1897. About 40 queries. A row counts only when the Wikidata label equals the staged name exactly, the club statement is the staged man's club (Arsenal = royal-arsenal, Man City = ardwick, Leyton Orient = clapton-orient, Man Utd = newton-heath, Birmingham = small-heath, Leicester City = leicester-fosse), the item is the only one holding that name at that club, and it has one birth value; `-01-01` is written as year only. The age must be 15-45 in every season the staged id appears in any staged squad (script over all seasons/*/squads.json); `tools/data/squad_age_check.py` stays at 0 after applying the rows in a scratch run (people.json restored afterwards).
- The Wikidata item URL is the source (no player article was fetched: the birth is the Wikidata statement).

## Result
- `proposed/staging_corrections.json`: 97 rows = 78 `born` rows (old = 1865 by script) + 19 `confidence` placeholder -> unverified rows. 5 are year-only births.
- Per club (done / placeholder men in scope): Grimsby 8/19, Stockport 4/32, Forest 4/28, Clapton Orient 4/26, Chelsea 4/22, Leicester 4/18, Fulham 4/16, Royal Arsenal 4/14, Huddersfield 4/7, Ardwick 3/24, Oldham 3/10, Newton Heath 3/6, Leeds City 2/32, Preston 2/30, Glossop 2/22, Newcastle 2/16, Bristol City 2/15, Everton 2/11, Bradford PA 2/11, Blackpool 1, Hull 1, Barnsley 1, WBA 1, Villa 1, Sunderland 1, Bolton 1, Sheffield United 1, Blackburn 1, Bradford City 1, Tottenham 1; Scottish: Queen's Park 1/54 (Harry Fletcher), Kilmarnock 1/48 (Archibald Mackie), Morton 1/47 (John Stewart Wright), Partick 1/46 (Alex Raisbeck). Zero hits: Hearts, St Mirren, Hamilton, Airdrie, Hibernian, Raith, Clyde, Motherwell, Dundee, Falkirk, Third Lanark, Rangers, Aberdeen, Ayr, Celtic, Port Glasgow, St Bernard's, Wolves, Derby, Middlesbrough, Notts County, Bury, Burton, Sheffield Wednesday, Lincoln, Chesterfield, Small Heath, Gainsborough, Liverpool, Cardiff, Port Vale, Burnley, Stoke (Wikidata has most Scots under nickname labels: Bobby, Jimmy, Davie, Willie).
- 1420 of the 1498 men remain placeholders (all Scottish clubs but 4, all foreign clubs: not queried, 38 men).

## Possible conflations / not written (listed, no birth)
- Two Wikidata birth values on one item (not one statement): Alf Lee (Grimsby), Claude Jephcott (WBA), Elisha Scott (Liverpool), Fred Reed (WBA), Jack Goldsborough (Lincoln), James Cumming (Ardwick), Jimmy Revill (Sheffield United), Joby Godfrey (Forest), Joe Spottiswood (Bury), Lot Jones (Ardwick), Michael Dowling (Lincoln), Ralph Shields (Huddersfield), Sam Hardy (Villa; 1882/1883), Tom Miller (Liverpool).
- Two Wikidata items hold the club for the name: David Wilson (Hamilton, Q4470036 b. 1884 / Q5293741 b. 1875), Robert Campbell (Rangers, Q7342716 / Q7342717), Wally Smith (small-heath, Q10556409 b. 1874 / Q7963492 b. 1885), Tommy Green (WBA, no staged man at WBA).
- Age implausible in a staged squad season (the staged id probably conflates two men or the Wikidata item is a namesake): Frank Pearson `frank-pearson-1865` (Ardwick, seasons 1903-05) and `frank-pearson-1865-2` (Chelsea 1905) vs Wikidata Q16198170 b. 1894; Willie Porter `willie-porter-1865` (Chelsea 1905) vs Q16198192 b. 1894.
- Wikidata item holds the club but the staged man of that name is at another club (not written, namesake risk): Alex Bennett (Celtic/Rangers, b. 1881), Andrew Richmond, George Ramsay, Robert Campbell (Celtic/QP), John Hunter (Dundee/Clyde), George Campbell (Dundee), James Gillespie (Third Lanark), Alex Graham (Hamilton/Third Lanark, staged elsewhere), David Wilson (Airdrie, 1875), John Smith (Kilmarnock, year-only 1866).
- Ids that appear in more than one place with possible conflation: `alex-raisbeck-1865-2` (Partick) is written (b. 1878-12-26; Wikidata lists Partick and Hamilton); check that the staged id is the Liverpool captain's second spell and not a namesake.

## Gaps / next
1. 1420 placeholder men: Scottish clubs need club season pages (londonhearts, scottishleague, fitbastats are not Wikidata sources) or full-name Wikipedia articles; Wikidata labels there are nicknames (Davie, Willie, Bobby): a pair decision needs a page printing both forms.
2. Foreign clubs (Wiener AC, Pforzheim, Milan, Genoa, Leipzig, 38 men) not queried (outside the brief's club list).
3. Ids with two Wikidata births (list above): read the player article for one decision.

## Fold (R-557, 2026-12-04)
- `incoming/R-557/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 89 new, 0 identical, 8 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'bob-crompton-1865', 'born', '"1879-09-26"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'born', '"1874-11-17"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'danny-steel-1865', 'born', '"1884-05-02"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-linacre-nottingham-forest-1865', 'born', '"1880-06-20"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'charlie-roberts-1865', 'born', '"1883-04-06"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alex-raisbeck-1865-2', 'born', '"1878-12-26"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alex-raisbeck-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
