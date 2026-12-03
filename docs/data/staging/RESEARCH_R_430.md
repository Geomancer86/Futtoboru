# R-430 (PACK A, D56/D57): other English leagues 1893-94 .. 1897-98, final tables

Branch `ws/R-R-430`. 20 press table events in `incoming/R-430/era/events.json` (shape of R-425: `press-<end year>-<league>-table-<season>`, `newsOnly`, `unverified`, rows as `pos club [staged id] P W D L GF-GA pts`, champions, adjustments as printed). Date 30 April of the end year, `dateCertainty` season (no end dates printed).

## Staged
- Midland League 1893-94..1897-98 (5), RSSSF `engmidlandhist`
- Lancashire League 1893-94..1897-98 (5), RSSSF `englancashirehist`
- The Combination 1893-94..1897-98 (5), RSSSF `engcombinationhist`
- Northern League 1893-94..1896-97 (4) and 1897-98 (one event, Division One + Two), Wikipedia season pages
Pages were read through the summarising fetch tool; every figure was then checked in code, and the goal totals equal the page footers (Midland 440/706/823/793/443, Lancashire 655/872/1017/828/693, Combination 369/457/219/393/556).

## Not staged
- **Southern League Division One and Two 1894-98**: already staged as `press-1895..1898-southern-league-tables-*` (both divisions per event, checked); not duplicated.
- **Birmingham & District League 1893-98**: no final tables exist on a free source reached. Wikipedia "West Midlands (Regional) League" lists champions only (1893-94 Old Hill Wanderers, 1894-95 and 1895-96 Aston Villa Reserves, 1896-97 Hereford Thistle, 1897-98 Wolverhampton Wanderers Reserves; Robinson, Non-League Football Tables, as source); its season pages are red links; RSSSF has no page at the names tried (engbirmdistrict, engbirminghamhist, engbirmhist: 404). Wikipedia "Birmingham Combination" (a different, junior league founded 1892) gives champions only. No table events, no champion events written (champions-only is not the brief).
- Champion events for the leagues 1893-98: none were staged before (only Southern, Scottish, Irish, Football League); these events carry the champions in their notes.

## Checks (code: P = W+D+L, Pts = 2W+D, wins = losses, GF = GA per division)
All 20 tables: P = W+D+L exact; wins = losses and GF = GA exact. Pts differs from 2W+D only where the page prints an adjustment:
- Midland 1893-94: Burton Wanderers (-2), 35 v 37. Midland 1896-97: Glossop North End (+2), 27 played, 36 v 34 (page: 2 points for the unplayed match).
- Lancashire 1893-94: Heywood Central (-2), 14 v 16.
- Combination: Hanley Town 1894-95 (-2) 12 v 14; Leek 1895-96 (-2) 7 v 9; Middleton, Crewe Alexandra, Barnton Rovers 1896-97 (-2 each) 15/9/4 v 17/11/6; Tranmere Rovers 1897-98 (-2) 19 v 21.
- No printed mismatch other than these. Zero-played rows kept as printed (Lancashire 1893-94 Barrow, 1897-98 Bacup/Fairfield/Oldham County; Combination Gorton Villa, Dresden United; Northern Saltburn Swifts 1896-97, Britannia Rovers 1897-98 with the expunged records quoted in the notes, not counted).
- Combination 1895-96: Everton Liverpool II and Macclesfield level on 24 points, printed in that order with Everton named champions.

## Ids by judgement (staged id used, check)
Chesterfield (1896-98) = `chesterfield-town` (R-69: the 1884 club that played the Midland League; `chesterfield-fc` is 1919); Barnsley St.Peter's / Barnsley = `barnsley`; Macclesfield = `macclesfield-town`; Burslem Port Vale = `burslem-port-vale`; FC Nelson = `nelson`; Chirk AAA = `chirk`; Druids Ruabon = `druids`; Matlock = `matlock-town` and Whitby = `whitby-town` (same-name clubs, continuity not checked on a page); Wellingborough = `wellingborough`.
Left without an id although a similar id exists: Mansfield Town FC (1893-96; staged `mansfield-town` was formed 1897 as Mansfield Wesleyans), Stalybridge Rovers (`stalybridge-celtic` was formed 1909), Rushden Town (`rushden-and-diamonds` is 1992), Rochdale 1897-98 (`rochdale` formed 1907), Halliwell Rovers (core `halliwell` not verified as the same side), Nantwich (as R-425), Newark (`newark-caledonians`, `alma-newark` are other clubs), Derby County II and Everton Liverpool II (reserve sides).

## Clubs with no staged club record (not created)
Ashton North End, Bacup, Barnton Rovers, Britannia Rovers, Brotton, Buxton, Chorley, Clitheroe, Crook Town, Darlington Rise Carr Rangers, Derby County II, Dresden United, Everton Liverpool II, Fairfield, Garston Copper Works, Halliwell Rovers, Hanley Town FC, Horwich, Howden Rangers, Howden-le-Wear, Hurst Ramblers, Ilkeston Town, Leadgate Exiles, Leadgate Park, Liverpool South End, Loftus, Mansfield Greenhaigh's, Mansfield Town FC, Mexborough, Middleton, Nantwich, Newark, North Skelton Rovers, Oldham County, Rochdale, Rock Ferry, Rushden Town, Saltburn Swifts, Shildon United, Stalybridge Rovers, Stoke Swifts, Tow Law, White Star Wanderers, Worksop Town

## Next
1. Birmingham & District League 1893-98 tables from Michael Robinson's book or the English Non League Archive (spanglefish) if a free page opens; otherwise champions only.
2. Staged records for the table-only clubs above (Chorley, Fairfield, Bacup, Clitheroe, Ashton North End, Stalybridge Rovers, Rushden Town, Ilkeston Town, Tow Law, Crook Town, Mexborough, Rock Ferry, Buxton, Dresden United, Stoke Swifts).

## Fold (R-430, 2026-12-03)
- `incoming/R-430/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
