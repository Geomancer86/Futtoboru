# R-63: Southern League 1894-95 to 1900-01 (research notes)

## Sources
Wikipedia: Southern Football League (first 100,000 characters), the seven season pages `YYYY-YY Southern Football League` (tables from RSSSF),
club pages (Millwall, Southampton, Tottenham, Reading, Portsmouth, QPR, West Ham, Bristol City, Bristol Rovers, Gillingham),
ground pages (The Dell Southampton, White Hart Lane, Fratton Park, Memorial Recreation Ground, Eastville Stadium, Priestfield), town pages.
Read through the summarising fetch tool. No site refused. Elm Park and `White_Hart_Lane_(stadium)` URLs gave 404 (not retried via other paths).

## Done
- `clubs.json` 48: 10 main clubs (Millwall Athletic, Southampton, Tottenham Hotspur, Reading, Portsmouth, QPR, West Ham United,
  Bristol City, Bristol Rovers, New Brompton) + 38 table-only records. Already staged/core and reused (not duplicated):
  `luton-town`, `clapton`, `swindon-town`, `kettering` (staged), `chatham-town` (core). Arsenal's staged id is `royal-arsenal`.
- `grounds.json` 15, `places.json` 8 (one 1891 population: Gillingham 27,809), `era/events.json` 13 news-only events (founding, seven champions, West Ham rename, Portsmouth formed, Dell and White Hart Lane openings, Bristol City to the League),
  `text/en` + `text/es` club histories 10 each.
- `proposed/staging_corrections.json`: appends a note to `press-1901-fa-cup-final-tottenham-sheffield-united` (Tottenham were Southern League champions of 1899-1900, the only non-League winners since 1888) and points to `tottenham-hotspur`. `applied: false`.
- No squads (no page read names players). No `proposed/core_corrections.json`.

## Founding and format
Founded 1894 on the initiative of Millwall Athletic, after an earlier southern league attempt (Woolwich Arsenal involved) failed against London FA opposition; Arsenal joined the Football League in 1893. Arsenal's application to enter its reserve side in Division Two was refused.
Two divisions, 2 points a win, 1 a draw, goal average to separate ties, promotion/relegation by test matches. Founder Division One: Chatham, Clapton, Ilford, Luton, Millwall Athletic, Reading, Royal Ordnance Factories, Southampton St Mary's (replaced 2nd Scots Guards), Swindon Town. Division Two: Bromley, Chesham, Maidenhead, New Brompton, Old St Stephen's, Sheppey United, Uxbridge.

## Final tables (P W D L F-A Pts)
### 1894-95 Division One (champions Millwall Athletic)
1 Millwall Athletic 16 12 4 0 68-19 28; 2 Luton Town 16 9 4 3 36-22 22; 3 Southampton St Mary's 16 9 2 5 34-25 20; 4 Ilford 16 6 3 7 26-40 15; 5 Reading 16 6 2 8 33-38 14; 6 Chatham Town 16 4 5 7 22-25 13; 7 Royal Ordnance Factories 16 3 6 7 20-30 12; 8 Clapton 16 5 1 10 22-38 11; 9 Swindon Town 16 4 1 11 24-48 9.
Division Two (champions New Brompton): 1 New Brompton 12 11 0 1 57-10 22; 2 Sheppey United 12 6 1 5 25-23 13; 3 Old St Stephen's 12 6 0 6 26-26 12; 4 Uxbridge 12 4 3 5 14-20 11; 5 Bromley 12 4 1 7 23-30 9; 6 Chesham 12 3 3 6 20-42 9; 7 Maidenhead 12 2 4 6 19-33 8.
Tests: Swindon 1-5 New Brompton; Clapton 5-1 Sheppey; ROF 3-1 Old St Stephen's. Millwall invited to the Football League, declined.
### 1895-96 Division One (champions Millwall Athletic)
1 Millwall Athletic 18 16 1 1 75-16 33; 2 Luton Town 18 13 1 4 68-14 27; 3 Southampton St Mary's 18 12 0 6 44-23 24; 4 Reading 18 11 1 6 45-38 23; 5 Chatham Town 18 9 2 7 43-45 20; 6 New Brompton 18 7 4 7 30-37 18; 7 Swindon Town 18 6 4 8 38-41 16; 8 Clapton 18 4 2 12 30-67 10; 9 Royal Ordnance Factories 18 3 3 12 23-44 9; 10 Ilford 18 0 0 18 10-81 0.
Division Two (champions Wolverton LNWR): 1 Wolverton L&NWR 16 13 1 2 43-10 27; 2 Sheppey United 16 11 3 2 60-19 25; 3 1st Scots Guards 16 8 5 3 37-22 21; 4 Uxbridge 16 9 1 6 28-23 19; 5 Old St Stephen's 16 6 3 7 34-21 15; 6 Guildford 16 7 1 8 29-41 15; 7 Maidenhead 16 4 1 11 20-49 9; 8 Chesham 16 2 3 11 15-48 7; 9 Bromley 16 2 2 12 16-49 6 (Windsor & Eton resigned after one match, expunged).
Tests: Ilford 0-2 Wolverton; ROF 2-4 Sheppey (ROF kept their place); Clapton 4-1 1st Scots Guards. Luton (to the United League), Clapton and Ilford left. Luton refused Football League election (10 votes).
### 1896-97 Division One (champions Southampton St Mary's)
1 Southampton St Mary's 20 15 5 0 63-18 35; 2 Millwall Athletic 20 13 5 2 63-24 31; 3 Chatham Town 20 13 1 6 54-29 27; 4 Tottenham Hotspur 20 9 4 7 43-29 22; 5 Gravesend United 20 9 4 7 35-34 22; 6 Swindon Town 20 8 3 9 33-37 19; 7 Reading 20 8 3 9 31-49 19; 8 New Brompton 20 7 2 11 32-42 16; 9 Northfleet 20 5 4 11 24-46 14; 10 Sheppey United 20 5 1 14 34-47 11; 11 Wolverton L&NWR 20 2 0 18 17-74 4. Royal Ordnance Factories resigned after 7 matches (expunged).
Division Two (champions Dartford, 24 games): 1 Dartford 36; 2 RETB Chatham 31; 3 Freemantle 28; 4 Uxbridge 27; 5 Wycombe Wanderers 26; 6 Chesham 25; 7 Southall 24; 8 1st Scots Guards 24; 9 Warmley 23; 10 West Herts 23; 11 Old St Stephen's 17; 12 Maidenhead 16; 13 1st Coldstream Guards 12 (full lines on the season page).
Tests: Wolverton 2-0 Dartford; Sheppey 2-1 RETB Chatham; Freemantle 3-0 Northfleet (Freemantle then withdrew). New: Northfleet, Gravesend United, Tottenham Hotspur (Division One).
### 1897-98 Division One (champions Southampton)
1 Southampton 22 18 1 3 53-18 37; 2 Bristol City 22 13 7 2 67-33 33; 3 Tottenham Hotspur 22 12 4 6 52-31 28; 4 Chatham Town 22 12 4 6 50-34 28; 5 Reading 22 8 7 7 39-31 23; 6 New Brompton 22 9 4 9 37-37 22; 7 Sheppey United 22 10 1 11 40-49 21; 8 Gravesend United 22 7 6 9 28-39 20; 9 Millwall Athletic 22 8 2 12 48-45 18; 10 Swindon Town 22 7 2 13 36-48 16; 11 Northfleet 22 4 3 15 29-60 11; 12 Wolverton L&NWR 22 3 1 18 28-82 7.
Division Two (champions Royal Artillery Portsmouth): 1 RA Portsmouth 22 19 1 2 75-22 39; 2 Warmley 22 19 0 3 108-15 38; 3 West Herts 28; 4 Uxbridge 24; 5 St Albans 23; 6 Dartford 22; 7 Southall 18; 8 Chesham 18; 9 Old St Stephen's 16; 10 Wycombe 16; 11 Maidenhead 12; 12 RETB Chatham 10.
Test mini-league: RA Portsmouth 7, Warmley 5, Northfleet 2, Wolverton 2 (both Division Two clubs promoted; Northfleet left the league). New: Bristol City.
### 1898-99 Division One (champions Southampton)
1 Southampton 24 15 5 4 54-24 35; 2 Bristol City 24 15 3 6 55-33 33; 3 Millwall Athletic 24 12 6 6 59-35 30; 4 Chatham Town 24 10 8 6 32-23 28; 5 Reading 24 9 8 7 31-24 26; 6 New Brompton 24 10 5 9 38-30 25; 7 Tottenham Hotspur 24 10 4 10 40-36 24; 8 Bedminster 24 10 4 10 35-39 24; 9 Swindon Town 24 9 5 10 43-49 23; 10 Brighton United 24 9 2 13 37-48 20; 11 Gravesend United 24 7 5 12 42-52 19; 12 Sheppey United 24 5 3 16 23-53 13; 13 Royal Artillery Portsmouth 24 4 4 16 17-60 12; Warmley resigned after 17 matches (expunged).
Division Two London (Thames Ironworks): 1 Thames Ironworks 22 19 1 2 64-16 39; 2 Wolverton L&NWR 30; 3 Watford 30; 4 Brentford 25; 5 Wycombe 22; 6 Southall 22; 7 Chesham 20; 8 St Albans 19; 9 Shepherds Bush 17; 10 Fulham 16; 11 Uxbridge 16; 12 Maidenhead 8.
Division Two South-West (Cowes, 10 games): Cowes 10-0-0 52-10 20; Ryde 14; Freemantle 10; Sandown Bay 8; Eastleigh Athletic 4; Andover 4; East Lancs Regiment resigned, Trowbridge Town none; liquidated afterwards.
Tests: RA Portsmouth 1-4 Cowes; Sheppey 1-1 Thames Ironworks. Unsure: the page lead says Thames beat Cowes 3-1 in a playoff, which the test-match section does not show.
### 1899-1900 Division One (champions Tottenham Hotspur)
1 Tottenham Hotspur 28 20 4 4 67-26 44; 2 Portsmouth 28 20 1 7 59-29 41; 3 Southampton 28 17 1 10 70-33 35; 4 Reading 28 15 2 11 41-28 32; 5 Swindon Town 28 15 2 11 50-42 32; 6 Bedminster 28 13 2 13 44-45 28; 7 Millwall Athletic 28 12 3 13 36-37 27; 8 Queens Park Rangers 28 12 2 14 50-58 26; 9 Bristol City 28 9 7 12 44-47 25; 10 Bristol Rovers 28 11 3 14 46-55 25; 11 New Brompton 28 9 6 13 39-49 24; 12 Gravesend United 28 10 4 14 38-58 24; 13 Chatham Town 28 10 3 15 38-58 23; 14 Thames Ironworks 28 8 5 15 30-45 21; 15 Sheppey United 28 3 7 18 24-66 13. Brighton United (22 played) and Cowes (13) resigned, expunged.
Division Two (Watford, 20 games): Watford 14-2-4 57-25 30; Fulham 24; Chesham Town 24; Wolverton 24; Grays United 22; Shepherds Bush 22; Dartford 19; Wycombe 19; Brentford 17; Southall 15; Maidenhead 4.
Tests 30 Apr 1900: Thames Ironworks 5-1 Fulham; Sheppey 1-2 Watford. New: QPR, Bristol Rovers, Portsmouth (Division One), Dartford, Grays United. Bedminster merged into Bristol City.
### 1900-01 Division One (champions Southampton)
1 Southampton 28 18 5 5 58-26 41; 2 Bristol City 28 17 5 6 54-27 39; 3 Portsmouth 28 17 4 7 56-32 38; 4 Millwall Athletic 28 17 2 9 55-32 36; 5 Tottenham Hotspur 28 16 4 8 55-33 36; 6 West Ham United 28 14 5 9 40-28 33; 7 Bristol Rovers 28 14 4 10 46-35 32; 8 Queens Park Rangers 28 11 4 13 43-48 26; 9 Reading 28 8 8 12 24-25 24; 10 Luton Town 28 11 2 15 43-49 24; 11 Kettering 28 7 9 12 33-46 23; 12 New Brompton 28 7 5 16 34-51 19; 13 Gravesend United 28 6 7 15 32-85 19; 14 Watford 28 6 4 18 24-52 16; 15 Swindon Town 28 3 8 17 19-47 14; Chatham Town resigned after 10 matches.
Division Two (Brentford, 16 games): Brentford 14-2-0 63-11 30; Grays United 26; Sheppey United 17; Shepherds Bush 17; Fulham 16; Chesham Town 11; Maidenhead 9; Wycombe 9; Southall 9.
Both tests 0-0 (Swindon, Watford stayed up; Grays refused extra time). Bristol City left for the Football League; Luton returned (the season page says "relegated from the Football League"; not checked against the League pages here).

## Gaps and unsure
- Division Two lines below second place are summarised as points; full lines are on the season pages.
- Wikipedia's Southampton page is inconsistent on the number of titles (six or seven); the season tables give 1896-97, 1897-98, 1898-99 and 1900-01 in this window.
- Millwall Athletic's move into the Athletic Grounds, Elm Park capacity, White Hart Lane 1899 capacity, Fratton Park cost: not given.
- 1891 populations missing for Southampton, Portsmouth, Reading, Tottenham, Bristol, Isle of Dogs, West Ham (pages silent or truncated); the Vision of Britain mirror was not tried.
- Event days for champions are placeholders (1 April, certainty year). The 1896-97 page contradicts itself on whether Tottenham also applied to the Football League.
- Squads: none sourced. Luton, Clapton, Swindon, Chatham untouched (already staged/core).

## Next
1. Southern League 1894-1901 squads (Southampton, Millwall, Tottenham season pages / club history sites).
2. Southern League 1901-1910 (Tottenham and Southampton FA Cup runs, West Ham, Fulham, Brentford grounds).
3. 1891 census populations for Southampton, Portsmouth, Reading, Bristol, Tottenham via the Vision of Britain mirror.

## Fold (R-63, 2026-12-01)
- `incoming/R-63/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
