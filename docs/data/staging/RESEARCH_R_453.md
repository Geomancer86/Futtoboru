# R-453 research: irishleaguearchive.org + Wikipedia player articles for six Scottish clubs (lane, 2026-12-03)

## Result (staged men per club-season, before -> after)
- renton 1890-91 0 -> 1 (James McBride), 1891-92 14 -> 15 (Robert Glen), 1892-93 11 -> 12 (Joseph Lindsay)
- cowlairs 1891-92 0 -> 1 (Patrick McManus)
- cambuslang 1891-92 13 -> 14 (Robert Neilson Brown), 1892-93 0 -> 2 (Brown, James Russell)
- vale-of-leven 1890-91 14 -> 15, 1891-92 11 -> 12, 1892-93 0 -> 1 (Jimmy McLachlan, infobox 1890-1893)
- clyde 1892-93 12 -> 14 (Archibald Goldie 1892-95, Henry Wallace "Harry" Johnston 1892-94)
- st-bernards, Irish clubs: unchanged. All men already staged (ids reused, each placed by the Wikipedia article's infobox span); no new people, no corrections.
- Rule used: an infobox row "A-B" covers seasons A-(A+1) to (B-1)-B.

## Read and not added (reason)
- Single-year or unclear spans: William Fraser (Renton 1890, 1892), John Cameron (Renton 1890), Daniel Friel (Vale 1891), Jack McNee (Renton 1889-93 row misaligned in the fetch), Kerr (Cowlairs 1890, footnote doubts it), W. K. Taylor (St Bernard's guest 1890), Jimmy Ross (St Bernard's row misaligned).
- Conflict: Claude Lambie (infobox Clyde 1892-93, text 1891-92); David Baird (infobox St Bernard's 1888-1903 against the staged Hearts man of the same id).
- Span outside 1890-93 or no years: McPherson, McInnes, McCartney, Robertson, Reynolds, Calderwood, Dunbar, McCreadie, McLeod, McFetteridge, Stewart (Cowlairs); Forbes, Gallocher, Fleming, Whitelaw, Paton, McNicol (Vale); Bowie, Boyle, Black (Clyde); Semple, Gibson, Hamilton (Cambuslang); Drummond, Adams, Christie, Robertson (St Bernard's); Barbour, Kelso, Campbells, McCallum, McColl (Renton).

## irishleaguearchive.org
Fetch works, but the pages hold counts and a team dropdown only (580 teams, results, goals): no squads or line-ups, and no team or season URLs reachable by the fetch tool. No Irish men added.

## Next
1. Irish League 1890-93 squads still have no free page with names; try the Irish FA Cup / Charity Cup line-ups on Wikipedia season pages.
2. Cowlairs 1890-91 and St Bernard's from Edinburgh/Glasgow Scottish Cup final line-ups (1890 Vale, 1892).

## Fold (R-453, 2026-12-03)
- `incoming/R-453/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1890-91/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1892-93/squads.json`: 2 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `vale-of-leven` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `renton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `cambuslang` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `vale-of-leven` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `renton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
