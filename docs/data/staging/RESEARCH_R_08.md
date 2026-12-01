# R-08: Northern, Midland, Lancashire leagues and The Combination, 1888-92 (research notes)

## Sources
Wikipedia season pages (Northern Football League 1889-90, 1890-91, 1891-92), club pages for each club, `The_Combination`;
RSSSF Midland League and Lancashire League history pages (final tables); Football Club History Database (fchd.info).
Pages were read through a summarising fetch. Column order of RSSSF tables: played-points, (goals for-against), W D L.

## Done
- `clubs.json`: 49 records (10 FA Cup clubs named in RESEARCH_R_02, the Northern League, Midland League, Lancashire League
  and Combination clubs with a source; 12 Lancashire League clubs are table-only records). Foundings, origins, grounds in notes.
- `grounds.json` 26, `places.json` 20 (lat/lon where the Wikipedia API gave primary coordinates; no populations read),
  `text/en/history.json` 24 club histories, `era/events.json` 23 news-only events (foundings, champions, collapses).
- No squads: no page read names players for these clubs (Arthur Wharton at Rotherham Town 1889-94 is the one name seen).
- Core ids reused, not duplicated: bramall-lane (Sheffield United's ground), derby-junction, long-eaton-rangers,
  sunderland-albion, birmingham-st-georges (= Mitchell St George's of the Combination), witton, halliwell, notts-rangers,
  small-heath, lincoln-city (staged), south-shore, heeley (maybe "Sheffield" in the 1889-90 Midland table; unsure).
- `witton-albion` was dropped: core aliases.json treats it as an alias of a live id.

## Formats and tables (for later competitions.json entries)

### The Combination 1888-89 (first incarnation)
Founding meeting at Crewe, 10 clubs: Small Heath Alliance, Walsall Town Swifts, Derby Midland, Notts Rangers, Burslem Port Vale,
Leek, Crewe Alexandra, Newton Heath, Witton, Blackburn Olympic; Mitchell St George's, Halliwell, Derby Junction pledged; Northwich
Victoria asked to join; cap of 20 members. Teams listed as playing: Bootle, Blackburn Olympic, Burslem Port Vale, Crewe Alexandra,
Grimsby Town, Lincoln City, Newton Heath, Small Heath, South Shore. Fixtures arranged by the clubs; no table, no champion
(Newton Heath best, 10 wins in 14). Wound up 5 April 1889; the Football Alliance followed. (Combination of 1890-91 is a second league.)

### Northern League (founded 1889; double round-robin, points 2/1/0, ties by goal ratio)
1889-90 (10 clubs, 18 games each): 1 Darlington St Augustine's 12-2-4 39-17 26 (champions); 2 Newcastle West End 12-2-4 44-24 26;
3 Stockton 10-4-4 41-18 24; 4 Newcastle East End 9-3-6 32-28 21; 5 Darlington 7-6-5 46-20 20; 6 Middlesbrough 8-3-7 42-37 19;
7 South Bank 6-2-10 33-60 14 (left); 8 Auckland Town 4-4-10 41-49 12; 9 Birtley 3-3-12 28-48 9; 10 Elswick Rangers 2-5-11 21-66 9.
1890-91 (8 clubs, 14 games): 1 Middlesbrough Ironopolis 9-2-3 37-34 20 (champions); 2 Middlesbrough 8-3-3 38-17 19;
3 Sunderland Albion 7-3-4 33-16 17; 4 Stockton 8-1-5 40-24 17; 5 Darlington 7-0-7 25-29 14; 6 Newcastle East End 5-2-7 25-39 12;
7 Newcastle West End 3-4-7 21-38 10; 8 Darlington St Augustine's 0-3-11 14-36 3. New: Ironopolis, Sunderland Albion.
1891-92 (9 clubs, 16 games): 1 Middlesbrough Ironopolis 14-1-1 49-13 29 (champions); 2 Middlesbrough 13-0-3 33-13 26;
3 Sheffield United 10-2-4 49-21 22; 4 Newcastle East End 9-2-5 37-20 20; 5 Stockton 6-2-8 31-34 14; 6 Sunderland Albion 5-0-11 36-38 10
(left); 7 South Bank 3-2-11 21-50 8; 8 Newcastle West End 4-0-12 21-56 8; 9 Darlington 2-3-11 17-49 7. New: Sheffield United, South Bank.

### Midland League (founded 1889; double round-robin planned, many unplayed fixtures)
1889-90 (11 clubs): 1 Lincoln City 20 games 16-2-2 75-19 34 (champions); 2 Derby Midland 19, 11-3-5 41-30 25; 3 Rotherham Town 20, 11-3-6 44-27 25;
4 Burton Wanderers 20, 11-3-6 42-40 25; 5 Staveley 20, 9-4-7 46-28 22; 6 Warwick County 20, 9-4-7 36-28 22; 7 Gainsborough Trinity 19, 8-5-6 47-32 21;
8 Derby Junction 18, 7-2-9 32-49 16; 9 Leek 20, 3-2-15 26-64 8; 10 Notts Rangers 15, 1-4-10 11-36 6 (left); 11 Sheffield 19, 2-2-15 19-66 6 (left).
1890-91 (10 playing, 18 games): 1 Gainsborough Trinity 10-4-4 58-21 24 (champions); 2 Long Eaton Rangers 10-2-6 50-33 22; 3 Lincoln City 7-6-5 34-21 20 (to the Alliance);
4 Derby Midland 8-4-6 28-28 20; 5 Sheffield United 8-3-7 32-25 19; 6 Burton Wanderers 7-4-7 25-33 18; 7 Rotherham Town 7-4-7 20-28 18;
8 Burslem Port Vale 7-2-9 35-43 16; 9 Derby Junction 5-5-8 18-30 15; 10 Staveley 2-4-12 19-57 8. Kidderminster and Warwick County left (records expunged).
1891-92 (11 playing, 20 games): 1 Rotherham Town 13-1-6 70-41 27 (champions); 2 Gainsborough Trinity 12-2-6 49-31 26; 3 Burslem Port Vale 11-1-8 49-33 23;
4 Wednesbury Old Athletic 9-5-6 49-41 23; 5 Burton Wanderers 10-2-8 48-32 22; 6 Doncaster Rovers 8-5-7 30-36 21; 7 Grantham Rovers 6-6-8 29-37 18;
8 Loughborough Town 8-1-11 42-46 17; 9 Long Eaton Rangers 5-7-8 32-46 17; 10 Derby Junction 4-5-11 21-41 13; 11 Leicester Fosse 5-3-12 21-56 13. Staveley retired.
New in 1891-92: Kettering, Mansfield Town, Newark (no records made). Note: RSSSF's 1889-90 and 1890-91 pages list new clubs for the next season (Long Eaton Rangers, Sheffield United, Burslem Port Vale, Kidderminster joined for 1890-91; Wednesbury Old Athletic, Grantham Rovers, Doncaster Rovers, Loughborough Town, Leicester Fosse for 1891-92). There was also a separate Midland (Football) Alliance 1890-91 (Notts County Rovers led), not researched.

### Lancashire League (founded 1889 by Bury officials)
1889-90 (13 clubs, 24 games): 1 Higher Walton 14-4-6 68-43 32 (champions); 2 Bury 14-3-7 65-35 31; 3 Heywood Central 14-2-8 64-38 30; 4 Nelson 12-4-8 55-44 28;
5 Blackpool 10-6-8 61-46 26; 6 Southport Central 9-7-8 40-32 25; 7 Heywood 10-5-9 54-49 25; 8 Blackburn Park Road 8-6-10 44-47 22 (left); 9 West Manchester 9-4-11 44-70 22;
10 Hyde 8-5-11 46-56 21 (to the Combination); 11 Oswaldtwistle Rovers 8-4-12 39-62 20; 12 Fleetwood Rangers 7-5-12 35-51 19; 13 Rossendale 4-3-17 37-79 11. New: Burnley Union Star.
1890-91 (11 playing, 20 games): 1 Bury 15-3-2 74-32 33 (champions); 2 Blackpool 14-2-4 62-39 30; 3 Heywood Central 13-3-4 77-34 29; 4 Nelson 10-4-6 68-54 24; 5 Heywood 8-4-8 42-54 20;
6 Southport Central 8-3-9 43-55 19; 7 Rossendale 8-1-11 42-43 17; 8 Fleetwood Rangers 6-4-10 39-61 16; 9 Higher Walton 6-3-11 45-57 15; 10 West Manchester 3-4-13 41-70 10;
11 Oswaldtwistle Rovers 1-5-14 25-59 7 (left). Burnley Union Star left, no games. New: South Shore, Witton Albion.
1891-92 (12 clubs, 22 games): 1 Bury 20-0-2 76-20 40 (champions); 2 Blackpool 16-3-3 74-32 35; 3 Fleetwood Rangers 12-5-5 85-41 29; 4 Rossendale 12-3-7 64-38 27; 5 Southport Central 12-3-7 58-47 27;
6 Nelson 10-4-8 82-63 24; 7 Heywood Central 10-3-9 67-46 23; 8 Higher Walton 5-7-10 46-63 17; 9 South Shore 5-7-10 48-66 17; 10 West Manchester 4-4-14 40-75 12; 11 Witton Albion 3-2-17 31-111 8 (left);
12 Heywood 1-3-18 21-89 5 (left). RSSSF flags goal errors. New: Liverpool and Fairfield (who they are not read).
Conflict: the Higher Walton page lists its title as 1890-91 in the honours table but 1889-90 in the text and RSSSF; used 1889-90. The Higher Walton page says 14 founders in 1890; Wikipedia's league page says 1889.

## FA Cup 1890-91 qualifying run (93rd Highland Regiment)
Beat Luton Town 7-0, Watford Rovers 3-2, Swindon Town 6-0, Ipswich Town 4-1; first round proper. Already a staged event (R-02).

## Gaps
- Founder club lists of the Northern League (the ten of 1889-90 are the table), Midland League and Lancashire League names are the first-season tables; no meeting dates.
- Populations and 1891 census for the new places: not read. No coordinates for Rotherham, Gainsborough, Burslem, Bury, Higher Walton, South Bank, Birtley (the API gave none for the title tried).
- Founding year / origin: not found for Darlington St Augustine's, Birtley, Elswick Rangers, Leek, Wednesbury Old Athletic, Grantham Rovers, Loughborough Town and the 12 Lancashire table-only clubs.
- Watford and Luton FA Cup 1890-91 details, Football Alliance status of Sheffield United and Burton Wanderers: not on the pages read.
- Kettering, Mansfield Town, Newark, Liverpool, Fairfield and Nelson (FC Nelson) lack dedicated records or research.
- No squads, officials or players found; line-ups would need club histories.
- "Sheffield" of the 1889-90 Midland table is probably Sheffield FC (the oldest club) or a Heeley-type side; unsure.

## Unsure id pairs
- `heeley` (core) vs "Sheffield" in the Midland League 1889-90: not matched.
- `birmingham-st-georges` (core) = Mitchell St George's of the Combination: assumed.
- `watford-rovers` vs a later `watford` club: kept as Rovers; founding year 1881 (infobox) vs 1898 (text).
- `burslem-port-vale`: Port Vale 1876/1879 dispute; the 1892 League entrant.

## Next
1. Club history sites for squads of Lincoln City, Gainsborough Trinity, Rotherham Town, Ironopolis and Middlesbrough (Northern/Midland champions) and the Wednesbury Old Athletic / Doncaster / Leicester Fosse sides.
2. Midland League and Lancashire League 1892-93 and FA Cup first-round line-ups of the non-League sides of 1890-92 (Kidderminster, 93rd, Clapton, Casuals).
3. Populations and census for the Tees and Tyne towns and Midland towns added here (Vision of Britain, as in R-06).

## Fold (R-08, 2026-12-01)
- `incoming/R-08/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
