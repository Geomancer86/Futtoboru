# R-216 research: England 1986-87 to 1989-90 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-216`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1986-87 to 1989-90; Football League play-off pages 1987-90; FA Cup finals 1987-90; League Cup finals 1987-90; 1988-89 FA Cup semi-finals; 1988-89 Arsenal season; Hillsborough disaster; Taylor Report; Heysel Stadium disaster; Wimbledon F.C.; Kenilworth Road), rsssf.org `tablese/eng-intres80.html` (England line-ups to Dec 1989, read in several passes from offset 96,000) and `eng-intres90.html` (1990 matches), and the Wikidata SPARQL endpoint (exact en label, footballer, birth, and a club of the match in the man's club list). No curl. Fetch summaries are a small model's read; all 16 league tables were typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 79: 16 champion events with the FULL table each (First, Second, Third, Fourth 1986-87 to 1989-90; Everton 1987, Liverpool 1988, Arsenal 1989 dated to the day of the Anfield decider, Liverpool 1990); 12 play-off events (Second, Third and Fourth Division 1987-90, every leg with score, venue, attendance, scorers as printed; the Swindon Town 1990 matter in the page's neutral wording); 9 cup finals with both XIs (FA Cup 1987, 1988, 1989, 1990 first match and replay; League Cup 1987-90); the 26 May 1989 Liverpool v Arsenal decider; the Hillsborough disaster (15 Apr 1989, FA Cup semi-final, with the replay and the findings as the pages print them); the Taylor Report final report (19 Jan 1990) and all-seater requirement; UEFA's readmission of English clubs (effective 11 Jul 1990, Liverpool a year later) as the end-note of the ban; 38 England internationals 10 Sep 1986 to 22 May 1990 with the XI from RSSSF (Euro 1988 qualifiers and the three Euro 1988 defeats in West Germany included; the 1990 World Cup matches and qualifiers skipped, and the 2 Jun 1990 Tunisia match, which falls in June).
- `people.json` 109 new: 108 Wikidata births, 1 placeholder (Trevor Peake: the Wikidata item lists Lincoln City and Luton Town only, not Coventry City, so by the club-check rule no birth is staged). About 100 existing men reused (e.g. `dave-watson-1961`, `gary-stevens-1962` for the Tottenham man of 1987 and `gary-stevens-1963` for the Everton/Rangers man, `jan-molby-1963`, `mark-wright-1963`, `malachy-donaghy-1957`, `osvaldo-ardiles-1952`, `nick-pickering-1963`).
- `clubs.json` 1 new: `wimbledon-old-centrals` (founded 1889 as Wimbledon Old Centrals, Wikipedia; no Wimbledon club existed in staging or core). `grounds.json` 1 new: `kenilworth-road` (opened 1905, capacity 12,056 present figure, coordinates from the page). Reused clubs: `newton-heath` = Manchester United, `royal-arsenal` = Arsenal, `liverpool`, `everton`, `coventry-city`, `tottenham-hotspur`, `luton-town`, `nottingham-forest`, `crystal-palace`, `oldham-athletic`.
- `seasons/1986-87..1989-90/squads.json` 16 squads (one per club and season, XI + substitutes + named unused substitutes of that club's final(s); `ground` where staged: anfield, goodison-park, white-hart-lane, old-trafford, highbury, highfield-road-coventry, selhurst-park, city-ground-nottingham, boundary-park, kenilworth-road; Wimbledon has no staged ground).

## Tables checked in code
All 16 tables: W+D+L = 42 / 40 / 38 (First: 22, 21, 20, 20 clubs), 44 (Second 1987-88, 23 clubs), 46 (the others), points = 3W+D less the printed deductions (Tranmere Rovers 2 and Halifax Town 1 in the 1987-88 Fourth), goals for = goals against, wins = losses, points descending. Arsenal and Liverpool 1988-89 are level on 76 points and on goal difference (+37 each, computed); the page marks Arsenal champions and the rule that separated them is not printed in what was read.

## Conflicts and flags
- Swapped line-up headings (assigned by the match table, scorers, managers and names): FA Cup 1987, 1988, 1989 and 1990 (both matches), League Cup 1987, 1988, 1989, 1990.
- England XIs: the XI is the unmarked names of RSSSF (11 in all 38 matches, checked in code), flagged uncertain; the pages do not say whom each substitute replaced. A leading `M` before Gary Stevens is unexplained (as in R-211). `Glen Hoddle` (RSSSF 1987-11-11) is a misprint of Glenn Hoddle. RSSSF's `David Watson [Everton]` is staged as `dave-watson-1961`; `Gary Stevens [Rangers-SCO]` is the same man as the Everton one.
- Opponent scopes: Northern Ireland and the Republic of Ireland are both `ireland`, USSR `russia`, Yugoslavia `serbia`, West Germany `germany`, Czechoslovakia `czech-republic`, matching R-211.
- Page discrepancies: 1990 FA Cup final first-match attendance 78,000 (match details) vs 80,000 (infobox) and O'Reilly's goal 18' vs 17' (text); 1988 League Cup final Hayes 71' vs 72' in the prose; 1988 FA Cup Aldridge penalty 60' (table) vs 'on the hour' (text); Hillsborough semi-final attendance not given on the Hillsborough page (53,000 on the FA Cup page).
- 1987 Second Division play-off: the page's infobox lists Charlton as the winner; its section titles are inconsistent. 1987 Third Division play-off replay: the page prints Gillingham as the home side at Selhurst Park. 1989 Third Division play-off Preston semi: Beckford's three goals, Cooper, Plummer and Russell counts come from goal icons, not printed totals.
- Fetch reading limits: the Wikipedia season pages are over 160,000 characters; the Fourth Division tables of 1987-88, 1988-89 and 1989-90 needed a second read at another offset. The RSSSF England page needed repeated reads (the summariser stops after 8 matches per pass).
- Country for each man is the nation of his club or national side (nationality not read), as in R-211 and R-204 (so Irish, Scottish and Welsh men at English clubs read `england`).
- Hillsborough and the Taylor Report are staged in the pages' own wording: the death toll as the page counts it (97 by 2021), the Taylor Report's quoted conclusion, the 2012 Panel and 2016 inquest findings as the Hillsborough page prints them; no further language.

## Gaps
- League clinch dates (30 April placeholder except Arsenal 1989); the 26 May 1989 line-ups (not in the part of the page read); FA Cup / League Cup routes where the page prints none (League Cup 1987, 1989 Forest, 1990; FA Cup 1989); Forest's FA Cup route; semi-finals of the FA Cup and League Cup 1987-90 other than 1989; England opponents' XIs; Plough Lane (original) and Wimbledon's ground record; ground records for the play-off venues; the Simod/Full Members' Cup, Scottish and Welsh sides 1986-90, the 1986 and 1990 World Cups (a later lane).

## Next batch ideas
1. England 1990-91 to 1993-94 (the readmission year, the Premier League decision and the Taylor-era stadium rebuilding, Euro 1992).
2. Scotland, Wales and Ireland 1986-90 (Scottish Premier Division, Scottish Cup and League Cup finals, internationals incl. the 1986 and 1990 World Cup squads).
3. Grounds of this period: Plough Lane (original), Hillsborough Stadium, Ayresome Park, Roker Park, Burnden Park, Maine Road.

## Fold (R-216, 2026-12-02)
- `incoming/R-216/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 104 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1986-87/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1987-88/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1988-89/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1989-90/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `dave-beaumont-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ian-wilson-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mel-sterland-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nico-claesen-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `stuart-mccall-1964` differs from the top-level record (top-level kept, sources/notes merged)
