# R-460 research: 1888-93 club-history facts, seven clubs (D57)

Branch `ws/R-R-460`, 2026-12-03. Source ceiling reached: the Wikipedia "History of" pages and the long club pages are almost all results and league positions; nearly every dated fact in them was already staged by R-07, R-12, R-26, R-451, R-456 and R-426. Free sources only; each page read through the fetch tool (a small model quotes the page, so wording is its quote). Pages over 100,000 characters were read in 100,000-character windows (Wikipedia club pages: Wolves, Bolton partly; Notts, Wednesday, PNE, Blackburn, Derby first 100,000 only).

## Output
- `proposed/core_corrections.json` (3 note appends, `old` copied by script; core notes were empty): notts-county (Notts. Incorporated 1890, 1890-91 Thurland Street billiard room and wages, 1893 board resigns), derby-county (Goodall May 1889, Derby Midland absorbed 1891, Derby Recreation Company clash 1891-92, void Wednesday tie 1892-93), preston-north-end (Sudell loses control 1893, limited company).
- `proposed/staging_corrections.json` (1 row): Anderton's 1888 meeting event gets the one delegate name printed (John Birtwistle for Blackburn Rovers, 22 March 1888).
- `seasons/1890-91/history.json` (1 entry), `seasons/1892-93/history.json` (2 entries): year-dated only, confidence medium.

## Read per club
- Preston, Blackburn, Bolton, Wolves, Derby (1884-1967 page), Sheffield Wednesday, Notts: history pages and club pages. Nothing new for colours (R-456 has them), officials (R-426), Wolves/Molineux (staged), Blackburn grounds (R-451), Wednesday (Alliance 1889, League 1892, Dickinson 1 Aug 1891, derby 15 Dec 1890 already staged).
- Not used: Wednesday's Bramall Lane pitch-rent dispute (page says only "two years earlier" than 1889: relative date, no printed year); Notts 1888-89 re-election with seven votes (already in era_money_R-415).
- Season pages `1888-89`/`1889-90`/`1892-93 Derby County` list results only; Notts, Wednesday and Wolves 1890-93 season pages return 404.

## Gaps and next ideas
- Player moves, fines and committee meetings 1888-93 need newspaper sources (Lancashire Evening Post, Athletic News via free archives); Welsh Newspapers is dead.
- Next: club-history websites (Notts "Magpies" histories, Sheffield Wednesday Archive pages, Derby County Collection) for named signings with a printed month.

## Fold (R-460, 2026-12-03)
- `incoming/R-460/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
