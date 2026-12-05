# R-707: D61 Q-5 gate deficit, G1 start squads 1919-20 (clubs under 11 sourced men)

Branch ws/R-R-707, 2026-12-04. Method of R-571/R-573/R-582. Fetch tool only.

## Sources
- Wikipedia API (action=query, CirrusSearch regex `years = a–b ... clubs = [[Club` with a <= 1919 and b >= 1920, rvsection=0 infobox rows) for Nottingham Forest, West Bromwich Albion, Newcastle United, Bradford (Park Avenue), Fulham, Bury, South Shields, Hull City, Barnsley, Leicester, Clapton Orient, Stockport County, Rotherham County, Coventry City, Grimsby Town, Newport County, Portsmouth, Reading, Millwall, Southend United, Swindon Town, Bristol Rovers, Crystal Palace, Luton Town, Darlington. A span a-b counts only when both years are printed; the name field is used as printed; births as printed in the infobox (full date or year), else the 1865 placeholder.
- Wikipedia '1919-20 Queens Park Rangers F.C. season' (squad table, 35 names, "C. Olsen" initial left out) and '1919-20 Gillingham F.C. season' (player statistics table, 26 names; Jock Robertson left out as a nickname) for QPR and New Brompton. The Newport County season page prints surnames only.
- Wikipedia 'List of X players' pages (West Brom, Newcastle, Forest) gave the Forest/Newcastle/West Brom spans already in the infoboxes; the Portsmouth, Southend, Newport and Bradford PA lists print no span covering 1919-20.
- No season page exists for the other clubs (API check): Newcastle, West Brom, BPA, Bury, Fulham, South Shields, Hull, Barnsley, Leicester, Orient, Stockport, Rotherham, Forest, Coventry, Grimsby, Portsmouth, Reading, Millwall, Southend, Swindon, Bristol Rovers, Palace, Luton, Darlington.

## Rules applied
As R-582: a staged man reused only when exactly one staged man of the exact name is at the club (several: the one whose staged birth year equals the printed birth year, when all agree) and, if his staged birth is real, it gives 15-45; short/long forms of one name at a club are listed, not added; nicknames (Jock Allan, Jock Finlay, Jock Archibald, Jock Robertson, Fergie Aitken, Sandy Higgins, Pip Rippon, Tober Weston, Dai Williams) left out; men whose printed `name` and `full_name` have different first names (Harry Morris/David, Peter Mooney/Edward, Teddy Glennon/Joseph, George Travers/James, Dick Allman/Messina, Ted Smith/Edwin, Jack Hall/Joseph) left out; the two Palace Jack/John Conner pages (two births) and George Dodd (two births) left out.

## Counts
146 new men, 191 men reused from staging (placed at the club in 1919-20). Men per club-season before>after:
nottingham-forest 4>15, west-bromwich-albion 10>17, newcastle-united 10>23, bradford-park-avenue 9>11, fulham 8>20, bury 7>16, south-shields 7>15, hull-city 7>13, barnsley 7>14, leicester-fosse 9>22, clapton-orient 8>16, stockport-county 5>12, rotherham-county 6>13, coventry-city 10>18, grimsby-town 6>26, queens-park-rangers 1>34, new-brompton 5>26, newport-county 2>5, portsmouth 3>8, reading 4>10, millwall-athletic 5>10, southend-united 4>7, swindon-town 6>10, bristol-rovers 8>12, crystal-palace 8>16, luton-town 8>10, darlington 8>11

## Still short (under 11 after this batch)
newport-county 5, southend-united 7, portsmouth 8, millwall-athletic 10, reading 10, swindon-town 10, luton-town 10 (every club of the two Football League divisions is now >= 11).

## Gaps
- Southern League clubs have no free season page or line-up page found; the infobox search is exhausted (Newport 5, Southend 6, Portsmouth 7 rows). Next: Wikipedia season pages of 1920-21 for the Third Division clubs (squad tables place only 1920-21), club history sites, Wikidata P54 rows read as raw CSV for these clubs with an end printed on a page.

## Listed, not merged
- nottingham-forest: Jackie Belton ~ several staged ['jackie-belton-1865', 'jackie-belton-nottingham-forest-1865'] at this club: not added
- nottingham-forest: Harold Bulling ~ staged ['harry-bulling-nottingham-forest-1865'] at this club (short/long form or other first name): not added
- nottingham-forest: Robert Firth ~ staged ['bob-firth-1865'] at this club (short/long form or other first name): not added
- west-bromwich-albion: Bobby McNeal ~ staged ['bobby-mcneal-1891'] at this club (short/long form or other first name): not added
- west-bromwich-albion: Claude Jephcott ~ several staged ['claude-jephcott-1865', 'claude-jephcott-west-bromwich-albion-1865'] at this club: not added
- west-bromwich-albion: Fred Reed ~ several staged ['fred-reed-1865', 'fred-reed-west-bromwich-albion-1865'] at this club: not added
- west-bromwich-albion: Howard Gregory ~ several staged ['howard-gregory-1865', 'howard-gregory-west-bromwich-albion-1865'] at this club: not added
- west-bromwich-albion: Jack Crisp ~ several staged ['jack-crisp-1865', 'jack-crisp-west-bromwich-albion-1865'] at this club: not added
- newcastle-united: Tom Curry ~ several staged ['tom-curry-1865', 'tom-curry-newcastle-united-1865'] at this club: not added
- newcastle-united: Bill McCracken ~ staged ['billy-mccracken-newcastle-united-1865', 'william-mccracken-1883'] at this club (short/long form or other first name): not added
- newcastle-united: Jimmy Lawrence ~ staged ['jimmy-lawrence-1865'] at this club (short/long form or other first name): not added
- newcastle-united: Billy Hampson ~ several staged ['billy-hampson-1865', 'billy-hampson-newcastle-united-1865'] at this club: not added
- newcastle-united: Wilf Low ~ staged ['wilf-low-1884'] at this club (short/long form or other first name): not added
- newcastle-united: William Bradley ~ staged ['bill-bradley-1893'] at this club (short/long form or other first name): not added
- newcastle-united: Andy Smailes ~ several staged ['andy-smailes-1865', 'andy-smailes-newcastle-united-1865'] at this club: not added
- newcastle-united: Stan Dixon ~ several staged ['stan-dixon-1865', 'stan-dixon-newcastle-united-1865'] at this club: not added
- newcastle-united: Billy Wilson ~ staged ['willie-wilson-newcastle-united-1865'] at this club (short/long form or other first name): not added
- newcastle-united: Eddie Cooper ~ staged ['edward-cooper-1865', 'edward-cooper-newcastle-united-1865'] at this club (short/long form or other first name): not added
- newcastle-united: Bill Mellor ~ staged ['william-mellor-newcastle-united-1865'] at this club (short/long form or other first name): not added
- bradford-park-avenue: Sam Blackham ~ several staged ['sam-blackham-1865', 'sam-blackham-bradford-park-avenue-1865'] at this club: not added
- fulham: Harry Bagge ~ several staged ['harry-bagge-1896', 'harry-bagge-fulham-1865', 'harry-bagge-fulham-1896'] at this club: not added
- bury: Jimmy Lister ~ staged ['james-lister-1895'] at this club (short/long form or other first name): not added
- bury: Willie Cameron ~ staged ['william-cameron-bury-1865'] at this club (short/long form or other first name): not added
- hull-city: Billy Mercer ~ several staged ['billy-mercer-1892', 'billy-mercer-hull-city-1892'] at this club: not added
- barnsley: Jack Gittins ~ several staged ['jack-gittins-1865', 'jack-gittins-barnsley-1865'] at this club: not added
- leicester-fosse: Ernie Bacon ~ staged ['ernest-bacon-1896'] at this club (short/long form or other first name): not added
- clapton-orient: Robert Dalrymple ~ staged ['bob-dalrymple-1865'] at this club (short/long form or other first name): not added
- coventry-city: Alec Mercer ~ staged ['alick-mercer-coventry-city-1865'] at this club (short/long form or other first name): not added
- queens-park-rangers: Jack Gregory ~ staged ['john-gregory-1954'] at this club (short/long form or other first name): not added

## Fold (R-707, 2026-12-04)
- `incoming/R-707/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 146 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 0 new, 0 identical, 27 differing, 27 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1919-20/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `bradford-park-avenue` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `fulham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `south-shields` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `hull-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `barnsley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `clapton-orient` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `stockport-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `rotherham-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `coventry-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `queens-park-rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `new-brompton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `newport-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `portsmouth` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `reading` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `millwall-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `southend-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `swindon-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `bristol-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `crystal-palace` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `darlington` differs from the top-level record (top-level kept, sources/notes merged)
