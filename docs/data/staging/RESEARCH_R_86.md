# R-86 research: seasons 1905-06 and 1906-07 structure (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-86`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (no curl, no bot check met, national-football-teams.com not used). No squad copied from another season.

## Counts
- people.json 240 new (1865 placeholders; nationality from page flags, England where no flag), roughly 380 reuses of existing ids.
- seasons/1905-06/squads.json 30 entries, seasons/1906-07/squads.json 29 entries, each with `ground`.
  - Full season-page squads (Wikipedia appearance tables), 1905-06: Liverpool, Manchester United (as `newton-heath`), Chelsea (first 100,000 chars; last forwards' apps cut), Aston Villa (list incl. arrivals), Manchester City (as `ardwick`), Birmingham (as `small-heath`), Stoke, Hull City (The Circle; Anlaby Road from 24 Mar 1906), Port Vale, Blackpool. 1906-07: Liverpool, Manchester United, Manchester City, Birmingham (Coventry Road, St Andrew's from 26 Dec 1906; ground set to muntz-street), Stoke, Hull City (Anlaby Road), Port Vale, Blackpool; Aston Villa only the men named in the page text.
  - Partial: Everton (1906 / 1907 Cup final XIs + list men), Newcastle United (1906 final XI + list men), Wednesday 1906-07 (1907 final XI + Davis); other clubs span-based from the "List of X players" pages (first year <= season start, last year >= season end; first 100,000 characters only): Sunderland, Sheffield United, Wednesday 1905-06, Arsenal, Blackburn, Bolton, Preston, Burnley, Bury, Forest, Notts County, Middlesbrough, West Brom, Wolves, Bristol City, Grimsby, Lincoln, Leicester Fosse. A span is not an appearance record.
- era/events.json 8: Liverpool champions 1906 and Bristol City Second Division champions 1906 (both with full 20-club tables); the 1906 promotion/relegation/re-election; Newcastle champions 1907 and Nottingham Forest Second Division champions 1907 (full tables); the 1907 promotion/relegation/re-election (Burton United out for Fulham, Port Vale resigned, Oldham Athletic in); FA Cup finals 1906 (Everton 1-0 Newcastle) and 1907 (Wednesday 2-1 Everton) with both XIs and routes.
- clubs.json 1 (oldham-athletic); grounds.json 3 (millfields-road-clapton, edgeley-park, boundary-park); proposed/staging_corrections.json 3 (Fulham event, Burton United and Clapton Orient club notes).

## Verified against sources
- 1905-06 and 1906-07 tables, champions, promotion and relegation: the two Football League season pages (tables in the event notes). 1906: Forest and Wolves relegated; Bristol City and Manchester United up; Burton United and Clapton Orient marked re-elected. 1907: Derby and Stoke down; Forest and Chelsea up; Port Vale resigned; Burton United failed re-election (replaced by Fulham, per the Burton United page and the staged Fulham event); Chesterfield and Lincoln re-elected; Oldham Athletic took Port Vale's place (Burton United page; the Oldham page only says "gained acceptance in 1907-08"). Fulham and Oldham are the new clubs on the 1907-08 page.
- The Wikipedia 1906 and 1907 FA Cup final pages print the two XIs under swapped team headings (the Everton scorer Young appears under the Newcastle heading in 1906, and the Wednesday scorers Stewart and Simpson appear in the list headed Everton in 1907); XIs here are assigned by scorers and known players. Re-check the pages if they are edited.
- Stockport County were new/returning in 1905-06 (10th, 35 points); Clapton Orient's Millfields Road ground (1896 move, 2,000-seat stand 1906, first League match 9 Sep 1905); Edgeley Park (1891, Stockport 1902).

## Gaps
- No online squad for: Leeds City (season page has only scorers, 1905-06 and none for 1906-07), Derby County, Stockport County, Barnsley, Glossop, Gainsborough Trinity, Chesterfield, Burton United, Clapton Orient, Bradford City (page has no table), Chelsea 1906-07 (page has no table), Bristol City 1906-07 beyond spans, Arsenal full lists (page has no table), Newcastle/Everton/Sunderland/Sheffield/Wednesday season pages (404). Many of these need the alphabetical second halves of the list pages (offset 100000), not read.
- No meeting dates or vote counts for the 1906 and 1907 annual meetings (month placeholders). Positions, births, captains for the 240 new men. Many nationalities default to England.
- Hull City's 1905-06 ground field is The Circle (first half of the season); Birmingham 1906-07 Muntz Street (half the season); Port Vale 1905-06 page lists four men who left mid-season.

## Unsure id pairs
- `james-stewart` of the 1907 Wednesday final XI reuses `tadger-stewart-1865` (no club in squads, no checks of identity): verify.
- Cross-club reuses by exact name where the staged man has no squad (Sam Hardy, Horace Blew, George Wall, Frank Buckley, Harry Hadley, Lloyd Davies, Joe Smith, Gordon Wright, Bob Benson, Tom Brittleton, Andy Ducat, Arthur Cowell, Joe McCall, Billy Wedlock, Joe Cottle, Jimmy Conlin, Tommy Kelso, Joe Donnachie, Tommy Tait, Walter Aitkenhead, Eddie Latheron, Billy Hibbert, Bill McCracken) and Bloomer, Burgess, Meredith (moved clubs, dated ids).
- Same-name men at two clubs got separate new ids (e.g. Frank Pearson at Chelsea, Manchester City and Hull; Harry Croxton at Stoke and Port Vale; Albert Smith at Burnley vs `albert-smith-1869`): a dedupe pass may merge.
- Multi-id clubs picked: Alex Robertson (alex-robertson-1865-4 vs sandy-robertson-1865), Jock Rutherford (-1884 chosen over -1865), James Howie (james-howie-1865-2 over jimmy-howie-1865).

## Next batches
1. Squads for the gap clubs from the second halves of the list pages and cup-final pages (Derby, Bradford City, Leeds City, Barnsley, Glossop, Gainsborough, Chesterfield, Stockport) and births via Wikipedia categories for the 240 new men.
2. Seasons 1907-08 and 1908-09 structure (Manchester United champions 1908, Fulham and Oldham first season, Stoke resigned 1908, FA Cup 1908 Wolves 3-1 Newcastle, 1909 Manchester United 1-0 Bristol City; Bradford City champions of Second Division 1908).
3. Southern League 1905-07 member squads/grounds not staged.

## Fold (R-86, 2026-12-02)
- `incoming/R-86/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 235 new, 0 identical, 5 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/squads.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/squads.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `james-young-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-wilson-1865-5` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugh-bolton-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-yates-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-stewart-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
