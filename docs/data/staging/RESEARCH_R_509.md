# R-509: footballfacts.co.uk club pages, Alliance and thin League clubs 1888-93

Branch `ws/R-R-509`, 2026-12-04. Sonnet lane. Result: source ceiling, 4 new men, 9 squad entries (6 club-seasons gain a man).

## Method
footballfacts club pages (one page at a time) print only All-time Appearances / Goalscorers / Top Goalscorers tables with a season span. A man is placed in a season only where his printed span covers it, read as first season to the season before the last year (R-282 convention; single printed seasons count). Names with only an initial, or an obvious typo ("1982-93", Smart Arridge), skipped. Different first names are different men (Jim vs James Brandon, Joe vs Joseph Dewey, Will vs William West).

## Pages fetched
- With 1888-93 names: Darwen, Grimsby Town (Harry Fletcher), Sheffield Wednesday (Spiksley), Birmingham City (Wheldon), Bootle (6 men 1892-93), Burton Swifts (West, Dewey, Worrall), Port Vale (McGinnes, Reynolds), Derby, West Brom, Wolves, Notts County (all already staged).
- No 1888-93 names: Walsall, Crewe, Lincoln, Forest, Manchester United, Manchester City, Sheffield United, Arsenal, Leicester City, Stoke.
- 404 (no page): Long Eaton Rangers, Sunderland Albion. Birmingham St George's, Ardwick/Newton Heath have no own page (modern club page used).

## Result
New men: Will West, Joe Dewey (Burton Swifts), Frank McGinnes, Billy Reynolds (Port Vale), all 1865 placeholders. Men per club-season before -> after:
Burton Swifts 1892-93 9 -> 11; Darwen 1892-93 9 -> 11 (McAvoy, Sutherland); Bootle 1892-93 10 -> 11 (Hughes); Port Vale 1888-89 1 -> 2, 1889-90 2 -> 4, 1890-91 2 -> 4, 1891-92 1 -> 3. (count script, staged + core). No placeholder lifts: footballfacts prints no births.

## Next
Nothing further from footballfacts for 1888-92 (tables start with later eras); Alliance squads need a printed-XI source (see R-440).

## Fold (R-509, 2026-12-04)
- `incoming/R-509/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1888-89/squads.json: `burslem-port-vale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `burslem-port-vale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `burslem-port-vale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `burslem-port-vale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
