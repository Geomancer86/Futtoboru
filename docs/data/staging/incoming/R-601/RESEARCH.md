# R-601: PACK E squads 1936-37 and 1937-38

Branch ws/R-R-601, 2026-12-04. Method of R-597/R-598 (RESEARCH_R_597.md, RESEARCH_R_598.md). Participants from staged `seasons/<s>/season.json`. Fetch tool only (read through its summaries: second-hand, `confidence` unverified/placeholder).

## Sources
- bounder.friardale.co.uk Results/1936.htm and Results/1937.htm (Chelsea, First Division both seasons): Chelsea and all 21 First Division opponent XIs (Birmingham = small-heath, Arsenal = royal-arsenal, Manchester City = ardwick, Manchester United = newton-heath, Leicester City 1937-38).
- wrexhamafcarchive.co.uk matchdetails ids 6053-6071 (1936-37, Mar-Apr 1937 plus 6053-6059) and 6087-6119 (1937-38, Nov 1937 to May 1938; ids 6093, 6098 postponed): Wrexham and the Third North opponents on those dates; Gateshead is staged as `south-shields`. Not reached: ids 6020-6052 (1936-37 Aug-Jan) and 6073-6086, so Rotherham, Stockport, Barnsley-type Third North gaps remain.
- Wikidata SPARQL (query.wikidata.org, fetch tool, raw CSV rows copied; English club labels via `wdt:P31 wd:Q476028`): full `p:P54/ps:P54` statements with P580 and P582, `wdt:P569` birth; span a-b counts for 1936-37 when a <= 1936 and b >= 1937, for 1937-38 when a <= 1937 and b >= 1938 (never extended); age 15-45 at the season start. Clubs queried: the Second Division, Third South and Third North clubs except Cardiff, Chester, New Brighton, Aldershot (no rows) and Newcastle (not queried). No Wikipedia-article filter was applied (earlier lanes required one): treat as unverified. Output of two large batches was cut by the fetch tool (Southampton/Spurs/Villa group, cut at 100000 characters): those clubs may have more rows than read.
- Not used: lfchistory.net (friardale gives the First Division XIs), mufcinfo.com (Wikidata gave Manchester United 1936-39), Wikipedia 'List of <club> players'. No dead site was hit.

## Rules applied
As R-598: nickname forenames (Jock, Dai, Paddy, Tam, Bud, Chick, Boy, Taffy, Sep, Pongo, Geordie...) and initials left out; a man placed by a printed full name with the club and season, or a Wikidata span covering the season; a staged man reused only when exactly one staged man of that exact name is in that club's squads (any season) and his birth is the placeholder or fits 15-45; several staged namesakes, or another form of the forename at that club (Bill/William, Jack/John...): listed, not added. New placeholders `first-last-club-1865`, Wikidata men `first-last-birthyear`. Men with two Wikidata births, implausible births (2000, 1938, 1953) or a Wikidata row with s=e (not covering a full season) are left out. A page man whose exact name is a Wikidata man at that club takes the Wikidata identity.

## Counts
885 new men in people.json. Men per club-season before>after (staged squad + this batch), shortest first:

### 1936-37
newcastle-united 0>0, chester 0>0, new-brighton 0>0, afc-bournemouth 0>0, clapton-orient 0>0, aldershot 0>0, dartford 0>0, spennymoor-united 0>0, rotherham-united 0>2, walsall 0>2, brighton-and-hove-albion 0>3, newport-county 0>3, swansea-town 0>4, reading 0>4, bradford-park-avenue 0>5, rochdale 0>5, nottingham-forest 0>6, new-brompton 0>6, swindon-town 0>6, west-ham-united 0>7, stockport-county 0>7, millwall-athletic 0>7, exeter-city 0>7, leicester-fosse 0>8, crystal-palace 0>8, torquay-united 0>8, coventry-city 0>9, norwich-city 0>9, notts-county 0>9, northampton-town 0>9, queens-park-rangers 0>9, grimsby-town 0>10, bury 0>10, blackburn-rovers 0>10, barnsley 0>10, doncaster-rovers 0>10, luton-town 0>10, watford 0>10, plymouth-argyle 0>11, hartlepools-united 0>11, halifax-town 0>11, accrington-stanley 0>11, barrow 0>11, darlington 0>11, southend-united 0>11, ardwick 0>12, brentford 0>12, middlesbrough 0>12, sunderland 11>12, everton 0>12, sheffield-united 0>12, fulham 0>12, chesterfield-fc 0>12, oldham-athletic 0>12, crewe-alexandra 0>12, bristol-city 0>12, stoke 0>13, aston-villa 0>13, hull-city 0>13, carlisle-united 0>13, bristol-rovers 0>13, charlton-athletic 0>14, derby-county 0>14, portsmouth 0>14, preston-north-end 11>14, west-bromwich-albion 0>14, lincoln-city 0>14, southport-central 0>14, tranmere-rovers 0>14, wolverhampton-wanderers 0>15, huddersfield-town 0>15, leeds-united 0>15, bolton-wanderers 0>15, mansfield-town 0>15, york-city 0>15, small-heath 0>16, south-shields 0>16, liverpool 0>18, royal-arsenal 11>19, bradford-city 0>19, wrexham 0>19, blackpool 0>20, tottenham-hotspur 0>21, sheffield-wednesday 0>22, chelsea 0>23, burnley 0>23, burslem-port-vale 0>23, newton-heath 0>24, southampton 0>25, cardiff-city 26>26

  still short 1936-37 newcastle-united 0, chester 0, new-brighton 0, afc-bournemouth 0, clapton-orient 0, aldershot 0, dartford 0, spennymoor-united 0, rotherham-united 2, walsall 2, brighton-and-hove-albion 3, newport-county 3, swansea-town 4, reading 4, bradford-park-avenue 5, rochdale 5, nottingham-forest 6, new-brompton 6, swindon-town 6, west-ham-united 7, stockport-county 7, millwall-athletic 7, exeter-city 7, leicester-fosse 8, crystal-palace 8, torquay-united 8, coventry-city 9, norwich-city 9, notts-county 9, northampton-town 9, queens-park-rangers 9, grimsby-town 10, bury 10, blackburn-rovers 10, barnsley 10, doncaster-rovers 10, luton-town 10, watford 10

### 1937-38
newcastle-united 0>0, afc-bournemouth 0>0, aldershot 0>0, clapton-orient 0>0, scarborough 0>0, yeovil-town 0>0, bradford-park-avenue 0>3, brighton-and-hove-albion 0>3, nottingham-forest 0>4, walsall 0>4, new-brompton 0>4, newport-county 0>5, exeter-city 0>5, swansea-town 0>6, stockport-county 0>6, torquay-united 0>6, coventry-city 0>7, west-ham-united 0>7, reading 0>7, mansfield-town 0>7, bury 0>8, luton-town 0>8, queens-park-rangers 0>8, northampton-town 0>8, notts-county 0>8, barnsley 0>9, leeds-united 0>10, sheffield-united 0>10, chesterfield-fc 0>10, crewe-alexandra 0>10, rochdale 0>10, swindon-town 0>10, norwich-city 0>11, blackburn-rovers 0>11, south-shields 0>11, new-brighton 0>11, millwall-athletic 0>11, watford 0>11, southend-united 0>11, bristol-rovers 0>11, wolverhampton-wanderers 0>12, stoke 0>12, west-bromwich-albion 0>12, aston-villa 0>12, fulham 0>12, chester 0>12, crystal-palace 0>12, brentford 0>13, derby-county 0>13, everton 0>13, leicester-fosse 0>13, portsmouth 0>13, grimsby-town 0>13, plymouth-argyle 0>13, doncaster-rovers 0>13, hull-city 0>13, oldham-athletic 0>13, rotherham-united 0>13, barrow 0>13, sunderland 11>14, small-heath 0>14, southport-central 0>14, hartlepools-united 0>14, accrington-stanley 0>14, bristol-city 0>14, middlesbrough 0>15, sheffield-wednesday 0>15, tranmere-rovers 0>15, carlisle-united 0>15, preston-north-end 11>16, bolton-wanderers 0>16, ardwick 11>16, royal-arsenal 0>17, charlton-athletic 0>17, liverpool 0>17, lincoln-city 0>17, york-city 0>17, halifax-town 0>17, huddersfield-town 11>18, tottenham-hotspur 0>18, darlington 0>18, wrexham 0>19, cardiff-city 19>19, blackpool 0>21, newton-heath 0>21, burslem-port-vale 0>23, burnley 0>24, chelsea 0>26, bradford-city 0>26, southampton 0>30

  still short 1937-38 newcastle-united 0, afc-bournemouth 0, aldershot 0, clapton-orient 0, scarborough 0, yeovil-town 0, bradford-park-avenue 3, brighton-and-hove-albion 3, nottingham-forest 4, walsall 4, new-brompton 4, newport-county 5, exeter-city 5, swansea-town 6, stockport-county 6, torquay-united 6, coventry-city 7, west-ham-united 7, reading 7, mansfield-town 7, bury 8, luton-town 8, queens-park-rangers 8, northampton-town 8, notts-county 8, barnsley 9, leeds-united 10, sheffield-united 10, chesterfield-fc 10, crewe-alexandra 10, rochdale 10, swindon-town 10


## Gaps
- Newcastle United, AFC Bournemouth, Clapton Orient (Leyton), Aldershot: no source reached (Wikidata labels returned no rows or not queried). Chester and New Brighton 1936-37 not reached on the Wrexham pages.
- Wrexham archive ids 6020-6052 and 6073-6086 not read; Wikipedia season/club pages not read.

## Listed, not merged
- tottenham-hotspur: Taffy Spelman (Wikidata) left out (nickname/initial/form)
- nottingham-forest: Boy Martin (Wikidata) left out (nickname/initial/form)
- mansfield-town: Chick Reed (Wikidata) left out (nickname/initial/form)
- 1936-37 ardwick: Billy Dale ~ staged/new ['bill-dale-1905'] (other form of forename): not added
- 1936-37 ardwick: Alex Herd ~ staged/new ['alec-herd-1911'] (other form of forename): not added
- 1936-37 aston-villa: Eric Houghton ~ several staged ['eric-houghton-1910', 'eric-houghton-aston-villa-1865']: not added
- 1936-37 barnsley: Ernie Hine ~ several staged ['ernie-hine-1901', 'ernie-hine-barnsley-1865', 'ernie-hine-barnsley-1901']: not added
- 1936-37 blackpool: Jimmy Hampson ~ several staged ['jimmy-hampson-1906', 'jimmy-hampson-blackpool-1865']: not added
- 1936-37 bradford-city: William Wilson ~ staged/new ['willie-wilson-1865-2'] (other form of forename): not added
- 1936-37 bradford-city: Charlie Moore ~ several staged ['charlie-moore-1905', 'charlie-moore-bradford-city-1865']: not added
- 1936-37 brentford: 'Dai Hopkins' left out (nickname/initial/form)
- 1936-37 bristol-city: Ernie Brinton ~ several staged ['ernie-brinton-1908', 'ernie-brinton-bristol-city-1865']: not added
- 1936-37 bristol-city: Jimmy Baker ~ staged/new ['jim-baker-barrow-1865'] (other form of forename): not added
- 1936-37 chelsea: George Mills ~ several staged ['george-mills-1908', 'george-mills-chelsea-1865']: not added
- 1936-37 darlington: Daniel Cassidy ~ several staged ['daniel-cassidy-1907', 'daniel-cassidy-darlington-1865']: not added
- 1936-37 derby-county: Jack Barker ~ several staged ['jack-barker-1906', 'jack-barker-derby-county-1865']: not added
- 1936-37 derby-county: Sammy Crooks ~ several staged ['sammy-crooks-1908', 'sammy-crooks-derby-county-1865']: not added
- 1936-37 doncaster-rovers: Bobby Smith ~ several staged ['bobby-smith-1907', 'bobby-smith-doncaster-rovers-1865']: not added
- 1936-37 everton: Jack Jones ~ staged/new ['john-jones-1916'] (other form of forename): not added
- 1936-37 grimsby-town: Jackie Bestall ~ several staged ['jackie-bestall-1900', 'jackie-bestall-grimsby-town-1865']: not added
- 1936-37 hartlepools-united: Jack Scott ~ staged/new ['john-scott-crewe-alexandra-1865'] (other form of forename): not added
- 1936-37 hartlepools-united: Alec Robertson ~ staged/new ['alf-robertson-accrington-stanley-1865'] (other form of forename): not added
- 1936-37 huddersfield-town: Jimmy Richardson ~ staged/new ['james-richardson-1865'] (other form of forename): not added
- 1936-37 leeds-united: Jack Milburn ~ several staged ['jack-milburn-1908', 'jack-milburn-leeds-united-1865']: not added
- 1936-37 leeds-united: Harry Duggan ~ several staged ['harry-duggan-1903', 'harry-duggan-leeds-united-1865']: not added
- 1936-37 leeds-united: Billy Furness ~ several staged ['billy-furness-1909', 'billy-furness-leeds-united-1865']: not added
- 1936-37 leicester-fosse: George Ritchie ~ several staged ['george-ritchie-1904', 'george-ritchie-leicester-fosse-1865']: not added
- 1936-37 lincoln-city: Bill White ~ staged/new ['willie-white-lincoln-city-1865'] (other form of forename): not added
- 1936-37 middlesbrough: Bob Ferguson ~ staged/new ['robert-ferguson-middlesbrough-1865'] (other form of forename): not added
- 1936-37 middlesbrough: Bob Baxter ~ staged/new ['bobby-baxter-1911'] (other form of forename): not added
- 1936-37 middlesbrough: George Camsell ~ several staged ['george-camsell-1902', 'george-camsell-middlesbrough-1865']: not added
- 1936-37 millwall-athletic: Jimmy Forsyth ~ several staged ['jimmy-forsyth-1904', 'jimmy-forsyth-millwall-athletic-1865']: not added
- 1936-37 newton-heath: Jimmy Brown ~ staged/new ['james-brown-1865-2'] (other form of forename): not added
- 1936-37 newton-heath: Bill Bryant ~ staged/new ['william-bryant-1874'] (other form of forename): not added
- 1936-37 nottingham-forest: Jimmy Barrington ~ several staged ['jimmy-barrington-1901', 'jimmy-barrington-nottingham-forest-1865']: not added
- 1936-37 nottingham-forest: Harry Smith ~ several staged ['harry-smith-1908', 'harry-smith-nottingham-forest-1865']: not added
- 1936-37 nottingham-forest: Alexander Wood ~ staged/new ['alf-wood-1915'] (other form of forename): not added
- 1936-37 notts-county: Percy Mills ~ several staged ['percy-mills-1909', 'percy-mills-notts-county-1865']: not added
- 1936-37 preston-north-end: Joe Beresford ~ staged/new ['joseph-beresford-1906'] (other form of forename): not added
- 1936-37 stoke: Harry Davies ~ several staged ['harry-davies-1904', 'harry-davies-stoke-1865', 'harry-davies-stoke-1904']: not added
- 1936-37 sunderland: Charlie Thomson ~ several staged ['charlie-thomson-1865', 'charlie-thomson-1865-2']: not added
- 1936-37 sunderland: Alex Hastings ~ staged/new ['alexander-hastings-1865'] (other form of forename): not added
- 1936-37 tranmere-rovers: John Griffiths ~ staged/new ['jack-griffiths-1909'] (other form of forename): not added
- 1936-37 west-bromwich-albion: Billy Richardson ~ staged/new ['bill-richardson-1908'] (other form of forename): not added
- 1936-37 wolverhampton-wanderers: Billy Morris ~ staged/new ['bill-morris-1913'] (other form of forename): not added
- 1936-37 wrexham: John Smith ~ staged/new ['jack-smith-wrexham-1865'] (other form of forename): not added
- 1937-38 accrington-stanley: Harry O'Grady ~ staged/new ['henry-ogrady-1907'] (other form of forename): not added
- 1937-38 ardwick: Billy Dale ~ staged/new ['bill-dale-1905'] (other form of forename): not added
- 1937-38 ardwick: Alex Herd ~ staged/new ['alec-herd-1911'] (other form of forename): not added
- 1937-38 aston-villa: Eric Houghton ~ several staged ['eric-houghton-1910', 'eric-houghton-aston-villa-1865']: not added
- 1937-38 barnsley: John Lang staged john-lang-1865 born 1881-08-16 out of 15-45: not added
- 1937-38 barnsley: Ernie Hine ~ several staged ['ernie-hine-1901', 'ernie-hine-barnsley-1865', 'ernie-hine-barnsley-1901']: not added
- 1937-38 blackpool: Jimmy Hampson ~ several staged ['jimmy-hampson-1906', 'jimmy-hampson-blackpool-1865']: not added
- 1937-38 bradford-city: William Wilson ~ staged/new ['willie-wilson-1865-2'] (other form of forename): not added
- 1937-38 bradford-city: Charlie Moore ~ several staged ['charlie-moore-1905', 'charlie-moore-bradford-city-1865']: not added
- 1937-38 brentford: 'Dai Hopkins' left out (nickname/initial/form)
- 1937-38 burnley: William Smith ~ staged/new ['bill-smith-carlisle-united-1865'] (other form of forename): not added
- 1937-38 chelsea: George Mills ~ several staged ['george-mills-1908', 'george-mills-chelsea-1865']: not added
- 1937-38 chelsea: Tommy Law ~ several staged ['tommy-law-1908', 'tommy-law-chelsea-1865']: not added
- 1937-38 chester: 'Bos Trevis' left out (nickname/initial/form)
- 1937-38 crewe-alexandra: Tom Foster ~ staged/new ['thomas-foster-hull-city-1865'] (other form of forename): not added
- 1937-38 darlington: Harry Walker ~ staged/new ['harold-walker-south-shields-1865'] (other form of forename): not added
- 1937-38 derby-county: Sammy Crooks ~ several staged ['sammy-crooks-1908', 'sammy-crooks-derby-county-1865']: not added
- 1937-38 everton: Jack Jones ~ staged/new ['john-jones-1916'] (other form of forename): not added
- 1937-38 exeter-city: William Brown ~ staged/new ['billy-brown-brentford-1865', 'billy-brown-middlesbrough-1865'] (other form of forename): not added
- 1937-38 grimsby-town: Jackie Bestall ~ several staged ['jackie-bestall-1900', 'jackie-bestall-grimsby-town-1865']: not added
- 1937-38 grimsby-town: Jack Beattie ~ staged/new ['john-beattie-1912'] (other form of forename): not added
- 1937-38 hartlepools-united: Jack Scott ~ staged/new ['john-scott-crewe-alexandra-1865'] (other form of forename): not added
- 1937-38 leeds-united: Jack Milburn ~ several staged ['jack-milburn-1908', 'jack-milburn-leeds-united-1865']: not added
- 1937-38 leicester-fosse: 'Sep Smith' left out (nickname/initial/form)
- 1937-38 lincoln-city: Bill White ~ staged/new ['willie-white-lincoln-city-1865'] (other form of forename): not added
- 1937-38 middlesbrough: Bob Baxter ~ staged/new ['bobby-baxter-1911'] (other form of forename): not added
- 1937-38 middlesbrough: George Camsell ~ several staged ['george-camsell-1902', 'george-camsell-middlesbrough-1865']: not added
- 1937-38 millwall-athletic: Jimmy Forsyth ~ several staged ['jimmy-forsyth-1904', 'jimmy-forsyth-millwall-athletic-1865']: not added
- 1937-38 newton-heath: Tommy Breen ~ staged/new ['tom-breen-newton-heath-1865'] (other form of forename): not added
- 1937-38 notts-county: Percy Mills ~ several staged ['percy-mills-1909', 'percy-mills-notts-county-1865']: not added
- 1937-38 preston-north-end: Tom Smith ~ several staged ['tom-smith-1865', 'tom-smith-1865-2', 'tom-smith-1877']: not added
- 1937-38 rochdale: 'Tam Baird' left out (nickname/initial/form)
- 1937-38 royal-arsenal: Les Compton ~ staged/new ['leslie-compton-1912'] (other form of forename): not added
- 1937-38 small-heath: Jack Beattie ~ staged/new ['john-beattie-1912'] (other form of forename): not added
- 1937-38 southampton: Jack Scott ~ staged/new ['john-scott-crewe-alexandra-1865'] (other form of forename): not added
- 1937-38 stoke: Bobby Liddle ~ staged/new ['robert-liddle-1908'] (other form of forename): not added
- 1937-38 sunderland: Charlie Thomson ~ several staged ['charlie-thomson-1865', 'charlie-thomson-1865-2']: not added
- 1937-38 sunderland: Alex Hastings ~ staged/new ['alexander-hastings-1865'] (other form of forename): not added
- 1937-38 tranmere-rovers: Tom Davis ~ staged/new ['tommy-davis-oldham-athletic-1865'] (other form of forename): not added
- 1937-38 west-bromwich-albion: Jimmy Adams ~ staged/new ['james-adams-1908'] (other form of forename): not added
- 1937-38 west-bromwich-albion: Billy Richardson ~ staged/new ['bill-richardson-1908'] (other form of forename): not added
- 1937-38 wolverhampton-wanderers: Billy Morris ~ staged/new ['bill-morris-1913'] (other form of forename): not added
- 1937-38 wolverhampton-wanderers: Dickie Dorsett ~ staged/new ['dicky-dorsett-1919'] (other form of forename): not added
