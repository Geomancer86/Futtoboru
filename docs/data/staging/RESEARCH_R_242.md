# R-242 research: England 1998-99 to 2001-02 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-242`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (FA Premier League and Football League division pages 1998-99 to 2001-02, Football League play-offs 1999-2002, FA Cup finals 1999-2002, League Cup finals 1999-2002, 1999 Champions League final, 2000 and 2001 UEFA Cup finals, UEFA Super Cups 1998, 1999, 2001, 1999 Intercontinental Cup, club-in-Europe pages of Manchester United, Chelsea, Leeds United, Liverpool and Arsenal, Wembley Stadium (1923), Sven-Goran Eriksson, Euro 2000 qualifying Group 5), rsssf.org `tablese/eng-intres95.html` and `eng-intres00.html` (England line-ups) and the Wikidata SPARQL endpoint (exact English label, footballer, birth; 4 batches of 45-48 labels plus one of 6, URLs under 2000 characters). No curl. No dead site met. Fetch summaries are a small model's read; its read is not a transcription, so every score, scorer and attendance is unverified. Only the first 100,000 characters of each long page were read.

## Counts
- `era/events.json` 95: 16 champion events with the FULL table each (Premier League, First, Second, Third Division 1998-99 to 2001-02; the printed 9-point deduction for Chesterfield in 2000-01 Third Division; every total checked in code); 12 play-off events (every leg, scorers, venues, attendances, referees as printed; penalty takers); 4 FA Cup finals and 4 League Cup finals with both XIs, subs and routes; the 1999 Champions League final (Manchester United 2-1 Bayern Munich, Camp Nou, both XIs), the 2000 UEFA Cup final (Galatasaray v Arsenal, penalties, both XIs), the 2001 UEFA Cup final (Liverpool 5-4 Alaves, golden goal, both XIs); the 1998, 1999 and 2001 Super Cups and the 1999 Intercontinental Cup (both XIs each); 15 club-in-Europe summary events (Manchester United 1998-2001, Chelsea 1998-2002, Leeds United 1998-2002, Liverpool and Arsenal where the pages printed them); 32 England internationals 5 Sep 1998 to 26 May 2002 with the RSSSF XI (Euro 2000 qualifying incl. the Scotland play-off, the three Euro 2000 finals matches; World Cup qualifiers, the 7 Oct 2000 Germany match and the 2002 World Cup skipped); the Euro 2000 Group 5 table; the old Wembley's last match and closure; Eriksson's appointment (first foreign England manager).
- `people.json` 142 new (134 with a Wikidata birth, 8 placeholders: Kanu, Lauren, Marcelo, Sylvinho, Yordi (printed with one name only); Jonathan Woodgate, Michael Gray, Seth Johnson (no page I read places them at a club)). About 110 existing men reused (one man = one id).
- `seasons/1998-99..2001-02/squads.json` 19 squad entries (finals' XIs, subs and unused subs of the English clubs; one entry per club per season, finals merged; `ground` set).

## Tables checked in code
All 16 tables: W+D+L = 38 (Premier League) or 46; points = 3W+D less printed deductions; goals for = goals against over the division; wins = losses; points descending.

## Conflicts and flags
- Swapped or misplaced line-up headings (assigned by players, managers): FA Cup 1999-2002, League Cup 1999-2002, 2000 UEFA Cup final, 1998 Super Cup, 1999 Intercontinental Cup.
- 2002 Third Division play-offs: the division page's fetch read gave a final Cheltenham v Hartlepool; the play-off page prints the semi-final (Cheltenham v Hartlepool, 5-4 on penalties) and the final Cheltenham 3-1 Rushden & Diamonds. The play-off page is staged. 2001 Third Division final venue: Wembley on the division page, Millennium Stadium on the play-off page (staged as Cardiff, flagged). 2000 play-off leg labels were scrambled in the fetch read; scores fit the aggregates.
- 1999 Champions League final route: the final page lists Obilic in the second qualifying round (5-1), the Manchester United page only LKS Lodz. Both printed.
- 2001-02 Liverpool v Bayer Leverkusen: the page's printed aggregate disagrees with the leg scores; both printed.
- League Cup 1999 route table was garbled; 2001 final venue and Birmingham/Liverpool line-up headings swapped.
- RSSSF: the first file (1998-99, 1999-2000) prints England names with `>` for substitutes without naming whom they replaced; the second file pairs them. XIs are the unmarked names (11, checked in code). Aug 2001 v Netherlands: the fetch printed number 11 as Hargreaves on at 46' and Barmby off at 46'; Barmby staged as the starter, flagged. Feb 2001 v Spain subs Ball and McCann are printed with surnames only: kept in the event note, no person record. Opponents' scorer names are surnames as printed.
- Malta v England 3 Jun 2000: the fetch read printed the Malta goal as an own goal by Richard Wright (England's keeper); garbled, not resolved.
- Eriksson: signing 'October 2000' (no day); infobox start 12 Jan 2001 v text June 2001; staged as a month placeholder. Keegan's resignation date is not printed on the pages read.
- European events carry no match dates (the club pages print none): dated to the season end as a placeholder.
- Wikidata: same-name rows resolved by club overlap (Danny Mills b. 1977, Danny Murphy b. 1977 (staged `danny-murphy-1922` is another man), Joe Murphy b. 1981 Tranmere, Andy Thompson b. 1967 Tranmere, Gary Jones b. 1975 Tranmere, Simon Davies b. 1979 Tottenham, Steve Harper b. 1975, Chris Armstrong b. 1971, Ian Marshall b. 1966, Michael Johnson b. 1973, John Curtis b. 1978, Mark Wilson b. 1979, Martin Taylor b. 1979). Wikipedia article titles assumed from the name. Wikidata row for Gus Poyet and Robert Pires from a label query (Pires staged as printed on the page). Country = the nation of his club (England) as in R-231; name forms unified (Gus Poyet, Phil Neville, Nick Barmby, Rob Lee). `albert-ferrer-1865` and `marcel-desailly-1865` are duplicates of the dated ids (a dedupe candidate for the PM).

## Gaps
- Arsenal 1998-99 Champions League group and per-match scores for 1999-2002 (page list cut off); Liverpool 1998-2001 ties; Newcastle, Ipswich, Aston Villa, Leicester, Tottenham, Celtic-style other English clubs' European ties; Euro 2000 matches not involving England; England opponents' XIs; semi-finals and quarter-finals of the cups beyond the printed routes; league clinch dates (placeholders) except 8 May 2002; 1998 Charity Shield and 2000 Charity Shield.
- England squads not staged as squads (internationals have no national-team squad shape in staging; XIs are in event notes).

## Next batch ideas
1. Scotland, Wales and Ireland 1998-2002 (Scottish Premier League, Old Firm, Scottish Cup finals, internationals).
2. English clubs' remaining European ties 1998-2002 (Arsenal, Newcastle, Ipswich, Aston Villa, Leicester, Tottenham) with per-leg scores and England's Euro 2000 non-England matches.
3. Grounds of the period: Reebok, Pride Park, Stadium of Light, Millennium Stadium, McAlpine (not staged here; `ground` ids reused from core/staging).

## Fold (R-242, 2026-12-02)
- `incoming/R-242/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 95 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 130 new, 0 identical, 12 differing, 0 squads unioned
- `seasons/1998-99/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1999-2000/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2000-01/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2001-02/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `allan-nielsen-1971` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `boudewijn-zenden-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `espen-baardsen-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jaap-stam-1972` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-floyd-hasselbaink-1972` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `matt-elliott-1968` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `quinton-fortune-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-pires-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ronny-johnsen-1969` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `silvio-maric-1975` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `slavisa-jokanovic-1968` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thierry-henry-1977` differs from the top-level record (top-level kept, sources/notes merged)
