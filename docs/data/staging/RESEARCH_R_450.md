# R-450 research: Cairter's Corner other clubs, NI blog, Mullen pair (lane, 2026-12-03)

## Result (staged men per club-season, before -> after)
- glentoran 1890-91 1 -> 2, 1891-92 0 -> 1: Thomas 'Ching' Morrison (NI Footballing Greats blog, Glentoran connection part 1; first Glentoran game 18 Apr 1891, 11 goals in 9 games in 1891-92; born Belfast 1874; new id thomas-morrison-1874).
- st-mirren 1891-92 22 -> 23: Matthew Mullen reused. Mullen pair decided: the season pages print MULLEN, Johnny (1891-92 and 1892-93); the club A-Z page (letter M) prints one Mullen for the era, MULLEN, Matthew 1891-1898 CF. Same man.
- Everything else unchanged. No staging_corrections rows.

## Sources and dead ends
- cairterscorner.com is a St Mirren fan site. Menu, "The Natural Order", Former Players A-Z (letters A, B, C, D, M read) and opposition pages hold no pages for Cowlairs, Vale of Leven, Renton, Cambuslang, Clyde, St Bernard's, Leith, Third Lanark, Dumbarton, Hearts, Celtic or Rangers 1890-93. A-Z pages print periods, not season placement; every full-name St Mirren man of 1890-93 there was already staged from the season pages.
- nifootball.blogspot.com ("Northern Ireland's Footballing Greats") has club "connection" pages about internationals (cap years); irishleaguegreats.blogspot.com Linfield page lists cap years with initials only. No club-season posts exist. Only the Glentoran page prints club seasons for a man.
- Not added: Ralph Lawther (Glentoran "a further 4 seasons", no years printed). John McVicker already staged at Glentoran.

## Next
1. Wikipedia player articles for Cowlairs, Vale of Leven, Cambuslang, St Bernard's players (club articles name none).
2. irishleaguearchive.org (cited by Wikipedia, untried) for Irish League club seasons.

## Fold (R-450, 2026-12-03)
- `incoming/R-450/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `glentoran` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
