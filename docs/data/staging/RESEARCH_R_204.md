# R-204 research: England 1978-79 to 1981-82 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-204`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1978-79 to 1981-82; FA Cup final pages 1979-82; League Cup final pages 1979-82; European Cup final pages 1978-82; 1981 UEFA Cup final; 1980 Cup Winners' Cup final; AZ Alkmaar), rsssf.org `tablese/eng-intres70.html` and `eng-intres80.html` (England line-ups, read in two passes because the fetch summary will not quote a page verbatim) and the Wikidata SPARQL endpoint (exact en label, footballer, birth, club list, 9 batches of 20 labels). No curl. Fetch summaries are a small model's read; all 16 league tables were typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 66: 16 champion events (Liverpool 1979 and 1980, Aston Villa 1981, Liverpool 1982 in the First; Crystal Palace, Leicester, West Ham, Luton Second; Shrewsbury, Grimsby, Rotherham, Burnley Third; Reading, Huddersfield, Southend, Sheffield United Fourth), each with the FULL table; FA Cup finals 1979, 1980, 1981 (first match and replay), 1982 (first match and replay) with XIs; League Cup finals 1979, 1980, 1981 (final and replay at Villa Park), 1982; European Cup finals 1978 (Liverpool 1-0 Club Brugge, Wembley), 1979 (Forest 1-0 Malmoe), 1980 (Forest 1-0 Hamburg), 1981 (Liverpool 1-0 Real Madrid), 1982 (Villa 1-0 Bayern); 1981 UEFA Cup final both legs (Ipswich 3-0, 2-4 at AZ); 1980 Cup Winners' Cup final (Arsenal 0-0 Valencia, 4-5 on penalties); 31 England internationals 20 Sep 1978 to 29 May 1982 with the XI from RSSSF (Euro 1980 qualifiers and the three Euro 1980 finals matches in Italy included; every World Cup qualifier, the 1982 finals and the unofficial Bilbao match skipped).
- `people.json` 162 new (149 Wikidata births, 13 placeholders: Bernard Verheecke, Arne Akesson, Agustin, Angel, Miguel Angel, Richard van der Meer, Jos Jonker, Rick Talan, Carlos Santiago Pereira, Jose Carrete, Manuel Botubot, Ricardo Arias, Angel Castellanos). Existing men reused (about 120), e.g. `david-watson-1946`, `eddie-krieger-1865`, `jimmy-nicholl-1956`, `john-robertson-1953`, `andy-gray-1955`, `phil-parkes-1950`, `daniel-de-cubber-1865`, `isidro-real-madrid-1865`.
- `clubs.json` 1 new: `az-67` (founded 10 May 1967 by merger, Wikipedia AZ page).
- `seasons/1977-78..1981-82/squads.json` 25 squads (one per club and season, union of the XIs, substitutes and named unused substitutes of that club's finals; `ground` where staged): staged club ids `newton-heath` = Manchester United, `ardwick` = Manchester City, `royal-arsenal` = Arsenal, `madrid-fc` = Real Madrid.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), points = 2W+D (3W+D in 1981-82), goals for = goals against, wins = losses, points descending; the only deductions are the two printed ones in 1981-82 (Bristol Rovers, Mansfield Town: 2 points each).

## Conflicts and flags
- Swapped line-up headings (assigned by managers, captains and names): FA Cup 1979, 1980, 1981 (both matches), 1982 (both); League Cup 1980, 1981 (both), 1982; European Cup 1979, 1980, 1982; UEFA Cup 1981 (both legs).
- England XIs: the XI is the unmarked names of RSSSF (11 in all 31 matches), flagged uncertain; the pages do not say whom each substitute replaced. Read through a summarising fetch tool: wrong names are possible.
- Routes: none printed on the FA Cup final pages 1979-81; League Cup 1981 route has few scores; the League Cup 1982 route table interleaves both clubs and was not staged; Cup Winners' Cup 1980 and European Cup 1979, 1980, 1982 pairings are the read's inference from the layout of the route tables (noted on each event).
- Club Brugge 1978: the page says Raoul Lambert's inclusion "never materialised" yet prints him as a substitute: staged as printed, flagged. European Cup 1981: Real Madrid men are printed by single name or surname only (placeholders where no Wikidata match with a club-list hit). 1979 Forest: Wikidata Q-ids for namesakes were told apart by club list (two Peter Wards, two Jan Peters, three Pablo Rodriguez); Jan Peters = AZ man (b. 1954).
- Discrepancies on the pages: Robertson 20' vs 21' (1980), Kennedy 82' vs 81' (1981), Rimmer 9' vs after ten minutes (1982), Wark 32' vs 38' (UEFA 1981 leg 2). Fourth Division re-election lists 1978-79 (Darlington) and 1979-80 (Hereford) unclear on the pages.
- 1982 League Cup XI printed with surnames only in the fetch read; first names assumed from the sides (Alan Kennedy, not Ray Kennedy) - flagged.
- Country for each man is the nation of his club or national side (nationality not read), as in R-191/R-198.
- No staged ground for Club Brugge (Jan Breydel), QPR (Loftus Road), AZ (field omitted).

## Gaps
- FA Cup routes 1979-81; League Cup 1982 route; substitution minutes in most League Cup finals; Euro 1980 opponents' XIs; the Wikidata-less placeholders above; the World Cup qualifiers and the 1982 finals (a later lane).

## Next batch ideas
1. England 1982-83 to 1985-86 (the 1982 World Cup is a later lane): Liverpool, Everton, Heysel (1985 European Cup final).
2. Real Madrid 1980-81 and the Spanish squad of Euro 1980 (surname-only men above need Spanish sources).
3. Clubs and grounds: Jan Breydel, Loftus Road, AZ's Alkmaarderhout.

## Fold (R-204, 2026-12-02)
- `incoming/R-204/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 66 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 152 new, 0 identical, 10 differing, 0 squads unioned
- `seasons/1977-78/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1978-79/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1979-80/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980-81/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1981-82/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `ricardo-villa-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `osvaldo-ardiles-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-moller-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roland-andersson-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ingemar-erlandsson-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `magnus-andersson-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `juanito-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `santillana-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `isidoro-san-jose-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugo-hovenkamp-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1977-78/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
