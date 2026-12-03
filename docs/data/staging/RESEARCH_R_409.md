# R-409: PACK A blockers (results CSVs, squads, era events)

Branch `ws/R-R-409`. Reference CSVs go to `docs/data/results_<season>_first.csv` / `_second.csv` (outside incoming); this folder holds people, squads, newcomers and proposed events. `staging.py validate --incoming R-409`: 0 errors. `squad_age_check.py` 0 (it does not read incoming; the build script kept every man aged 16-40 at the season start).

## 1. Results CSVs (1893-94 to 1897-98, both divisions = 10 files)
Source: Wikipedia season pages (results grid + final table, via the fetch tool); dates and attendances from stevesfootballstats.uk where the page prints them. Every CSV was checked in code against the printed final table (P/W/D/L/GF/GA/Pts):
- 1893-94 first/second, 1894-95 first/second, 1895-96 first, 1896-97 first, 1897-98 first/second: table reproduced exactly.
- 1895-96 second: not exact. The grid gives Woolwich Arsenal 6-0 Loughborough (read twice) and Loughborough 2-1 Woolwich; the table prints Loughborough GA 66 and Woolwich GF 58, the grid sums to 67 and 59. The page disagrees with itself; no cell changed.
- 1896-97 second: not exact. Burton Swifts and Walsall: the table prints BRS 9-6-15, GA 61 and WAL 11-4-15, GA 69; the grid sums to 10-5-15, GA 59 and 10-5-15, GA 71. The printed GF/GA columns of the two clubs cannot both come from the two Swifts-Walsall results (1-3 and 5-2 read twice), so the page itself is inconsistent. No cell changed.
- Dates: only the First Division 1893-94 (218 of 240 matches) and 1894-95 (211 of 240) have dates and attendances (stevesfootballstats.uk page text; its list lacks about 22+29 matches, the 1894-95 page text was cut at 25 March 1895, and one printed score (Wolves-West Brom 27 Dec 1894, 1-1) disagrees with the grid so the grid score is kept undated). All other rows have an empty date (the CSV converter accepts that) and only the Wikipedia source; no date was inferred. stevesfootballstats.uk has no page for the other seasons/divisions (404/redirect to an error page) and 1895-96 was already dead in R-406.
- Rows are in date order, undated rows after the dated ones in grid order. Club ids: Manchester City = `ardwick`, Woolwich Arsenal = `royal-arsenal`, The Wednesday = `sheffield-wednesday`, Walsall Town Swifts = `walsall`.

## 2. Squads
Method: Wikidata SPARQL (query.wikidata.org, fetch tool) on full `p:P54/ps:P54` statements with `pq:P580` start (required) and `pq:P582` end, only men with an English Wikipedia article; one query per club. A man is in a season (starting year Y) when start year <= Y and end year >= Y+1 (an open-ended span counts only for its start season); spans are year-resolution so this is "on the club's books", not an appearance record. Names are the article titles. Birth from Wikidata where in 1840-1882 and consistent with age 16-40; otherwise a `<name>-<club>-1865` placeholder (confidence placeholder). Existing staged/core men are reused (same name + same birth, or same name and the man already in a staged/core squad of that club); seven same-id clashes were checked by id + birth year. Nationality is unsourced (club country used, as in earlier batches).
- 144 new men (`people.json`); squads for 25 clubs per season (`seasons/<s>/squads.json`, no `ground` key: club grounds moved in these years and none is read here); `proposed/newcomers_<s>.json` (first season in staging/this batch per man and club).
- Men per club-season (sourced from the Wikidata spans; names reused from staging count in these numbers):
  - 1893-94: ardwick 11, aston-villa 11, blackburn-rovers 9, bolton-wanderers 9, burnley 18, bury 2, darwen 9, derby-county 14, everton 18, gainsborough-trinity 3, grimsby-town 5, leicester-fosse 2, lincoln-city 13, luton-town 2, newton-heath 8, nottingham-forest 8, notts-county 11, preston-north-end 10, royal-arsenal 11, sheffield-united 23, sheffield-wednesday 8, sunderland 8, walsall 5, west-bromwich-albion 8, wolverhampton-wanderers 11
  - 1894-95: ardwick 10, aston-villa 11, blackburn-rovers 11, bolton-wanderers 8, burnley 21, bury 4, darwen 4, derby-county 13, everton 16, gainsborough-trinity 5, grimsby-town 6, leicester-fosse 4, lincoln-city 14, luton-town 2, newton-heath 7, nottingham-forest 8, notts-county 11, preston-north-end 13, royal-arsenal 8, sheffield-united 22, sheffield-wednesday 10, sunderland 4, walsall 4, west-bromwich-albion 9, wolverhampton-wanderers 10
  - 1895-96: ardwick 8, aston-villa 11, blackburn-rovers 12, bolton-wanderers 9, burnley 19, bury 7, darwen 6, derby-county 11, everton 14, gainsborough-trinity 6, grimsby-town 5, leicester-fosse 6, lincoln-city 14, luton-town 3, newton-heath 7, nottingham-forest 8, notts-county 10, preston-north-end 9, royal-arsenal 11, sheffield-united 19, sheffield-wednesday 10, sunderland 4, walsall 4, west-bromwich-albion 9, wolverhampton-wanderers 8
  - 1896-97: ardwick 8, aston-villa 11, blackburn-rovers 13, bolton-wanderers 8, burnley 23, bury 10, darwen 4, derby-county 11, everton 15, gainsborough-trinity 9, grimsby-town 6, leicester-fosse 5, lincoln-city 14, luton-town 3, newton-heath 10, nottingham-forest 11, notts-county 12, preston-north-end 11, royal-arsenal 7, sheffield-united 18, sheffield-wednesday 10, sunderland 5, walsall 7, west-bromwich-albion 11, wolverhampton-wanderers 8
  - 1897-98: ardwick 10, aston-villa 14, blackburn-rovers 12, bolton-wanderers 11, burnley 13, bury 7, darwen 3, derby-county 11, everton 14, gainsborough-trinity 8, grimsby-town 5, leicester-fosse 5, lincoln-city 14, luton-town 6, newton-heath 11, nottingham-forest 13, notts-county 9, preston-north-end 12, royal-arsenal 5, sheffield-united 13, sheffield-wednesday 6, sunderland 5, walsall 5, west-bromwich-albion 11, wolverhampton-wanderers 11
- Still under 11: many clubs above (Wikidata has few men with an article for the small clubs and for Sunderland/Wednesday/Walsall/Darwen/Bury). Not queried (no or few Wikidata P54 statements expected, or not League clubs): burton-swifts, burton-wanderers, crewe-alexandra, rotherham-town, loughborough, blackpool, burslem-port-vale, liverpool, small-heath, middlesbrough-ironopolis, northwich-victoria, accrington, new-brighton-tower and the cup-only clubs.
- Risks: Wikidata P54 spans are not appearance records and some are wrong or duplicated (one man with two birth dates, a 1988/1801 birth, clubs missing a stint); namesakes are matched by name + club/birth only. Treat all as `unverified`.

## 3. Era events
`proposed/era_events.json`: `league-1894-reelection-bottom-three` (`league.reElectionBottom` 3 from 1894-95; sources: Wikipedia 1894-95 and 1896-97 Football League pages; day of the decision not printed anywhere, so announced = effective = 1894-09-01, certainty season; the language-bundle text is in the notes). `league.promotion` TEST_MATCHES 1892-98 needs nothing: core `league-1892-second-division` (verified) sets it from 1892-09-01 and core `league-1898-automatic-promotion` replaces it.

## Next
1. Burton Swifts/Wanderers, Crewe, Rotherham, Loughborough, Blackpool, Port Vale, Liverpool 1894-95, Small Heath, Middlesbrough Ironopolis, Northwich from club history pages (Wikidata thin).
2. Dates for the undated rows (Wikipedia club season pages with fixture lists; stevesfootballstats has no page for these seasons).
3. Re-check the two inconsistent second-division grids/tables against RSSSF or Rothmans.

## Fold (R-409, 2026-12-03)
- `incoming/R-409/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 137 new, 0 identical, 7 differing, 0 squads unioned
- `proposed/era_events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1893-94.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1894-95.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1895-96.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/newcomers_1896-97.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/newcomers_1897-98.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 4 new, 0 identical, 21 differing, 20 squads unioned
- `seasons/1894-95/squads.json`: 9 new, 0 identical, 16 differing, 16 squads unioned
- `seasons/1895-96/squads.json`: 18 new, 0 identical, 7 differing, 6 squads unioned
- `seasons/1896-97/squads.json`: 21 new, 0 identical, 4 differing, 3 squads unioned
- `seasons/1897-98/squads.json`: 20 new, 0 identical, 5 differing, 5 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `david-steven-1878` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-almond-1874` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-dale-1869` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-davidson-1873` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-hartley-1876` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tom-cain-1874` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-jeffrey-1868` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/newcomers_1895-96.json: differs from the top-level file (top-level kept)
  - proposed/newcomers_1896-97.json: differs from the top-level file (top-level kept)
  - proposed/newcomers_1897-98.json: differs from the top-level file (top-level kept)
  - seasons/1893-94/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
