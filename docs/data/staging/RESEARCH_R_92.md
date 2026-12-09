# R-92 research: seasons 1909-10 and 1910-11 structure (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-92`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (no curl, no bot check met, national-football-teams.com not used). No squad copied from another season.

## Counts
- era/events.json 11: Aston Villa (1910) and Manchester United (1911) First Division champions, Manchester City (1910) and West Bromwich Albion (1911) Second Division champions, all four with the full 20-club table as printed; league-1910 and league-1911 promotion/relegation/re-election events; Huddersfield Town elected 13 Jun 1910 (day); FA Cup finals 1910 (Newcastle 2-0 Barnsley in the replay at Goodison, after 1-1) and 1911 (Bradford City 1-0 Newcastle in the replay at Old Trafford, after 0-0; new trophy by Fattorini's of Bradford) with both XIs and routes; Charity Shield 1910 (Brighton 1-0 Villa) and 1911 (Manchester United 8-4 Swindon) with XIs.
- clubs.json 1 (huddersfield-town, minimal), grounds.json 1 (leeds-road, minimal), people.json 84 new (1865 placeholders; country England unless the page prints one, Liverpool 1910-11 and Huddersfield 1910-11 carry the printed nationalities).
- seasons/1909-10/squads.json 8 entries (Manchester United, Manchester City, Liverpool, Villa, Birmingham, Chelsea, Newcastle, Barnsley), seasons/1910-11/squads.json 10 (Manchester United, Manchester City, Liverpool, Villa, Brighton, Birmingham, Chelsea, Huddersfield, Bradford City, Newcastle), each with `ground`. Club ids as staged: Manchester United = newton-heath, Manchester City = ardwick, Birmingham = small-heath. 133 name matches reuse existing ids.

## Verified against sources
- Tables, champions, promotion and relegation: the 1909-10 and 1910-11 Football League pages (the fetch tool's summary of both Second Division tables; both marked 'citation needed' on Wikipedia).
- 1910: Chelsea and Bolton down; Manchester City and Oldham up; Grimsby Town failed re-election (Midland League), Birmingham re-elected. Huddersfield Town were elected on 13 June 1910: the Huddersfield 1910-11 season page quotes The Times ("Grimsby Town have to give way to Huddersfield Town"); the club page says only "admitted in 1910". Lincoln City was the League's new club of 1909-10 (R-89), 15th.
- 1911: Bristol City and Forest down (the League page's infobox lists only Lincoln as relegated, contradicting its table; table followed), West Brom and Bolton up; Barnsley re-elected, Lincoln City failed re-election (Lincoln page: 1911). Grimsby Town, Midland League champions, replaced Lincoln at the re-election vote (Grimsby page, no year given; 1911 is inferred, flagged in the event). The 1910-11 League page does not mention Grimsby.
- FA Cup 1910/1911 and both Charity Shield pages print the XI blocks under swapped or unlabelled headings (1910 Cup: first block Barnsley by scorer Tufnell/manager Fairclough; 1911 Cup: assigned by Speirs, Gildea, Torrance; 1910 Shield: by scorer Webb and the managers; 1911 Shield: unlabelled, by scorers and known clubs). Re-check if the pages are edited.

## Squad method (R-43 rule)
- Only season-page squad tables or text-named players. Tables: Manchester City, Liverpool, Birmingham (1909-10 and 1910-11), Huddersfield 1910-11. Text/scorers only: Manchester United both seasons, Villa both seasons, Chelsea (one man each: Windridge, Whittingham). Cup/Shield XIs: Newcastle 1909-10 and 1910-11, Barnsley 1909-10, Bradford City 1910-11, Brighton 1910-11 and the Villa Shield men added to Villa 1910-11 (the Shield was played at the start of 1910-11). The 1911 Shield men (September 1911) belong to 1911-12 and are not staged as squads.
- Each entry's notes name the page and whether it is a table or text. Not copied between seasons (the same man appears in both seasons only where each page names him).

## Gaps
- 404 on Wikipedia (no season page): Newcastle, Tottenham, Arsenal 1910-11, Everton, Sunderland, Sheffield United, Sheffield Wednesday, Bolton, Oldham, Hull City, Derby 1910-11 (Derby 1909-10 page exists only as a top-scorer table over all seasons), West Brom 1910-11 and 1909-10 pages unread; Bradford City 1909-10/1910-11 pages name no players. Not tried: Fulham, Wolves, Burnley, Leeds City, Clapton Orient, Blackpool, Glossop, Stockport, Lincoln, Leicester, Gainsborough, Grimsby, Bury, Preston, Blackburn, Notts County, Forest, Bristol City, Middlesbrough (R-89 found their season pages missing or without squads). Man United 1909-10 and 1910-11 squads are only scorers (no keeper).
- Manchester United 1910-11: the page names Enoch West as infobox top scorer; left out (not checked which club that line is for). The Villa 1909-10 page also names Jack Parkinson (Liverpool's top scorer): left out. Jock Logan (Villa 1910-11 text) left out as in R-89.
- No meeting dates or vote counts for the 1910 (other than the 13 Jun date) and 1911 annual meetings. Positions, births and nationalities of the 84 new men.
- Charity Shield referees not on the pages. Leeds Road capacity and Huddersfield's pre-1910 results not researched.

## Unsure id pairs
- The existing staged people carry many same-name 1865 placeholders; ids were chosen by (a) same club in an earlier squad, (b) a dated birth plausible for 1910 (1870-1895), (c) the first. Ambiguous matches: Sandy Turnbull (-1865-2), James Buchan, Charlie Burgess, John Brown, Davie Ross, George Stewart, Bill Bottomley, Jock McConnell, John McDonald, Ronald Orr, Jack Parkinson, Jimmy Stewart (tadger-stewart-1865 picked: check), George Hunter, Arthur Box, Frank Stokes, Walter Wigmore, Frederick Chapple, Bob McRoberts, Peter McWilliam (the -1865 Newcastle id used, a dated -1879 also exists), James Howie (Newcastle and Huddersfield, probably one man), George Wilson, Joe Brough, Arthur Cartlidge, Billy Jones, Charlie Webb (charles-webb-1865), George Robertson, Walter Abbott, Jack Kidd (john-kidd-1865-2), Tom Wilcox, John Wood, Robert Campbell, David Taylor, George Robinson. A dedupe pass may merge or split them.
- Fred Blackman: one id used for Brighton 1910 and Huddersfield 1910-11 (same man? by exact name only). Cocky Hunter and George Hunter treated as one Villa man.

## Next batches
1. Squads for the gap clubs of 1909-11 from the second halves of the "List of X players" pages and club heritage sites (Newcastle, Tottenham, Everton, Sunderland, Sheffield clubs, Bolton, Oldham, Hull City, Derby, Fulham, Wolves, Burnley, Clapton Orient, Leeds City).
2. Births via Wikipedia categories (R-71 method) for the 84 R-92 men and the 1909-11 placeholders; dedupe of the ambiguous id list above.
3. Southern League 1909-10/1910-11 (Brighton 1910, Swindon 1911 champions): tables, Swindon's County Ground, squads from Wikipedia.

## Fold (R-92, 2026-12-02)
- `incoming/R-92/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 84 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/squads.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
