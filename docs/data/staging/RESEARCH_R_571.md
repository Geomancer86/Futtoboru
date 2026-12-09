# R-571: PACK D, part (a) pack_ready exceptions and part (b) squads 1919-20 and 1920-21

Branch ws/R-R-571, 2026-12-04. (a) `tools/data/pack_ready.py` reads `docs/data/table_exceptions.json` (kind `takeover`: Leeds City 1919-20 folded into the Port Vale row; kind `conflict`: 1921-22 Third North Chesterfield/Crewe, 1922-23 Third South Millwall/QPR, 1924-25 Second Fulham/Crystal Palace, reported as notes). Third Divisions (`football-league-third`, `-third-north`, `-third-south`) are now Leagues of `--pack-ready` from the season.json editions. Tests: `tools/data/test_r571_pack_ready.py`.

## Sources (fetch tool only)
- lfchistory.net Liverpool league pages: 1919-20 ids 4034-4075 (opposition XI of every First Division club read once or twice), 1920-21 ids 3424-3465 (site ids are not chronological: 4076 is 1900; the 1920-21 block was found by probing 3440 = 4 Dec 1920).
- bounder.friardale.co.uk Results/1919.htm and 1920.htm: Chelsea XIs and every opposition XI by club (all First Division clubs, full season).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full `p:P54/ps:P54` statements with P580/P582 and birth P569 for Barnsley, Birmingham City, Blackpool, Bury, Fulham, Hull City; years only, so 1919-20 = start <= 1919 and end >= 1920, 1920-21 = start <= 1920 and end >= 1921. Men with two Wikidata births (Pat Burke, James McCrae) left out; Hull rows after Billy Mercer cut off by the page size.

## Rules applied
As R-554: nickname forenames (Jock, Fanny), initials and typos (Willilam, Jospeh) left out; Liverpool men from lfchistory only, Chelsea men from friardale only (lfchistory prints short forms); a staged man reused only when exactly one of that exact name is at the club with a real birth fitting 15-45, else a new club-suffixed -1865 id (or `first-last-birthyear` for Wikidata births); short/long forms of one man at one club-season keep the longer form and are listed. Tim Williamson at Arsenal 1919-20 (lfchistory) left out: friardale prints Ernest Williamson, and Tim Williamson is Middlesbrough's.

## Counts
424 new men (343 placeholder births, 81 Wikidata births). Men placed per club-season (this batch, new to the staged squad):
- 1919-20: ardwick 15, aston-villa 9, barnsley 6, blackburn-rovers 16, blackpool 16, bolton-wanderers 13, bradford-city 19, bradford-park-avenue 9, burnley 15, bury 6, chelsea 19, derby-county 12, everton 17, fulham 7, hull-city 5, liverpool 19, middlesbrough 15, newcastle-united 10, newton-heath 13, notts-county 19, oldham-athletic 19, preston-north-end 12, royal-arsenal 14, sheffield-united 14, sheffield-wednesday 21, small-heath 24, sunderland 15, west-bromwich-albion 10
- 1920-21: ardwick 19, aston-villa 16, barnsley 5, blackburn-rovers 15, blackpool 15, bolton-wanderers 19, bradford-city 17, bradford-park-avenue 11, burnley 2, bury 4, chelsea 22, derby-county 20, everton 16, fulham 8, huddersfield-town 15, hull-city 8, liverpool 10, middlesbrough 15, newcastle-united 14, newton-heath 18, oldham-athletic 18, preston-north-end 12, royal-arsenal 16, sheffield-united 14, small-heath 27, sunderland 15, tottenham-hotspur 6, west-bromwich-albion 15

## Gaps
- Second Division 1919-20 and 1920-21 and the Third Division 1920-21 clubs not named above have no squad from this batch (no free page with line-ups found in the time; Wikidata P54 only run for six clubs, Leicester/Stockport queries returned no dated spans). Cardiff, Coventry, Leeds United, Lincoln, Rotherham, Stoke, Wolves, Nottingham Forest, Grimsby, Bristol City, Clapton Orient, West Ham, South Shields, Port Vale, Brentford, Brighton and the rest of the Third Division are open.
- Born years: most men are 1865 placeholders.

## Listed, not merged
- 1919-20 aston-villa: Sam Hardy ~ staged sam-hardy-1865 at this club (short/long form): not added
- 1919-20 aston-villa: Charles Wallace ~ staged charlie-wallace-1865 at this club (short/long form): not added
- 1919-20 aston-villa: Harry Edgley ~ staged harold-edgley-1865 at this club (short/long form): not added
- 1919-20 bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club (short/long form): not added
- 1919-20 bolton-wanderers: Alex Donaldson ~ staged alec-donaldson-1865 at this club (short/long form): not added
- 1919-20 bolton-wanderers: Jimmy Fay: id jimmy-fay-bolton-wanderers-1865 taken: not added
- 1919-20 bradford-park-avenue: Alex Watson ~ Sandy Watson (short/long form of one man in this batch): not added
- 1919-20 bradford-park-avenue: Ernie Scattergood: id ernie-scattergood-bradford-park-avenue-1865 taken: not added
- 1919-20 bradford-park-avenue: Joe Crozier: id joe-crozier-bradford-park-avenue-1865 taken: not added
- 1919-20 bradford-park-avenue: Jack Scott: id jack-scott-bradford-park-avenue-1865 taken: not added
- 1919-20 bradford-park-avenue: Jack McCandless: id jack-mccandless-bradford-park-avenue-1865 taken: not added
- 1919-20 bradford-park-avenue: Sandy Watson ~ staged alex-watson-bradford-park-avenue-1865 at this club (short/long form): not added
- 1919-20 burnley: Bert Freeman ~ Bertie Freeman (short/long form of one man in this batch): not added
- 1919-20 burnley: Tommy Boyle ~ staged tommy-boyle-1865 at this club (short/long form): not added
- 1919-20 chelsea: James Molyneux ~ staged jim-molyneux-1865 at this club (short/long form): not added
- 1919-20 chelsea: Wally Bettridge ~ staged walter-bettridge-1865 at this club (short/long form): not added
- 1919-20 chelsea: Lol Abram: id lol-abram-chelsea-1865 taken: not added
- 1919-20 chelsea: Jimmy Croal ~ staged james-croal-1885 at this club (short/long form): not added
- 1919-20 chelsea: Andrew Walker ~ staged andy-walker-1865 at this club (short/long form): not added
- 1919-20 chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club (short/long form): not added
- 1919-20 chelsea: Tom Logan ~ staged thomas-logan-1865 at this club (short/long form): not added
- 1919-20 derby-county: Jim Moore: id jim-moore-derby-county-1865 taken: not added
- 1919-20 everton: Tom Fleetwood ~ Tommy Fleetwood (short/long form of one man in this batch): not added
- 1919-20 everton: Bob Thompson ~ staged robert-thompson-1865 at this club (short/long form): not added
- 1919-20 everton: Tommy Fleetwood ~ staged tom-fleetwood-1865 at this club (short/long form): not added
- 1919-20 everton: Billy Wareing: id billy-wareing-everton-1865 taken: not added
- 1919-20 everton: Joe Donnachie ~ staged joe-donnachie-1882 at this club (short/long form): not added
- 1919-20 liverpool: Bill Lacey ~ staged billy-lacey-1865 at this club (short/long form): not added
- 1919-20 liverpool: John Bamber ~ staged jack-bamber-1895 at this club (short/long form): not added
- 1919-20 middlesbrough: 'Jock Marshall' left out (initial/single word/nickname forename)
- 1919-20 middlesbrough: 'Jock Walker' left out (initial/single word/nickname forename)
- 1919-20 middlesbrough: Bill Ellerington ~ William Ellerington (short/long form of one man in this batch): not added
- 1919-20 middlesbrough: John Walker: id john-walker-middlesbrough-1865 taken: not added
- 1919-20 newcastle-united: Wilf Low ~ staged wilf-low-1884 at this club (short/long form): not added
- 1919-20 newcastle-united: Billy Hibbert ~ staged billy-hibbert-1884 at this club (short/long form): not added
- 1919-20 newcastle-united: Tom Hall: id tom-hall-newcastle-united-1865 taken: not added
- 1919-20 newton-heath: John Mew ~ Jack Mew (short/long form of one man in this batch): not added
- 1919-20 newton-heath: John Silcock ~ Jack Silcock (short/long form of one man in this batch): not added
- 1919-20 newton-heath: Joe Spence ~ Joseph Spence (short/long form of one man in this batch): not added
- 1919-20 oldham-athletic: Elliot Pilkington ~ Elliott Pilkington (short/long form of one man in this batch): not added
- 1919-20 oldham-athletic: Bill Bradbury ~ William Bradbury (short/long form of one man in this batch): not added
- 1919-20 oldham-athletic: Joe Walters: id joe-walters-oldham-athletic-1865 taken: not added
- 1919-20 oldham-athletic: Elliott Pilkington ~ staged elliot-pilkington-1865 at this club (short/long form): not added
- 1919-20 preston-north-end: Joe McCall ~ staged joe-mccall-1886 at this club (short/long form): not added
- 1919-20 preston-north-end: Freddie Osborn: id freddie-osborn-preston-north-end-1865 taken: not added
- 1919-20 royal-arsenal: 'Jock Rutherford' left out (initial/single word/nickname forename)
- 1919-20 royal-arsenal: John Graham ~ staged jack-graham-1873 at this club (short/long form): not added
- 1919-20 sheffield-united: Harry Johnson: id harry-johnson-sheffield-united-1865 taken: not added
- 1919-20 sheffield-united: Jim Simmons ~ staged jimmy-simmons-1865 at this club (short/long form): not added
- 1919-20 sheffield-wednesday: Jimmy Campbell: id jimmy-campbell-sheffield-wednesday-1865 taken: not added
- 1919-20 sunderland: Frank Cuggy ~ staged francis-cuggy-1889 at this club (short/long form): not added
- 1919-20 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- 1919-20 sunderland: Harry Martin ~ staged henry-martin-1865-2 at this club (short/long form): not added
- 1919-20 west-bromwich-albion: Bobby McNeal ~ staged bobby-mcneal-1891 at this club (short/long form): not added
- 1920-21 aston-villa: Tommy Smart ~ Thomas Smart (short/long form of one man in this batch): not added
- 1920-21 aston-villa: Sam Hardy ~ staged sam-hardy-1865 at this club (short/long form): not added
- 1920-21 aston-villa: Thomas Smart ~ staged tommy-smart-1865 at this club (short/long form): not added
- 1920-21 blackburn-rovers: Dave Rollo ~ David Rollo (short/long form of one man in this batch): not added
- 1920-21 bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club (short/long form): not added
- 1920-21 bolton-wanderers: Alex Donaldson ~ staged alec-donaldson-1865 at this club (short/long form): not added
- 1920-21 bradford-city: 'Jock Ewart' left out (initial/single word/nickname forename)
- 1920-21 bradford-park-avenue: 'Jock Batten' left out (initial/single word/nickname forename)
- 1920-21 bradford-park-avenue: Joe Crozier: id joe-crozier-bradford-park-avenue-1865 taken: not added
- 1920-21 bradford-park-avenue: Jack Scott: id jack-scott-bradford-park-avenue-1865 taken: not added
- 1920-21 bradford-park-avenue: Jack McCandless: id jack-mccandless-bradford-park-avenue-1865 taken: not added
- 1920-21 bradford-park-avenue: Ernie Scattergood: id ernie-scattergood-bradford-park-avenue-1865 taken: not added
- 1920-21 burnley: Tommy Boyle ~ staged tommy-boyle-1865 at this club (short/long form): not added
- 1920-21 chelsea: James Molyneux ~ staged jim-molyneux-1865 at this club (short/long form): not added
- 1920-21 chelsea: Wally Bettridge ~ staged walter-bettridge-1865 at this club (short/long form): not added
- 1920-21 chelsea: Tom Logan ~ staged thomas-logan-1865 at this club (short/long form): not added
- 1920-21 chelsea: Ken McKenzie ~ staged kenneth-mckenzie-1865 at this club (short/long form): not added
- 1920-21 chelsea: Jimmy Croal ~ staged james-croal-1885 at this club (short/long form): not added
- 1920-21 chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club (short/long form): not added
- 1920-21 chelsea: Robert Thomson ~ staged bob-thomson-1865 at this club (short/long form): not added
- 1920-21 derby-county: Jim Moore: id jim-moore-derby-county-1865 taken: not added
- 1920-21 everton: 'Jock McDonald' left out (initial/single word/nickname forename)
- 1920-21 everton: Tom Fern ~ Tommy Fern (short/long form of one man in this batch): not added
- 1920-21 everton: Tommy Fleetwood ~ staged tom-fleetwood-1865 at this club (short/long form): not added
- 1920-21 everton: Bob Thompson ~ staged robert-thompson-1865 at this club (short/long form): not added
- 1920-21 huddersfield-town: Tommy Wilson ~ staged tom-wilson-1865-2 at this club (short/long form): not added
- 1920-21 liverpool: John Bamber ~ staged jack-bamber-1895 at this club (short/long form): not added
- 1920-21 liverpool: Bill Lacey ~ staged billy-lacey-1865 at this club (short/long form): not added
- 1920-21 middlesbrough: 'Jock Marshall' left out (initial/single word/nickname forename)
- 1920-21 middlesbrough: Frank Dowson ~ Francis Dowson (short/long form of one man in this batch): not added
- 1920-21 newcastle-united: Wilf Low ~ staged wilf-low-1884 at this club (short/long form): not added
- 1920-21 newton-heath: John Mew ~ Jack Mew (short/long form of one man in this batch): not added
- 1920-21 newton-heath: John Silcock ~ Jack Silcock (short/long form of one man in this batch): not added
- 1920-21 oldham-athletic: Bill Bradbury ~ William Bradbury (short/long form of one man in this batch): not added
- 1920-21 oldham-athletic: Elliott Pilkington ~ staged elliot-pilkington-1865 at this club (short/long form): not added
- 1920-21 preston-north-end: John Lees ~ Jack Lees (short/long form of one man in this batch): not added
- 1920-21 preston-north-end: Sandy Doolan ~ staged alex-doolan-1865 at this club (short/long form): not added
- 1920-21 preston-north-end: Joe McCall ~ staged joe-mccall-1886 at this club (short/long form): not added
- 1920-21 preston-north-end: Archie Rawlings ~ staged archibald-rawlings-1891 at this club (short/long form): not added
- 1920-21 royal-arsenal: 'Jock Rutherford' left out (initial/single word/nickname forename)
- 1920-21 sheffield-united: Harry Johnson: id harry-johnson-sheffield-united-1865 taken: not added
- 1920-21 sheffield-united: Bill Cook ~ staged billy-cook-1890 at this club (short/long form): not added
- 1920-21 sunderland: Frank Cuggy ~ staged francis-cuggy-1889 at this club (short/long form): not added
- 1920-21 sunderland: Harry Martin ~ staged henry-martin-1865-2 at this club (short/long form): not added
- 1920-21 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- 1920-21 west-bromwich-albion: Bobby McNeal ~ staged bobby-mcneal-1891 at this club (short/long form): not added

## Next
1. Wikidata P54 spans for the remaining Second and Third Division clubs of 1919-21 (label queries, 5-6 clubs per call, date filter on start/end years).
2. Second Division club season pages on Wikipedia that print squads, 1919-20 and 1920-21.

## Fold (R-571, 2026-12-04)
- `incoming/R-571/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 424 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 27 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1920-21/squads.json`: 26 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1919-20/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
