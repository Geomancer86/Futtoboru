# R-90: births + depth 1903-07 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-90`: 0 errors (warnings only). Model: Sonnet. Fetch tool only (no curl, no bot check met; national-football-teams.com not used). No squad copied from another season.

## Method (a change from the brief)
- Births: not the category ranges of R-71 (they truncate near 500 titles) but the Wikidata SPARQL endpoint (query.wikidata.org, a Wikimedia service reached with the normal fetch tool): for each staged 1865-placeholder name, the footballers with that exact English label, born 1850-1895, with their clubs (P54), birthplace (P19), birth-date precision (day/month/year kept as such) and the English Wikipedia article. A man was accepted only when his club list contains the club of the staged squad (or the man is the only candidate and the page names the club). Sources on each row are the Wikipedia article. Second pass with first-name variants (Jack/John, Bill/William ...) for the leftovers. 590 English-club placeholders in the 1903-04..1906-07 squads (the ~520 of R-82/R-86 plus a few older ids); the Scottish clubs (R-83 men) were not in scope.
- Squads: `parse&prop=wikitext&section=N` of each "List of <club> players" page: the whole table is only 25-70 kB of wikitext, so there is no second half to page into (the "past 100k" problem exists only for the rendered text). R-43 span rule (first year <= season start, last year >= season end, stints taken one by one), with `ground`.

## Output
- `proposed/staging_corrections.json`: 390 men (817 rows: born 390, confidence placeholder -> unverified 390, country 37 where the page differs: Scots, Welsh, Irish staged as england). Born: 146 year only, 29 year-month, 215 full date. No man is under 17 at his first staged season (checked against the first staged season).
- `proposed/dedupe.json`: 75 pairs, 60 certain, 15 probable. Certain = same name (or a first-name variant) and the same full/month birth date on both ids, or one Wikipedia page that lists both clubs of two staged ids of the same name (Montgomery, Capes, Cook, Wombwell, Mullineux, Croxton, Miller, Robertson, Bannister, Howie, Spendiff, Turnbull, Greenhalgh, Ashworth, Morrison ...). Probable = only the year agrees. One keep per drop; where the twin already had a dated id it is the keep. Also Priest (fred-priest-1875/-1865), Thickett (harry-thickett-1865-2 into harry-thickett-1865; Wikipedia 1873-03-28 against the staged 1872) and Andrew Wilson (-1865-3 into andrew-wilson-1879).
- `people.json`: 23 new 1865 placeholders (14 list men: Hemmingfield, Moralee, V. Simpson, Hall, J. Davis, Bagshaw, Bentley, W. Smith, Bartlett, Campbell, Farren, Handley, Hanger, Bridgeman; 9 Leeds City scorers).
- Squads (additions only, the fold unions them), all with `ground`:
  - 1903-04: sheffield-united +3 (Priest, Thickett, B. Wilkinson), sheffield-wednesday +12, derby-county 11.
  - 1904-05: sheffield-united +2, sheffield-wednesday +11, derby-county 10, bradford-city 9.
  - 1905-06: sheffield-united +1, sheffield-wednesday +9, derby-county 10, bradford-city 7, leeds-city 11 (the goalscorers of the season page: no squad table exists).
  - 1906-07: sheffield-united +1, sheffield-wednesday +3, derby-county 10, bradford-city 12, chelsea 6 (Miller, McRoberts, Windridge, Birnie, Hilsdon, Bridgeman).
- Everton, Sunderland and Woolwich Arsenal: the list tables give nothing new; the staged squads already hold every man whose span covers each season (checked row by row).

## Gaps and unsure (not applied)
- 200 English-club placeholders got no birth: no Wikipedia page or no Wikidata club link (mostly Blackpool and Hull City reserves and initials-only names "J. Gow", "E. Darlington", the Man City 1903-06 men without a page, Chelsea's Frank Wolff, Joe Goodwin, Martin Moran, Charles Harris ...).
- Title and Wikidata disagree on the year (not applied): Archie Gray (1878 / "born 1877"), Alf Bishop (1886 / 1884), Bill Berry (1884 / 1882), George Anderson (Small Heath: 1881 / 1879), John Dick (1877 / 1876), Jimmy Millar (Bradford: 1877 / 1876), John Christie (1883 / 1881), Jimmy Whitehouse (1871 / 1873), Arthur Goddard (1878-06-14 / 1876), George Livingstone (1876 / 1870), Harry Moger (1879-09 / 1878), Fred Blackburn is applied with the day-precision value 1878-07-20 (a 1879 year-only value also exists).
- Club not in Wikidata list, identity doubtful: Andrew Raisbeck (Hull 1904: only QPR), Arthur Griffiths (Stoke 1905 vs Notts County man), George Fleming (Liverpool 1903: the 1869 man), Fred Threlfall (Man City 1903: Fulham only), Jack Parkinson (Liverpool 1903 and Blackpool 1904: two namesakes b. 1883 and 1869), Joe Leiper and Edgar Chadwick (probably the dated ids joe-leiper-1873, edgar-chadwick-1869: left for a dedupe pass), George Simpson (Wednesday 1906: Wikidata gives Sheffield United/Chesterfield), Jack Dewhurst (Bury 1905: Blackburn only), Billy Dorrell (Port Vale 1905: the Aston Villa man), Harry Pennington, John Murphy (Bradford 1903), John Hogg (Middlesbrough), Thomas Jones (Small Heath 1904: two Birmingham men, b. 1879 and 1885), Sammy Timmins (applied to West Bromwich only, not to the Forest id).
- Too young for the staged season (staging to check): Ellis Hall (b. 1889, Hull 1905-06), Willie Porter (1894, Chelsea 1905-06), Tom Kay (1892, Bury 1905-06), Frank Pearson (1894), George Beech (1892, Wednesday 1903-04), Harry Mountford (b. 1886, 16 or 17 at Port Vale 1903-04), George Brooks (b. 1887, Hull 1904-05).
- Age 17-18 and applied: Arthur Brown (b. 1885, Sheffield United 1903-04), George Holley (1885), Jack Manning (1886, Hull 1904-05), Joey Walters (1886, Villa 1905-06), Jackie Chalmers, Tommy Wield, Harry Hampton, Dick Holden, Enoch West.
- John McKenna (Liverpool 1906): the page b. 1855 is the League chairman, not a player; Sydney/Syd Smith (b. 1875-11-25 Liverpool) has no article. Alexander "Sandy" Young (Everton) and several others sit on disambiguation pages.
- Wednesday list rows reuse staged ids by identity: James Stewart = tadger-stewart-1865 (England caps for Wednesday 1907), Bob Ferrier = robert-ferrier-1865, Jock Malloch = john-napier-malloch-1865, Harry Ruddlesdin = herod-ruddlesdin-1876, Andy Wilson = andrew-wilson-1879. Bradford: Billy Clarke = willie-clarke-1865, Jimmy Conlin = james-conlin-1881, Sam Higginson = sam-higginson-1865 (one man with Stoke 1903). Leeds City: Dickie Morris and Thomas Drain reuse staged ids whose pages name Leeds City. Everyone else of the Leeds scorers is new, nationality England assumed (no flag), first names unknown for "Soldier" Wilson.
- Leeds City 1906-07 and Chelsea 1906-07 beyond the six list men, Bradford City beyond 100+ apps: no source squad. Bradford 1903-04 (20 men from R-82) untouched.
- Wikidata is a Wikimedia project but a derived one: every birth stays `unverified`; birthplaces are in the notes.

## Next
1. Remaining 200 placeholders via Wikipedia category ranges (R-71) for Blackpool, Hull City, Chelsea, Manchester City 1903-06 (men with pages not linked to the club in Wikidata).
2. The same Wikidata method for the Scottish placeholders of R-83 (about 500 men in 1903-07 squads) and the 1889-1902 English placeholders still on 1865.
3. Leeds City 1906-07 and Bradford City 1904-07 squads from match reports (the scorers-only page of Leeds exists for 1905-06 only).

## Fold (R-90, 2026-12-02)
- `incoming/R-90/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 18 new, 0 identical, 5 differing, 0 squads unioned
- `proposed/dedupe.json`: 74 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 808 new, 0 identical, 9 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 1 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1904-05/squads.json`: 2 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1905-06/squads.json`: 3 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1906-07/squads.json`: 3 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `albert-bartlett-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fred-farren-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-handley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-hanger-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-murray-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'james-blessington-1865', 'james-blessington-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'billy-hogg-1865', 'born', '"1879-05-29"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'billy-hogg-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'born', '"1874-11-17"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jack-peddie-1865-2', 'born', '"1876-03-03"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jack-peddie-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'born', '"1874-02-28"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'tom-robertson-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
