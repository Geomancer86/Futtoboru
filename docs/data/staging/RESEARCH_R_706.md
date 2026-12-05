# R-706 research: D61 Q-5 G1 regional pool 1892-93 and 1893-94

Branch `ws/R-R-706`, 2026-12-04. Free sources only (Wikipedia club, league-season, FA Cup and town pages). Dead sites not tried;
`rsssf.org/tablese/engmid.html` returned 404.

## Pool read
- Northern League: 1892-93 table (Middlesbrough Ironopolis, Newcastle United (East End), Sheffield United, Middlesbrough, Stockton, Darlington) and
  1893-94 table (Middlesbrough, Stockton, South Bank, Darlington, Bishop Auckland, Whitby, North Skelton Rovers, Darlington St Augustine's).
- Midland League: Wikipedia has no season pages for 1892-93 / 1893-94 and the club list gives no years, so the pool is the clubs whose own pages
  give Midland League years (Rotherham Town champions 1892-93, Burton Wanderers 1893-94, Leicester Fosse, Loughborough, Heanor Town, Gainsborough Trinity, Grantham Rovers, Long Eaton Rangers).
- Lancashire League: no season pages (404); Wikipedia lists only champions (Liverpool 1892-93, Blackpool 1893-94). Southport Central, South Shore, Fleetwood Rangers, Stockport County read from club pages.
- Football Alliance: ended after 1891-92 (no 1892-93 season); remnants are Long Eaton Rangers and the clubs that moved to the League. Birmingham St George's (not re-read), Sunderland Albion exist in core.
- FA Cup qualifying: the 1892-93 and 1893-94 pages give no qualifying-round tables, only clubs named in prose (Luton Town, Reading, Northwich Victoria, Stockport County, South Shore, Heanor Town, Fleetwood Rangers ...).

## Written
- `proposed/regional_pool_1892-94_R-706.json` (the sidecar): one row per club and season group, 25 clubs: `club`, `seasons`, `pool`, `ground` (id, or null when no page names the 1892-94 ground), `place` (place id), `status` (`professional` or null), `statusBasis` (quote and year), `notes`, `sources`. Every club id already existed in staging or core.
- `places.json` +5 (heanor, grantham, fleetwood, whitby, north-skelton) with area and coordinates from the Wikipedia town pages; the other 20 towns already exist.
- `grounds.json` +7 (Kingsway Bishop Auckland, Chesnut Grove Darlington, Cow Gap Lane South Shore, Copse Fleetwood, Harlaxton Road Grantham, Recreation Ground Long Eaton, Caversham Cricket Ground Reading), capacities not read.
- `text/en` and `text/es` history for 5 clubs: middlesbrough-ironopolis, newcastle-east-end, northwich-victoria, luton-town, bishop-auckland.
- No correction rows: no existing record was wrong.

## Status found (a page with a year)
professional: middlesbrough-ironopolis (1889), newcastle-east-end (1889), northwich-victoria (1892, one more season), luton-town (1891), south-shore (paid players 1885-86), southport-central (founded 1888 as professional, "plans to pay players").
Reading: professional from 1895, earlier status not printed, left unknown. Darlington (professional 1908) and Bishop Auckland (undated "amateur sides") left unknown.

## Gaps
- Status unknown for 18 of 25 clubs; Wikipedia rarely states it for 1892-94. A later run needs club histories or a contemporary press source.
- Grounds not found for the era: whitby-town, north-skelton-rovers (ground "at North Skelton", unnamed), loughborough, heanor-town, southport-central, rotherham-town. Rotherham Town (1878) page not read.
- Several grounds are undated on the page (Stockton, Chesnut Grove, Harlaxton Road, Copse, Dallow Lane): treated as the ground of the era without proof.
- Midland League and Lancashire League 1892-94 member lists, and the FA Cup qualifying rounds, are not on any free page read: membership of many clubs per season is therefore partial.
- Clubs not covered: Bootle, Ardwick, Casuals, Marlow, Shankhouse, Mexborough, Staveley, Hucknall, Kidderminster and the smaller Lancashire League sides (Chorley, Horwich, Clitheroe, Haydock, Prescot, Earlestown, Ashton North End, Oswaldtwistle Rovers, Heywood Central, Higher Walton).

## Fold (R-706, 2026-12-04)
- `incoming/R-706/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/regional_pool_1892-94_R-706.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 2 new, 0 identical, 3 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - text/es/history.json: club `middlesbrough-ironopolis` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `newcastle-east-end` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `luton-town` differs (the longer text kept, sources unioned)
