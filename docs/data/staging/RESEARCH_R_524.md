# R-524: Second Division squads 1899-1900 to 1903-04

Branch `ws/R-R-524`, 2026-12-04. Sonnet lane.

## Method
- Wikidata SPARQL (fetch tool), full `p:P54/ps:P54` statements per club label, both start and end qualifiers present, birth < 1887; a span covers season s-(s+1) when start year <= s and end year >= s+1 (year resolution). Clubs: all Second Division members of the five seasons except Port Vale, Small Heath, Bradford City (already 15+ sourced). Reuse: same first+last name and same birth year (staged or core), else a same-name placeholder man already in a squad of that club; else new `first-last-<year>` id (club suffix on a clash).
- footballfacts.co.uk club pages (Gainsborough Trinity, Barnsley, Stockport County, Burton Swifts): men with a printed span overlapping the seasons, birth not printed (1865 placeholder, `unverified`). Pages with no 1899-1904 name: Chesterfield, Walsall, Leicester City, Grimsby, Luton (Fred Hawkes, Moody already in), Doncaster (Linward 1895-01 only), Middlesbrough (Williamson), Lincoln. Glossop page 404.
- Skipped on purpose: Wikidata rows with a 1801 birth (Dorrington, Whittaker, Lee), men with two different Wikidata births (Sid Wharton, Herbert Lyon, William Robertson, Sam Hardy, Joe Davies, Jenkinson, Aspden), Dick Wombwell and Jack Bell (identity pairs with R-521), Philip Bach (R-508 dupe pair), Ernest Mangnall (manager), "Jimmy Hay" (footballfacts) vs "James Hay" (Wikidata) not treated as one man.
- Nationality unsourced: England default. No born corrections written (R-521).

## Gaps
Chesterfield (2-4), Leicester Fosse 1902-04, Glossop 1902-04, Loughborough 1899-1900 (1), Burton Swifts, Walsall, Luton, NBT, Gainsborough, Grimsby 1899-1902 and Middlesbrough 1900-02 stay short of 11: no free page with dated spans found. Wikipedia season pages for these clubs print no opposition names.

## Next
1. Wikipedia player categories + infobox spans for Chesterfield, Leicester Fosse, Walsall, Luton, Glossop, Gainsborough.
2. Other clubs' season pages printing opposition XIs where they exist (Newton Heath, Small Heath, Port Vale 1900-03).

## Fold (R-524, 2026-12-04)
- `incoming/R-524/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1899-1900/squads.json`: 14 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1900-01/squads.json`: 14 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1901-02/squads.json`: 14 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1902-03/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 7 new, 0 identical, 9 differing, 9 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `chesterfield-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `stockport-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `bristol-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `doncaster-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `burton-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `bristol-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
