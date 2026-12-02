# R-211 research: England 1982-83 to 1985-86 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-211`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1982-83 to 1985-86; FA Cup finals 1983-86; League Cup finals 1983-86; European Cup finals 1984 and 1985; 1984 UEFA Cup final; 1985 Cup Winners' Cup final; Bradford City stadium fire; Heysel Stadium disaster; UEFA Euro 1984 qualifying Group 3; Oxford United), rsssf.org `tablese/eng-intres80.html` (England line-ups, read in three passes because the page is over 100,000 characters and the fetch summary will not quote verbatim) and the Wikidata SPARQL endpoint (exact en label, footballer, birth, and a club of the match in the man's club list). No curl. Fetch summaries are a small model's read; all 16 league tables were typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 73: 16 champion events (Liverpool 1983 and 1984, Everton 1985, Liverpool 1986 in the First; QPR, Chelsea, Oxford United, Norwich City Second; Portsmouth, Oxford United, Bradford City, Reading Third; Wimbledon, York City, Chesterfield, Swindon Town Fourth), each with the FULL table; FA Cup finals 1983 (first match 2-2 and replay 4-0), 1984, 1985 (Moran sent off), 1986 with XIs; League Cup (Milk Cup) finals 1983, 1984 (final and Maine Road replay), 1985, 1986 with XIs; European Cup finals 1984 (Liverpool-Roma, penalties) and 1985 (Juventus-Liverpool, Heysel), 1984 UEFA Cup final both legs (Tottenham, penalties), 1985 Cup Winners' Cup final (Everton 3-1 Rapid Wien); the Bradford City stadium fire, the Heysel Stadium disaster and UEFA's ban on English clubs (2 Jun 1985) in neutral wording from the pages; the Euro 1984 qualifying Group 3 final table (Denmark qualify, England eliminated); 38 England internationals 2 Jun 1982 to 24 May 1986 with the XI from RSSSF (Euro 1984 qualifiers included; the 14 May 1986 unofficial Denver match, the 1986 World Cup finals and every World Cup qualifier skipped).
- `people.json` 163 new: 156 Wikidata births, 3 year-only births (Clive Walker, Jim Beglin, Kevin MacDonald: the item printed two different birth dates, only the year agrees), 4 placeholders (Gary Howlett, George Reilly, Johann Gross, Paul Haylock: no Wikidata item whose club list holds a club a page places him at). Existing men reused (about 110), e.g. `gordon-smith-1954-2` (Brighton 1983, Rangers 1978 in staging), `andy-gray-1955`, `david-watson-1946` (the Stoke man of 1982).
- `clubs.json` 1 new: `oxford-united` (founded 27 Oct 1893 as Headington Football Club, Wikipedia). Reused clubs: `newton-heath` = Manchester United, `brighton-and-hove-albion`, `as-roma`, `rsc-anderlecht`, `sk-rapid-wien`.
- `seasons/1982-83..1985-86/squads.json` 20 squads (one per club and season, union of the XIs, substitutes and named unused substitutes of that club's finals; `ground` where staged: anfield, goodison-park, white-hart-lane, old-trafford, goldstone-ground, roker-park).

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), points = 3W+D, goals for = goals against, wins = losses, points descending; the only deduction is the one printed: Blackpool 1982-83 (2 points).

## Conflicts and flags
- Swapped line-up headings (assigned by managers, scorers and names): FA Cup 1983 (both matches), 1984, 1985, 1986; League Cup 1984 (both matches), 1985, 1986; European Cup 1984 and 1985; UEFA Cup 1984 (both legs); Cup Winners' Cup 1985.
- England XIs: the XI is the unmarked names of RSSSF (11 in all 38 matches, checked in code), flagged uncertain; the pages do not say whom each substitute replaced. A leading `M` before Gary Stevens (Everton) in 1985-86 line-ups is unexplained. Three matches print no time for several substitutes (Iceland 1982, USA 1985).
- `Nigel Pickering` (RSSSF, Sunderland 1983) staged as the Wikidata footballer `nick-pickering-1963` (Sunderland in his club list), flagged. Two different Gary Stevens: `gary-stevens-1962` (Brighton 1983, Tottenham 1984, England as "Gary A Stevens") and `gary-stevens-1963` (Everton). `david-watson-1961` (Norwich) is not the 1946 man.
- Page discrepancies: Liverpool's goal in the 1984 European Cup final 13' (box) vs 15' (text); Platini 58' (box) vs 56' (text) in 1985; Heysel convictions: sentences "three years, half suspended" vs "six years" in the lead; Everton 1984 League Cup replay substitution (Andy King on, Alan Irvine off) has no minutes; 1984 UEFA Cup second leg shows no Steve Perryman.
- Routes: none printed on the FA Cup 1983-86 and League Cup 1983-84 pages as read; the League Cup 1985 and 1986 and all four European final routes are staged. 1984 UEFA Cup route was read from a flattened table (matched by position).
- Fetch reading limits: the Wikipedia pages are over 100,000 characters; the Fourth Division tables of 1983-84 and 1985-86 needed a second read at another offset. The RSSSF England page needed two further reads (from 96,000) for the 1986 matches.
- Country for each man is the nation of his club or national side (nationality not read), as in R-204.
- No staged ground for Heysel Stadium, Stadio Olimpico, De Kuip, Vanden Stock, Loftus Road, Carrow Road, Vicarage Road, Manor Ground (Oxford), Stadio delle Alpi/Comunale.

## Gaps
- FA Cup finals routes; League Cup 1983 and 1984 routes; clinch dates of the league titles (dated 30 April placeholder); UEFA Cup 1984 captain Perryman's second-leg role; England opponents' XIs; the 14 May 1986 Denver match (unofficial) and the 1986 World Cup (a later lane); QPR/Oxford/Watford/Sunderland/Norwich ground records.

## Next batch ideas
1. England 1986-87 to 1989-90: Liverpool 1988 and 1990, Arsenal 1989 (Anfield), Hillsborough (15 Apr 1989) and the Taylor Report, the 1986 and 1990 World Cup squads.
2. Grounds and clubs of this period: Heysel, Valley Parade, Vicarage Road, Carrow Road, Loftus Road, Goldstone Ground, Manor Ground (Oxford).
3. League Cup/FA Cup routes and semi-finals 1983-86, and the Scotland/Wales/Ireland 1982-86 sides.

## Fold (R-211, 2026-12-02)
- `incoming/R-211/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 73 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 157 new, 0 identical, 6 differing, 0 squads unioned
- `seasons/1982-83/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1983-84/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1984-85/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985-86/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alexandre-czerniatynski-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonin-panenka-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bruno-conti-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `erwin-vandenbergh-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jacky-munaron-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `norman-whiteside-1965` differs from the top-level record (top-level kept, sources/notes merged)
