# R-145: births sweep 2 (England)

`python tools/data/staging.py validate --incoming R-145` -> 0 errors. Corrections only, no new records. Model: Sonnet. Fetch tool only.

## Method
- List: staged men with country `england` and born `1865` or confidence `placeholder` (1079), with their clubs and seasons from `seasons/*/squads.json` and core squads (read-only). 62 have no squad entry (not queried). The other 1017 were sorted by earliest staged season.
- Query: Wikidata SPARQL (query.wikidata.org, fetch tool), 44 exact English labels per query (URL under 2000 characters), items with P54 membership of an association football club (P31 Q476028), birth year 1835-1892, returning item, birth date, birth-date precision and the club labels. Labels are "First Last" as staged (Jimmy and James are different labels; no variant pass).
- Accepted only when: one item with that label has a P54 club matching a staged squad club of the man (loose compare after stripping F.C./A.F.C.; aliases newton-heath = Manchester United, small-heath = Birmingham City, royal-arsenal = Arsenal, ardwick = Manchester City, leicester-fosse = Leicester City; a Wikidata club only matches a staged name equal to it or a longer one, so "Middlesbrough F.C." does not match `middlesbrough-ironopolis`), that item has exactly one birth date, and the birth year puts the man at 15-45 in all of his staged seasons. Year precision or a bare 1 January keeps the year only; month precision keeps `YYYY-MM`; day precision keeps the full date.
- Sources on each row: the Wikidata item, plus the English Wikipedia article from its sitelink (second SPARQL pass on the accepted items).

## Counts
- Placeholders listed 1079; with a squad club 1017; tried 924 (batches 0-20 of 24 (44 names each), earliest seasons first); not tried 93 (latest seasons) + 62 without squad.
- Matched 232 (born rows 232, confidence rows 232 = 464 rows). Born: 101 year only, 29 year-month, 102 full date. 5 of them confirm 1865 (items with year precision 1865): the date stays but the confidence goes to unverified.
- Rejected, of the 924 tried: no football-club item with that exact label 557; item(s) with the label but no P54 club matching a staged club 104; two matching items (ambiguous) 5; one item with several birth dates 15; age outside 15-45 1; the same item matched two staged men 8 (both left alone); 2 matched items judged wrong person and dropped (Ernest Payne Q39053 is a cyclist's page; William Wilkinson Q8020369 is a cricketer's page).

## Gaps and next
- 93 men of the latest seasons (index 924-1016 of the earliest-season order) not queried; a variant pass (Jimmy/James, Billy/William, Bert/Albert) and a pass with Wikipedia player-list pages would reach part of the 557 with no item.
- Wikidata items for the 1880s births often have year precision only; those rows give a year.
- 8 same-item pairs (two staged ids for one Wikidata man) are dedupe candidates; not listed here.

## Fold (R-145, 2026-12-02)
- `incoming/R-145/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 455 new, 0 identical, 9 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'william-locker-1865', 'born', '"1866-02-16"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jimmy-owen-1865', 'born', '"1864"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bobby-smith-1865', 'born', '"1870"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'billy-forrester-1865', 'born', '"1869"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'george-ross-1865', 'born', '"1869-11-29"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-fletcher-1865', 'born', '"1873-06-13"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'george-layton-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'born', '"1874-11-17"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
