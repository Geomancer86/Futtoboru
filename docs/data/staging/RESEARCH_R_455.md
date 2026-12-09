# R-455 (PACK A, D56/D57): Rosebery Charity Cup finals 1888-98 and Scottish minor-league tables 1893-98

Branch `ws/R-R-455`, 2026-12-03. 17 press events in `era/events.json` (`newsOnly`, confidence `unverified`). Fetch tool only. No ids duplicated
(grepped staged `era/events.json` for rosebery/alliance/combination/northern-league: none of these finals or tables existed). No clubs created.

## Rosebery Charity Cup finals (9 events, `press-<year>-r455-rosebery-cup-final`, 1889..1898)
Sources: londonhearts.com game pages (date, kick-off, crowd, referee, scorers; the match pages are the Hearts supporters' database), the Wikipedia
Hearts season pages 1888-89..1897-98 (date, venue, score), the club articles for Mossend Swifts and Leith Athletic (honours years).
- 1889-90 Hearts 4-2 Leith (10 May 1890, 5,000); 1891-92 Hearts 2-1 Leith (28 May 1892); 1892-93 Hearts 3-3 St Bernard's, awarded to Hearts after a protest
  (27 May 1893, 10,000); 1893-94 Hibs 4-2 Hearts (31 May 1894, 7,500); 1894-95 Hearts 3-1 Leith (29 May 1895, 3,500); 1895-96 Hearts 8-2 Leith
  (25 May 1896, 4,000); 1896-97 Hibs 3-0 Hearts (11 May 1897, 5,000); 1897-98 Hearts 6-1 Hibs (21 May 1898, 6,500).
- 1890-91: Leith Athletic 3-2 Hearts on 27 June 1891 (londonhearts + Leith's honours list); the Hearts Wikipedia season page row reads as a Hearts win. Kept as a conflict.
- 1888-89: winner Mossend Swifts only (club honours); the final's opponent, score, date not found.
- Conflicts in venue (londonhearts v Wikipedia): 1893-94, 1895-96, 1896-97; 1892-93 opponent (Hibernian on the Wikipedia season page, St Bernard's on londonhearts, with scorers).
- The cup's Wikipedia article has no finals list; the SFHA page (sfha.org.uk) fails its certificate (dead). The 1888-89 final, and finals not involving Hearts, are therefore only as good as the above.

## Tables (8 events, checked in code: P = W+D+L, Pts = 2W+D, wins = losses, GF = GA)
- Scottish Alliance 1893-94 (RSSSF, 6 clubs, unequal games 9/10; wins = losses, GF 141 v GA 151 as printed).
- Northern League (Scotland: Forfarshire/Aberdeen) 1893-94 (a table 'as on 24 March 1894', not a final), 1895-96, 1896-97, 1897-98 (oocities mirror of the
  Scottish Football Historical Archive; Lochee United 10 pts v 2W+D 11 as printed; GF/GA differ in 3 of 4 tables).
- Scottish Combination 1897-98 (same mirror; Hamilton Academical resigned mid-season and is absent).
- Scottish Midland League 1896-97 (same mirror; 10/12 games).
The mirror prints columns one value per line; the fetch tool rebuilt rows, and each row was verified in code. Where it had to guess an alignment the table was NOT staged.

## Not staged, and why
- Scottish Alliance 1894-95..1896-97: the Wikipedia article and the mirror give champions only (Wishaw Thistle 1894-95 and 1895-96, Third Lanark 'A' 1896-97); RSSSF pages scot1895..1897 carry only the League divisions. No 1897-98 season.
- Scottish Combination 1896-97: a results grid only, no table (champions Hearts 'A').
- Northern League 1894-95: not played. Midland League (Scotland) 1893-94, 1894-95, 1895-96: the fetch tool had to reconstruct draws/losses (extra values, a draws figure conflicting with points); not staged. Champions: East Stirlingshire, Falkirk, Stenhousemuir.
- East of Scotland League and others: pages did not load (connection reset); not read.

## Clubs with no staged record (printed name kept, not created)
Victoria United, Strathmore, Johnstone Wanderers, Orion, Fair City Athletic (Northern League); Queen's Park Strollers, Thornliebank, Rangers 'A', Third Lanark 'A'
(reserve sides not mapped to first-team ids), (Scottish Combination); Camelon, Kilsyth Wanderers, Dunipace, Dunblane (Midland League). Unchecked pairings:
`aberdeen` (the early 1881 club v the 1903 club), `alloa-athletic` for 'Alloa', `st-johnstone` for the 1893 club.

## Next
1. Scottish Football Historical Archive pages (sfha.org.uk) if the certificate is ever fixed: Rosebery/Glasgow/other cups finals.
2. Rosebery Charity Cup finals 1882-88 and 1898-1900 from londonhearts (`scores/str/rose.html`, read to 1892 only; page cut off).
3. Scottish Midland League 1893-96 and Alliance 1894-97 from the Scottish Football Historical Archive original pages or British Newspaper Archive transcriptions.

## Fold (R-455, 2026-12-03)
- `incoming/R-455/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
