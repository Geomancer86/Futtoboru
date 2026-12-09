# R-65 research: season 1897-98 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-65`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet.

## Counts
people 58 new (all 1865 placeholders, names as printed; nationality from page flags where shown, club country otherwise); clubs 3 (barnsley, glossop-north-end, new-brighton-tower); grounds 4 (baseball-ground-derby, oakwell, north-road-glossop, tower-athletic-ground); places 3 (barnsley, glossop, new-brighton); events 7 (Burnley Second Division champions, four test-match ties, the 1898 First Division enlargement, the four new Second Division clubs); `seasons/1897-98/squads.json` 8 entries (Liverpool 28, Newcastle United 21, Stoke 25, Manchester City as `ardwick` 19, Small Heath 20, Blackpool 17, plus the 1898 FA Cup final XIs of Derby County 11 and Nottingham Forest 11); `proposed/staging_corrections.json` 1 row (FA Cup final 1898 event gets both XIs, scorers' minutes, secretaries). Already staged (checked, not repeated): Sheffield United champions event (R-45 style), the Stoke-Burnley 0-0 of 30 Apr 1898 (R-58; linked from the tie event), the 1897 meeting (R-62: Luton in, Burton Wanderers out), `luton-town`, `dunstable-road-luton`, `burslem-port-vale`, `athletic-ground-cobridge`, `athletic-grounds-blackpool`. Liverpool already had a 16-man partial 1897-98 entry (Hearts match pages); the fold unions it with the new 28.

## League format 1897-98
Sixteen clubs per division, 30 games, 2 points a win, ties by goal average. In: Luton Town (Second, Dunstable Road). Out: Burton Wanderers (not re-elected in 1897). Top scorers: First Division Fred Wheldon 21; Second Henry Boyd 23. Highest crowd 50,000, Aston Villa 1-2 Sheffield United (15 Jan 1898); lowest 1,000, West Bromwich Albion 2-1 Liverpool (13 Nov 1897). First Division average 9,396 (Everton 17,390, Villa 15,870, Liverpool 12,935 ... Bury 6,380). No Second Division attendances on the page.

### First Division (P W D L GF GA GAv Pts)
1 Sheffield United 30 17 8 5 56 31 1.806 42 (champions, first English title); 2 Sunderland 16-5-9 43-30 1.433 37; 3 Wolves 14-7-9 57-41 1.390 35; 4 Everton 13-9-8 48-39 1.231 35; 5 The Wednesday 15-3-12 51-42 1.214 33; 6 Aston Villa 14-5-11 61-51 1.196 33; 7 West Bromwich Albion 11-10-9 44-45 0.978 32; 8 Nottingham Forest 11-9-10 47-49 0.959 31; 9 Liverpool 11-6-13 48-45 1.067 28; 10 Derby County 11-6-13 57-61 0.934 28; 11 Bolton Wanderers 11-4-15 28-41 0.683 26; 12 Preston North End 8-8-14 35-43 0.814 24; 13 Notts County 8-8-14 36-46 0.783 24; 14 Bury 8-8-14 39-51 0.765 24; 15 Blackburn Rovers 7-10-13 39-54 0.722 24 (test matches, last in the test table, reprieved/elected in 1898); 16 Stoke 8-8-14 35-55 0.636 24 (test-match winners, stayed up).
(Liverpool 9th on 28 with 1.067 and Derby 10th on 28 with 0.934 are in that order on the page; Wolves 3rd and Everton 4th both 35. Copied as printed. The brief's "Notts County up, Burnley down" is the 1897 move after the 1897 tests (R-62); Notts County finished 13th in 1897-98.)

### Second Division
1 Burnley 30 20 8 2 80 24 3.333 48 (champions, test-match place); 2 Newcastle United 21-3-6 64-32 2.000 45 (test-match place); 3 Manchester City 15-9-6 66-36 1.833 39; 4 Newton Heath 16-6-8 64-35 1.829 38; 5 Woolwich Arsenal 16-5-9 69-49 1.408 37; 6 Small Heath 16-4-10 58-50 1.160 36; 7 Leicester Fosse 13-7-10 46-35 1.314 33; 8 Luton Town 13-4-13 68-50 1.360 30; 9 Gainsborough Trinity 12-6-12 50-54 0.926 30; 10 Walsall 12-5-13 58-58 1.000 29; 11 Blackpool 10-5-15 49-61 0.803 25; 12 Grimsby Town 10-4-16 52-62 0.839 24; 13 Burton Swifts 8-5-17 38-69 0.551 21; 14 Lincoln City 6-5-19 43-82 0.524 17; 15 Darwen 6-2-22 31-76 0.408 14 (re-elected); 16 Loughborough 6-2-22 24-87 0.276 14 (re-elected).
(Luton 8th on 30 with 1.360 above Gainsborough 0.926 is in goal-average order; Manchester City 3rd on 39 above Newton Heath 38 as printed.)

## Test matches 1898
Four-club mini-league (bottom two of the First v top two of the Second, two ties each, home and away). Round 1: Newcastle United 2-1, 0-1 Stoke (20, 23 Apr); Blackburn Rovers 1-3, 0-2 Burnley (21, 23 Apr). Round 2: Burnley v Stoke 0-2, 0-0 (26, 30 Apr; the 30 April match is the "match without a shot at goal", staged by R-58 as `press-1898-stoke-burnley-test-match-draw`); Blackburn v Newcastle 4-3, 0-4 (28, 30 Apr). Table: Stoke 5 pts (4-2), Burnley 5 (5-3), Newcastle 4 (9-6), Blackburn 2 (5-12). Venues and crowds not on the page; scores as printed, first-named club first. One event per tie dated by first leg, all news-only. The Wikipedia League page's table ranks Stoke and Burnley first and second and marks "Stoke elected to play in First Division", "Newcastle eventually elected"; the infobox marks Burnley and Newcastle "promoted" and Blackburn "initially relegated, later reprieved". Burnley and Stoke both went up or stayed; Newcastle and Blackburn came in with the 1898 enlargement. The brief's wording "Stoke-Burnley 0-0" is the last leg, linked only.

## 1898 meeting (expansion to 18 clubs per division)
Two events, both with the placeholder 1 June 1898, certainty year (no day, venue or vote count on any page read). `league-1898-eighteen-clubs-blackburn-newcastle`: test matches dropped for two-up two-down, both divisions to 18; Blackburn Rovers and Newcastle United elected to the First. Verified wording: Football League page "At this point both divisions of the League expanded to eighteen"; 1897-98 League page "Elected to First Division for 1898-99: Blackburn Rovers and Newcastle United". `league-1898-second-division-new-clubs`: Barnsley, Glossop North End, New Brighton Tower and Burslem Port Vale elected to the Second Division (verified: Football League page names all four, "New Brighton Tower from the Lancashire League"; the 1898-99 League page infobox lists the same four as the new clubs). Port Vale were back after two seasons in the Midland League (1896-97 and 1897-98, Wikipedia season page); the Port Vale page read does not say how or when they left the League in 1896, so that part of the brief is not sourced here. Darwen and Loughborough re-elected. The 1898-99 League page marks Blackpool and Darwen as failing re-election, which belongs to the 1899 meeting.

## FA Cup 1897-98 final
Nottingham Forest 3-1 Derby County, Crystal Palace, 16 Apr 1898, 62,017, referee John Lewis (Market Drayton). Forest XI (captain Frank Forman, secretary Harry Hallam): Allsopp; Ritchie, Scott; Forman, McPherson, Wragg; McInnes, Richards, Benbow, Capes, Spouncer. Derby XI (secretary Harry Newbould): Fryer; Methven, Leiper; Cox, A. Goodall, Turner; J. Goodall, Bloomer, Boag, Stevenson, McQueen. Goals: Capes 19, Bloomer 31, Capes 42, McPherson 86. Event already staged (R-45); XIs added through the corrections row. The page prints the XIs without team headers; assigned by scorers and secretaries (page says the same). Both XIs also appear as squad entries (Derby's 1897-98 and Forest's 1897-98 are not full squads).

## New members' grounds and places
- Barnsley: Oakwell (opened 1888, built 1887 per infobox; no 1898 capacity). Port Vale: Athletic Ground, Cobridge, already staged (first League match 3 Sep 1898, 2-0 v Barnsley, 4,000).
- Glossop North End: North Road (first used for cricket, football from 1898; first League match 3 Sep 1898 4-1 v Blackburn, about 4,000; record 10,736 in 1914). Chairman and benefactor Samuel Hill-Wood funded the move (Glossop page).
- New Brighton Tower: Tower Athletic Ground (company-built complex; first League match 10 Sep 1898 3-2 v Gainsborough Trinity, 2,000; 10,000 v Manchester City Jan 1899). The 80,000 capacity claim on the New Brighton page is left out as unsupported by the ground page.
- Derby County's Baseball Ground (1890, home from 1895) was not staged before and is added because the FA Cup XI points to it.
- Places: Barnsley (no census figure read), Glossop (22,416 in 1891), New Brighton (no figure).

## Squads and sources
Wikipedia season pages with squad tables: Liverpool, Newcastle United (selection committee, no manager), Stoke, Manchester City (as `ardwick`), Small Heath (no nationality column), Blackpool (appearance list only, no positions or nationalities). R-43 reuse rule: an id is reused only when the same club already has a man of that name (nickname forms folded) in a staged or core squad of any season; all other men are new 1865 placeholders; ties between staged ids (Liverpool: Frank Becton 1865/1873, Matt McQueen, Hugh Morgan) took the one already in the club's 1896-97 squad or the first listed. Skipped: initial-only entries (H. Foster, S. Smith at City; D. McHardie, G. Cardwell at Blackpool), Andrew Smith (Stoke, 0 appearances), "own goals" row. 404: 1897-98 season pages for Everton, Nottingham Forest, Burnley, Blackburn, West Bromwich Albion, Sheffield United (page exists, no table), Woolwich Arsenal (no table), Aston Villa (no table, manager George Ramsay), Newton Heath (no table, secretary A. H. Albut). Other pages read: 1897-98 and 1898-99 Football League, Football League, 1898 FA Cup final, Burnley, Blackburn Rovers, Barnsley, Glossop North End, New Brighton Tower, Burslem Port Vale seasons, the four ground pages, Glossop, Barnsley, New Brighton.

## Gaps
- Squads still missing for 1897-98 (no online table found): Everton, Aston Villa (beyond Derby/Forest XIs), Sheffield United (11 from Hearts pages only), Sunderland, Wolves, Wednesday, West Bromwich Albion, Preston, Bolton, Notts County, Bury, Blackburn, Burnley, Newton Heath, Woolwich Arsenal, Leicester Fosse, Luton, Gainsborough, Walsall, Grimsby, Burton Swifts, Lincoln, Darwen, Loughborough.
- Burnley champions month only (last match day). 1898 meeting date, venue and votes. Test-match venues and crowds. Oakwell, North Road and Tower Athletic Ground opening and 1898 capacity.
- Nationality of the Derby, Forest, Small Heath, Blackpool and most City men (club country used, noted per record).

## Unsure id pairs
Each new man whose name is staged at another club has those ids in his note (not merged). Likely movers: Billy Meredith (City), Jack Cox (Liverpool / Blackpool, different men on the pages), John Campbell and John Allan (Newcastle), Alex Raisbeck (the Stoke page lists him for 1897-98; staged alex-raisbeck-1865 is the Hibernian man, not merged), Frank Forman (Forest, England international; not found in a staged Forest squad).

## Next batches
1. 1897-98 depth: more English squads from club heritage sites and player pages (Everton, Villa, Sunderland, Sheffield United, Burnley, Newton Heath).
2. Season 1898-99 structure: new Second Division clubs' first season, automatic promotion at the end (Manchester City and Glossop up; Bolton and Wednesday down; the 1899 meeting).
3. Births for the 58 new men (R-44 method).

## Fold (R-65, 2026-12-01)
- `incoming/R-65/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 58 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 7 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1897-98/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
