# R-70 research: season 1899-1900 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-70`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet.

## Counts
people 73 new (1865 placeholders); clubs 1 (stockport-county); grounds 1 (green-lane-heaton-norris); places 1 (stockport); events 3 (Second Division champions, promotion/relegation 1900, the 25 May 1900 meeting); `seasons/1899-1900/squads.json` 8 entries (Manchester City as `ardwick` 20, Liverpool 21, Newcastle United 21, Stoke 21, Burslem Port Vale 22, Small Heath 21, Southampton 22, plus Bury's 1900 Cup final XI 11); `proposed/staging_corrections.json` 2 rows (FA Cup 1900 final event gets both XIs, captains, secretaries, minutes, route; the staged Villa champions event gets record, manager, top scorer, crowds). Already staged (not repeated): Villa champions and the FA Cup 1900 final events (R-50), Chesterfield Town, Middlesbrough, Saltergate, Linthorpe Road, the 1899 meeting (R-69), Loughborough Town, Blackpool and its grounds.

## League 1899-1900 (tables as printed on the Wikipedia 1899-1900 Football League page)
First Division: 1 Aston Villa 22-6-6 77-35 2.200 50; 2 Sheffield United 18-12-4 63-33 48; 3 Sunderland 19-3-12 50-35 41; 4 Wolves 15-9-10 48-37 39; 5 Newcastle United 13-10-11 53-43 36; 6 Derby County 14-8-12 45-43 36; 7 Manchester City 13-8-13 50-44 34; 8 Forest 13-8-13 56-55 34; 9 Stoke 13-8-13 37-45 34; 10 Liverpool 14-5-15 49-45 33; 11 Everton 13-7-14 47-49 33; 12 Bury 13-6-15 40-44 32; 13 West Bromwich Albion 11-8-15 43-51 30; 14 Blackburn Rovers 13-4-17 49-61 30; 15 Notts County 9-11-14 46-60 29; 16 Preston North End 12-4-18 38-48 28; 17 Burnley 11-5-18 34-54 27 (relegated); 18 Glossop 4-10-20 31-74 18 (relegated). Top scorer Billy Garraty 27.
Second Division: 1 The Wednesday 25-4-5 84-22 54 (champions, promoted); 2 Bolton Wanderers 22-8-4 79-25 52 (promoted); 3 Small Heath 46; 4 Newton Heath 44; 5 Leicester Fosse 43; 6 Grimsby Town 40; 7 Chesterfield Town 16-6-12 65-60 38 (new); 8 Woolwich Arsenal 36; 9 Lincoln City 36; 10 New Brighton Tower 35; 11 Burslem Port Vale 34; 12 Walsall 32; 13 Gainsborough Trinity 25; 14 Middlesbrough 8-8-18 39-69 24 (new); 15 Burton Swifts 24; 16 Barnsley 23; 17 Luton Town 18; 18 Loughborough 1-6-27 18-100 8. Top scorer Jocky Wright 24. Full lines are in the staged events' notes.

## The 1900 meeting
Date 25 May 1900 from the Blackpool page only (single source; no venue or votes anywhere). Blackpool (out since 1899) and Stockport County in. The user brief said "Luton out": verified as out, but the sources disagree on how: the 1899-1900 League page marks Luton "failed re-election, demoted to the Southern League" under a "Re-elected" heading, the Luton page says the League was too expensive and the Southern League return was "arranged" for 1900-01. Both are in the event note. Loughborough failed re-election, tried the Midland League, missed its 9 June fixtures meeting and was declared defunct on 29 June 1900. Stockport County are marked both "new club" and "re-elected" on the 1900-01 page (re-elected refers to finishing 17th in 1900-01).

## Stockport and ground
Heaton Norris Rovers 1883, Stockport County 1890; Heaton Norris Recreation Ground, then Green Lane (park settled 1889, Nursery Inn as base), Edgeley Park only from 1902 (so not the ground for 1900; Edgeley Park page was a 404). No 1891 census figure on the Stockport page. Middlesbrough/Linthorpe Road were already staged.

## Squads and sources
Wikipedia 1899-1900 season pages with appearance tables: Manchester City, Liverpool, Newcastle United, Stoke, Burslem Port Vale, Small Heath, Southampton (25 rows; Duncan McLean and Bert Paddington, 0 apps, and "Mr. Scott" skipped). Bury: no season page (404), so only the 1900 Cup final XI. R-43 reuse rule: an id is reused only when the same club already has a man of that name in a staged or core squad of any season; exceptions made where the man's own record names the club (Jack Robinson and Archie Turner at Southampton through their England-cap notes, Jack Plant and George Ross at Bury) and Howard Harvey (Port Vale to Manchester City in the same season, one id). All other men are new 1865 placeholders; same-name men elsewhere are listed in each note. Skipped: surname-only Tonge (City), initial-only S. E. Bayley (Vale). Nationalities: flags where shown; club country otherwise (Small Heath, Bury, blanks), so Scots on those lists (e.g. Bob McRoberts, Bury's Cup final men) may be mislabelled england. Aston Villa's page has no table (21 players used, ever-presents Billy George and Fred Wheldon).
404 or no names: Everton, Sunderland, Sheffield United, Wolves, Forest, Notts County, Blackburn, West Bromwich Albion, Preston, Bury, Glossop, Wednesday, Bolton, Leicester Fosse, Grimsby, Chesterfield, Middlesbrough, Lincoln, Luton; Burnley (results table only, no squad), Newton Heath (no table; secretary A. H. Albut; top scorer Joe Cassidy 16), Woolwich Arsenal (no table; manager Harry Bradshaw); Derby's URL returned a different page. Not fetched: New Brighton Tower, Walsall, Gainsborough Trinity, Burton Swifts, Barnsley, Loughborough season pages.

## Gaps
No 1899-1900 squads online for 24 of the 32 League clubs; Stockport County's first League squad; the meeting's venue and votes; Chesterfield and Middlesbrough squads (no season page); Stockport 1891 census.

## Unsure id pairs
Harry Wood (Southampton, new id) is likely Harry Wood 1868 (Wolverhampton Wanderers squads); Samuel Meston and Jack Farrell at Southampton likely the Stoke men of the same names; Jack Cox, Harry Storer, Joe Rogers and Jimmy Stevenson reused (same club). Billy Gillespie reused from "billie-gillespie-1865".

## Next batches
1. 1899-1900 depth: club heritage sites for Everton, Sunderland, Wolves, Bury, Wednesday, Bolton, Chesterfield, Middlesbrough (R-43 rule).
2. Season 1900-01 (Stockport and Blackpool's first season, Tower's end, Villa-Liverpool title race).
3. Births for the 73 new men (placeholder sweep).

## Fold (R-70, 2026-12-01)
- `incoming/R-70/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 73 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899-1900/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
