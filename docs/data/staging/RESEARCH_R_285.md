# R-285 research: squad depth sweep 2 and nationality pass, lane 2026-12-02

`python tools/data/staging.py validate --incoming R-285`: 0 errors. `python tools/data/squad_age_check.py`: 0 implausible. Model: Sonnet. Fetch tool only. Nothing copied across seasons.

## Result (before / after)
- Club-seasons below 11 named men (staging + core union, 1888-89 to 1892-93): **204 before, 199 after** (the table is rebuilt from the current staging + core, so the base differs slightly from R-282's 210 / 197 after later folds).
- Club-seasons that reach 11: Saint Mirren 1888-89 (12), Wolves 1889-90 (13), Aston Villa 1890-91 (14), Sheffield United 1890-91 (11), Blackburn Rovers 1892-93 (13). 15 more improve (table below).
- New data: 11 men in `people.json` (birth and nationality from the Wikipedia article), 49 squad places in 20 club-seasons, 13 correction rows in `proposed/staging_corrections.json`.

## Method (R-282 method, narrower)
1. Rebuilt the under-11 table (scratch script; union of staging and core squads per club and season).
2. Wikidata SPARQL `p:P54/ps:P54` full statements with start `P580`, end `P582` and apps `P1350`, born 1846-1879, filtered in the query to men whose span covers a still-short season of that club. Clubs: Manchester United (for Newton Heath), Arsenal (Royal Arsenal), Aston Villa, Wolves, Blackburn, Sheffield United, Rangers, Queen's Park (Q-ids resolved in the same endpoint), then by label Saint Mirren, Renton, Cambuslang, Cowlairs, Leith Athletic, Partick Thistle, Dumbarton, Clyde, Hibernian, Linfield, Distillery, Cliftonville, Glentoran, Wrexham, Chirk, Druids, Bangor, Newtown, Oswestry Town, Motherwell, Third Lanark, Abercorn, Vale of Leven, Greenock Morton, Kilmarnock, Alloa. The "List of ... players" pages were not needed beyond R-282's: the Wikidata infobox years are the same data.
3. Year rule as R-282: first year to the year before the last; single-year spans ignored; a span over 5 years only at 15 or more apps a year (no apps value = skipped when long: McKinnon, Lindsay, Keir, Thomson and others at Dumbarton, Torrans, Peden, Gaffikin and Milne at Linfield, Lea at Wrexham, Gourlay at Cambuslang, Davies at Druids, Burton at Villa, Mason, Brodie and Lowder at Wolves). Men already in a club-season are not repeated; a man is added only to a season still below 11.
4. Births and nationality: the man's Wikipedia article (intro read through the fetch tool); where the article and Wikidata disagree the article wins (Mosforth, Hall, Paul = existing id).
5. Squad rows are `unverified`: a span of years, not a line-up.

## Nationality pass (R-282's 24 Wikidata-sweep men)
Read through the Wikipedia articles' intros. Proposed (in `proposed/staging_corrections.json`, applied by the PM fold):
- Scotland: Henry Boyd, George King, James Haddow, David Alexander, Joe Darroch, Bob McFarlane (born Airdrie).
- Ireland: Bob Crone (article: "an Irish football player"; Wikidata birthplace Belfast).
- Wales: Jack L. Jones (article: Welsh, 21 caps).
- Birth fixes the article prints (Wikidata was off): McFarlane c. 1866 (staged 1850), Darroch 1871-01-28, Brandon 1867-10-03, Ingram 1865-12-11, Thornber June 1866. Ids keep their suffix.
- Stay England (article says English): Harry Stafford (born Crewe), Billy Ingram, Harry Walkerdine, James Mullineux, John Ackroyd, Jonty Entwistle, Joseph Walton, Richard Thornber, Tom Pendergast, William Siddons, Bethell Robinson, John B. Kirkham, Jonathan Wilkinson. Birthplace is printed only for Stafford; for the rest the nationality word is the source.
- No change: Thomas Brandon (already Scotland). James Abrahams has no Wikipedia article (Wikidata birthplace New Mills); left England.
- Flag, not changed: Billy Bennett (billy-bennett-1872, Crewe 1892-93): the Wikipedia article for the same Wikidata item prints "24 June 1878", Small Heath. The staged 1872 and the Crewe row are doubtful; check.

## What stays under 11 at the queried clubs, and why
- Newton Heath 1888-89 (9): Wikidata gives only John Mitchell (1888-91), but his article names Newton Heath, Doncaster and Bolton and he is already the Bolton 1888-89 man (john-mitchell-1861): not added.
- Royal Arsenal 1889-90 (8) and 1891-92 (7): Wikidata holds Arsenal men mostly from 1891. Hope Robertson (Wikidata: Royal Arsenal and Partick Thistle, both 1889-90) not placed at either again.
- Sheffield United 1889-90 (6): Wikidata holds Mosforth, Groves, Hudson; T.B.A. Clarke (1889-90, 3 apps) is not staged (no article read).
- Hibernian 1889-90 and 1890-91, Queen's Park, Leith, Clyde, Cambuslang, Rangers, Dumbarton: Wikidata has no or too few dated clubs. Rangers (only McCreadie fits; Mitchell has 133 apps over 11 years, below 15 a year).
- Irish and Welsh: Wikidata holds Bob Hill (Linfield) and the Wrexham pair only; Distillery, Cliftonville, Glentoran, Chirk, Druids, Bangor, Newtown returned no usable span.
- Everton, Sunderland and Small Heath are not under 11 in these seasons (nothing to do).

## Skipped on purpose
- George Campbell (Villa 1890-93): Wikidata birth 1871 but the article title says born 1864.
- Jimmy Brown (Villa 1890-93): five same-name ids.
- John Murray (Blackburn 1892-96): three same-name ids.
- Bob Barr (Abercorn): the article names Bury, Preston, Stoke, not Abercorn; Seth Powell (Oswestry): the article names West Bromwich Albion.
- Abercorn 1890-91 and 1891-92 are already at 11.

## Sources
Wikidata SPARQL (query.wikidata.org) and the Wikipedia API intros (en.wikipedia.org/w/api.php) of each man's article; each squad entry's notes list the article and the Wikidata item per man. No dead-source retries; none of R-282's dead list was touched.

## Unsure id pairs
- Frank Coulton: staged `frank-coulton-1866` (born 1866); the Wikidata item says 1862-02-01. Harry Devey: staged 1864-09-25; Wikidata 1860-03-01. Same club and name, kept; check.
- Gavin Crawford: two Wikidata births (1869-01-24, 1867-01-01); id `gavin-crawford-1865` has 1869-01-24.
- Andrew McCreadie: Wikidata 1870-11-19, article 1863-09-27; the existing 1863 id used. Willie Paul: Wikidata 1869, article 1866; the existing 1866 id used.
- Wrexham 1891-92: Robert Roberts (b. 1865) not added (four same-name ids).

## Club-season table (named men before / after)
| Season | Club | before | after |
|---|---|---|---|
| 1888-89 | renton | 0 | 1 |
| 1888-89 | st-mirren | 10 | 12 closed |
| 1889-90 | dumbarton | 3 | 7 |
| 1889-90 | oswestry | 1 | 2 |
| 1889-90 | partick-thistle | 2 | 3 |
| 1889-90 | rangers | 3 | 4 |
| 1889-90 | royal-arsenal | 6 | 8 |
| 1889-90 | sheffield-united | 3 | 6 |
| 1889-90 | wolverhampton-wanderers | 8 | 13 closed |
| 1889-90 | wrexham | 4 | 6 |
| 1890-91 | aston-villa | 9 | 14 closed |
| 1890-91 | linfield | 7 | 8 |
| 1890-91 | partick-thistle | 2 | 3 |
| 1890-91 | sheffield-united | 5 | 11 closed |
| 1890-91 | wrexham | 3 | 5 |
| 1891-92 | linfield | 6 | 7 |
| 1891-92 | royal-arsenal | 3 | 7 |
| 1891-92 | wrexham | 5 | 7 |
| 1892-93 | blackburn-rovers | 9 | 13 closed |
| 1892-93 | hibernian | 9 | 10 |

## Next batch ideas
1. Wikidata sweep (same method) for Manchester City (Ardwick), Preston, Derby, Bury, Leicester Fosse, Loughborough: not queried by R-282 or here.
2. Wikipedia pages of T.B.A. Clarke and the other Sheffield United 1889-91 men; Scottish clubs through the SFHA / londonhearts match pages for Cowlairs, Renton, Cambuslang, Leith.
3. Paid archives per R-282 (British Newspaper Archive first) for the Irish and Welsh sides.

## Fold (R-285, 2026-12-02)
- `incoming/R-285/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 5 differing, 5 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1888-89/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1888-89/squads.json: `renton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `oswestry` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
