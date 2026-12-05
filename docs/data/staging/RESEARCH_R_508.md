# R-508: first-season squads of League newcomers 1899-1900 to 1904-05

Branch `ws/R-R-508`, 2026-12-04. Sonnet lane.

## Newcomers (script: season.json Football League editions vs the season before)
1899-1900 Chesterfield Town, Middlesbrough; 1900-01 Blackpool (back after missing 1899-1900), Stockport County; 1901-02 Bristol City, Doncaster Rovers, Burton United; 1903-04 Bradford City (already 14 sourced of 20, untouched); 1904-05 Doncaster Rovers (back after missing 1903-04). Chelsea, Hull City, Leeds City, Clapton Orient join in 1905-06, outside the window.

## Sources (fetch tool)
- Wikidata SPARQL, full `p:P54/ps:P54` statements, club label match, birth < 1887; a span covers season s-(s+1) when start year <= s and end year >= s+1 (year-only Jan 1 dates). Results were read through the fetch tool's summary in 100k-character chunks.
- Wikipedia: `1900-01 Blackpool F.C. season` (18 men with League apps), `List of Doncaster Rovers F.C. players` (career years), `List of Middlesbrough F.C. players`, player articles (Peter McCracken born 1869, Andrew Ramsey).
- No page (404): Wikipedia season pages for Middlesbrough 1899-1900, Chesterfield 1899-1900, Stockport 1900-01, Bristol City 1901-02, Burton United 1901-02, Doncaster 1901-02 and 1904-05; List of Chesterfield players (starts 1920); List of Stockport players. Burton United and Chesterfield club articles name no players. lfchistory.net game ids for Liverpool 1904-05 (Second Division) could not be located by id probing (ids are not chronological), so Doncaster 1904-05 opposition XIs were not read.
- Skipped: Joe Dorrington Wikidata birth 1801 (data error; staged as 1865 placeholder instead), two Wikidata items for Joe Davies (Stockport) and Dave Buchanan, men with no dated span.

## Result (men placed at the club in that season, sourced = confidence not placeholder; before -> after)
| Club, season | before | after |
|---|---|---|
| Middlesbrough 1899-1900 | 0 | 6 |
| Chesterfield Town 1899-1900 | 0 | 2 |
| Blackpool 1900-01 | 0 | 18 |
| Stockport County 1900-01 | 0 | 3 |
| Bristol City 1901-02 | 0 | 13 |
| Burton United 1901-02 | 0 | 6 |
| Doncaster Rovers 1901-02 | 0 | 9 |
| Doncaster Rovers 1904-05 | 0 | 8 |
| Bradford City 1903-04 | 14 | 14 (unchanged) |

Still short of 11: Chesterfield 2, Stockport 3, Middlesbrough 6, Burton United 6, Doncaster 1904-05 8, Doncaster 1901-02 9.

## Cautions
- `philip-bach-1872` is the same man as `phil-bach-1872` (Sunderland span, R-409): one man, two staged ids; dedupe proposal for the PM.
- Men reused from staging (same name already in a squad of the same club) keep their id; Wikidata births that differ from a reused 1865 placeholder are not applied (e.g. Blackpool Birkett, Stirzaker, Parkinson, Leadbetter).
- Nationality is the club country except McCracken and Ramsey (born in Scotland per their articles).
- Doncaster list men (Langton, Eggett, Wright, Longden) have career spans only, no birth: 1865 placeholder, `unverified`.

## Next
1. Club heritage sites for Stockport, Chesterfield, Burton United (Burton Albion archive), Middlesbrough 1899-1900 (Gazette archive lists).
2. lfchistory 1904-05 Second Division game ids (Doncaster, Burton United, Bristol City, Stockport, Chesterfield opposition XIs), then second-season squads of the same clubs.

## Fold (R-508, 2026-12-04)
- `incoming/R-508/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1899-1900/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1901-02/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
