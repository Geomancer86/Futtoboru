# R-62 research: season 1896-97 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-62`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet.

## Counts
people 88 new (all 1865 placeholders, names as printed; nationality from page flags where shown, club country otherwise, said in each note); grounds 2 (athletic-grounds-blackpool, dunstable-road-luton); events 6 (4 test-match ties, Notts County Second Division champions, the 1897 meeting); `seasons/1896-97/squads.json` 8 entries (Everton 26, Liverpool 21, Newcastle United 20, Manchester City as `ardwick` 28, Stoke 29, Small Heath 23, Blackpool 21, Aston Villa 11 = the 1897 final XI); `proposed/staging_corrections.json` 1 row (the 1897 FA Cup final event gets both XIs, scorers and the label swap). No new clubs: luton-town, blackpool, gainsborough-trinity, walsall, burton-wanderers, notts-county, burnley were already staged or core. Staged before (checked): the FA Cup final event and the Villa champions event (R-45), `northolme`, `fellows-park-walsall`, `raikes-hall-blackpool`, `dallow-lane-luton`.

## League format 1896-97
Sixteen clubs per division, 30 games, 2 points a win, ties by goal average. In: Blackpool, Gainsborough Trinity, Walsall (Second Division, from the 1896 meeting, staged in R-60). Out of the League: Burslem Port Vale, Rotherham Town, Crewe Alexandra. Top scorers: First Division Steve Bloomer 22; Second John Murphy and Tom Boucher 22. Highest crowd 40,000, Everton 2-1 Liverpool (3 Oct 1896); lowest 1,000, Forest 4-1 Burnley (24 Oct 1896); First Division average 7,734 (Everton 15,840, Villa 12,855, Liverpool 12,035 ... Sunderland 5,160).

### First Division (P W D L GF GA GAv Pts)
1 Aston Villa 30 21 5 4 73 38 1.921 47 (champions); 2 Sheffield United 13-10-7 42-29 1.448 36; 3 Derby County 16-4-10 70-50 1.400 36; 4 Preston North End 11-12-7 55-40 1.375 34; 5 Liverpool 12-9-9 46-38 1.211 33; 6 The Wednesday 10-11-9 42-37 1.135 31; 7 Everton 14-3-13 62-57 1.088 31; 8 Bolton Wanderers 12-6-12 40-43 0.930 30; 9 Bury 10-10-10 39-44 0.886 30; 10 Wolves 11-6-13 45-41 1.098 28; 11 Nottingham Forest 9-8-13 44-49 0.898 26; 12 West Bromwich Albion 10-6-14 33-56 0.589 26; 13 Stoke 11-3-16 48-59 0.814 25; 14 Blackburn Rovers 11-3-16 35-62 0.565 25; 15 Sunderland 7-9-14 34-47 0.723 23 (test-match winners, stayed up); 16 Burnley 6-7-17 43-61 0.705 19 (relegated via the tests).
(The page's order of Wolves, Forest and Albion at ranks 10-12 looks off against the goal-average column; the table is copied as printed.)

### Second Division
1 Notts County 30 19 4 7 92 43 2.140 42 (champions, promoted via the tests); 2 Newton Heath 17-5-8 56-34 1.647 39; 3 Grimsby Town 17-4-9 66-45 1.467 38; 4 Small Heath 16-5-9 69-47 1.468 37; 5 Newcastle United 17-1-12 56-52 1.077 35; 6 Manchester City 12-8-10 58-50 1.160 32; 7 Gainsborough Trinity 12-7-11 50-47 1.064 31; 8 Blackpool 13-5-12 59-56 1.054 31; 9 Leicester Fosse 13-4-13 59-57 1.035 30; 10 Woolwich Arsenal 13-4-13 68-70 0.971 30; 11 Darwen 14-0-16 67-61 1.098 28; 12 Walsall 11-4-15 54-69 0.783 26; 13 Loughborough 12-1-17 50-64 0.781 25; 14 Burton Swifts 9-6-15 46-61 0.754 24 (re-elected); 15 Burton Wanderers 9-2-19 31-67 0.463 20 (failed re-election); 16 Lincoln City 5-2-23 27-85 0.318 12 (re-elected).

## Test matches 1897
Four-club mini-league again (bottom two of the First v top two of the Second, two ties each, home and away). Round 1: Notts County 1-0, 0-0 Sunderland (17, 19 Apr); Burnley 2-0, 0-2 Newton Heath (19, 21 Apr). Round 2: Burnley v Notts County 0-1, 1-1 (24, 26 Apr); Newton Heath v Sunderland 1-1, 0-2 (24, 26 Apr). Table: Notts County 6 pts, Sunderland 4, Burnley 3 (3-4), Newton Heath 3 (3-5). Notts County elected to the First, Sunderland stayed, Burnley and Newton Heath in the Second (Burnley preferred over Newton Heath; presented as likely). Leg scores are as printed (first-named club first); venues and crowds not on the page. One event per tie, dated by first leg; all news-only.

## 1897 meeting
`league-1897-luton-elected-burton-wanderers-out` (date and votes not found, certainty year). Luton Town in (the 1897-98 League page marks them the only new club); Burton Wanderers voted out. The 1896-97 page marks Burton Swifts and Lincoln re-elected. Brief said "Luton Town, Burnley...": Burnley were relegated on the field via the tests, not elected; no other election found. Darwen and Loughborough's re-election belongs to 1898.

## FA Cup 1896-97 final
Aston Villa 3-2 Everton, Crystal Palace, 10 Apr 1897, 65,891, referee J. Lewis. Villa XI: Whitehouse; Spencer, Reynolds; Evans, James Cowan, Crabtree; Athersmith, Devey (c), Campbell, Wheldon, John Cowan (secretary-manager George Ramsay). Everton XI: Menham; Meehan, Storrier; Boyle, Holt, Stewart (c); Taylor, Bell, Hartley, Chadwick, Milward (manager Dick Molyneux). Goals: Campbell 18, Bell 23, Boyle 28, Wheldon 35, Crabtree 44. The final page and the Villa season page both label the XIs the wrong way round; assigned by scorers and manager labels. Event already staged (R-45) without XIs; XIs added through the corrections row; Villa XI is also a squad entry, Everton's is inside its 26.

## Squads and sources
Wikipedia season pages with squad tables: Everton, Liverpool, Newcastle United, Manchester City, Stoke, Small Heath (no nationality column), Blackpool. Everton's table carries a "citation needed" tag. Liverpool's page read to 100,000 of 122,592 characters (table complete). Newton Heath's page has no squad table (Joe Cassidy top scorer 17 league); Villa's has none (only the final XIs). 404: Notts County, Sheffield United, Burnley, Preston, Sunderland, Arsenal (page exists, no names), Gainsborough, Walsall, Grimsby, Bolton, Wolves, Wednesday, Luton; Derby's page is the season list (scorers only). Skipped: J Kinsella (initial only, Newcastle), Samuel Cole (0 appearances, Stoke). Reuse rule (R-43): an id is reused only when the same club already has a man of that name (nickname forms folded) in a staged or core squad of any season; all other names are new 1865 placeholders.
Other pages read: 1896-97 and 1897-98 Football League, 1897 FA Cup final, Luton Town, Kenilworth Road, Burton Wanderers, Blackpool, Burnley.

## Gaps
- Squads still missing for 1896-97: Notts County, Sheffield United, Derby, Preston, Bolton, Sunderland, Wednesday, Wolves, Forest, West Bromwich Albion, Blackburn, Burnley, Bury, Newton Heath, Grimsby, Gainsborough, Walsall, Luton, Leicester Fosse, Woolwich Arsenal, Darwen, Loughborough, Burton Swifts, Burton Wanderers, Lincoln. No source reachable (404 or names not given).
- Villa 1896-97 apart from the XI; Villa nationalities (club country used, unsourced).
- Athletic Grounds opening date and capacity, Dunstable Road capacity, Loughborough's ground: not on any page read. Test-match venues.
- Luton's first League match, 1897 meeting date and vote.

## Unsure id pairs
Every new man whose name is staged at another club has the other ids in his note (not merged). Likely movers: Hugh Goldie (Everton), Bobby Neill and Archie Goldie (Liverpool), Billy Meredith (City; none staged), Jimmy Ross, Willie Michael and Fred Geary (Liverpool, reused only where the club had them), Tommy Clare and Alf Wood (Stoke), Dennis Hodgetts (Villa to Small Heath; the Small Heath man is new, the Villa player id not matched across clubs), Billy Lewis, Bob Hill, Jimmy Sharples (City).

## Next batches
1. 1896-97 depth: remaining English squads from club heritage sites and player pages (Newton Heath via mufcinfo, Notts County, Sheffield United, Derby, Preston, Sunderland...).
2. Season 1897-98 structure: Luton in, Burnley and Newcastle back (Match Without a Shot, Burnley/Stoke 0-0), Blackburn reprieve and the First Division expansion to 18 in 1898.
3. Births for the 88 new men (R-44 method).

## Fold (R-62, 2026-12-01)
- `incoming/R-62/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 6 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1896-97/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
