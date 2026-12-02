# R-89 research: seasons 1907-08 and 1908-09 structure (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-89`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (no curl, no bot check met, national-football-teams.com not used). No squad copied from another season.

## Counts
- people.json 206 new (1865 placeholders; nationality defaults to England, not checked), the rest of the squad men reuse existing ids.
- seasons/1907-08/squads.json 14 entries, seasons/1908-09/squads.json 9 entries, each with `ground` (new ground `park-royal-qpr`, minimal).
- era/events.json 11: Manchester United (1908) and Newcastle United (1909) First Division champions, Bradford City (1908) and Bolton Wanderers (1909) Second Division champions, all four with the full 20-club table as printed; league-1908 and league-1909 promotion/relegation/re-election/election events; Stoke losing their League place (1908); FA Cup finals 1908 (Wolves 3-1 Newcastle) and 1909 (Manchester United 1-0 Bristol City) with both XIs and routes; the first FA Charity Shield (27 Apr 1908, 1-1, Manchester United v QPR, XIs) and its replay (29 Aug 1908, 4-0, XIs).
- grounds.json 1. clubs.json 0 (every club already staged). No core corrections.

## Verified against sources
- Tables, champions, promotion and relegation: the 1907-08 and 1908-09 Football League pages. 1908: Bolton and Birmingham down, Bradford City and Leicester Fosse up; Lincoln City failed re-election (to the Midland League), Chesterfield re-elected; Stoke lost their League place (Stoke City page: bankrupt, "lost their League status" in 1908, back only in 1915; the League page's infobox says "resigned", the Stoke page does not); Tottenham Hotspur and Bradford Park Avenue elected "to replace Lincoln City and Stoke" (already staged by R-76/R-86; they are linked from the new league-1908 event). Spurs finished second in 1908-09 and went up at once.
- 1909: Manchester City and Leicester Fosse down, Bolton and Tottenham up; Chesterfield failed re-election (to the Midland League), Blackpool re-elected; Lincoln City is the new club of 1909-10 (Midland League champions 1908-09). The pages do not say outright that Lincoln replaced Chesterfield.
- Bolton won the 1908-09 Second Division on goal average (2.107 against Spurs 2.094 and West Brom 2.074, all 51-52 points).
- Wikipedia's 1908 Charity Shield, 1908 and 1909 FA Cup final pages print the XIs under swapped team headings (1908: assign by scorers Hunt/Hedley/Harrison for Wolves and Howie for Newcastle; 1909: Sandy Turnbull for United; Shield replay: Turnbull and Wall for United). Assigned by scorers and known players; re-check if the pages are edited. The first Shield match page does not label the line-up blocks by team; attributed by managers and scorers.
- The Charity Shield is staged as two events (match and replay), not as a competition.

## Squad method (R-43 rule)
- Only season-page squad tables or text-named players: 1907-08 Manchester City, Liverpool, Birmingham (as `small-heath`), Bradford City, Oldham, Stoke, Tottenham (Southern League), QPR (Southern League); text only: Aston Villa, Chelsea (Hilsdon), Hull City. Manchester United 1907-08 and Wolves/Newcastle 1907-08 are only the XI of the Shield or Cup final, Bristol City 1908-09 and QPR 1908-09 likewise (eleven men, flagged in the notes). 1908-09: Manchester United (full table), Manchester City, Liverpool, Birmingham, Tottenham (no apps), Villa and Chelsea (text only).
- Not copied between seasons; each entry's notes name the page and whether it is a table or text.

## Gaps
- 404 on Wikipedia (no season page): 1907-08 Everton, Sunderland, Arsenal, Sheffield United, Wednesday, Bolton, Middlesbrough, Newcastle, Fulham, Wolves, WBA, Leicester Fosse, Burnley, Forest, Bristol City; 1908-09 Newcastle, Bolton, Arsenal, Everton, Sunderland, Hull, Fulham, Oldham, Bristol City, WBA, Leicester, Burnley, Wolves. The Derby 1908-09 page has no squad table (only a top-scorer list of all seasons). Bradford City 1908-09 page has no players. No online squad for Bury, Preston, Blackburn, Notts County, Forest, Sheffield clubs, Leeds City, Barnsley, Glossop, Gainsborough, Stockport, Clapton Orient, Grimsby, Chesterfield, Blackpool, Lincoln, Bradford Park Avenue, Leicester Fosse, Burnley, Derby either season. The "List of X players" span method of R-86 was not used (a span is not an appearance record).
- Man United 1907-08 has only the 11 Shield men; the 1907-08 season page has no table.
- No meeting dates or vote counts for the 1908 and 1909 annual meetings (month placeholders). Positions, births and nationalities of the 206 new men (England default; several are Scots).
- The Wikipedia Tottenham 1908-09 table also lists Percy Humphreys, left out as likely a leftover (the Chelsea page has him scoring for Chelsea against Spurs on 5 Feb 1909).

## Unsure id pairs
- One man with two staged ids (the squad picks the id of this club): Harry Moger (`harry-moger-1865` Southampton b. 1878-09, `-2` Newton Heath), Jimmy Bannister and Sandy Turnbull (`-1865` Ardwick, `-2` Newton Heath), Irvine Thornley (`-1883` used, `-1865` Ardwick), Peter McWilliam (`-1879` used, `-1865`), Albert Sturgess (`-1882` used), Mart Watkins (`-1880` used), Jimmy Millar (`-1871` Rangers era, `-1865` Bradford City picked), Alex Raisbeck (`-1865` and `-2`), Billy Jones (`-1865` and `-2`).
- Cross-club reuse of a dated id on exact name (Frank Buckley, Tom Holford, Arthur Berry, Walter Corbett, Robert Campbell, Willie Clarke, Hilsdon, Frank Hesham, David Wilson, Lintott, Billy Barnes, Hunt, Speedie, George Wilson, Hardman, Livingstone, Percy Humphreys); same man moved clubs inside the batch and reuses one id: Edmund Eyre, George Travers, Frank Cornan, Jack/John Kearns (Birmingham to Villa 1908), Alf Gittins (QPR to Villa), Joe Brough, James Morton (Stoke to Tottenham), Arthur Box (Stoke to Birmingham).
- 46 new same-name placeholders next to existing ids at other clubs (e.g. Stoke's Arthur Box, James Morton, Joe Brough; Spurs' James Gray, Robert Walker; QPR's Watty Corbett, Billy Yenson; Bradford City's Spendiff, Vallance): a dedupe pass may merge.
- `Jock Logan` of the Villa 1908-09 text left out as probably Alec Logan.

## Next batches
1. Squads for the gap clubs from the second halves of the "List of X players" pages and cup-final pages (Derby, Everton, Sunderland, Arsenal, Bury, Preston, Blackburn, Sheffield clubs, Leeds City, Barnsley, Glossop, Gainsborough, Chesterfield, Lincoln, Bradford Park Avenue, Newcastle 1908-09).
2. Seasons 1909-10 and 1910-11 structure (Aston Villa champions, Manchester City Second Division 1910; Newcastle 1910 FA Cup; Old Trafford 1910; Lincoln elected 1909, Grimsby out 1910; Charity Shield 1909-10).
3. Births via Wikipedia categories (R-71 method) for the 206 new men.

## Fold (R-89, 2026-12-02)
- `incoming/R-89/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 206 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907-08/squads.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/squads.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
