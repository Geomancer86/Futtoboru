# R-171 research: Scotland, Wales and Ireland 1958-59 to 1961-62 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-171`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division One/Two season pages 1958-62, Scottish Cup and League Cup final pages, European Cup and Cup Winners' Cup season pages, List of Welsh Cup finals, League of Ireland and Irish League season pages, Irish Cup, FAI Cup, Republic of Ireland and Northern Ireland results pages), londonhearts.com `scotland/games/<date>.html` (16 Scotland matches with both XIs, walked by the page's next-match links), welshsoccerarchive.co.uk `international_details.php?id=230..248` (Wales XIs), query.wikidata.org SPARQL (births, 7 batches under 2000 characters). Matches v England and every 1962 World Cup match or qualifier skipped.

## Counts
- `era/events.json` 89: 8 Scottish tables (Division One and Two 1958-62, FULL tables checked in code), 8 Irish tables (League of Ireland and Irish League), 10 Scottish Cup / League Cup final matches with both XIs (the 1961 Scottish Cup and 1961 League Cup replays included), 4 Welsh Cup finals, 5 Irish Cup finals, 4 FAI Cup finals, 13 European Cup / Cup Winners' Cup ties with scores (Hearts 1958-59 and 1960-61; Rangers 1959-60 to the semi-final v Eintracht Frankfurt 1-6, 3-6; Rangers 1960-61 Cup Winners' Cup to the final v Fiorentina; Rangers 1961-62), 16 Scotland internationals with XIs (both sides where the sites print them), 9 Wales internationals with the Wales XI, 12 friendlies/qualifiers (Republic of Ireland, Northern Ireland) with scorers only.
- `people.json` 128 new: 102 with a Wikidata birth, 26 placeholders (1865); about 80 men reused from staging.
- `seasons/1958-59..1961-62/squads.json`: final-only lists for the nine finalist clubs (marked, not squads).

## Tables checked in code
All 16 tables: W+D+L = games, 2W+D = points, goals for = goals against, wins = losses, points descending, goal totals match the printed totals where the page prints one (474, 529, 477 League of Ireland; 574, 546, 598, 523 Irish League). Two exceptions, flagged in the events: Scottish Division One 1961-62 (page goals-for column sums to 1097, goals-against to 1096; every row's printed goal ratio matches its own GF/GA); League of Ireland 1961-62 Cork Hibernians and Limerick (printed 25 and 24, results give 24 and 25: the page says points were awarded after a protest over the Limerick draw).

## Conflicts and flags
- Attendances: Wales v Scotland 1958 (59,162 v 59,192), Scotland v Wales 1959 (55,833 v 55,813) and 1961 (74,029 v 74,329): both printed. Wales XI club differences for 8 Nov 1961 (Len Allchurch, Ken Leek) noted in the event.
- Portugal v Scotland 3 June 1959: londonhearts prints half-time 0-1 though only Portugal scored (flagged).
- Dickie Ewen (Q5273688) carries two births (1937-08-24 and 1939-01-01); 1937-08-24 staged. Gordon Marshall (Hearts, b. 1939) is the Newcastle/Celtic man, not a namesake.
- 1959-60 Scottish Division Two: the table marks only St Johnstone as promoted, infobox lists both promoted sides.
- Rangers v Fiorentina first leg: the page prints the Fiorentina scorer minute "Milan 12'" in both legs; first-leg minutes unverified. Rangers v Sparta Rotterdam 1960: play-off result (3-2 Rangers) printed without date, venue or scorers; not staged beyond the line.
- Hungary v Wales 28 May 1961: the archive prints no competition; staged as a game that the page does not call a World Cup match. Wales v Spain 19 Apr and Spain v Wales 18 May 1961 skipped (1962 World Cup qualifiers).
- Matched with care: Willie Cunningham (Dunfermline 1925 / Third Lanark 1938 / Leicester City NI 1930), Graham Williams (West Bromwich Albion 1938 / Swansea Town 1936), Bobby Campbell (St Mirren 1941, not the 1922 Chelsea man), Alex Wright (Partick Thistle 1930, not the 1925 man), Hugh Brown (Kilmarnock 1940, not the 1921 Partick man), Jim Baxter (Rangers 1939; no link to jimmy-baxter-1925), Sammy Wilson (Glenavon; placeholder, not the Celtic man). Duplicate staged pair `dave-mathers-1931` / `david-mathers-1931` (R-158/R-161): the first was used; a dedupe pass should merge them.
- Welsh Cup, FAI Cup: the sources print seasons only; event dates are season placeholders (`dateCertainty` season).

## Skipped on instruction
Every match v England (Scotland 11 Apr 1959, 9 Apr 1960, 15 Apr 1961, 14 Apr 1962; Wales 26 Nov 1958, 17 Oct 1959, 23 Nov 1960, 14 Oct 1961; NI v England), the 1962 World Cup matches and qualifiers (Scotland v Ireland 3 and 7 May 1961, v Czechoslovakia 14 May, 26 Sep and 29 Nov 1961; Wales v Spain; NI v West Germany, Greece; Republic of Ireland v Scotland and Czechoslovakia 1961).

## Gaps
- Northern Ireland and Republic of Ireland XIs (no source read prints them); Wales v Northern Ireland scorers beyond Wikipedia's NI page; Irish Cup / FAI Cup / Welsh Cup scorers and XIs; Scotland B and Scottish League XI matches; Dundee 1962-63 European Cup (outside the seasons here).
- 26 placeholder men (no Wikidata record with a fitting club): Billy Lewis, Cammy Fraser, Charlie Dickson, Dan McLindon, Dave Walker, George McCallum, Ian Hilley, Jackie McGugan, Jackie Williamson, Jim Gabriel, Jim Reilly, Jim Richmond, Jimmy Hogg, Jimmy McLaughlin, Joe Hogan, John Smith, John Sweeney, John Wilson, Matt Watson, Ron Mailer, Thor Beck, Tommy Ledgerwood, Willie Hunter, Willie Wallace, George Smith (Partick Thistle), Sammy Wilson (Glenavon). Several (Hunter, Wallace, Mailer, McLindon, Dickson, McLaughlin) are well-known men for a later Wikipedia-infobox pass.

## Next batch ideas
1. Scottish clubs 1958-62: squads from club history pages (Rangers 1960-61 double, Dundee 1961-62 champions, Hearts 1959-60, Dunfermline 1960-61).
2. Northern Ireland / Republic of Ireland 1958-62 XIs from an NI results source.
3. Fill the 26 placeholder men by Wikipedia infoboxes.

## Fold (R-171, 2026-12-02)
- `incoming/R-171/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 89 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 126 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1958-59/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1959-60/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1960-61/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1961-62/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `john-white-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alex-elder-1941` differs from the top-level record (top-level kept, sources/notes merged)
