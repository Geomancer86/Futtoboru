# R-144: births sweep 1 (Scotland placeholders, Wikidata SPARQL)

Validated: `python tools/data/staging.py validate --incoming R-144` -> 0 errors. No new records; only `proposed/staging_corrections.json` (22 rows = 11 men x born + confidence).

## Method
- Staged men with `country: scotland` and born `1865` (or confidence `placeholder`) who appear in some `seasons/*/squads.json`: 2328 ids (20 more have no squad entry; 11 of the 2328 already carry a full date and were skipped). 2317 ids = 1845 distinct "First Last" labels, ordered by earliest season.
- Wikidata SPARQL (query.wikidata.org, fetch tool, URL ~1500 characters): 40 exact English labels per query, footballers (P106 Q937857) with P54 clubs, born 1840-1895, returning item, birth value, birth precision and the club labels. 15 queries done = labels 1-600, covering 855 ids (1888-89 to about 1893 squads first).
- Accepted only when: one birth date on the item; a P54 club label equals (loosely: St. Bernard's = st-bernards, Stoke City = stoke) a club the staged id appears for; birth year fits every staged season (age 15-45); the Wikipedia article title does not carry a different birth year; no second item fits the same id. Precision 9 (or a 1 January value) is kept as the year only.

## Counts
- Tried: 855 ids (600 labels). Matched: 11 ids (10 Wikidata items; Jimmy Hill = one item for two staged ids).
- Not found on Wikidata with a footballer/P54/birth record, or no club in common (the bulk, about 800 ids): most minor Scottish club men (Abercorn, Cambuslang, Leith Athletic, St Bernard's, Bo'ness...) have no item, or the item of the same name lists other clubs (namesakes).
- Rejected, club matched but not applied:
  - age/season fit: James Logan Q6138169 (b. 1885) for james-logan-1865-4 (seasons 1888+); John McDonald Q6247639 (b. 1886) for john-mcdonald-1865.
  - Wikipedia title disagrees with Wikidata on the year (R-90 rule): James Stevenson Q19663426 (1875 vs "born 1872"), John Gillespie Q19885293 (1872 vs "born 1870"), John Fleming Q21997515 (1890 vs "born 1889"), James Logan Q6138169 for james-logan-1865-5 (1885 vs "born 1884").
  - career conflict: John Cameron Q10386815 (Queen's Park, b. 1872-04-13) for john-cameron-1865-3, whose staged 1903-04 Queen's Park entry falls while the Wikidata man was at Tottenham: probably two men.
  - two birth dates on the item: James Kelly Q3161198 (1865-08-15 / 1865-10-05), George Drummond Q5538633 (also no staged club match), George Allan Q729436 (no staged club match either).
  - precision coarser than year: John Kelly Q62007501 (1850, precision 7).
  - ambiguity: none of the accepted ids has two competing items.
- Applied rows: James Brandon 1867 (St Mirren), Alec Stewart 1868 (Burnley/Everton), Jimmy Hill 1872 (Burnley, and the Stoke id: same item, probable duplicate pair), Archibald Kaye 1869, John Walker 1866 (Burnley), John Cameron 1868 (Stoke 1891-92), William McKennie 1868 (Darwen), David Black 1868-03-22 (Wolves 1895-96), James Henderson 1870 (Liverpool 1893-94), Jimmy Grewer 1865 (Stoke; value equals the placeholder, so only the confidence changes in effect).
- Wikidata is derived: every row is `unverified`.

## Gaps and next
1. Resume at label 601 of 1845 (script order: earliest staged season first; later labels are mostly 1895-1912 men of Scottish clubs, hit rate falls).
2. First-name variants (Willie/William, Jim/James, Jock/John) and hu/de/gd labels were not queried; the yield of exact labels for Scottish club men was about 1.3%, so variants of English-club men (Burnley, Everton, Stoke, Villa) are the better target.
3. Jimmy Hill (burnley) and Jimmy Hill (stoke) are one man by Wikidata: dedupe pass.

## Fold (R-144, 2026-12-02)
- `incoming/R-144/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 16 new, 0 identical, 6 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'james-brandon-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alec-stewart-1865', 'born', '"1868"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jimmy-hill-1865', 'born', '"1872"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'archibald-kaye-1865', 'born', '"1869"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'john-walker-1865', 'born', '"1866"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'john-cameron-1865', 'born', '"1868"')` differs from the top-level record (top-level kept, sources/notes merged)
