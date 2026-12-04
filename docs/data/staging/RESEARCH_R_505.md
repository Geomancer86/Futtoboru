# R-505: the 12 short 1898-99 Second Division clubs

Branch `ws/R-R-505`, 2026-12-04. Sonnet lane. Sourced men per club = men in the staged 1898-99 squad (none `placeholder`).

## Sources used
- Wikipedia player articles (raw infobox, lead section via the API, one batch of titles at a time): a man is added only where the infobox career line for the club covers the 1898-99 season (years 1898-99, 1897-1899, 1898-1900, 1895-1900...). Lines ending in 1898 (e.g. 1895-1898) and lines with no end were skipped as ambiguous.
- Wikipedia club player categories (Burton Swifts, Loughborough, Darwen, Glossop North End, New Brighton Tower) as candidate lists only.
- footballfacts.co.uk club pages (Top Goalscorers / All-time tables name a man with a season span): Burton Swifts, Darwen, Barnsley, Gainsborough Trinity.
- Wikipedia "List of Arsenal F.C. players" (25-99 and 1-24 appearance lists): years column.
- Wikipedia "List of Luton Town / Leicester City F.C. seasons" (top scorer 1898-99), 1898-99 Small Heath season page (Walsall's Tommy Vail, Barnsley's John McCartney, Grimsby's James Cockshutt named in match text).
- Wikidata P54 full statements (query repeated for all clubs, start <= 1898, end >= 1899): nothing new beyond R-503 except Walsall/Arsenal re-checks; Herbert Lyon, Bob Donaldson skipped as before.

## Dead ends
- Wikipedia 1898-99 season pages: Manchester City, Newton Heath, Burslem Port Vale, Woolwich Arsenal print no opposition names beyond scorers by surname (Small Heath gives three, used); Lincoln City page 404.
- statscrew rosters empty; statcity prints only the Manchester City XI; footballfacts has no page for Loughborough, Glossop, New Brighton Tower; no Wikipedia list-of-players pages for Walsall, Barnsley, Luton, Grimsby (25-99), Leicester (25-99).
- 11v11 and national-football-teams.com not used (dead). Leicestershire Football Archive PDFs: surnames only.

## Unsure
- Fergus Hunt (Arsenal 1897-1900 per his infobox; Darwen 1895-97) one man. John McCartney (Barnsley, Small Heath page) not linked to any Wikipedia John McCartney (the 1870 Liverpool half-back has no Barnsley line). David Hannah (Arsenal list) is the 1890s Irish player, not the 1973-born namesake. Eddie Gettins also played for Glossop 1907-09; the Gainsborough span is the one cited.

## Next
1. Walsall, Darwen, Loughborough, Barnsley, Luton, Grimsby, Leicester Fosse, Glossop still need a named source: category scans for the remaining Walsall/Barnsley/Leicester/Luton/Grimsby players, newspaper-free club histories.
2. Births for the placeholder men by the Wikidata P54 sweep.

## Fold (R-505, 2026-12-04)
- `incoming/R-505/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 35 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/squads.json`: 0 new, 0 identical, 12 differing, 12 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1898-99/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `glossop-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `loughborough` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `barnsley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `gainsborough-trinity` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `new-brighton-tower` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
