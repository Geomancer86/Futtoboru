# R-76: Southern League 1901-02 to 1909-10 (research notes)

## Sources
Wikipedia season pages `YYYY-YY Southern Football_League` (tables from RSSSF) for the nine seasons; club pages (Fulham, Brighton & Hove Albion and its history page, Northampton Town, Crystal Palace, Norwich City, Plymouth Argyle, Southend United, Coventry City, Exeter City, Leyton Orient, Leyton FC, Croydon Common, Tottenham Hotspur); ground pages (Craven Cottage, Goldstone Ground, County Ground Northampton, The Nest (football ground), Home Park); town pages; `1907-08` and `1908-09 Football League`. Read through the summarising fetch tool; no site refused. `The_Nest_(stadium)` and `Home_Park_(stadium)` were 404/disambiguation (the football-ground and plain titles worked). The Football League pages gave no vote counts for 1907 or 1908.

## Done
- `clubs.json` 28: 11 main clubs (Northampton Town, Brighton & Hove Albion, Crystal Palace, Norwich City, Plymouth Argyle, Southend United, Coventry City, Exeter City, Clapton Orient, Croydon Common, Leyton) + Bradford Park Avenue (thin) + 16 table-only. Reused (not duplicated) from staging/core: `fulham`, `brentford`, `watford`, `west-ham-united`, `queens-park-rangers`, `portsmouth`, `bristol-rovers`, `tottenham-hotspur`, `millwall-athletic`, `new-brompton`, `southampton`, `reading`, `swindon-town`, `luton-town`, `kettering`, `stoke`, `grays-united`, `wycombe-wanderers`, `southall`, `maidenhead`, `chesham-town`, `shepherds-bush`. `brighton-united` (1898-1900) is a different club from `brighton-and-hove-albion`. `clapton` (amateur Clapton FC of 1894) is not Clapton Orient. Millwall Athletic is `millwall-athletic` (renamed Millwall 1903; the Millwall pages' name change was noted only).
- `grounds.json` 10 (Craven Cottage, Goldstone Ground, County Ground Northampton, Newmarket Road, The Nest Norwich, Home Park, The Nest Selhurst, Highfield Road, St James Park Exeter, Roots Hall Field); `crystal-palace-ground` (staged R-35) reused for Crystal Palace; `newcastle-road` is Sunderland's and was not the Norwich ground the brief hinted at.
- `places.json` 9 (Northampton, Norwich, Plymouth, Southend-on-Sea, Exeter, Croydon, Leyton, Fulham, Hove) with coordinates; 1901 census only for Northampton (table 87,021 vs text 90,923 conflict) and Southend (about 29,000).
- `era/events.json` 16 news-only events: nine champions 1902-1910, Clapton Orient 1905, Fulham 1907, Tottenham and Bradford Park Avenue 1908 elected to the Football League, formations of Brighton & Hove Albion, Norwich City, Crystal Palace, Southend United.
- `text/en` + `text/es` histories for 11 clubs (Fulham, Brighton, Northampton, Crystal Palace, Norwich, Plymouth, Southend, Coventry, Exeter, Clapton Orient, Croydon Common).
- No squads: no page read names players per season. No core corrections.

## Membership and tables
Points 2/1/0, goal average (ratio) to separate ties. Test matches only in 1901-02 and 1902-03.

### 1901-02 (Division One 16 clubs, 30 matches; Division Two 9)
Div One: 1 Portsmouth 20-7-3 67-24 47; 2 Tottenham Hotspur 18-6-6 61-22 42; 3 Southampton 18-6-6 71-28 42; 4 West Ham United 40; 5 Reading 39; 6 Millwall Athletic 32; 7 Luton Town 32; 8 Kettering 29; 9 Bristol Rovers 29; 10 New Brompton 27; 11 Northampton Town 27 (53-65); 12 Queens Park Rangers 24; 13 Watford 22; 14 Wellingborough 21; 15 Brentford 20; 16 Swindon Town 2-3-25 17-92 7.
Div Two (champions Fulham 13-0-3 51-19 26): Fulham, Grays United 25, Brighton & Hove Albion 22, Wycombe 17, West Hampstead 16, Shepherds Bush 13, Southall 12, Maidenhead 7, Chesham Town 6. Tests: Swindon 3-0 Fulham (30 Apr 1902, Elm Park); Brentford 1-1 Grays (Grays refused extra time again).
### 1902-03 (Division One 16, 30 matches; Division Two 6, 10 matches)
Div One: 1 Southampton 20-8-2 83-20 48; 2 Reading 45; 3 Portsmouth 41; 4 Tottenham 35; 5 Bristol Rovers 34; 6 New Brompton 33; 7 Millwall Athletic 31; 8 Northampton 30; 9 QPR 28; 10 West Ham 28; 11 Luton 27; 12 Swindon 27; 13 Kettering 27; 14 Wellingborough 25; 15 Watford 16; 16 Brentford 5. Div Two: Fulham 7-1-2 27-7 15; Brighton 15 (34-11); Grays 14; Wycombe 9; Chesham 5; Southall 2. Tests 27 Apr 1903: Brentford 7-2 Fulham (Fulham promoted anyway, Division One to 18); Brighton 5-3 Watford (swap).
### 1903-04 (Division One 18, 34 matches; Division Two 11)
Div One: 1 Southampton 22-6-6 75-30 50; 2 Tottenham 43; 3 Bristol Rovers 42; 4 Portsmouth 42; 5 QPR 41; 6 Reading 41; 7 Millwall 40; 8 Luton 40; 9 Plymouth Argyle 36 (newly elected); 10 Swindon 31; 11 Fulham 30; 12 West Ham 27; 13 Brentford 27; 14 Wellingborough 27; 15 Northampton 27; 16 New Brompton 25; 17 Brighton & Hove Albion 24; 18 Kettering 19 (resigned). Div Two: Watford 18-2-0 70-15 38 (champions, promoted), Portsmouth II 32, Millwall II 22 (resigned), Southampton II 21, Grays United 21, Fulham II 20, Swindon II 19, Reading II 18, Wycombe 15, Southall 10, Chesham Town 4 (resigned). First reserve sides in Division Two.
### 1904-05 (Division One 18, 34 matches; Division Two 12 of 22)
Div One: 1 Bristol Rovers 20-8-6 74-36 48; 2 Reading 43; 3 Southampton 43; 4 Plymouth 41; 5 Tottenham 38; 6 Fulham 38; 7 QPR 36; 8 Portsmouth 36; 9 New Brompton 33; 10 Watford 33; 11 West Ham 32; 12 Brighton 32; 13 Northampton 32; 14 Brentford 29; 15 Millwall 29; 16 Swindon 29; 17 Luton 27; 18 Wellingborough 13 (resigned). Div Two: Fulham II 16-4-2 78-25 36 champions; Portsmouth II 30; Swindon II 27; Grays 25; Southampton II 25; Brighton II 21 (resigned); West Ham II 21; Clapton Orient 21 (elected to the Football League); Watford II 16; Southall 16 (resigned); Wycombe 14; Reading II 12.
### 1905-06 (Division One 18; Division Two 13 of 24)
Div One: 1 Fulham 19-12-3 44-15 50; 2 Southampton 45; 3 Portsmouth 43; 4 Luton 41; 5 Tottenham 39; 6 Plymouth 39; 7 Norwich City 36 (new); 8 Bristol Rovers 35; 9 Brentford 35; 10 Reading 33; 11 West Ham 33; 12 Millwall 33; 13 QPR 31; 14 Watford 26; 15 Swindon 25; 16 Brighton 25; 17 New Brompton 22; 18 Northampton 21. Div Two: Crystal Palace 19-4-1 66-14 42 and Leyton 38 promoted; Portsmouth II 32; Fulham II 28; Southampton II 23; Southern United 23 (resigned); St Leonards United 22 (renamed Hastings & St Leonards United); Watford II 21; West Ham II 19; Grays 19 (resigned); Reading II 17; Swindon II 15; Wycombe 13.
### 1906-07 (Division One 20, 38 matches; Division Two 12)
Div One: 1 Fulham 20-13-5 58-32 53; 2 Portsmouth 51; 3 Brighton 45; 4 Luton 45; 5 West Ham 44; 6 Tottenham 43; 7 Millwall 42; 8 Norwich 42; 9 Watford 42; 10 Brentford 42; 11 Southampton 35; 12 Reading 34; 13 Leyton 34; 14 Bristol Rovers 33; 15 Plymouth 33; 16 New Brompton 33; 17 Swindon 33; 18 QPR 32; 19 Crystal Palace 25; 20 Northampton 19. Div Two: Southend United 14-5-3 58-23 33 champions; West Ham II 31; Portsmouth II 28; Fulham II 26; Hastings & St Leonards 24 (21 played); Tunbridge Wells Rangers 21 (from Kent League); Salisbury City 20; Southampton II 18; Swindon II 17; Reading II 16; Royal Engineers Aldershot 14 (21 played); Wycombe 14. Reserves of West Ham, Fulham, Reading and the RE side left. Fulham elected to the Football League in place of Burton United.
### 1907-08 (Division One 20; Division Two 10 of 18)
Div One: 1 QPR 21-9-8 82-57 51; 2 Plymouth 49; 3 Millwall 46; 4 Crystal Palace 44; 5 Swindon 42; 6 Bristol Rovers 42; 7 Tottenham 41; 8 Northampton 41; 9 Portsmouth 40; 10 West Ham 40; 11 Southampton 38; 12 Reading 36; 13 Bradford Park Avenue 36 (new); 14 Watford 34; 15 Norwich 33; 16 Brentford 33; 17 Brighton 32; 18 Luton 30; 19 Leyton 27; 20 New Brompton 25. Div Two: Southend United 13-3-2 47-16 29 (promoted); Portsmouth II 25; Croydon Common 23 (new); Hastings & St Leonards 22; Southampton II 18; Tunbridge Wells 17; Salisbury 16; Swindon II 15; Brighton II 12; Wycombe 3. All reserve sides left. Tottenham and Bradford PA elected to the Football League; QPR applied then withdrew.
### 1908-09 (Division One 21, 40 matches; Division Two 7 of 12)
Div One: 1 Northampton Town 25-5-10 90-45 55; 2 Swindon 49; 3 Southampton 48; 4 Portsmouth 46; 5 Bristol Rovers 43; 6 Exeter City 42 (new); 7 New Brompton 41; 8 Reading 40; 9 Luton 40; 10 Plymouth 40; 11 Millwall 38; 12 Southend United 38; 13 Leyton 38; 14 Watford 37; 15 QPR 36; 16 Crystal Palace 36; 17 West Ham 36; 18 Brighton 35; 19 Norwich 35; 20 Coventry City 34 (new); 21 Brentford 33. Div Two: Croydon Common 10-0-2 67-14 20 (promoted); Hastings & St Leonards 17; Depot Battalion RE 17; 2nd Grenadier Guards 10; South Farnborough Athletic 8; Salisbury 7; Chesham Town 5. The Division One table is flagged "citation needed" on the page.
### 1909-10 (Division One 22, 42 matches; Division Two split A/B)
Div One: 1 Brighton & Hove Albion 23-13-6 69-28 59; 2 Swindon 54; 3 QPR 51; 4 Northampton 48; 5 Southampton 48; 6 Portsmouth 47; 7 Crystal Palace 46; 8 Coventry 46; 9 West Ham 45; 10 Leyton 43; 11 Plymouth 43; 12 New Brompton 43; 13 Bristol Rovers 42; 14 Brentford 41; 15 Luton 41; 16 Millwall 37; 17 Norwich 35; 18 Exeter 34; 19 Watford 33; 20 Southend 33; 21 Croydon Common 31 (relegated); 22 Reading 24 (relegated). Div Two A: Stoke 10-0-0 48-9 20; Ton Pentre 10; Merthyr Town 9; Salisbury 5; Burton United 4 (resigned); Aberdare 2. Div Two B: Hastings & St Leonards 15; Kettering 12; Chesham Town 12; Peterborough City 10; South Farnborough Athletic 9; Romford 0. Stoke applied to the League alone (3 votes).

## Football League elections
- 1905: Clapton Orient, 1 vote, Second Division (League 36 to 40; Leeds City 25, Port Vale 21, Chelsea 20, Hull City 18, Stockport 3).
- 1907: Fulham (the Southern League 1906-07 page says in place of Burton United; the League 1907-08 page lists Lincoln City failing re-election, no votes).
- 1908: Tottenham Hotspur and Bradford Park Avenue to the Second Division (page: replacing Lincoln City and Stoke); Spurs second in 1908-09 and promoted.
- 1909: no Southern League club applied (1908-09 page); 1910: Stoke only, 3 votes.

## Gaps and unsure
- Season pages give Division Two tables with points only for a few seasons; reserve-side seasons not itemised beyond placement.
- Brighton: the club page does not mention Brighton United's collapse or the title; the history page says formed as "Brighton & Hove United" and renamed. 1910 Charity Shield is from the club page.
- Croydon Common: the club page says promoted 1908 and ties The Nest to 1908; tables show Division Two 1907-08 (third) then champions 1908-09. Used the tables.
- Coventry page is dated July 1907 limited company; the 1908 election month is not given. Event months for elections are placeholders.
- Norwich: no information on the Newmarket Road capacity; The Nest "chalk pit" (task brief) not on the page, only "disused quarry".
- No 1901 census beyond Northampton and Southend; Vision of Britain was not tried. No squads (no page names men). Exeter, Plymouth, Southend, Leyton, Croydon Common grounds are thin.
- Fulham: won Division Two in 1901-02 but lost the test to Swindon; won again in 1902-03 (level with Brighton), lost the test 7-2 to Brentford, and went up anyway for 1903-04 because Division One grew to 18. The club page's "promoted 1902-03" means that promotion.
- Unsure id pairs: `millwall-athletic` (Millwall from 1903), `clapton` vs `clapton-orient`, `brighton-united` vs `brighton-and-hove-albion`.

## Next
1. Southern League 1910-1920 (Division One/Two titles, Millwall, Southampton Cup runs, Football League Third Division formed 1920 from the Southern League).
2. 1901 census for the staged Southern League towns (Vision of Britain, R-06 method), plus Wellingborough, Kettering, Swindon populations.
3. Southern League squads (Tottenham, Southampton, Fulham, Northampton) from club history sites and Wikipedia season pages.

## Fold (R-76, 2026-12-01)
- `incoming/R-76/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 27 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `burton-united` differs from the top-level record (top-level kept, sources/notes merged)
