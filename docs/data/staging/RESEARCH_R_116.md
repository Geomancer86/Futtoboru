# R-116 research: England 1929-30 to 1931-32 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-116`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1929-30, 1930-31, 1931-32; FA Cup final pages 1930-32; Arsenal 1929-30 to 1931-32, Cardiff City 1929-31 and Huddersfield Town 1929-32 season pages; Arsenal tube station, Thames A.F.C., Mansfield Town, Chester City, Newport County, Wigan Borough, Sheffield Wednesday) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool: country for sport P1532, citizenship P27, birthplace P19 for the staged Cardiff/Arsenal men; births by exact name + club in P54 for the new men). No curl. National-football-teams.com, 11v11 and other dead sites not touched. 404 Wikipedia: 1929-30 Sheffield Wednesday season, 1931-32 Everton season.

## Counts
- era/events.json 22: 12 champion events (First, Second, Third North, Third South for the three seasons) with the FULL table as printed (W-D-L GF-GA Pts; all 12 checked in code: W+D+L = 42, or 40 for the 1931-32 Third North without Wigan Borough; 2W+D = points; goals for = goals against; wins = losses; points descending); the three FA Cup finals with both XIs, routes and scorers; Thames (1930), Chester and Mansfield Town (1931) as new members; Nelson and Newport County failing re-election (1931); Wigan Borough's collapse (26 Oct 1931); Thames folding and Aldershot taking the place (1932); Gillespie Road renamed Arsenal (31 Oct 1932).
- people.json 82 new: 76 with a Wikidata birth, 6 placeholders (Bill Johnstone, Ralph Blakemore, Alfred Mayo, Bill Merry, Tom Ware, Jimmy Boyd); existing men reused (David Jack, Alex James, Joey Williams, Wilf Lewis, Billy Smith `billy-smith-1865-2`, Tom Wilson `tom-wilson-1865-2`, Bob Kelly, Alex Jackson, Charlie Jones 1899, Ned Barkas, Joe Bradford, Ernie Curtis, George Shaw 1899...).
- seasons squads 8: Arsenal 1929-30 (24, all of the page's table), Cardiff City 1929-30 (29) and 1930-31 (32), Huddersfield Town 1929-30, 1930-31, 1931-32 (27 each), all with `ground`; the XIs only (marked) of West Bromwich Albion and Birmingham (`small-heath`) 1930-31, Arsenal and Newcastle United 1931-32.
- clubs.json 2 (Thames, Mansfield Town), grounds.json 3 (West Ham Stadium, Field Mill, Sealand Road), places.json 1 (Mansfield), text/en/history.json 2 clubs.
- proposed/staging_corrections.json 25 nationality fixes (country england -> wales 14, ireland 6, scotland 5) for staged Cardiff City and Arsenal men 1923-32: a printed Wikidata country for sport, or (where none) citizenship / birthplace. No other birth corrections.

## Flags
- Arsenal 1930-31 and 1931-32 season pages have no squad table, so Arsenal 1930-31 has no squad and 1931-32 only the Cup-final XI. Cardiff 1931-32's page text was cut before its statistics table (fetch limit), so no Cardiff 1931-32 squad (page names Peter Ronan, Stan Holt, Owen McNally, Harry O'Neill as signings, and Keenor, Len Davies, Wake as released).
- FA Cup final pages: 1930 headings mismatched (first list under Huddersfield names Chapman as manager); 1931 headings reversed (assigned by the goals past Pearson and Hibbs and by Glidden as Albion captain; the managers of the 1931 final are from the page layout, unconfirmed); 1932 Newcastle's list sits under the Arsenal heading. Southport 1932 replays are all labelled 'replay' on the page.
- 1930 final: Seddon is Arsenal's Bill Seddon (b. 1901 Upper Clapton); the 1930 page's last-survivor note lists him as having played for Huddersfield, which contradicts its own XI, so it is ignored. Titles: Arsenal's clinching date 18 April 1931 (3-1 v Liverpool) is from the Arsenal season page; other champion dates are month only (1 May).
- Gillespie Road: 31 October 1932 from the station page, which cites a source titled 'Arsenal Underground Station Renamed Earlier Than Believed', so the date may be contested.
- Top scorers' clubs: First Division Watson (1929-30), Waring (1930-31) and Division Two Hampson, Pearce have no club on the League pages and are left without one.
- Nationality: Wikidata country for sport for Welsh/Scottish men; for the others only birthplace or citizenship, so those 'unverified' fixes (Matson, Richards, Murphy, Castle, Sayles, McLachlan, Munro, Pirie, Blyth, Kennedy, Irving, Sloan, Watson, Bert Smith) rest on birthplace. Jim Baillie (born Hamilton, unspecified country) and Alf Baker etc. (England) left. New men's nationality: Scotland for Halliday, Galbraith, McLean, Cringan, Leslie, Crosbie, MacKenzie, Davidson, McMenemy, Lang; Wales for Len Evans, Leslie Jones, McJennett, Idris Miles, Weale, Ralph Williams; Ireland for McCambridge, Paddy Moore: from Wikidata birthplaces, not printed on the pages read except McLean (Huddersfield page). Jimmy Boyd (Newcastle) is a placeholder with an England default; he may be Scottish.
- Wikidata 1 January births (year only really): Jack McJennett 1906, Tom Wade 1909, John Smith 1898 (Cardiff 1930-31; matched by name + Cardiff only, no birthplace), Tom Wilson 1902 (Cardiff 1930-31 half-back, matched by name + Cardiff only).

## Unsure id pairs
- `harry-davies-1904` (Huddersfield) is a new man, distinct from the older staged `harry-davies-1865` / `-2`; `tom-wilson-1902` (Cardiff) is distinct from `tom-wilson-1865-2` (Huddersfield, b. 1896); `john-smith-1898` (Cardiff) distinct from the Scottish John Smiths; `frank-moss-1909` (Arsenal) distinct from `frank-moss-1865` (b. 1895) and Cardiff's placeholder `frank-moss-1865-2`; `johnny-crosbie-1896` (Birmingham) distinct from the older Scottish `john-anderson-crosbie-1865`; `bill-richardson-1908` and `wg-richardson-1909` are two different men (WBA).
- `jimmy-edwards-1905` (WBA) is not `jim-edwards-1865` (Wales).

## Gaps
- Squads: Sheffield Wednesday 1929-30, Everton 1931-32 (404), Arsenal 1930-32 tables, Cardiff 1931-32; the Third Division champions; Chester, Mansfield, Thames players.
- Events not sourced: the 1930 Charity Shield (Arsenal v Sheffield Wednesday, October 1930, only mentioned on the Arsenal page), League AGM dates and vote counts for 1930, 1931 and 1932, Wembley 1930-32 coordinates, 1920s-30s capacities and rents of Field Mill, Sealand Road and West Ham Stadium, coordinates for Mansfield.
- Born placeholders left: Bill Johnstone, Ralph Blakemore, Alfred Mayo, Bill Merry, Tom Ware, Jimmy Boyd.

## Next batch ideas
1. England 1932-33 to 1934-35: Arsenal's three-in-a-row (Chapman's death January 1934), Cup finals 1933 (Everton) to 1935 (Sheffield Wednesday), Aldershot and Newport back in, the Third South/North champions.
2. Squads for the 1929-32 champions from other sources: Sheffield Wednesday 1930, Arsenal 1931, Everton 1932 (club heritage sites, Wikidata per club).
3. The Charity Shield 1927-32 and the Wembley internationals 1929-32 (England v Scotland, the 1930 Charity Shield at Stamford Bridge).

## Fold (R-116, 2026-12-02)
- `incoming/R-116/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
