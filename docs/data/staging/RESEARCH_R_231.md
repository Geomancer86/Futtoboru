# R-231 research: England 1994-95 to 1997-98 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-231`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (FA Premier League 1994-95 to 1997-98, Football League 1994-95 to 1997-98, Football League play-offs 1995-98, FA Cup finals 1995-98, League Cup finals 1995-98, 1995 and 1998 UEFA Cup Winners' Cup finals, Bosman ruling, History of the Premier League, Riverside Stadium, club-in-Europe pages of Manchester United, Chelsea, Newcastle United, Liverpool, Arsenal), rsssf.org `tablese/eng-intres90.html` and `eng-intres95.html` (England line-ups) and the Wikidata SPARQL endpoint (exact English label, footballer, birth, a club of the match in the man's club list; batches of 22 labels, URLs about 1000 characters). No curl; no dead site met. Fetch summaries are a small model's read. All 16 league tables were typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 81: 16 champion events with the FULL table each (Premier League, First, Second and Third Division in each of the four seasons; printed deductions Middlesbrough 3 (PL 1996-97), Brighton 2 (Third 1996-97) and Leyton Orient 3 (Third 1997-98), totals checked in code); the Premier League reduction 22 to 20 (1995) and the Bosman ruling (15 Dec 1995) as events; 12 play-off events (every leg, scorers, venues, attendances and referees as printed); 4 FA Cup finals and 4 League Cup finals (the 1997 replay in the same event's note) with both XIs; the 1995 Cup Winners' Cup final Arsenal 1-2 Real Zaragoza and the 1998 final Chelsea 1-0 VfB Stuttgart with both XIs; 7 events on English clubs in Europe (Manchester United 1994-95 to 1997-98, Chelsea 1994-95, Newcastle United, Liverpool); 34 England internationals from 7 Sep 1994 to 29 May 1998 with the RSSSF XI (Euro 96: all five England matches including the semi-final v Germany on penalties; every World Cup qualifier and the 1998 World Cup skipped).
- `people.json` 134 new (130 with a Wikidata birth, 4 placeholders: Emerson, Alex Manninger, Hamilton Ricard, Temuri Ketsbaia; no usable Wikidata row for the exact label with the club). David Hillier and Jason Wilcox: Wikidata gave two conflicting full dates, year only staged. About 70 existing men reused (one man = one id).
- `seasons/1994-95..1997-98/squads.json` 16 squads (XIs, substitutes and named unused substitutes of the finals staged; `ground` set for each).
- `grounds.json` 1: `riverside-stadium` (opened 26 Aug 1995, original capacity 30,000 as the page's text prints it; coordinates from the page).
- `proposed/staging_corrections.json` 2: `dan-petrescu-steaua-bucuresti-1865` born 1967-12-22 (Wikidata, Chelsea in his club list), confidence unverified; the id is reused.

## Tables checked in code
All 16 tables: W+D+L = 42 (Premier League 1994-95 and the 22-club Third Division 1994-95), 38 (Premier League 1995-98) or 46 (24-club divisions); points = 3W+D less printed deductions; goals for = goals against; wins = losses; points descending.

## Conflicts and flags
- Swapped or misplaced line-up headings (assigned by scorers, managers, captains): FA Cup 1995, 1996, 1997, 1998; League Cup 1995, 1996, 1997, 1998; Cup Winners' Cup 1995 and 1998.
- FA Cup 1995: the match table has Ferguson replacing Rideout at 51' while the text says Amokachi came on for Rideout; staged as the table. FA Cup 1997: Ravanelli off 21 (text) or 24' (table).
- 1996 FA Cup final: the route to the final was not on the part of the page read (missing). Only the first 100,000 characters of each long page were read.
- 1996-97 Third Division: Wigan and Fulham both 87 points, Wigan printed as champions (tiebreak not named). 1994-95 Third Division: nobody relegated (Exeter kept their place as the page prints). The page marks the 1995-96 First Division section as disputed.
- League Cup 1997 replay XIs differ and are in the event note only; squad entries use the first match.
- RSSSF: England line-ups are the unmarked names (11 in 33 of 34 matches, checked in code; 26 May 1996 v Hong Kong League XI, labelled unofficial, shows only 10 unmarked names and is flagged); the page does not say whom each substitute replaced. The fetch read printed Alan Shearer's club as Liverpool on 16 Nov 1994 (staged as printed, flagged). Penalty shoot-out takers as printed.
- Country for each new man is the nation of his club (England), as in R-224/R-216.
- Same-name checks: `andy-gray-1964` (Leeds) and `mark-wright-1963` (Liverpool) chosen of two staged men; Tommy Johnson (b. 1971) and Juninho Paulista (b. 1973, `juninho-paulista-1973`) are new men (the staged `tommy-johnson-1901` and `juninho-1958` are different men). Name forms unified: Phil Neville, Rob Lee, Matt Le Tissier (RSSSF prints Philip, Robert, Matthew).
- Wikipedia article titles in people sources are assumed from the name.
- European events carry no match dates (the pages print none): dated to the season end as a placeholder; the 1998 Newcastle/Liverpool entries are summaries only.

## Gaps
- Euro 96 matches not involving England (a later lane); World Cup qualifiers and 1998 World Cup (skipped by instruction). England opponents' XIs not staged.
- Real Zaragoza and VfB Stuttgart XIs only in event notes; Liverpool 1995-98 European ties without per-leg scores; Arsenal's European ties 1995-98 not read (the page's list was cut off before those seasons); Chelsea 1995-97; English clubs' UEFA Cup runs other than Newcastle and Manchester United.
- Semi-finals and quarter-finals of the cups beyond the printed routes; league clinch dates (placeholders).
- Replay XI men without a squad entry: Jamie Lawrence (Leicester City, 1997 League Cup replay).

## Next batch ideas
1. Scotland, Wales and Ireland 1994-98 (Scottish Premier Division, Scottish Cup and League Cup finals, internationals incl. Euro 96).
2. Euro 96 non-England matches and the English clubs' remaining European ties 1994-98 (Arsenal, Chelsea, Liverpool, Aston Villa, Leeds) with per-leg scores.
3. Grounds of the period: Riverside, Stadium of Light, Reebok, Pride Park, McAlpine; all-seater rebuilding.

## Fold (R-231, 2026-12-02)
- `incoming/R-231/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 81 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 126 new, 0 identical, 8 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1994-95/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1995-96/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1996-97/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1997-98/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `daniel-amokachi-1972` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ed-de-goey-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frode-grodas-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gary-kelly-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gianfranco-zola-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jason-mcateer-1971` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marc-overmars-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `phil-babb-1970` differs from the top-level record (top-level kept, sources/notes merged)
