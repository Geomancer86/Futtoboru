# R-74 research: season 1900-01 structure (lane, 2026-12-01)

`python tools/data/validate_staging.py --incoming R-74`: 0 errors (warnings only). Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. No squad copied from another season. Model: Sonnet.

## Counts
people 95 new (1865 placeholders); events 4 (Second Division champions Grimsby with both full tables, promotion/relegation 1901, the 1901 meeting, New Brighton Tower dissolved); `seasons/1900-01/squads.json` 9 entries (Liverpool 18, Manchester City as `ardwick` 24, Stoke 20, Southampton 21, Small Heath 22, Burslem Port Vale 24, Aston Villa 27, Tottenham Hotspur 24, Sheffield United 11 = the 1901 Cup final XI); `proposed/staging_corrections.json` 1 row (FA Cup 1901 final event gets both XIs, captains, goal minutes, route, ceremony). Already staged and not repeated: Liverpool champions (R-50), the maximum wage (R-58, `fa-1900-maximum-wage-statute`, core league-1901-maximum-wage), Southern League 1900-01 and Bristol City's election (R-63), Bristol City, Doncaster Rovers, New Brighton Tower, Tottenham, St John's Lane, Intake Ground, Doncaster and Bristol places. No new clubs, grounds or places were needed.

## League 1900-01 (tables as printed on the Wikipedia 1900-01 Football League page; full lines in the new and the R-50 events)
First Division: 1 Liverpool 19-7-8 59-35 45; 2 Sunderland 43; 3 Notts County 40; 4 Forest 39; 5 Bury 39; 6 Newcastle 38; 7 Everton 37; 8 Wednesday 36; 9 Blackburn 33; 10 Bolton 33; 11 Manchester City 32; 12 Derby 31; 13 Wolves 31; 14 Sheffield United 31; 15 Aston Villa 30; 16 Stoke 27; 17 Preston 25 (relegated); 18 West Bromwich Albion 22 (relegated). Top scorer Steve Bloomer 23.
Second Division: 1 Grimsby Town 49 (champions, promoted); 2 Small Heath 48 (promoted); 3 Burnley 44; 4 New Brighton Tower 42; 5 Glossop; 6 Middlesbrough; 7 Arsenal; 8 Lincoln; 9 Port Vale; 10 Newton Heath; 11 Leicester Fosse; 12 Blackpool; 13 Gainsborough; 14 Chesterfield; 15 Barnsley; 16 Walsall 27 (failed re-election); 17 Stockport County 25 (re-elected); 18 Burton Swifts 20. Top scorer Andrew Swann 18. The page marks the Second Division table "citation needed".

## The 1901 meeting (the brief said "Walsall out - verify")
Verified from three pages: Walsall failed re-election (1900-01 League page; Walsall page: dropped to the Midland League); New Brighton Tower dissolved (Tower page, Doncaster page: Doncaster "replaced" them). In: Bristol City (from the Southern League; 1901-02 page "new club") and Doncaster Rovers (Midland League). No page gives the day, venue or vote counts; date left as the existing year-certainty placeholder 1 Jun 1901 of the R-63 Bristol City event. Burton Swifts (18th, 20 points) were not voted out. Note: the 1901-02 page labels Stockport and Gainsborough "re-elected", which does not match the three-club rule it quotes; not resolved.

## FA Cup 1901 final
Both XIs from the Wikipedia final page (identical in the replay); Spurs' keeper Clawley, Kirwan, Cameron player-manager. Replay attendance 20,470 vs 20,740 on the same page, both noted. Route and Buller/Kinnaird ceremony added.

## Squads and sources
Wikipedia 1900-01 season pages with player tables: Liverpool, Manchester City, Stoke, Southampton, Small Heath, Port Vale, Aston Villa (name, nationality flag, apps only), Tottenham (squad list without appearances; every listed name used). Sheffield United: no season page (404), cup final XI only. R-43/R-70 rule: an id is reused only when the same club already has a man of that name in a staged or core squad of any season (reuse counts: Liverpool 13, City 17, Stoke 14, Southampton 9, Small Heath 15, Port Vale 12, Villa 7, Sheffield United 9, Spurs 0); everyone else is a new 1865 placeholder. Zero-appearance men skipped (Stoke Tom Simpson; Southampton Gay, Small, Victor Smith, Smoker, Triggs). Skipped: "Davies" at City (no first name). Nationalities from flags where shown, else club country, so Scots at Small Heath, Port Vale, City etc. may be mislabelled england. Villa and Newcastle: Newcastle already had a 1900-01 squad (R-50 londonhearts men), not touched; Villa has no ground set (staged `wellington-road` is the pre-1897 ground; no Villa Park record staged).
404 or no names (not usable): Everton, Sunderland, Sheffield United, Derby County, Burnley, Grimsby Town season pages (404); Woolwich Arsenal (results only); Wolves, Blackburn, Preston, Notts County, Forest, Bury, West Bromwich Albion, Wednesday, Bolton, Glossop, Middlesbrough, Lincoln, Newton Heath, Leicester Fosse, Blackpool, Gainsborough, Chesterfield, Barnsley, Walsall, Stockport, Burton Swifts, New Brighton Tower, Doncaster, Bristol City: not fetched (R-70 found none of these with tables) or no squad.

## Gaps
No 1900-01 squads online for ~20 English League clubs (listed above); Bristol City and Doncaster have no 1900-01/1901-02 squads; the meeting day, venue and votes; no Second Division attendances; the 1901-02 re-election labels.

## Unsure id pairs
Not checked against sources, only name matches in other clubs: Samuel Meston and Harry Wood (Southampton) vs same names staged elsewhere; Alf Wood (Stoke reused, Villa new id); Peter Durber (Stoke here, in the Southampton 1900 Cup final XI under a different club); Len Benbow (Stoke, also staged at Forest). New ids kept per the same-club rule.

## Next batches
1. Season 1901-02 structure (Bristol City, Doncaster first season; Sunderland champions; Blackpool/Stockport; Sheffield United FA Cup 1902; the 1902 meeting).
2. 1900-01 depth: club heritage sites for Everton, Sunderland, Wolves, Bury, Wednesday, Bolton, Grimsby, Burnley, Middlesbrough (R-43 rule).
3. Births for the 95 new men (category method).

## Fold (R-74, 2026-12-01)
- `incoming/R-74/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 95 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/squads.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
