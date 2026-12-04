# R-597: PACK E squads 1928-29 and 1929-30

Branch ws/R-R-597, 2026-12-04. Method of R-580/R-582 (RESEARCH_R_580.md, RESEARCH_R_582.md). Participants from staged `seasons/<s>/season.json` (88 League clubs each season). Fetch tool only.

## Sources
- lfchistory.net Liverpool league games 3760-3782 (25 Aug to 29 Dec 1928: Liverpool XI and the opposition of 20 First Division clubs; Cardiff City not reached) and 3802-3840 (31 Aug 1929 to 18 Apr 1930; ids anchored on printed dates; 3841-3843 not read). Where the page labels were swapped (3812) the page headings "Starting Lineup / Opposition Lineup" were quoted to confirm the side.
- bounder.friardale.co.uk Results/1928.htm (matches 820-865) and Results/1929.htm (866-908): Chelsea in Division Two both seasons plus Division Two opponents (and Everton, Arsenal in the FA Cup). The page prints "Bradford" for Park Avenue and "Bradford City" for City in 1929-30; 1928-29 "Bradford" is read as Park Avenue (City were in the Third North).
- wrexhamafcarchive.co.uk matchdetails.php ids 5614-5655 (1928-29 League and one FA Cup tie) and 5660-5703 (1929-30): Wrexham and the Third Division North opponents (every Third North club of both seasons except Wrexham-less ones: Ashington 1928-29 only; Southport, Lincoln, Port Vale, York, Bradford City in 1929-30).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full p:P54/ps:P54 statements with P580 and P582 both present (1928-29 needs start year <= 1928 and end year >= 1929; 1929-30 start <= 1929, end >= 1930; never extended), birth P569, for Third Division South clubs (Brentford, Brighton, Bristol Rovers, Torquay, Northampton, Exeter, Luton, Charlton, Coventry, Crystal Palace, Fulham, Watford, Swindon, Plymouth, Norwich, QPR, Southend, Newport, Merthyr, Gillingham/New Brompton, Walsall, Leyton Orient/Clapton Orient, Bournemouth). A man with two Wikidata births (Ronnie Dix, Tom Devlin, Harry Isherwood) and implausible births (William Bagley 1953) is left out; names with a second given name or a comma (Harold George Howe, Thomas Francis Pritchard, Dickie Baugh, Jr) are left out; Hubert/Herbert Butler (two Wikidata items, same birth) left out as two different first names.
- Wikipedia "List of <club> players" spans (single printed span a-b covering the season, first 100000 characters of each page only): Norwich City, AFC Bournemouth, Brighton and Hove Albion, Coventry City, Fulham, Queens Park Rangers.
- Dead or not used: none hit in this batch.

## Rules applied
As R-580/R-582: nickname forenames (Jock, Dixie, Dai, Sandy, Tim, Spud, Wattie, Lacky, Tug, Skilly, Tober, Os, Dally, Dougie, Dossie, Sonny, Tiny, Paddy...), initials and single words left out; a staged man reused only when exactly one staged man of that exact name is in that club's squads (any season) and a real staged birth fits 15-45; several staged men of one name, or a staged man with a related forename (Tom/Thomas, Jack/John...) at the club: listed, not added; otherwise a club-suffixed `first-last-club-1865` id (Wikidata births: `first-last-birthyear`). Liverpool men from lfchistory only, Chelsea men from friardale only, Wrexham-page men from wrexhamafcarchive only; opposition men from the page of their own club. Eric Brook (Manchester City) is printed as "Eric Fred Brook" on lfchistory: left out. Carlisle United and other participants of the FA Cup only were skipped unless a League participant.

## Counts
1084 new men in people.json. Men per club-season before>after (staged squad + this batch):

### 1928-29
merthyr-town 0>4, newport-county 0>5, charlton-athletic 0>6, exeter-city 0>6, northampton-town 0>6, southend-united 0>6, swindon-town 0>6, walsall 0>6, coventry-city 0>7, luton-town 0>8, new-brompton 0>8, blackburn-rovers 0>9, bristol-rovers 0>9, norwich-city 0>9, ardwick 0>10, aston-villa 0>10, bradford-city 0>10, crewe-alexandra 0>10, leicester-fosse 0>10, newton-heath 0>10, preston-north-end 0>10, royal-arsenal 0>10, stoke 0>10, sunderland 0>10, torquay-united 0>10, watford 0>10, west-ham-united 0>10, derby-county 0>11, leeds-united 0>11, middlesbrough 0>11, newcastle-united 0>11, notts-county 0>11, sheffield-united 0>11, sheffield-wednesday 0>11, swansea-town 0>11, afc-bournemouth 0>12, everton 0>12, grimsby-town 0>12, halifax-town 0>12, new-brighton 0>12, southampton 0>12, tranmere-rovers 0>12, bolton-wanderers 11>13, brighton-and-hove-albion 0>13, burnley 0>13, crystal-palace 0>13, doncaster-rovers 0>13, hull-city 0>13, millwall-athletic 0>13, queens-park-rangers 0>13, south-shields 0>13, tottenham-hotspur 0>13, accrington-stanley 0>14, barnsley 0>14, barrow 0>14, burslem-port-vale 0>14, carlisle-united 0>14, chesterfield-fc 0>14, reading 0>14, bradford-park-avenue 0>15, bristol-city 0>15, darlington 0>15, fulham 0>15, hartlepools-united 0>15, lincoln-city 0>15, rochdale 0>15, stockport-county 0>15, wolverhampton-wanderers 0>15, ashington 0>16, bury 0>16, nottingham-forest 0>16, oldham-athletic 0>16, portsmouth 11>16, rotherham-united 0>16, small-heath 0>16, wigan-borough 0>16, blackpool 0>17, southport-central 0>17, wrexham 0>17, nelson 0>18, clapton-orient 0>19, plymouth-argyle 0>19, west-bromwich-albion 0>19, liverpool 0>20, brentford 0>23, chelsea 0>24, huddersfield-town 26>27, cardiff-city 30>30

Still short (under 11): merthyr-town 4, newport-county 5, charlton-athletic 6, exeter-city 6, northampton-town 6, southend-united 6, swindon-town 6, walsall 6, coventry-city 7, luton-town 8, new-brompton 8, blackburn-rovers 9, bristol-rovers 9, norwich-city 9, ardwick 10, aston-villa 10, bradford-city 10, crewe-alexandra 10, leicester-fosse 10, newton-heath 10, preston-north-end 10, royal-arsenal 10, stoke 10, sunderland 10, torquay-united 10, watford 10, west-ham-united 10

### 1929-30
merthyr-town 0>2, newport-county 0>4, exeter-city 0>5, norwich-city 0>5, northampton-town 0>6, swindon-town 0>6, bristol-rovers 0>7, southend-united 0>7, torquay-united 0>7, walsall 0>7, afc-bournemouth 0>8, luton-town 0>8, blackburn-rovers 0>9, coventry-city 0>9, new-brompton 0>9, portsmouth 0>9, queens-park-rangers 0>9, watford 0>9, crewe-alexandra 0>10, southport-central 0>10, sunderland 0>10, ardwick 0>11, crystal-palace 0>11, nelson 0>11, newcastle-united 0>11, rotherham-united 0>11, sheffield-united 0>11, west-ham-united 0>11, bristol-city 0>12, grimsby-town 0>12, oldham-athletic 0>12, stockport-county 0>12, wolverhampton-wanderers 0>12, blackpool 0>13, burnley 0>13, clapton-orient 0>13, doncaster-rovers 0>13, southampton 0>13, west-bromwich-albion 0>13, wigan-borough 0>13, york-city 0>13, accrington-stanley 0>14, bolton-wanderers 0>14, bradford-city 0>14, bradford-park-avenue 0>14, bury 0>14, darlington 0>14, derby-county 0>14, everton 0>14, halifax-town 0>14, leicester-fosse 0>14, lincoln-city 0>14, millwall-athletic 0>14, new-brighton 0>14, preston-north-end 0>14, reading 0>14, aston-villa 0>15, barnsley 0>15, brighton-and-hove-albion 0>15, burslem-port-vale 0>15, carlisle-united 0>15, charlton-athletic 0>15, chesterfield-fc 0>15, hartlepools-united 0>15, hull-city 0>15, middlesbrough 0>15, newton-heath 0>15, notts-county 0>15, rochdale 0>15, sheffield-wednesday 0>15, small-heath 0>15, south-shields 0>15, swansea-town 0>15, tottenham-hotspur 0>15, barrow 0>16, fulham 0>16, leeds-united 0>16, stoke 0>16, tranmere-rovers 0>16, nottingham-forest 0>18, plymouth-argyle 0>19, brentford 0>22, liverpool 0>22, chelsea 0>23, royal-arsenal 24>24, wrexham 0>24, huddersfield-town 27>27, cardiff-city 29>32

Still short (under 11): merthyr-town 2, newport-county 4, exeter-city 5, norwich-city 5, northampton-town 6, swindon-town 6, bristol-rovers 7, southend-united 7, torquay-united 7, walsall 7, afc-bournemouth 8, luton-town 8, blackburn-rovers 9, coventry-city 9, new-brompton 9, portsmouth 9, queens-park-rangers 9, watford 9, crewe-alexandra 10, southport-central 10, sunderland 10

## Gaps
- Third Division South clubs (22 each season) have no free line-up page; Wikidata P54 needs both a start and end year and the Wikipedia list pages were read only to 100000 characters, so Merthyr Town, Newport County, Exeter, Northampton, Swindon, Southend, Torquay, Walsall, Luton stay below 11 in 1928-29 or 1929-30.
- Liverpool 1928-29 pages 3783-3801 and 1929-30 3841-3843 not read (Cardiff City 1928-29 has only the staged squad of 30; Huddersfield staged 26).
- Wrexham ids after 5655/5703 (Welsh Cup, friendlies) and 5656-5659 not read.

## Listed, not merged
- 1928-29 ashington: Jimmy Price ~ staged ['james-price-1896'] at this club (short/long form): not added
- 1928-29 aston-villa: Thomas Smart ~ staged ['tommy-smart-1865'] at this club (short/long form): not added
- 1928-29 barrow: 'Sandy Patton' left out (nickname/initial)
- 1928-29 brighton-and-hove-albion: Jimmy Hopkins ~ staged ['james-hopkins-1901'] at this club (short/long form): not added
- 1928-29 bristol-city: Ernest Glenn ~ staged ['ernie-glenn-1902'] at this club (short/long form): not added
- 1928-29 bristol-city: John Paul ~ staged ['johnny-paul-1904'] at this club (short/long form): not added
- 1928-29 bury: Tom Bradshaw ~ several staged ['tom-bradshaw-1904', 'tom-bradshaw-bury-1904', 'tom-bradshaw-bury-1865'] at this club: not added
- 1928-29 bury: Norman Bullock ~ several staged ['norman-bullock-1900', 'norman-bullock-bury-1900'] at this club: not added
- 1928-29 clapton-orient: Jack Galbraith ~ several staged ['jack-galbraith-1898', 'jack-galbraith-clapton-orient-1898', 'jack-galbraith-clapton-orient-1865'] at this club: not added
- 1928-29 clapton-orient: Jack Galbraith ~ several staged ['jack-galbraith-1898', 'jack-galbraith-clapton-orient-1898', 'jack-galbraith-clapton-orient-1865'] at this club: not added
- 1928-29 crewe-alexandra: Jack Jones ~ staged ['john-jones-crewe-alexandra-1865'] at this club (short/long form): not added
- 1928-29 fulham: Albert Barrett ~ staged ['bert-barrett-fulham-1865'] at this club (short/long form): not added
- 1928-29 halifax-town: Ernie Dixon ~ several staged ['ernie-dixon-1901', 'ernie-dixon-halifax-town-1901'] at this club: not added
- 1928-29 huddersfield-town: Tommy Wilson ~ staged ['tom-wilson-1865-2'] at this club (short/long form): not added
- 1928-29 leicester-fosse: Johnny Duncan ~ several staged ['johnny-duncan-1896', 'johnny-duncan-leicester-fosse-1896', 'johnny-duncan-leicester-fosse-1865'] at this club: not added
- 1928-29 liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865'] at this club: not added
- 1928-29 liverpool: Bob Clark ~ staged ['bobby-clark-2005'] at this club (short/long form): not added
- 1928-29 millwall-athletic: Dick Hill ~ staged ['richard-hill-1893', 'richard-hill-millwall-athletic-1893'] at this club (short/long form): not added
- 1928-29 millwall-athletic: Billy Bryant ~ staged ['william-bryant-1899'] at this club (short/long form): not added
- 1928-29 millwall-athletic: Len Graham ~ staged ['leonard-graham-1901'] at this club (short/long form): not added
- 1928-29 millwall-athletic: Jack Fort ~ several staged ['jack-fort-1888', 'jack-fort-millwall-athletic-1888'] at this club: not added
- 1928-29 newton-heath: John Silcock ~ staged ['jack-silcock-newton-heath-1865', 'jack-silcock-1898', 'jack-silcock-1865'] at this club (short/long form): not added
- 1928-29 oldham-athletic: Harry Grundy ~ several staged ['harry-grundy-1865', 'harry-grundy-oldham-athletic-1865'] at this club: not added
- 1928-29 portsmouth: Alex Mackie ~ staged ['alec-mackie-1903'] at this club (short/long form): not added
- 1928-29 portsmouth: Tommy Bell ~ staged ['thomas-bell-1865'] at this club (short/long form): not added
- 1928-29 preston-north-end: 'Jock Ewart' left out (nickname/initial)
- 1928-29 preston-north-end: Tommy Hamilton ~ staged ['tom-hamilton-1865'] at this club (short/long form): not added
- 1928-29 preston-north-end: 'Sandy Hair' left out (nickname/initial)
- 1928-29 royal-arsenal: Len Thompson ~ staged ['leonard-thompson-1901'] at this club (short/long form): not added
- 1928-29 sheffield-united: Thomas Boyle ~ staged ['tommy-boyle-1901'] at this club (short/long form): not added
- 1928-29 southampton: Mike Keeping ~ staged ['michael-keeping-1902'] at this club (short/long form): not added
- 1928-29 southampton: Albert Shelley ~ staged ['bert-shelley-1899'] at this club (short/long form): not added
- 1928-29 stoke: Bob McGrory ~ several staged ['bob-mcgrory-1891', 'bob-mcgrory-stoke-1891', 'bob-mcgrory-stoke-1865'] at this club: not added
- 1928-29 stoke: Harry Davies ~ several staged ['harry-davies-1904', 'harry-davies-stoke-1904', 'harry-davies-stoke-1865'] at this club: not added
- 1928-29 sunderland: Ernie England ~ several staged ['ernie-england-1865', 'ernie-england-sunderland-1865'] at this club: not added
- 1928-29 swansea-town: Harry Deacon ~ several staged ['harry-deacon-1900', 'harry-deacon-sheffield-wednesday-1900'] at this club: not added
- 1928-29 west-ham-united: Jimmy Collins ~ staged ['james-collins-1983'] at this club (short/long form): not added
- 1928-29 wolverhampton-wanderers: Albert Kay ~ several staged ['albert-kay-1895', 'albert-kay-wolverhampton-wanderers-1895'] at this club: not added
- 1928-29 wrexham: Alf Jones ~ staged ['alfred-jones-1900'] at this club (short/long form): not added
- 1929-30 aston-villa: Thomas Smart ~ staged ['tommy-smart-1865'] at this club (short/long form): not added
- 1929-30 barrow: 'Sandy Patton' left out (nickname/initial)
- 1929-30 blackburn-rovers: Jack Hutton ~ staged ['jock-hutton-1898'] at this club (short/long form): not added
- 1929-30 bristol-city: Ernest Glenn ~ staged ['ernie-glenn-1902'] at this club (short/long form): not added
- 1929-30 bury: Norman Bullock ~ several staged ['norman-bullock-1900', 'norman-bullock-bury-1900'] at this club: not added
- 1929-30 cardiff-city: Jack Jennings ~ staged ['john-jennings-1865'] at this club (short/long form): not added
- 1929-30 cardiff-city: Les Jones ~ staged ['leslie-jones-1911'] at this club (short/long form): not added
- 1929-30 charlton-athletic: 'Dai Astley' left out (nickname/initial)
- 1929-30 clapton-orient: Jack Galbraith ~ several staged ['jack-galbraith-1898', 'jack-galbraith-clapton-orient-1898', 'jack-galbraith-clapton-orient-1865'] at this club: not added
- 1929-30 crewe-alexandra: Jack Jones ~ staged ['john-jones-crewe-alexandra-1865'] at this club (short/long form): not added
- 1929-30 fulham: Albert Barrett ~ staged ['bert-barrett-fulham-1865'] at this club (short/long form): not added
- 1929-30 huddersfield-town: Tommy Wilson ~ staged ['tom-wilson-1865-2'] at this club (short/long form): not added
- 1929-30 leicester-fosse: Johnny Duncan ~ several staged ['johnny-duncan-1896', 'johnny-duncan-leicester-fosse-1896', 'johnny-duncan-leicester-fosse-1865'] at this club: not added
- 1929-30 liverpool: Bob Clark ~ staged ['bobby-clark-2005'] at this club (short/long form): not added
- 1929-30 liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865'] at this club: not added
- 1929-30 middlesbrough: Reginald Freeman ~ staged ['reg-freeman-middlesbrough-1865'] at this club (short/long form): not added
- 1929-30 millwall-athletic: Dick Hill ~ staged ['richard-hill-1893', 'richard-hill-millwall-athletic-1893'] at this club (short/long form): not added
- 1929-30 millwall-athletic: Billy Bryant ~ staged ['william-bryant-1899'] at this club (short/long form): not added
- 1929-30 millwall-athletic: Len Graham ~ staged ['leonard-graham-1901'] at this club (short/long form): not added
- 1929-30 new-brighton: Kenny Campbell ~ staged ['ken-campbell-new-brighton-1892'] at this club (short/long form): not added
- 1929-30 newton-heath: John Silcock ~ staged ['jack-silcock-newton-heath-1865', 'jack-silcock-1898', 'jack-silcock-1865'] at this club (short/long form): not added
- 1929-30 newton-heath: Clarrie Hilditch ~ several staged ['clarrie-hilditch-1865', 'clarrie-hilditch-newton-heath-1865'] at this club: not added
- 1929-30 portsmouth: John Gilfillan ~ staged ['jock-gilfillan-1898'] at this club (short/long form): not added
- 1929-30 portsmouth: Tommy Bell ~ staged ['thomas-bell-1865'] at this club (short/long form): not added
- 1929-30 portsmouth: Alex Mackie ~ staged ['alec-mackie-1903'] at this club (short/long form): not added
- 1929-30 portsmouth: Bill Smith ~ staged ['billy-smith-1865-3'] at this club (short/long form): not added
- 1929-30 royal-arsenal: Alfred Haynes ~ staged ['alf-haynes-1907'] at this club (short/long form): not added
- 1929-30 royal-arsenal: Len Thompson ~ staged ['leonard-thompson-1901'] at this club (short/long form): not added
- 1929-30 royal-arsenal: Alec James ~ staged ['alex-james-1901'] at this club (short/long form): not added
- 1929-30 southampton: Mike Keeping ~ staged ['michael-keeping-1902'] at this club (short/long form): not added
- 1929-30 stoke: Bob McGrory ~ several staged ['bob-mcgrory-1891', 'bob-mcgrory-stoke-1891', 'bob-mcgrory-stoke-1865'] at this club: not added
- 1929-30 sunderland: Bob Robinson ~ staged ['robbie-robinson-sunderland-1865'] at this club (short/long form): not added
- 1929-30 swansea-town: Harry Deacon ~ several staged ['harry-deacon-1900', 'harry-deacon-sheffield-wednesday-1900'] at this club: not added
- 1929-30 west-bromwich-albion: Billy Richardson ~ staged ['bill-richardson-1908'] at this club (short/long form): not added
- 1929-30 west-ham-united: Jimmy Collins ~ staged ['james-collins-1983'] at this club (short/long form): not added
- 1929-30 wolverhampton-wanderers: Albert Kay ~ several staged ['albert-kay-1895', 'albert-kay-wolverhampton-wanderers-1895'] at this club: not added
- 1929-30 wrexham: Alf Jones ~ staged ['alfred-jones-1900'] at this club (short/long form): not added

## Next
- Wikipedia list pages from offset 100000 (Coventry, Fulham, QPR, Norwich, Bournemouth, Brighton) and lists for Swindon, Southend, Torquay, Northampton, Exeter, Walsall, Luton, Charlton.
- CirrusSearch infobox regex (years = a-b, clubs = [[Club) for Merthyr, Newport, Exeter, Northampton.
- Liverpool lfchistory 3783-3801 for the second-half 1928-29 First Division XIs and Cardiff.