# R-154 research: England 1950-51 to 1953-54 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-154`: 0 errors (214 new warnings, the usual no-position / XI-only / placeholder kinds). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1950-51 to 1953-54, FA Cup final pages 1951-54, England v Hungary (1953), Hungary v England (1954), Floodlight), rsssf.org `tablese/eng-intres50.html` (England XIs with clubs, captain, referee, crowd) and the Wikidata SPARQL endpoint (exact en label, footballer, birth year 1895-1938; births with the birthplace). No curl. Fetch summaries are a small model's read of the page, so every table was typed from the read and checked in code.

## Counts
- `era/events.json` 57 new: 16 champion events (First, Second, Third North, Third South for 1950-51 to 1953-54), each with the FULL table (22 rows First/Second, 24 rows Third North/South); 4 FA Cup finals 1951-54 with both XIs, captains, managers, scorers; 36 England matches 7 Oct 1950 to 1 Dec 1954 with the full England XI (RSSSF), 3 of them not official (14 May 1953 Argentina "FA XI", 17 May 1953 Argentina abandoned after 36 minutes, 21 Oct 1953 Rest of Europe) and 3 June 1954 World Cup finals matches (the three 1950 World Cup matches are the earlier batch's); England 3-6 Hungary (25 Nov 1953) and Hungary 7-1 England (23 May 1954) carry both XIs (Hungary's from the Wikipedia pages); the first floodlit Football League match (Fratton Park, 22 Feb 1956, one dated sentence on the Floodlight page).
- `people.json` 82 new (79 with a Wikidata birth, 2 placeholders: Bill Watson of Sunderland and Jimmy Taylor of Fulham, no safe match; Jozsef Toth is the 1954 Hungary winger).
- `seasons/1950-51..1953-54/squads.json` 8 squads: the XIs of the four finals (XI only), with grounds (existing ids st-james-park-newcastle, bloomfield-road, highbury, burnden-park, the-hawthorns, deepdale).
- No clubs, grounds or core corrections.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds) for every row, 2W+D = points, goals for = goals against over the division, wins = losses, points descending and level clubs in goal-average order. All pass. Goal-average finishes: 1951-52 Second Cardiff 1.333 over Birmingham 1.196 (51 each); 1952-53 First Arsenal 97/64 = 1.516 over Preston 85/60 = 1.417 (54 each); 1953-54 First Preston 1.500 over Arsenal 1.027 (43 each); 1953-54 Second Leicester 1.617 over Everton 1.586 (56 each). 1953-54 Third South: Bournemouth and Swindon (40 points, 67-70) are level on every figure; the page does not explain the order.

## Conflicts and flags
- All four FA Cup final pages print swapped or missing headings (1951 and 1952 the winner under the loser's heading; 1953 swapped; 1954 the Albion XI under "Preston"); assigned by scorers, managers and captains. 1954: the page marks no captain for Preston and does not say which manager led which club (Buckingham = Albion, Symon = Preston inferred).
- Referee: 1953 final B. M. Griffiths in the match box, Sandy Griffiths (Abertillery) in the infobox.
- England 3-6 Hungary: attendance 100,000 (RSSSF) v 105,000 (Wikipedia); the Wikipedia table minutes (Sewell 13', Bozsik 50', Hidegkuti 53') differ from its prose (15', 52', 55').
- 22 Nov 1950 England 2-2 Yugoslavia: one reading of RSSSF showed no captain mark, another Alf Ramsey (c); staged without a mark.
- 4 Oct 1952 N. Ireland 2-2 England and 10 Nov 1954 England 3-2 Wales: the table as read printed the home scorer as "Tully 2" and "Charles 2" (minute or goal count unclear); named in the event only.
- 14 May 1953 Argentina 3-1 England: the table read "Taylor 41'", staged as Tommy Taylor (the one Taylor in the XI).
- Names printed by RSSSF that differ from the staged man: William Elliott = Billy Elliott, Ronald Allen = Ronnie Allen, Ted Baily = Eddie Baily (existing id), Thomas Thompson = Tommy Thompson, Leslie Medley = Les Medley, Victor Metcalf = Vic Metcalfe, Henry Clarke = Harry Clarke, Harry Hassall = Harold Hassall, John Nicholls = Johnny Nicholls, John Wheeler = Johnny Wheeler.
- Name = different man (existing ids NOT reused): George Thompson (Preston, `george-thompson-1926` v existing `george-thompson-1865`, b. 1884), Syd Owen (`syd-owen-1922` v `syd-owen-1865`, b. 1885), Tommy Thompson (Aston Villa) v `thomas-thompson-1865`, Tommy Walker (Newcastle, b. 1923) v `tommy-walker-1865`, John Ball (Bolton) v `john-ball-1900`, Willie Cunningham (Preston) v `willie-cunningham-1865`. Hugh Kelly (Blackpool): still the R-136 placeholder `hugh-kelly-1865` (the Wikidata Hugh Kelly Q5931346 lists no Blackpool).
- Wikidata with two birth values: Bill Foulkes (month staged), Roger Byrne (year staged). Jim Sanders (Q125958094): no clubs on Wikidata, matched by exact name; review.
- Bill Perry (Blackpool, born Johannesburg) staged as `england`.

## Gaps
- Champion dates: only the 1953 Arsenal day (1 May) is on a page; the others are staged as season dates.
- Not reached: FA Cup semi-final and earlier-round XIs, the Home Championship tables 1950-54, Hungary XI clubs for 1954, the 1950-54 Charity Shields, Third Division squads, an event for Workington's election (only in the table notes).
- The floodlight page gives no earlier floodlit League use; the first floodlit League match (1956) lies outside the batch span.
- Hungary XI men exist from the Hungary lane (ids `gyula-grosics-1926` etc.); this batch adds only `jozsef-toth-1929`.

## Next batch ideas
1. England 1954-55 to 1957-58: Chelsea 1955, Manchester United 1956 and 1957 (the Busby Babes, Munich Feb 1958), FA Cup finals 1955-58 with XIs, England XIs 1955-58, the 1958 World Cup.
2. Scotland 1950-54: Scottish League (Hibernian 1951-52 and Rangers), Scottish Cup finals, Scotland XIs and the 1954 World Cup.
3. Third Division and Home Championship 1950-54: the Home Championship tables, the 24-club Thirds' re-election votes, FA Cup semi-finals.

## Fold (R-154, 2026-12-02)
- `incoming/R-154/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
