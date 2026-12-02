# R-169 research: England 1958-59 to 1961-62 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-169`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1958-59 to 1961-62, FA Cup final pages 1959-62, 1960-61 and 1961-62 Football League Cup, 1961-62 European Cup, Jimmy Hill, Johnny Haynes, Accrington Stanley F.C. (1891), Terry Dyson), rsssf.org `tablese/eng-intres50.html` and `eng-intres60.html` (England XIs with clubs, captain, referee, crowd) and the Wikidata SPARQL endpoint (exact en label, footballer; birth, birthplace, clubs). No curl. Fetch summaries are a small model's read of the page, so every table was typed from the read and checked in code.

## Counts
- `era/events.json` 58 new: 16 champion events (First to Fourth, 1958-59 to 1961-62) each with the FULL table; 4 FA Cup finals 1959-62 with both XIs, captains, managers, scorers, routes/semi-finals; Football League Cup finals 1960-61 (Aston Villa-Rotherham, both legs, semi-finals) and 1961-62 (Norwich-Rochdale, surnames-only XIs); abolition of the maximum wage (Jan 1961) and Haynes' 100 pounds a week; Accrington Stanley's resignation (11 Mar 1962); 4 Tottenham European Cup 1961-62 ties with both legs; 29 England internationals 4 Oct 1958 to 20 May 1962 with the England XI (World Cup matches and qualifiers skipped).
- `people.json` 78 new (all with a Wikidata birth except Terry Dyson, from his Wikipedia page).
- `seasons/1958-59..1961-62/squads.json` 8 squads: the two XIs of each FA Cup final (XI only, `ground` where staged: City Ground, Molineux, Ewood Park, White Hart Lane, Filbert Street, Turf Moor; Luton Town without a ground; Leicester City = staged `leicester-fosse`).
- No clubs, grounds or core corrections.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths; 44 for the 1961-62 Fourth, 23 clubs), 2W+D = points, goals for = goals against over the division, wins = losses, points descending and level clubs in goal-average order. All passed on the first typing (Wolves 1959, Burnley 1960, Tottenham 1961, Ipswich 1962).

## Conflicts and flags
- England v Sweden: RSSSF as read prints 28/10/1958 between 17/10/1959 and 18/11/1959; staged 28 Oct 1959. Its XI as read equals the Wales XI of 17 Oct 1959 (possible read error). The 17 Oct 1959 referee is not reliably read (the reads gave Morgan (Canada), copied from the line above), so none staged as fact.
- Printed names vs staged: Ted Hopkinson = Eddie Hopkinson, Ronald Baynham = Ron Baynham, Joseph Baker = Joe Baker, Michael McNeil = Mick McNeil, Kenneth Brown = Ken Brown, Edwin Holliday (Eddie), Chic Thomson = Wikidata Charlie Thomson, Bobby McKinlay = Bob McKinlay, Derek Clapton = Danny Clapton, referee Guique = Guigue.
- Country ids in scopes: Northern Ireland as `ireland`, USA `united-states`, Yugoslavia `serbia`, Czechoslovakia `czech-republic`, USSR `ussr` (as the validator accepts).
- John Connelly: Wikidata gives 1938-06-18 and 1938-07-18; year staged. Existing staged ids NOT reused for the wrong man: jimmy-murray-1933 (Edinburgh), tommy-wilson-1865, bobby-smith-1865, john-white-1865, cliff-jones-1865, joe-baker-1865, john-angus-1865, bill-brown-1865.
- 1961-62 Spurs preliminary round: the two reads label the legs differently (13 Sep Chorzow 4-2; 20 Sep White Hart Lane 8-1); staged Chorzow first, aggregate 10-5 fits.
- FA Cup finals 1959-62: all four print the XIs under swapped or missing headings (assigned by scorers and managers); no positions printed. 1960: the page does not say which manager was which; 1961 and 1962: Leicester and Burnley XIs under the Tottenham heading and vice versa.
- Max wage: the Wikipedia article "Maximum wage in English football" is a 404, and the Hill/Haynes pages give only "January 1961" (no day, no strike threat, no payer); staged as month certainty with a placeholder day. Accrington: the page says the 1961-62 record was expunged; the 1961-62 Fourth Division table therefore has 23 clubs.
- Gerry Hitchens, Warren Bradley, Bobby Smith, Dave Whelan, John Bray, Howard Riley: Wikidata gives no usable birthplace (blank or a county).
- Des Horne (born Durban) and Bill Whare (Guernsey) staged england (club side), as in R-162.

## Gaps
- Champion dates (only season dates); FA Cup semi-finals and earlier rounds beyond the routes printed; League Cup final XIs for Villa/Rotherham (not on the page), Norwich/Rochdale XIs are surnames only (no squads staged); Tottenham European Cup line-ups; re-election votes of 1959 (Peterborough's election), the Third/Fourth Division clubs' squads; the Jan 1961 maximum wage dates (League vote, PFA strike ballot); Wikipedia "Maximum wage in English football" 404.
- The 1958 and 1962 World Cup matches and qualifiers (other lanes).

## Next batch ideas
1. England 1962-63 to 1965-66 (Ramsey's first matches, 1966 prelude, FA Cup finals 1963-66 with XIs, Home Championship).
2. Wage and transfer markers 1958-62: Denis Law, Jimmy Greaves to AC Milan, Haynes's wage, Bury and Leicester price lists; PFA 1960-61 strike ballot (the League vote date) from a page that prints them.
3. The Third/Fourth Division clubs of 1958-62 as staged clubs (Peterborough United, Accrington, Gateshead, Workington) with grounds.

## Fold (R-169, 2026-12-02)
- `incoming/R-169/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 55 new, 0 identical, 3 differing, 0 squads unioned
- `people.json`: 74 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1958-59/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1959-60/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1960-61/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1961-62/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - era/events.json: `press-1958-1004-northern-ireland-v-england` differs from the top-level record (top-level kept, sources/notes merged)
  - era/events.json: `press-1958-1022-england-v-ussr` differs from the top-level record (top-level kept, sources/notes merged)
  - era/events.json: `press-1958-1126-england-v-wales` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `derek-dougan-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-brown-1931` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maurice-norman-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-smith-1933` differs from the top-level record (top-level kept, sources/notes merged)
