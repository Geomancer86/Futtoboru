# R-599: PACK E squads 1932-33 and 1933-34

Branch ws/R-R-599, 2026-12-04. Method of R-598 (RESEARCH_R_598.md). Participants: the four League editions of staged `seasons/<s>/season.json` (88 clubs each season). Fetch tool only; no dead site was hit.

## Sources
- bounder.friardale.co.uk Results/1932.htm and Results/1933.htm (Chelsea 1932-33 and 1933-34): the Chelsea XIs and the XI of every First Division opponent, plus Brighton (FA Cup 1932-33), Nottingham Forest and Stoke (FA Cup 1933-34). The pages were read through the fetch tool's per-match extraction (names copied as rows): second-hand, treat as unverified.
- wrexhamafcarchive.co.uk matchdetails ids 5818-5872 (1932-33) and 5873-5921 (1933-34): Wrexham and Third Division North (and Welsh/FA Cup) opponents; trial matches and unnamed XIs left out. Placeholder men cite the first page id of the season in `sources`; the man's own page is one of the ids in that range (not recorded per man).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full `p:P54/ps:P54` statements with P580 and P582, club by exact English label, one `p:P569/ps:P569` birth; a span a-b counts for 1932-33 when a <= 1932 and b >= 1933, for 1933-34 when a <= 1933 and b >= 1934 (never extended); age 15-45 at the season start. Rows came back from the fetch tool as copied text (not read from raw CSV): `confidence: unverified`, and the `sources` URL is a Wikidata search link, not a statement permalink. Check before promotion.
- English Wikipedia 'List of <club> players' tables with a printed career years column (Swansea, Oldham, Coventry, QPR, Reading, Bournemouth, Brighton, Bury, Norwich, Torquay, Luton, Swindon, Fulham, Nottingham Forest, Gillingham, Bradford PA, Northampton, Crystal Palace, Charlton, Southend, Preston, Grimsby, Chesterfield): a man is placed when a printed span covers the season (each spell on its own; open-ended spans never used). Only the first ~100000 characters of each page were read, so later names are missing. Not found (404 or no years): Aldershot, Brighton older URL variants, Exeter, Millwall, Notts County (none matched), Newport (Hall of Fame years only).
- Not reached: lfchistory.net, mufcinfo.com, football-data pages for the remaining short clubs.

## Rules applied
As R-598: nickname forenames (Jock, Dai, Dixie, Tim, Dally, Raich, Sep, Sandy, Paddy, Tot, Taffy, Chick, Con, Sim, Tug, Lew, Sonny, Warney, Gillie, Duggie, Farewell, Bunny, Patsy, Joss, Nai, Lacky, Os, Wattie...) and initials/commas/3-part names left out; a man placed only by a printed full name with that club and season (XI) or a printed span; a staged man reused only when exactly one staged man of that exact name is in that club's squads (any season) and his real birth gives 15-45; several staged namesakes or another form of the forename (Alf/Alfred, Jack/John...) are listed, not added; new placeholders are club-suffixed `-1865`, Wikidata men `first-last-birthyear`. Wikidata men with two birth values or an implausible birth left out. A man both in an XI and in Wikidata at one club uses the Wikidata id.

## Counts
753 new men in people.json. Men per club-season before>after (staged squad + this batch):

1932-33: accrington-stanley 0>14, afc-bournemouth 0>8, aldershot 0>4, ardwick 10>16, aston-villa 0>14, barnsley 0>14, barrow 0>11, blackburn-rovers 0>15, blackpool 0>18, bolton-wanderers 0>20, bradford-city 0>21, bradford-park-avenue 0>9, brentford 0>22, brighton-and-hove-albion 0>16, bristol-city 0>14, bristol-rovers 0>12, burnley 0>25, burslem-port-vale 0>21, bury 0>19, cardiff-city 22>22, carlisle-united 0>18, charlton-athletic 0>16, chelsea 0>25, chester 0>17, chesterfield-fc 0>10, clapton-orient 0>5, coventry-city 0>6, crewe-alexandra 0>14, crystal-palace 0>10, darlington 0>12, derby-county 0>19, doncaster-rovers 0>14, everton 11>13, exeter-city 0>7, fulham 0>18, grimsby-town 0>17, halifax-town 0>14, hartlepools-united 0>12, huddersfield-town 0>18, hull-city 0>18, leeds-united 0>15, leicester-fosse 0>12, lincoln-city 0>16, liverpool 0>11, luton-town 0>12, mansfield-town 0>18, middlesbrough 0>14, millwall-athletic 0>9, new-brighton 0>13, new-brompton 0>7, newcastle-united 0>12, newport-county 0>2, newton-heath 0>11, northampton-town 0>16, norwich-city 0>14, nottingham-forest 0>8, notts-county 0>11, oldham-athletic 0>10, plymouth-argyle 0>20, portsmouth 0>17, preston-north-end 0>14, queens-park-rangers 0>11, reading 0>6, rochdale 0>15, rotherham-united 0>16, royal-arsenal 0>13, sheffield-united 0>15, sheffield-wednesday 0>14, small-heath 0>15, south-shields 0>17, southampton 0>22, southend-united 0>14, southport-central 0>15, stockport-county 0>14, stoke 0>17, sunderland 0>15, swansea-town 0>15, swindon-town 0>9, torquay-united 0>13, tottenham-hotspur 0>23, tranmere-rovers 0>11, walsall 0>14, watford 0>15, west-bromwich-albion 0>12, west-ham-united 0>12, wolverhampton-wanderers 0>14, wrexham 0>21, york-city 0>13

  still short 1932-33: afc-bournemouth 8, aldershot 4, bradford-park-avenue 9, chesterfield-fc 10, clapton-orient 5, coventry-city 6, crystal-palace 10, exeter-city 7, millwall-athletic 9, new-brompton 7, newport-county 2, nottingham-forest 8, oldham-athletic 10, reading 6, swindon-town 9

1933-34: accrington-stanley 0>14, afc-bournemouth 0>11, aldershot 0>4, ardwick 11>14, aston-villa 0>14, barnsley 0>14, barrow 0>14, blackburn-rovers 0>15, blackpool 0>14, bolton-wanderers 0>13, bradford-city 0>20, bradford-park-avenue 0>9, brentford 0>22, brighton-and-hove-albion 0>14, bristol-city 0>15, bristol-rovers 0>20, burnley 0>23, burslem-port-vale 0>24, bury 0>16, cardiff-city 27>27, carlisle-united 0>16, charlton-athletic 0>17, chelsea 0>25, chester 0>20, chesterfield-fc 0>20, clapton-orient 0>6, coventry-city 0>6, crewe-alexandra 0>17, crystal-palace 0>16, darlington 0>20, derby-county 0>15, doncaster-rovers 0>19, everton 0>13, exeter-city 0>8, fulham 0>18, grimsby-town 0>16, halifax-town 0>13, hartlepools-united 0>13, huddersfield-town 0>12, hull-city 0>14, leeds-united 0>15, leicester-fosse 0>13, lincoln-city 0>16, liverpool 0>12, luton-town 0>12, mansfield-town 0>17, middlesbrough 0>13, millwall-athletic 0>9, new-brighton 0>16, new-brompton 0>9, newcastle-united 0>14, newport-county 0>3, newton-heath 0>13, northampton-town 0>13, norwich-city 0>12, nottingham-forest 0>16, notts-county 0>7, oldham-athletic 0>9, plymouth-argyle 0>19, portsmouth 11>17, preston-north-end 0>12, queens-park-rangers 0>9, reading 0>6, rochdale 0>14, rotherham-united 0>17, royal-arsenal 0>13, sheffield-united 0>18, sheffield-wednesday 0>14, small-heath 0>15, south-shields 0>16, southampton 0>25, southend-united 0>15, southport-central 0>15, stockport-county 0>12, stoke 0>27, sunderland 0>15, swansea-town 0>14, swindon-town 0>9, torquay-united 0>10, tottenham-hotspur 0>26, tranmere-rovers 0>12, walsall 0>11, watford 0>14, west-bromwich-albion 0>15, west-ham-united 0>11, wolverhampton-wanderers 0>16, wrexham 0>21, york-city 0>15

  still short 1933-34: aldershot 4, bradford-park-avenue 9, clapton-orient 6, coventry-city 6, exeter-city 8, millwall-athletic 9, new-brompton 9, newport-county 3, notts-county 7, oldham-athletic 9, queens-park-rangers 9, reading 6, swindon-town 9, torquay-united 10

## Gaps
- Second Division, Third South and Third North clubs not met by Chelsea or Wrexham stay thin: Newport County (2/3), Aldershot (4), Clapton Orient, Coventry, Reading, Exeter (5-8), Millwall, Bradford PA, Swindon, Oldham, New Brompton, QPR, Notts County, Torquay, Nottingham Forest and Bournemouth 1932-33.
- Friardale and Wikidata rows are second-hand through the fetch summaries; a wrong club label would be a wrong squad entry.
- The Carlisle 1933-34 XI of 4 Nov 1933 and the Darlington 2 Jan 1933 XI came back from the page flagged as inferred from layout/goalscorers.

## Listed, not merged (friardale/wrexham, from the XI run)
- 1932-33 portsmouth: Alex Mackie ~ staged [alec-mackie-1903] (other form of forename): not added
- 1932-33 wolverhampton-wanderers: Jack Smith ~ staged [john-smith-wolverhampton-wanderers-1865] (other form of forename): not added
- 1932-33 middlesbrough: Bob Baxter ~ staged [bobby-baxter-1911] (other form of forename): not added
- 1932-33 blackpool: Albert Watson ~ several staged ['albert-watson-blackpool-1865', 'albert-watson-1903']: not added
- 1932-33 west-bromwich-albion: Billy Richardson ~ staged [bill-richardson-1908] (other form of forename): not added
- 1932-33 sheffield-wednesday: Ernie Blenkinsop ~ several staged ['ernie-blenkinsop-1902', 'ernie-blenkinsop-sheffield-wednesday-1865']: not added
- 1932-33 ardwick: Billy Dale ~ staged [bill-dale-1905] (other form of forename): not added
- 1932-33 ardwick: Alex Herd ~ staged [alec-herd-1911] (other form of forename): not added
- 1932-33 sunderland: Charlie Thomson ~ several staged ['charlie-thomson-1865', 'charlie-thomson-1865-2']: not added
- 1932-33 sunderland: Alex Hastings ~ staged [alexander-hastings-1865] (other form of forename): not added
- 1932-33 leicester-fosse: Adam Black ~ several staged ['adam-black-1898', 'adam-black-leicester-fosse-1865']: not added
- 1932-33 leicester-fosse: John Gurry ~ staged [jack-gurry-1907] (other form of forename): not added
- 1932-33 leicester-fosse: Hugh Adcock ~ several staged ['hugh-adcock-1903', 'hugh-adcock-leicester-fosse-1865']: not added
- 1932-33 liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865']: not added
- 1932-33 wrexham: Alf Jones ~ staged [alfred-jones-1900] (other form of forename): not added
- 1932-33 barnsley: Jack Wallbanks ~ staged [john-wallbanks-1905] (other form of forename): not added
- 1932-33 hull-city: Fred Gibson ~ staged [frederick-gibson-1907] (other form of forename): not added
- 1932-33 hull-city: Cliff Woodhead ~ staged [clifford-woodhead-1908] (other form of forename): not added
- 1932-33 darlington: Charlie Coates ~ staged [charles-coates-1912] (other form of forename): not added
- 1933-34 stoke: Billy Robertson ~ staged [william-robertson-1907] (other form of forename): not added
- 1933-34 stoke: Harry Sellars ~ several staged ['harry-sellars-1902', 'harry-sellars-stoke-1865']: not added
- 1933-34 stoke: Bobby Liddle ~ staged [robert-liddle-1908] (other form of forename): not added
- 1933-34 stoke: Harry Davies ~ several staged ['harry-davies-1904', 'harry-davies-stoke-1904', 'harry-davies-stoke-1865']: not added
- 1933-34 leicester-fosse: Adam Black ~ several staged ['adam-black-1898', 'adam-black-leicester-fosse-1865']: not added
- 1933-34 leicester-fosse: John Gurry ~ staged [jack-gurry-1907] (other form of forename): not added
- 1933-34 leicester-fosse: Hugh Adcock ~ several staged ['hugh-adcock-1903', 'hugh-adcock-leicester-fosse-1865']: not added
- 1933-34 middlesbrough: Bob Baxter ~ staged [bobby-baxter-1911] (other form of forename): not added
- 1933-34 west-bromwich-albion: Billy Richardson ~ staged [bill-richardson-1908] (other form of forename): not added
- 1933-34 ardwick: Billy Dale ~ staged [bill-dale-1905] (other form of forename): not added
- 1933-34 ardwick: Alex Herd ~ staged [alec-herd-1911] (other form of forename): not added
- 1933-34 sunderland: Alex Hastings ~ staged [alexander-hastings-1865] (other form of forename): not added
- 1933-34 stoke: Bob McGrory ~ several staged ['bob-mcgrory-1891', 'bob-mcgrory-stoke-1891', 'bob-mcgrory-stoke-1865']: not added
- 1933-34 tottenham-hotspur: Wally Alsford ~ staged [walter-alsford-1911] (other form of forename): not added
- 1933-34 liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865']: not added
- 1933-34 blackburn-rovers: Jackie Milne ~ staged [john-milne-1911] (other form of forename): not added
- 1933-34 portsmouth: Alex Mackie ~ staged [alec-mackie-1903] (other form of forename): not added
- 1933-34 wrexham: Alf Jones ~ staged [alfred-jones-1900] (other form of forename): not added
- 1933-34 accrington-stanley: Bill Watson ~ staged [billy-watson-1890] (other form of forename): not added

## Next
- R-599b: Newport County, Aldershot, Clapton Orient, Coventry, Reading, Exeter, Millwall: Wikipedia season pages or club sites (not worked here).

## Fold (R-599, 2026-12-04)
- `incoming/R-599/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 721 new, 0 identical, 32 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 85 new, 0 identical, 0 differing, 2 squads unioned
- `seasons/1933-34/squads.json`: 85 new, 0 identical, 0 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alec-reid-preston-north-end-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-dexter-nottingham-forest-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-hasson-oldham-athletic-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-mcnaughton-1905` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-moralee-afc-bournemouth-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-eden-darlington-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-mckinlay-nottingham-forest-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-porter-oldham-athletic-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-bauld-1902` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-farrell-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `daniel-cassidy-darlington-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dave-walker-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-byrne-1905` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eugene-ocallaghan-tottenham-hotspur-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gavin-nisbet-preston-north-end-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-anderson-1904` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-henderson-barnsley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-rounce-queens-park-rangers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hal-tate-doncaster-rovers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-marsden-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-hayward-afc-bournemouth-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-russell-1904` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jackie-horton-charlton-athletic-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jim-hammond-fulham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johnny-price-fulham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ken-gunn-swansea-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `len-hargreaves-doncaster-rovers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `les-vernon-bury-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `matt-gray-oldham-athletic-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `peter-mcsevich-afc-bournemouth-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-graham-nottingham-forest-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-lake-coventry-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
