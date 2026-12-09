# R-148: births sweep 3 (England untried + first-name variants, Wales, Ireland, dedupe pairs)

`python tools/data/staging.py validate --incoming R-148` -> 0 errors. Corrections and dedupe rows only, no new records. Model: Sonnet. Fetch tool only (Wikidata SPARQL at query.wikidata.org; no bot check, no circumvention).

## Method (R-145's, unchanged)
- Pool: staged men with country england / wales / ireland, born `1865` or confidence `placeholder` and still so after R-145's fold: England 853 (791 with a squad club, 62 without), Wales 100 (31 with a squad club), Ireland 95 (32 with a squad club). Men without any squad entry have no club to compare and were not queried (England 62, Wales 69, Ireland 63).
- Queries: 44 exact English labels per query, items with P54 of an association football club (P31 Q476028), birth year 1835-1892, birth precision returned. Accepted only when one item's club matches a staged squad club of the man (staged name equal to the Wikidata club or longer; aliases newton-heath = Manchester United, small-heath = Birmingham City, royal-arsenal = Arsenal, ardwick = Manchester City, leicester-fosse = Leicester City), the item has one birth date, age 15-45 in all his staged seasons, one item per man, one man per item.
- One refinement: two statements on one item count as one date when the coarser is a prefix of the finer (1886 and 1886-03-24); R-145 rejected those as "several dates".
- Extra check: the English Wikipedia article title of each accepted item must not contradict the Wikidata birth year. Three dropped for that: Q6145840 (article "John Wright, born 1878" vs item 1892), Q8012691 (article "born 1887" vs item 1888), Q3157125 (article "born 1868" vs item 1869-10-06).

## Queries run
- England untried (93 latest-season men, exact label): 3 queries.
- England variant pass (Jimmy/Jim/James, Billy/Bill/Willie/William, Bert/Albert/Herbert/Alf, Jack/Johnny/John, Harry/Henry, Tom/Tommy/Thomas, Bob/Bobby/Robert, Fred/Freddie/Frederick, Joe/Joseph, Charlie/Charles, Dick/Richard, Teddy/Ted/Edward, Ben, Dan, Sam, Alex, Andy, Ernie, Frank/Francis, Dave... same surname; 934 variant labels): 22 queries. Men whose first name has no variant in the table (Peter, George, Arthur...) were only covered by R-145's exact query (and by the exact pass here for the 93).
- Wales + Ireland: 61 exact labels (2 queries, 20 of them blank-first-name labels that match nothing) and 41 variant labels (1 query).
- Same-name groups (20 labels, 27 staged ids): 1 query. Wikipedia articles of accepted items: 3 queries.

## Counts
- Matched and proposed: 22 men from the passes (England and Wales/Ireland) + 3 men through the dedupe pairs = 25 born rows + 25 confidence rows (50 rows). Born: 4 year only, 2 year-month, 16 full date (+ the 3 pair men: 1 year, 2 full date). One (Joe Cooper, item 1865 year precision) confirms 1865: the date stays, the confidence goes to unverified.
- Rejected after a label hit (84 men had at least one item with the label): club did not match any staged club 72, same item for two staged men 2 (Bill Keech pair, handled as a dedupe), age outside 15-45 plus club 1, two matching items 1, plus the 3 dropped by the Wikipedia title check. The other ~770 men: no football-club item with that label (the common case: the 1880s births with no Wikidata page).
- Wales and Ireland: 3 matches (David Davies b. 1888-10-01, Joe Jones b. 1887-01-09, Sam Meredith b. 1872-09-05) among the Welsh; James Macauley b. 1889-11-24 and James Wright (dropped) among the Irish; Jack Doughty b. 1865-10 (Wikidata, Hyde/Manchester United) matches an Irish-staged id; Jim Kelly (Glentoran, Q138000429, b. 1870-12) did not match a staged club.

## Dedupe pairs (proposed/dedupe.json)
R-145's 8 same-item pairs were not listed in its notes; the same-name groups were re-queried instead (20 labels). Four pairs found:
- `certain`: charlie-slade-1865 / -2 (Q5085519: Aston Villa 1913-14, then Huddersfield 1914-15..1921-22), willie-wragg-1865 / -2 (Q8021908: Forest 1897-98, Small Heath 1900-01), bill-keech-1865 / -2 (Q20811103 and a duplicate item Q8013876: Liverpool 1895-96, Blackpool 1897-98; the two items disagree on the birth day, so no born row).
- `probable`: arthur-cartlidge-1865 / -2 (Q4798214: Stoke and Aston Villa, but staged seasons overlap 1908-09..1910-11, so one squad entry is wrong).
- Born rows are on the keep id only for Slade, Wragg and Cartlidge.
- Not matched: Fred Thompson (item clubs do not include Blackpool), Willie Orr (Celtic/Preston and Fulham items vs Everton / Ardwick), Wally Smith (two items, neither fits), the rest have no item.

## Next
1. Peter/George/Arthur/Walter-type names have no variant; a pass with Wikipedia "List of ... F.C. players" pages for the clubs with the most placeholders (Newcastle, Stoke, Liverpool, Small Heath, Ardwick) would give surnames + dates without relying on Wikidata labels.
2. 194 Wales/Ireland men and 62 England men have no squad entry: they need a club from a source before any birth query.
3. Wikidata items without a P54 club (labels found but filtered) are 104+ men in R-145's counts: a query on P106 footballer + birth place could reach part of them.

## Fold (R-148, 2026-12-02)
- `incoming/R-148/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 47 new, 0 identical, 3 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'joe-bache-1865', 'born', '"1880-02-08"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'joe-bache-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'joseph-cooper-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
