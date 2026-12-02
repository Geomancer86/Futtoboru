# R-175 research: England 1962-63 to 1965-66 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-175`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1962-63 to 1965-66; FA Cup final pages 1963-66; Football League Cup season pages 1962-63 to 1965-66; 1963 and 1965 Cup Winners' Cup final pages and season pages; "1962-63 ... 1965-66 in English football"; Alf Ramsey; George Eastham; Retain and transfer system; Professional Footballers' Association), rsssf.org `tablese/eng-intres60.html` and the Wikidata SPARQL endpoint (exact en label, footballer, birth, birthplace, clubs). No curl. Fetch summaries are a small model's read of the page; every table was typed from the read and checked in code.

## Counts
- `era/events.json` 63: 16 champion events (all four divisions, 1962-63 to 1965-66) each with the FULL table; 4 FA Cup finals with both XIs (positions, captains, managers, scorers, semi-finals); 4 League Cup finals (both legs, semi-finals; 1966 surnames-only XIs); the Eastham judgment; Ramsey's appointment; 35 England internationals 20 Oct 1962 to 4 May 1966 with the England XI; the 1963 and 1965 Cup Winners' Cup finals with both XIs.
- `people.json` 98 new (Wikidata births; George Eastham from Wikipedia).
- `seasons/1962-63..1965-66/squads.json` 11 squads: the XIs of the four FA Cup finals (with `ground`), Tottenham's 1963 and West Ham's and 1860 Munich's 1965 Cup Winners' Cup final XIs.
- `proposed/staging_corrections.json`: jim-gabriel-1865 born 1940-10-10 (the Everton man named in the 1966 final).

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), 2W+D = points, goals for = goals against, wins = losses, points descending and level clubs in goal-average order. All passed. Champions: Everton 1963, Liverpool 1964 and 1966, Manchester United 1965 (Second: Stoke, Leeds, Newcastle, Manchester City; Third: Northampton, Coventry, Carlisle, Hull; Fourth: Brentford, Gillingham, Brighton, Doncaster).

## Conflicts and flags
- Eastham v Newcastle: the brief says 4 July 1963, but no page read prints a day (George Eastham, Retain and transfer system, PFA and Wilberforce pages give "1963", report [1964] Ch 413; the case article title is a 404). Staged as year certainty with 1 January as placeholder day. Same-name father George Eastham Sr is staged as george-eastham-1914; the Arsenal man is george-eastham-1936.
- 1964-65 League Cup: the League Cup page prints the second leg on 5 April 1965, "1964-65 in English football" prints 15 April; 5 April staged.
- Ramsey: agreed 25 October 1962, formally took over 1 May 1963; the two pages disagree on his first match (the 1962-63 page: charge from 27 Feb 1963 (France, a Nations' Cup qualifier, skipped); the Ramsey page: first match overall v Czechoslovakia 29 May 1963).
- England matches skipped: France 27 Feb 1963 (European Nations' Cup qualifier) and the June-July 1966 pre-World Cup tour (outside the brief's May 1966). RSSSF reads with 12 England names (substitution markers): USA 27 May 1964, Spain 8 Dec 1965, West Germany 23 Feb 1966 (starting eleven uncertain, flagged in the events). Printed names: Robert Thompson = Bobby Thomson, Michael Bailey = Mike Bailey, Michael Jones = Mick Jones, Roger/Robert Tambling = Bobby Tambling.
- 1964 Argentina match is printed with England as the home side in Rio; Dublin 1964 is the Republic of Ireland (country id `ireland`); East and West Germany as `germany`; Yugoslavia `serbia`; Czechoslovakia `czech-republic`.
- FA Cup finals: 1964, 1965 and 1966 print the XIs under swapped or missing headings (assigned by scorers and managers); 1963 is correct. The 1966 route table shows one 2-0 v Chelsea at Villa Park without saying for which finalist. The 1965 final scorers/minutes and the 1966 "trailed 2-0 in the 57th" come from the pages as read.
- Cup Winners' Cup: both finals print the XIs under swapped or missing headings (assigned by flags, names and managers). Atletico Madrid's XI is surnames only (no squad staged; no staged Atletico Madrid club). Routes only partly read (Spurs v Rangers 8-4; West Ham v Gent, Lausanne).
- Staged ids not reused for the wrong man: tommy-wright-1928, jimmy-melia-1865, freddie-hill-1914, george-ross-1865, bob-thomson-1865, core john-bond-1865 (South Shore), alex-scott-1936 and alex-young-1937 are the Everton men (reused).
- Wikidata: Gerry Young is labelled "Gerald Young" (Q5549702); John Fantham's birthplace is "England"; Geoff Strong's "Northumberland" (county).

## Gaps
- Champion dates for 10 of 16 tables (season only); League Cup final XIs 1963-65; FA Cup earlier rounds; Atletico Madrid first names; squads beyond the final XIs; the Eastham day; Spurs 1962-63 and West Ham 1964-65 routes in full; Ramsey's squad selection details.
- The 1966 World Cup squad and the 1966 FA Charity Shield are outside the batch.

## Next batch ideas
1. England 1966-67 to 1969-70 (League Cup first Wembley single final 1967, 1968 European Cup, Manchester United).
2. Scotland 1962-66 (Dundee 1962, Kilmarnock 1965, Rangers, Celtic's 1965 start under Stein) and the Scottish Cup finals.
3. Wage and transfer markers 1960-66 (Law to Torino 1961 and back, Greaves to Milan, the Football League's 1963 retain-and-transfer changes), plus the Third and Fourth Division clubs as staged clubs.

Note: the lane wrote scratch files into the shared temp folder (`look.py`, `show.py`, `chk*.py`, `names.txt`) overwriting same-named scratch of other lanes before switching to its own `r175` folder; no repo files were affected.

## Fold (R-175, 2026-12-02)
- `incoming/R-175/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 96 new, 0 identical, 2 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1962-63/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1963-64/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1964-65/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alan-peacock-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-eastham-1936` differs from the top-level record (top-level kept, sources/notes merged)
