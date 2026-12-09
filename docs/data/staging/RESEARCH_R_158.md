# R-158 research: Scotland, Wales and Ireland 1950-51 to 1953-54 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-158`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division A and B season pages 1950-51 to 1953-54, "in Scottish football" pages, Scottish Cup final pages 1951-54, Scottish League Cup season pages, Coronation Cup (football), League of Ireland and Irish League season pages, List of Welsh Cup finals, Irish Cup, FAI Cup, Ireland (FAI) results, British Home Championship 1950-51 and 1951-52), londonhearts.com `scotland/games/<date>.html` (24 Scotland matches with both XIs), welshsoccerarchive.co.uk `international_details.php?id=187..207` (Wales XIs) and the Wikidata SPARQL endpoint (exact English label, footballer, birth 1891-1937, birthplace and club list; 4 queries, URL under 2,000 characters). No curl. Dead (404): Coronation Cup (1953), Northern Ireland national team results pages, rsssf nirel-intres. englandfootballonline.com reset the connection (not retried).

## Counts
- `era/events.json` 82 new: 8 Scottish table events (Division A and B 1951-54, each with the FULL 16-row table checked in code), 8 Irish table events (League of Ireland 10/12 clubs and Irish League 12 clubs, 1951-54), 4 Scottish Cup finals (1953 with the replay) and 4 League Cup finals (scorers, section winners, no XIs on the pages), the 1953 Coronation Cup final (Celtic 2-0 Hibernian, both XIs; quarter- and semi-final results), 4 Welsh Cup finals, 4 Irish Cup finals (1954 needed two replays), 4 FAI Cup finals (three with replays), 13 FAI (Republic) internationals 1950-54 (scorers, crowd, referee; no XIs on the page) and 32 Scotland/Wales/Northern Ireland matches with XIs: Scotland v Wales/NI/Austria/Denmark/France/Belgium/USA/Sweden/Norway/Finland, the two 1954 World Cup matches (v Austria 0-1, v Uruguay 0-7, both XIs), and Wales v NI/Portugal/Switzerland/France/Yugoslavia/Austria/Rest of the UK.
- `proposed/staging_corrections.json` 9 note rows: the Scotland XI added to England v Scotland 1951, 1952, 1953, 1954 and the Wales XI added to England v Wales 15 Nov 1950, 20 Oct 1951, 12 Nov 1952, 10 Oct 1953, 10 Nov 1954 (the last is outside the batch span but staged by R-154).
- `people.json` 105 new: 95 with a Wikidata birth, 10 placeholders (1865): Alfie Boyd, George Christie, Duncan Stanners, Jim Pryde, Ian Rodger (cup-final men), Billy Graham (NI), Billy Harris (Wales), John Anderson (Leicester), Johnny King (Wales 1954), Johnny McKenzie (Partick Thistle). about 70 men reused from staging.
- `seasons/1950-51..1953-54/squads.json` 10 squads: the XIs of the four Scottish Cup finals and the Coronation Cup (XI only).

## Tables checked in code
All 16 tables: W+D+L = games for every row, 2W+D = points, goals for = goals against, wins = losses, points descending. All pass; the printed goal totals (League of Ireland 1950-51 337, 1952-53 484, 1953-54 462; Irish League 478, 461, 554) match the pages. Flags: 1951 Division B Queen of the South and Stirling Albion level on 45 (the page gives no tie-break; Queen of the South has the better goal average, 1.97 v 1.77); 1952-53 Division A Rangers 43 v Hibernian 43 (Rangers 2.05 v 1.82); 1951-52 Irish League Distillery, Coleraine, Glentoran level on 27, printed in an order that is not goal average (as printed).

## Conflicts and flags
- Wales v Scotland 1952: londonhearts and the Welsh archive print 18 October (staged), Wikipedia "1952-53 in Scottish football" prints 18 Nov. Attendance conflicts: Wales v Scotland 1950 (60,000 v 50,000), Scotland v NI 1950 (82,050 v 83,142), Scotland v Wales 1951 (70,174 v 71,272), Wales v Scotland 1952 (60,261 v 40,000), Scotland v Wales 1953 (71,413 v 72,000): both printed.
- Austria v Scotland 27 May 1951: the page prints the half-time both as 1-0 and as 0-1; Hanappi's 42' goal makes it 1-0 Austria.
- Wales XI clubs differ between sources for Ivor Powell, Trevor Ford, Ray Daniel (noted in the events). 5 Dec 1951 Wales 3-2 "Rest of the UK" (FAW 75th anniversary): the archive gives the score without scorers or the opposing side; staged as a friendly. Wikipedia's 1950-51 page prints only one Wales scorer for the 2-1 win in Belfast.
- Hibernian's Wikipedia Coronation Cup lineups: the first table (printed under a Hibernian heading) is Celtic's XI; assigned by names.
- Hugh Kelly (Southampton, NI) is Wikidata Q5931346 (new id); Hugh Kelly (Blackpool, Scotland) stays the R-154 placeholder. Willie Cunningham: two men (Preston, Scotland, reused willie-cunningham-1925; St Mirren, Northern Ireland, new id). George Hunter, John Bonnar, John Johnston, Fred Martin, Willie Telfer, Alex Wilson, Jimmy Walsh, Cliff Jones, Billy Simpson, Bill Dickson are new ids (the staged same-name men are other men). Iorwerth Hughes (Wikidata lists only Newport County), Andy Paton and Norman Lockhart (clubs missing on Wikidata): matched by exact name, flagged. Graham Leggat has two Wikidata birth dates (20th staged). Kevin McGarry, Billy Smyth, Jock Paterson and Johnny Pattillo have a 1 January Wikidata date (probably year only). Reused R-139 placeholders: willie-waddell-1865, jack-vernon-1865, jimmy-mccabe-1865, jackie-henderson-1865.
- The Scottish League Cup final pages print neither referees nor XIs for 1950-53 (nor minutes), so no cup-final squads exist for those. The 1953-54 "Fflint Town United" is printed so; staged as Flint Town United.

## Gaps
- Northern Ireland XIs of the staged England v Northern Ireland matches (7 Oct 1950, 14 Nov 1951, 4 Oct 1952, 11 Nov 1953, 2 Oct 1954): no source read prints them (Wikipedia has no line-ups; englandfootballonline reset; no NI results page). The FAI matches have no XIs.
- Wales: no Welsh Cup final XIs, scorers or dates; Irish Cup and FAI Cup scorers; the FAI Cup final dates; Northern Ireland friendlies 1950-54 (no results page); Scotland B and Scottish League XI matches.
- League Cup 1950-53 final line-ups. Club histories and grounds for the Irish clubs.

## Next batch ideas
1. Northern Ireland and Wales line-ups: NI XIs v England (a nifootball source), Welsh Cup finals, the NI friendlies 1950-54.
2. 1954 World Cup lane: the Scotland squad, Group 3 table, Uruguay's XI men (both Scotland matches already staged with XIs).
3. Scotland 1954-58: Division A/B, cup finals, the 1958 World Cup squad.

## Fold (R-158, 2026-12-02)
- `incoming/R-158/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 105 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
