# R-75 research: seasons 1901-02 and 1902-03 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-75`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks or refusals met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet. R-74 (1900-01) was not touched.

## Counts
- people.json 160 new (1865 placeholders); clubs.json 2 (bradford-city, burton-united); grounds.json 1 (valley-parade-bradford); places.json 1 (bradford); era/events.json 6; proposed/staging_corrections.json 7.
- seasons/1901-02/squads.json 8 entries: Manchester City (as `ardwick`, 28), Liverpool 24, Stoke 24, Burslem Port Vale 20, Southampton 22, Aston Villa 29, Small Heath 25, Sheffield United 12 (the 1902 Cup final men, both matches). seasons/1902-03/squads.json 8: Manchester City 20, Liverpool 19, Stoke 26, Port Vale 22, Aston Villa 24, Small Heath 22, Bury 11 and Derby County 11 (the 1903 Cup final XIs).
- Events: West Bromwich Albion Second Division champions 1902; the 1902 promotion/relegation/re-election of Stockport and Gainsborough; Newton Heath becomes Manchester United (24 April 1902); Manchester City Second Division champions 1903; the 1903 promotion/relegation/re-election of Stockport and Burnley with Doncaster out; the 1903 meeting electing Bradford City.
- Corrections: both FA Cup final events get both XIs (1902 first match and replay incl. Billy Barnes for Walter Bennett, captains, secretaries, goal minutes, route; 1903 Bury 6-0 Derby with the route and records), the two First Division champion events (R-59) get the full tables, top scorers and crowds; clubs `newton-heath` (rename), `doncaster-rovers` (League years, 1903 failure), `burton-swifts` (merger link).

## Already staged (not repeated)
Sunderland 1901-02 and The Wednesday 1902-03 champion events and the 1902/1903 FA Cup final events (R-59, notes extended by corrections only); Bristol City, Doncaster Rovers, Intake Ground, Peel Croft, Bank Street, St John's Lane, Burton Swifts, Newton Heath; Bristol City's election event (R-74's 1901 area, left alone).

## Tables (Wikipedia 1901-02 and 1902-03 Football League pages; full lines are in the event notes)
1901-02: First Division Sunderland 44, Everton 41, Newcastle 37; Small Heath (30) and Manchester City (28) relegated; top scorer Jimmy Settle 18. Second Division West Bromwich Albion 55, Middlesbrough 51 (both up), Preston 42; Stockport and Gainsborough re-elected; new clubs Bristol City (6th) and Doncaster (7th); top scorer Chippy Simmons 23.
1902-03: First Division The Wednesday 42, Villa 41, Sunderland 41 (Wednesday won on points, 42 v 41; goal averages as printed); Grimsby (25) and Bolton (19) relegated; top scorer Sam Raybould 31. Second Division Manchester City 54, Small Heath 51 (up), Arsenal 48; Doncaster 16th failed re-election; Stockport and Burnley re-elected; top scorer Billie Gillespie 30.

## Membership 1900-01 to 1901-02 (from the 1900-01 and club pages)
Out: New Brighton Tower (folded summer 1901, Doncaster replaced them), Walsall (marked failed re-election and demoted on the 1900-01 page; Bristol City elected, ballot, no vote report), Burton Swifts (merged with Burton Wanderers into Burton United, same League place); up from the Second Division Grimsby and Small Heath; down from the First Division Preston North End and West Bromwich Albion. The 1901 meeting itself belongs to R-74.

## Meetings
- 1902: no source gives a meeting date, venue or votes (the League pages only mark Stockport and Gainsborough "re-elected"); event dated 1 May 1902 with month certainty. The Manchester United rename (24 April 1902) is single-sourced (club page).
- 1903: Bradford City elected "by the end of May 1903" at a management committee meeting in London (four club representatives attending); no day, no votes. Doncaster out (16th), Stockport and Burnley re-elected. Dated 31 May with month certainty. The Bradford City page says the formation meetings were followed four days later by Manningham's 23rd annual meeting where the code was changed.
- The 1902-03 League page does not mention Bradford City or call Doncaster new; the Doncaster page says they were replaced by Bradford City "after only two seasons".

## Squads and sources
Wikipedia season pages with appearance tables: 1901-02 Manchester City, Liverpool, Stoke, Burslem Port Vale, Southampton, Aston Villa (positions not given; counts may be all competitions), Birmingham (Small Heath); 1902-03 Manchester City, Liverpool, Stoke, Port Vale, Aston Villa, Birmingham, plus the two Cup final pages. R-43 rule: an id is reused only when the same club already has a man of that name in a staged or core squad of any season; exceptions where the man is plainly the same: Edgar Chadwick (edgar-chadwick-1869, Southampton and Liverpool), Willie Foulke (william-foulke-1874), Bernie Wilkinson (bernard-wilkinson-1878, whose record names Sheffield United), Charlie Athersmith (charlie-athersmith-1865, Villa to Small Heath) and Billy Beer (billy-beer-1865, Sheffield United to Small Heath); Buxton Smith is the staged Manchester City man. Everyone else is a new 1865 placeholder. Nationality from flags; where none is shown, club country (England), so Scots at Small Heath, Villa (Cooch, Griffin, Fisher, O. Evans), Bury and Derby may be mislabelled.
Skipped (initials only or surname only): C. B. Fry, W. George, G. P. Wilson (Southampton), W. H. Machin and W. Perkins (Port Vale), McMahon and R. Dearden (Manchester City). Zero-appearance men skipped. Page 404 or no table: Newcastle United, Sunderland, Everton, Sheffield United, Sheffield Wednesday, Bristol City, Preston, West Bromwich, Middlesbrough, Derby, Notts County, Blackburn, Bolton, Bury and Wolves for 1901-02; Newton Heath/Manchester United and Woolwich Arsenal have a page but no table (secretary James West, captain Harry Stafford; manager Harry Bradshaw); 1902-03 Southampton lists only George Molyneux (not staged), Sunderland, Newcastle, Everton, Wednesday, Bury, Derby 404.

## Gaps
No 1901-02/1902-03 squads for roughly 20 League clubs and for all the Second Division clubs except Port Vale; meeting days and votes; Bristol City and Doncaster election details (R-74 for 1901); 1891 census for Bradford; Valley Parade capacity in 1903; a source for 1901-02 and 1902-03 Newton Heath/Manchester United players.

## Unsure id pairs
Athersmith and Beer at Small Heath are matched to the Villa/Sheffield United men by knowledge of their careers, not by a page that names both clubs; Arthur Lockett at Villa 1902-03 (no flag, one app) is probably the Stoke man; Billy Jones, Arthur Leonard and John McMillan at Small Heath may be the men of the same name elsewhere; Peter Boyle of the 1902 Cup final is matched to the Sheffield United man of that name already staged (`peter-boyle-1865-2`, reused); 1902-03 Stoke's Jack Forrest is likely the same man who joined Bradford City in 1903 (not staged here).

## Next batches
1. Season 1903-04 structure (Bradford City's first season, Woolwich Arsenal promoted, Doncaster out) and the Bradford City squad from the 1903-04 page (20 men with appearances).
2. Club history pages for the Second Division 1901-03 clubs (Burton United, Glossop, Gainsborough, Blackpool, Leicester Fosse, Chesterfield) for grounds and squads.
3. Births for the 160 new men (placeholder sweep via Wikipedia categories).

## Fold (R-75, 2026-12-01)
- `incoming/R-75/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 121 new, 0 identical, 39 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1901-02/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1902-03/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `robert-hunter-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-scotson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `percy-slater-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-davies-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-glover-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andy-mcguigan-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maurice-parry-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-robertson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-leech-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-harris-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-lockett-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mart-watkins-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-whitehouse-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ernest-mullineux-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-wainwright-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `adrian-capes-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-bowman-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fred-harrison-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bert-lee-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-moger-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-molyneux-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bert-paddington-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joe-bache-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alf-wood-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `albert-wilkes-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-garraty-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-george-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-templeton-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `micky-noon-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-millar-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-johnson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-whitley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joe-pearson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-wilson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-lloyd-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-murray-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `oakey-field-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-higginson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-tebbs-1865` differs from the top-level record (top-level kept, sources/notes merged)
