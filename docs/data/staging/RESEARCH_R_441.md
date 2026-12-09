# R-441: Pack A, first-season squads of the 1894-98 Football League newcomers

Branch `ws/R-R-441`, 2026-12-03. Sonnet lane.

## Newcomers by script (season.json editions football-league + football-league-second, compared with the season before)
1894-95: Burton Wanderers, Bury, Leicester Fosse. 1895-96: Loughborough. 1896-97: Blackpool, Gainsborough Trinity, Walsall. 1897-98: Luton Town. (Manchester City = `ardwick`, already in 1893-94; Liverpool/Small Heath were in 1893-94.)
"Sourced" = a person record not `placeholder`.

## Result (sourced men, before -> after)
| club (season) | before | after | how |
|---|---|---|---|
| Bury 1894-95 | 8 | 21 | Wikipedia 1894-95 Bury season squad table (20 full names, nationality, apps): 11 new, John Lowe lifted, Montgomery reused |
| Blackpool 1896-97 | 10 | 21 | 11 placeholders lifted: the Wikipedia season table prints each full name at the club |
| Loughborough 1895-96 | 4 | 12 | lfchistory.net game 4522 (Loughborough XI of 21 Sep 1895): 4 new, 4 lifted |
| Gainsborough Trinity 1896-97 | 8 | 9 | James Bagshaw (Wikipedia: 1896-98) |
| Leicester Fosse 1894-95 | 4 | 6 | Jimmy Brown and Jack Lord (Wikipedia list of Leicester players, spans) |
| Burton Wanderers 1894-95 | 6 | 7 | Charlie Watts (Wikipedia: 1894-96), reused id |
| Walsall 1896-97 | 7 | 7 | nothing found |
| Luton Town 1897-98 | 7 | 7 | nothing found |

## Still short
Leicester Fosse (6), Burton Wanderers (7), Walsall (7), Luton Town (7), Gainsborough Trinity (9).

## Sources and dead ends
- Read: Wikipedia season pages Bury 1894-95, Blackpool 1896-97; lfchistory.net `/games/` 4486-4488, 4510, 4520-4529, 4531-4537, 4539-4540 (Liverpool 1894-96; only Loughborough 4522 serves a newcomer in its first season: Liverpool were in Division One in 1894-95 and 1896-98, so no Bury/Burton Wanderers/Leicester/Walsall/Gainsborough/Luton XIs there; 4529 and 4533 print Burton Wanderers and Leicester Fosse in 1895-96, their second season, not used).
- 404: Wikipedia season pages Leicester Fosse 1894-95, Burton Wanderers 1894-95, Loughborough 1895-96, Walsall 1896-97, Gainsborough Trinity 1896-97, Luton Town 1897-98; "List of Walsall F.C. players", "List of Gainsborough Trinity F.C. players", Jack Lord (footballer).
- Wikipedia articles read for spans: Burton Wanderers players Archer (1895-97), Watts (1894-96), Ted Devey (1896), Arkesden (1895-97), Haywood ("1894", 9 apps: year only, not staged), Humpage, Lumsden, Marsh (1896), Mullineux (1895), Shelton, Smallman (conflicting 1893-94/1895-96); Gainsborough Davies (1902-04), Gray (1898), Bagshaw.
- leicestershirefootballarchive.com 1894-95 PDFs: a Wikipedia-style table and a surnames-only match list, nothing printable.

## Cautions
- Bury ids for Jack Edwards, John Gillespie, James Henderson, Barney Lee, Jack Ostler, Jonathan White carry the `-bury-` suffix: same-name men are staged at other clubs and no page ties them.
- Bury `alexander-barbour-1862` and `billy-barbour-1865` were already in the squad; `alexander-barbour-1862` is not on the 1894-95 page table (left as staged).
- Harry/Henry Parr: the page text names the captain Henry Parr, the table Harry Parr: table form kept.
- `staging_corrections.json` rows lift `placeholder` -> `unverified` only; `old` checked by hand against staging people.json.

## Next
1. Walsall, Luton, Gainsborough, Leicester, Burton Wanderers first seasons need a club-history source (Football Club History Database has no names; try Wikipedia category pages player by player or newspapers).
2. Wikipedia "Category:Walsall F.C. players" (3 pages) and Luton Town category, checked player by player for 1896-98 spans.

## Fold (R-441, 2026-12-03)
- `incoming/R-441/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1894-95/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `loughborough` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `gainsborough-trinity` differs from the top-level record (top-level kept, sources/notes merged)
