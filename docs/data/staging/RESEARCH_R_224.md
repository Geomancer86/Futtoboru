# R-224 research: England 1990-91 to 1993-94 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-224`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1990-91 to 1993-94, FA Premier League 1992-93 and 1993-94, History of the Premier League, Football League play-off pages 1991-94, FA Cup finals 1991-94, League Cup finals 1991-94, 1991 and 1994 Cup Winners' Cup finals, 1991 European Super Cup), rsssf.org `tablese/eng-intres90.html` (England line-ups, read in several passes) and the Wikidata SPARQL endpoint (exact en label, footballer, birth, a club of the match in the man's club list). No curl; no dead site met. Fetch summaries are a small model's read; all 16 league tables were typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 72: 16 champion events with the FULL table each (four divisions or tiers in each of the four seasons: First 1990-91 and 1991-92, Premier League 1992-93 and 1993-94, and the Football League divisions below); the 1990-91 First Division table carries the printed 2-point deduction for Arsenal and 1-point deduction for Manchester United (the Old Trafford brawl, as the page words it; totals checked in code); 12 play-off events (every leg, final, scorers and attendances as printed); the Premier League founding event (20 February 1992 and the 22 founders, as the history page prints them); 5 FA Cup final events (1991, 1992, 1993 first match and replay, 1994) with both XIs; 4 League Cup finals; the 1991 Cup Winners' Cup final (Manchester United 2-1 Barcelona, Rotterdam), the 1991 Super Cup (United 1-0 Red Star) and the 1994 Cup Winners' Cup final (Arsenal 1-0 Parma, Copenhagen), each with XIs; 31 England internationals from 12 Sep 1990 to 22 May 1994 with the RSSSF XI (Euro 1992 qualifiers and the finals in Sweden included; every World Cup match and qualifier skipped).
- `people.json` 67 new, all Wikidata births with a match-club in the man's club list. Existing men reused (about 100, e.g. `malachy-donaghy-1957` for Mal Donaghy, `jan-molby-1963`).
- `seasons/1990-91..1993-94/squads.json` 13 squads (one per club and season, XIs + substitutes + named unused substitutes of the finals staged; `ground` set for each).
- No new clubs or grounds were needed (all clubs and grounds already in core/staging).

## Tables checked in code
All 16 tables: W+D+L = 38 (First 1990-91, 20 clubs), 42 (First 1991-92, the Premier League and the 22-club Third Divisions of 1992-93 and 1993-94), 46 (24-club divisions); points = 3W+D less printed deductions; goals for = goals against; wins = losses; points descending. The 1991-92 Fourth Division has 22 clubs (Aldershot folded, record expunged, not in the table); the 1992-93 Third Division has 22 (Maidstone United resigned, no matches).

## Conflicts and flags
- Swapped line-up headings (assigned by scorers and managers): FA Cup 1991, 1992, 1993 (both), 1994; League Cup 1992, 1993, 1994; Cup Winners' Cup 1991; Super Cup 1991.
- FA Cup 1991: the page's scorer list gives Tottenham three entries (Lineker 31', Stewart 55', Walker o.g. 94') for a 2-1 score and the body says Lineker's penalty was saved; staged as printed with the conflict stated.
- 1991-92 Third Division: the table marks four clubs relegated while the infobox says none.
- 1993 First Division play-off semi: the page prints the first leg venue as City Ground, Nottingham (staged as printed). 1992 Fourth and 1993 Third Division finals: scorers printed without a team attribution (staged as printed).
- RSSSF: the 21 May 1991 USSR match prints four goals for a 3-1 score (Wright own goal listed); 25 Mar 1992 and others carry 14-16 names; the XI is the unmarked 11 (checked in code), uncertain, and the page does not say whom each substitute replaced; a leading `M` before Gary Stevens is unexplained; Darren Anderton's club is misprinted as his own name on 22 May 1994 (staged as printed); Neil Webb's goal v Hungary also appears as an own goal on the page.
- Country for each new man is the nation of his club (England), as in R-216; foreign men (Schmeichel, Kharine, Cantona...) therefore read `england`.
- The 1994 League Cup final prints surnames only: no squad entries were made for it.
- Same-name men: Wikipedia article titles in people sources are assumed from the name (disambiguated titles may differ); the Wikidata match used the club list to separate the Paul Williams, Rob Jones, Paul Stewart, Brett Williams, John Spencer and John Jensen entries.
- The Premier League founding date (20 Feb 1992) and the 27 May 1992 resignation come from the History page's read as printed; neither verified elsewhere.
- Champion events are dated 30 April of the closing year as season-end placeholders (`dateCertainty: season`), as in R-216; no clinch date was read.

## Gaps
- Foreign finalists (Barcelona, Red Star, Parma) have XIs in event notes only, no squad entries. Aston Villa (League Cup 1994) and Manchester United's 1994 League Cup XI only by surname.
- League clinch dates (placeholders); FA Cup and League Cup semi-finals other than as printed in the routes; Premier League first-day fixtures; Old Trafford brawl details (page gives one sentence); England opponents' XIs; the 21 May 1991 and later England line-ups not cross-checked on a second page.
- The 1990 and 1994 World Cup matches (other lanes), Scotland, Wales and Ireland 1990-94.

## Next batch ideas
1. England 1994-95 to 1997-98 (Blackburn 1995, the Bosman ruling, Euro 96).
2. Scotland, Wales and Ireland 1990-94 (Scottish Premier Division, Scottish Cup and League Cup finals, internationals incl. Euro 1992).
3. Grounds of the period: Taylor Report rebuilding, Highbury, Selhurst Park, Ewood Park, Roker Park, Hillsborough.

## Fold (R-224, 2026-12-02)
- `incoming/R-224/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 72 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 63 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1990-91/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1991-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1992-93/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1993-94/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `dmitri-kharine-1968` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-harkes-1967` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-sheridan-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roland-nilsson-1963` differs from the top-level record (top-level kept, sources/notes merged)
