# R-46 research: 1893-95 depth (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-46`: 0 errors.

## Written
- people.json: 4 new (Harry Millar, Joe Clegg, Tommy Davidson with births from player pages; Joe Taylor placeholder).
- seasons/1893-94/squads.json: Everton (13), Bury (Plant), Notts County (Daft), Burnley (Taylor), Sheffield Wednesday (Earp, Jamieson).
- seasons/1894-95/squads.json: Everton (12), Bury (6), Burnley (Taylor).
- proposed/staging_corrections.json: births/country for Barbour, Ross, Petrie, Ferrier.

## What was read
- Wikipedia lists, second halves via WebFetch offsets: Wednesday (100k-end; alphabetical), Burnley (100k-end; only Taylor in range), Preston (100k+: 1913 onward, nothing), Blackburn/Bolton/Wolves/Derby/Everton (nothing past 100k: pages end), Bury, Notts County (whole page). No list page exists for Darwen (404) or Accrington F.C. (the article has no list).
- bluecorrespondent 1894-95: Sep 100k+ (Everton v East Stirlingshire, Forest, Rangers friendlies), Oct 100k+ (Blackburn, Sunderland), Nov/Dec/Feb/Mar pages are shorter than 100k/300k (nothing to read), Jan 300k+ (Everton v Sheffield United), Apr 300k+ (Everton v Liverpool reserves). All opponents named there were already resolved in R-43 or stay surname-only (Forest Allsopp/Ritchie/Scott/Shrewsbury/McCracken/Carnelly/Collins; East Stirlingshire, Isle of Man not in the English lists).
- Everton: the list rows with 1893-95 spans (the list is sorted by first year; the 25-99 apps pages were not read).

## Gaps and unsure
- Everton 1893-94 is from list spans only (those XIs were not re-read); Bob Howarth (list 1891-93, captain 1893-94 per the captains table) left out as conflicting.
- Everton 1894-95 in the staged top-level squad has ground `anfield`; Everton played at Goodison from 1892 (R-46 squads use goodison-park; fold keeps top-level, so the PM may want a ground fix).
- Wednesday "Jock Smith" (list 1893-94): no page, and staged jock-smith-1865 is a Sunderland man; not staged. "Jimmy Jamieson": no page; jimmy-jamieson-1865-2 kept as the Wednesday man.
- Staged `thomas-mcinness-1865` (Everton 94-95) = tom-mcinnes-1869: dedupe proposal. Staged `jimmy-whitehead-1870` (Accrington, Blackburn 1892-97 per page): not staged for 1893-95.
- Pray and Montgomery (Bury, list 1895-) start in 1895-96: left out.
- Joe Taylor (Burnley): no Wikipedia page, placeholder.
- Accrington, Darwen: no list pages; their squads stay unresolved.

## Next
1. Wikipedia 25-99 appearance list pages (where they exist) for the same clubs.
2. Everton 1893-94 XIs from bluecorrespondent (Everton lines per report) to confirm the list-span men.

## Fold (R-46, 2026-12-01)
- `incoming/R-46/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 3 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1894-95/squads.json`: 1 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
