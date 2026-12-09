# R-40 research: Scotland clubs 2 and londonhearts 1895-96 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-40`: 0 errors (warnings only). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org); no blocks met.

## Counts
- clubs.json: 5 new (boness, erin-rovers, broxburn-shamrock, kings-park, port-glasgow-athletic). vale-of-leven already staged (record, en/es history, squads 1889-92); not recreated.
- grounds.json: 3 (newtown-park, shamrock-park, clune-park). places.json: 5 (bo-ness, bathgate with 1891 census 5,786, broxburn, port-glasgow, stirling; no coordinates read).
- text/en + text/es history: 5 clubs each.
- people.json: 118 new men (1865 placeholders, full names as printed). Reuse rule: only a man the same club already has (nickname forms Jimmy/James, Davie/David, Pat/Patrick... and single-letter initials ignored); a same name at another club gets `-2`, `-3`.
- seasons/1895-96/squads.json: 15 clubs (Hearts 28 men, Hibernian 19, St Bernards 24, St Mirren 14, Clyde 12, Rangers 20, Third Lanark 13, Celtic 14, Sunderland 16, Dundee 12, Dumbarton 12, Leith Athletic 15, Kilmarnock 9, Everton 11, Sheffield Wednesday 11). The validator accepts the season id 1895-96. Not full squads; no entry copied from another season.
- seasons/1888-89 (Boness 10 men, Erin Rovers 2), 1891-92 (Broxburn Shamrock 2), 1894-95 (King's Park 5): the full names printed on londonhearts pages R-34 listed. R-34's note listed Boness men as initials; the 1 Sep 1888 page prints full names.
- proposed/staging_corrections.json: 3 men, 6 rows (Bobby Walker 1879-01-10, Alex King 1871-07-27, Bob McLaren 1874-08-20; born + confidence).
- Pages read: the 1895-96 season index and all 48 match pages with a game link (only 28 Dec 1895 Dumbarton, postponed, has none), plus the Boness (2), Erin Rovers, Broxburn Star (2), Broxburn Shamrock, Broxburn 1893, Kings Park (2) pages.

## Notes
- The brief calls 1895-96 "Hearts' league title season"; Hearts' League titles were 1894-95 and 1896-97, 1895-96 was their Scottish Cup season (3-1 v Hibernian, 14 Mar 1896). Season id kept as asked.
- Hearts squad: surname-only entries skipped (Summers, Meechan, McDonald, Kerr, Barclay, Menzies); English clubs' men carry the club's country (not sourced; many Sunderland men are Scots).
- Erin Rovers: founded 1883 (as Durhamtown Rangers, renamed summer 1887) per the Wikipedia page titled Bathgate Rovers; there is no page of its own and the page's naming of the club is ambiguous (note in the record). No ground staged.
- Boness record founding 1878 per Wikipedia infobox (club claimed 1881).

## Gaps
- Not staged: Arbroath (1895-96 XI of 11 full names, left to R-38 which owns the club: George McWattie, Alexander Penny, Alex Clark, Bill Stewart, Bob McGlashan, George Christie, Albert Buick, Alex Findlay, Alexander Wishart, Jim Hutton, David Nicol; 8 Feb 1896, https://londonhearts.com/scores/games/189602081.html).
- No full-name opponent XI: Linfield, Clyde (18 Jan, 9 May 1896), Renton, Greenock Morton (Team Not Available); Blantyre and Ayr (surnames/initials only). Broxburn Star 1888 and Broxburn 1893 (initials / none). Kings Park 1891 (none). Port Glasgow Athletic: no Hearts match page 1888-96 names them, so no men.
- Births: no Wikipedia page for James Mirk; Bob McCartney's page gives no birth date; Tom Chambers, Alex Hall, William McMillan, George Walls, Henry Paterson not searched out (no page found by the search). Opponents' births (Celtic, Rangers, Hibernian, Sunderland, Everton, Wednesday men) not done here (R-39 does the Scottish ones).

## Unsure id pairs
- `bobby-walker-1865` (Hearts April 1896) is Robert Staig Walker; `bob-mccartney-1865` is Robert McCartney (Leith Athletic 1890-95, Hearts 1895-99): any Leith Athletic Robert McCartney staged earlier would be the same man.
- `thomas-keir-1865-2` and `william-crawford-1865`: no earlier Hearts man of the name staged; may exist under another club.
- `pat-murray` Hibernian printed as both "Pat Murray" and "Patrick Murray" on 1895-96 pages (the Hibs squad has two outfield Murrays on some days); treated as one man, with Michael Murray separate.

## Next batch ideas
1. Hearts 1896-97 (League champions) and 1897-98 by the same londonhearts method (`/scores/sea/1896-97.html`).
2. Opponents' births (Hibernian 1896 Cup final XI, Sunderland, Everton) via Wikipedia titles with birth-year disambiguators seen in 1896 Scottish Cup final page links (Tom McFarlane, Bernard Breslin, Robert Neil, Joe Murphy (footballer born 1873), Pat Murray (footballer), Jack Kennedy (footballer, born 1873), Willie Groves).

## Fold (R-40, 2026-12-01)
- `incoming/R-40/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 118 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
