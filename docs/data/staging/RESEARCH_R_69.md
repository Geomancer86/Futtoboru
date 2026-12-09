# R-69 research: season 1898-99 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-69`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet.

## Counts
people 53 new (1865 placeholders; nationality from page flags where shown, club country otherwise); clubs 1 (chesterfield-town); grounds 1 (saltergate); places 1 (chesterfield); events 3 (Manchester City champions, the first automatic promotion/relegation, the 1899 meeting); `seasons/1898-99/squads.json` 9 entries (Manchester City as `ardwick` 17, Burslem Port Vale 22, Small Heath 23, Stoke 23, Newcastle United 21, Liverpool 20, Blackpool 15, plus the 1899 FA Cup final XIs of Derby County 11 and Sheffield United 11); `proposed/staging_corrections.json` 1 row (FA Cup final 1899 event gets both XIs, captain, secretaries, minutes, route). Already staged (not repeated): Aston Villa champions (press-1899-aston-villa-league-champions, R-50), the FA Cup 1899 final event, the 1898 eighteen-club expansion and four new Second Division clubs (R-65), Middlesbrough and its Linthorpe Road ground.

## League format 1898-99
Eighteen clubs per division, 34 games, 2 points a win, goal average; two up, two down. New: Barnsley, Burslem Port Vale, Glossop North End, New Brighton Tower (Second); Blackburn Rovers and Newcastle United (First).

### First Division (W-D-L GF-GA GAv Pts; 34 games each)
1 Aston Villa 19-7-8 76-40 1.900 45 (champions); 2 Liverpool 19-5-10 49-33 1.485 43; 3 Burnley 15-9-10 45-47 0.957 39; 4 Everton 15-8-11 48-41 1.171 38; 5 Notts County 12-13-9 47-51 0.922 37; 6 Blackburn Rovers 14-8-12 60-52 1.154 36; 7 Sunderland 15-6-13 41-41 1.000 36; 8 Wolves 14-7-13 54-48 1.125 35; 9 Derby County 12-11-11 62-57 1.088 35; 10 Bury 14-7-13 48-49 0.980 35; 11 Nottingham Forest 11-11-12 42-42 1.000 33; 12 Stoke 13-7-14 47-52 0.904 33; 13 Newcastle United 11-8-15 49-48 1.021 30; 14 West Bromwich Albion 12-6-16 42-57 0.737 30; 15 Preston North End 10-9-15 44-47 0.936 29; 16 Sheffield United 9-11-14 45-51 0.882 29; 17 Bolton Wanderers 9-7-18 37-51 0.725 25 (relegated); 18 The Wednesday 8-8-18 32-61 0.525 24 (relegated). Copied as printed (the page's order within equal points is not always strict goal average). Top scorer Steve Bloomer 23; highest crowd 41,000 Villa 5-0 Liverpool (29 Apr 1899); lowest 1,000 Bury 1-1 Newcastle (22 Oct 1898); average 10,004.

### Second Division
1 Manchester City 23-6-5 92-35 2.629 52 (champions, promoted); 2 Glossop North End 20-6-8 76-38 2.000 46 (promoted); 3 Leicester Fosse 18-9-7 64-42 1.524 45; 4 Newton Heath 19-5-10 67-43 1.558 43; 5 New Brighton Tower 18-7-9 71-52 1.365 43; 6 Walsall 15-12-7 79-36 2.194 42; 7 Woolwich Arsenal 18-5-11 72-41 1.756 41; 8 Small Heath 17-7-10 85-50 1.700 41; 9 Burslem Port Vale 17-5-12 56-34 1.647 39; 10 Grimsby Town 15-5-14 71-60 1.183 35; 11 Barnsley 12-7-15 52-56 0.929 31; 12 Lincoln City 12-7-15 51-56 0.911 31; 13 Burton Swifts 10-8-16 51-70 0.729 28; 14 Gainsborough Trinity 10-5-19 56-72 0.778 25; 15 Luton Town 10-3-21 51-95 0.537 23; 16 Blackpool 8-4-22 49-90 0.544 20 (failed re-election); 17 Loughborough 6-6-22 38-92 0.413 18 (re-elected); 18 Darwen 2-5-27 22-141 0.156 9 (failed re-election; 141 against and -119 goal difference are League records). Top scorer Walter Abbott (Small Heath) 33. Copied as printed.

## The 1899 meeting (verified as far as the pages go)
Chesterfield Town and Middlesbrough are the "new clubs" in the 1899-1900 League page infobox (Chesterfield 7th, Middlesbrough 14th in the Second Division); the 1898-99 page marks Blackpool and Darwen "failed re-election" and Loughborough "re-elected". The Chesterfield page says the third place in the Midland League in 1898-99 led to a successful application; the Middlesbrough page gives only "professional permanently in 1899". No page gives the meeting's day, venue or votes (event dated 1 June 1899, certainty year). Loughborough "failed re-election and folded" after 1899-1900 (1899-1900 page); that belongs to R-70.

## FA Cup 1899 final
Event staged by R-50; XIs, captain (Needham), secretaries (Newbould, Nicholson), goal minutes (Boag 12, Bennett 60, Beer 65, Almond 69, Priest 89) and the route (semi-final Sheffield United v Liverpool: 2-2, 4-4, a second replay abandoned at half-time after a crowd crush at Fallowfield, then 1-0 at the Baseball Ground) added through the corrections row. The page gives attendance 73,833 and 73,883, and the semi-final venue as Burnden Park in text and City Ground in a table. Names as the page prints them ("Harry Thickett"; staged England entries use "Thickitt").

## Chesterfield and the ground
Chesterfield Town (formed 1867 by evidence, infobox 1866; the present club dates from 1919) is staged minimal; Saltergate opened 1871 as the New Recreation Ground, shared with the cricket club until 1894; the page's 8,504 capacity is a late figure and is not used.

## Squads and sources
Wikipedia 1898-99 season pages with squad or appearance tables: Manchester City (as `ardwick`), Burslem Port Vale, Small Heath (no nationality column), Stoke, Newcastle United, Liverpool, Blackpool (appearances list only). R-43 reuse rule: an id is reused only when the same club already has a man of that name (nickname forms folded) in a staged or core squad of any season; all others are new 1865 placeholders, each note listing same-name men staged elsewhere. Skipped: initial-only entries (S. Smith at City; S. E. Bayley, R. H. Capener at Vale; 15 at Blackpool), Nicholas Gillett (Blackpool, no appearances). Pages with no table: Aston Villa, Burnley, Newton Heath, Woolwich Arsenal, Derby County (no men named). 404: 1898-99 season pages for Everton, Sunderland, Sheffield United, Notts County, Blackburn, Wolves, Forest, West Bromwich Albion, Preston, Bolton, Wednesday, Bury, Leicester Fosse, Glossop, New Brighton Tower, Walsall, Grimsby, Barnsley.

## Gaps
- No 1898-99 squads online for: Aston Villa, Everton, Burnley, Sunderland, Wolves, Notts County, Blackburn, Forest, WBA, Preston, Bolton, Wednesday, Bury, Sheffield United (beyond the Cup XI), Newton Heath, Woolwich Arsenal, Leicester Fosse, Glossop, New Brighton Tower, Walsall, Grimsby, Barnsley, Lincoln, Burton Swifts, Gainsborough, Luton, Loughborough, Darwen. Chesterfield and Middlesbrough had no 1898-99 League season.
- Manchester City champion month (last match day); meeting day and votes; Chesterfield 1891 census figure; the later fate of Blackpool and Darwen (not read).

## Unsure id pairs
Each new man whose name is staged at another club has those ids in his note (not merged). Likely movers: Jimmy Stevenson and Joe Rogers (Newcastle), Jack Cox (Liverpool; the Derby John Cox is another man), Walter Abbott and Jimmy Inglis (Small Heath), Harry Storer (Liverpool, also Derby).

## Next batches
1. 1898-99 depth: club heritage sites for Everton, Villa, Sunderland, Burnley, Bolton, Wednesday, Bury (R-43 rule).
2. Births for the 53 new men and the R-65 men (R-71).
3. Season 1899-1900 (R-70): Chesterfield and Middlesbrough's first season, Loughborough's end.

## Fold (R-69, 2026-12-01)
- `incoming/R-69/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 52 new, 0 identical, 1 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/squads.json`: 6 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `tom-mcfarlane-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
