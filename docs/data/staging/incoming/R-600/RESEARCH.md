# R-600: PACK E squads 1934-35 and 1935-36

Branch ws/R-R-600, 2026-12-04. Method of R-596/R-598 (RESEARCH_R_596.md, RESEARCH_R_598.md). Participants from staged `seasons/<s>/season.json` (all four League editions, 88 clubs each season). Fetch tool only; no dead site was hit.

## Sources
- bounder.friardale.co.uk Results/1934.htm and Results/1935.htm (Chelsea 1934-35 and 1935-36, Division One): the Chelsea XIs and the XI of every First Division opponent (plus FA Cup ties: Luton Town, Norwich City, Plymouth Argyle, Fulham). Birmingham, Manchester City, Leicester City, Arsenal under their staged ids (small-heath, ardwick, leicester-fosse, royal-arsenal).
- wrexhamafcarchive.co.uk matchdetails ids 5924-5970 (1934-35) and 5974-6020 (1935-36): the Wrexham XI and the XI of each Third Division North opponent (Gateshead AFC is staged as `south-shields`); Reading (FA Cup 1934-35) and Swansea Town (Welsh Cup 1934-35) also appear. Where the page prints an unlabelled second list, it is assigned by page order (the first list holds the Wrexham players).  Doncaster Rovers 1935-36 (Second Division) and Wrexham pages 5971-5973 not reached.
- mufcinfo.com/manupag/season/1934-1935 and 1935-1936: the Manchester United (staged `newton-heath`) season squad, Surname, Forename as printed. Two men named Thomas Jones are on the 1934-35 page and are not added.
- Wikidata SPARQL (query.wikidata.org, fetch tool): full `p:P54/ps:P54` statements with both P580 and P582, `p:P569/ps:P569` birth, English Wikipedia article required; a span a-b counts for 1934-35 when a <= 1934 and b >= 1935, for 1935-36 when a <= 1935 and b >= 1936 (never extended); age 15-45 at the season start. The query returned the flags and the birth as TSV (the fetch tool hands back XML and converts it), rows copied by hand: treat Wikidata rows as unverified. A run without the article requirement returned the identical rows for the eight shortest clubs (source ceiling). Men with two Wikidata births for a club (e.g. Alf Wheeler, Wilfred Adey, Ronnie Dix, Fred Tilson, Jimmy Collins, Jim Pearce, Dick Bell, Arthur Tutin, Andy Rennie, Sandy Cochrane, George Gibson, Roy Burns, Bob Foster, Jack Ormandy, Sidney Elliott, William Cooke, Jack Beasley, George Forrest), names with a comma (Sr.) and an implausible birth (William Bagley 1953, Thomas Howarth 1879 for a player at age 55) are left out.
- Wikipedia 'List of <club> players' (printed career years covering the season; no birth): AFC Bournemouth, Brighton, Fulham, Coventry City, Northampton Town, Nottingham Forest, QPR, Swindon Town, Torquay United, Bury, Bradford Park Avenue, Reading, Swansea, Gillingham, Cardiff City, Hull City, Luton Town, Leicester City, Doncaster Rovers, Oldham Athletic; pages cut off by the fetch limit (about 100,000 characters) were read to that point only. 404: Aldershot, Barnsley, Millwall, Exeter City, Leyton Orient, Notts County (no years column), Newport County and Bradford PA gave one man each.

## Rules applied
As R-598: nickname forenames (Jock, Dai, Sandy, Sep, Dixie, Raich, Dally, Tim, Patsy, Paddy, Bunny, Chick, Bud, Maxey, Berry, Torry, Wattie, Ossie, Taffy, Tug, Potter, Robby...) and initials left out; a man is placed at a club-season only by a printed full name with that club and season (XI, season squad) or a Wikidata/Wikipedia span covering the season; a staged man is reused only when exactly one staged man of that exact name is in that club's squads (any season) and his birth is the placeholder or gives 15-45; several staged namesakes or another form of the forename are listed, not added; new placeholders are club-suffixed `-1865` (apostrophes become hyphens, as in `eugene-o-callaghan-1865`), Wikidata men `first-last-birthyear` (an existing id of the same name and birth year is reused for the club of the Wikidata statement).

## Counts
992 new men in people.json (246 with a Wikidata birth, 746 placeholders). Men per club-season before>after (staged squad + this batch):

1934-35: accrington-stanley 0>15, afc-bournemouth 0>11, aldershot 0>5, ardwick 0>16, aston-villa 0>18, barnsley 0>5, barrow 0>13, blackburn-rovers 0>14, blackpool 0>12, bolton-wanderers 0>13, bradford-city 0>19, bradford-park-avenue 0>9, brentford 0>22, brighton-and-hove-albion 0>13, bristol-city 0>13, bristol-rovers 0>11, burnley 0>21, burslem-port-vale 0>25, bury 0>16, cardiff-city 0>14, carlisle-united 0>18, charlton-athletic 0>13, chelsea 0>25, chester 0>17, chesterfield-fc 0>11, clapton-orient 0>6, coventry-city 0>10, crewe-alexandra 0>13, crystal-palace 0>14, darlington 0>16, derby-county 0>14, doncaster-rovers 0>14, everton 0>13, exeter-city 0>4, fulham 0>18, grimsby-town 0>12, halifax-town 0>12, hartlepools-united 0>14, huddersfield-town 0>15, hull-city 0>12, leeds-united 0>14, leicester-fosse 0>16, lincoln-city 0>13, liverpool 0>15, luton-town 0>19, mansfield-town 0>12, middlesbrough 0>19, millwall-athletic 0>7, new-brighton 0>16, new-brompton 0>10, newcastle-united 0>16, newport-county 0>2, newton-heath 0>18, northampton-town 0>11, norwich-city 0>12, nottingham-forest 0>8, notts-county 0>7, oldham-athletic 0>7, plymouth-argyle 0>15, portsmouth 0>14, preston-north-end 0>19, queens-park-rangers 0>11, reading 0>13, rochdale 0>20, rotherham-united 0>13, royal-arsenal 0>17, sheffield-united 0>15, sheffield-wednesday 11>15, small-heath 0>14, south-shields 0>16, southampton 0>23, southend-united 0>15, southport-central 0>11, stockport-county 0>14, stoke 0>19, sunderland 0>15, swansea-town 0>19, swindon-town 0>10, torquay-united 0>10, tottenham-hotspur 0>30, tranmere-rovers 0>15, walsall 0>15, watford 0>14, west-bromwich-albion 11>14, west-ham-united 0>12, wolverhampton-wanderers 0>11, wrexham 0>23, york-city 0>15

  clubs with >= 11 men: 74 of 88. Still short 1934-35: aldershot 5, barnsley 5, bradford-park-avenue 9, clapton-orient 6, coventry-city 10, exeter-city 4, millwall-athletic 7, new-brompton 10, newport-county 2, nottingham-forest 8, notts-county 7, oldham-athletic 7, swindon-town 10, torquay-united 10

1935-36: accrington-stanley 0>14, afc-bournemouth 0>11, aldershot 0>5, ardwick 0>17, aston-villa 0>22, barnsley 0>7, barrow 0>17, blackburn-rovers 0>14, blackpool 0>15, bolton-wanderers 0>16, bradford-city 0>22, bradford-park-avenue 0>7, brentford 0>26, brighton-and-hove-albion 0>12, bristol-city 0>13, bristol-rovers 0>7, burnley 0>20, burslem-port-vale 0>25, bury 0>15, cardiff-city 0>7, carlisle-united 0>11, charlton-athletic 0>12, chelsea 0>25, chester 0>15, chesterfield-fc 0>13, clapton-orient 0>5, coventry-city 0>9, crewe-alexandra 0>12, crystal-palace 0>15, darlington 0>17, derby-county 0>12, doncaster-rovers 0>9, everton 0>13, exeter-city 0>6, fulham 0>22, grimsby-town 0>13, halifax-town 0>15, hartlepools-united 0>14, huddersfield-town 0>15, hull-city 0>11, leeds-united 0>13, leicester-fosse 0>11, lincoln-city 0>14, liverpool 0>15, luton-town 0>17, mansfield-town 0>14, middlesbrough 0>15, millwall-athletic 0>5, new-brighton 0>19, new-brompton 0>8, newcastle-united 0>17, newport-county 0>3, newton-heath 0>23, northampton-town 0>14, norwich-city 0>20, nottingham-forest 0>7, notts-county 0>6, oldham-athletic 0>20, plymouth-argyle 0>22, portsmouth 0>20, preston-north-end 0>15, queens-park-rangers 0>14, reading 0>6, rochdale 0>15, rotherham-united 0>13, royal-arsenal 11>15, sheffield-united 11>16, sheffield-wednesday 0>14, small-heath 0>15, south-shields 0>16, southampton 0>23, southend-united 0>12, southport-central 0>11, stockport-county 0>16, stoke 0>19, sunderland 0>15, swansea-town 0>15, swindon-town 0>5, torquay-united 0>10, tottenham-hotspur 0>24, tranmere-rovers 0>15, walsall 0>12, watford 0>12, west-bromwich-albion 0>14, west-ham-united 0>14, wolverhampton-wanderers 0>15, wrexham 0>20, york-city 0>14

  clubs with >= 11 men: 71 of 88. Still short 1935-36: aldershot 5, barnsley 7, bradford-park-avenue 7, bristol-rovers 7, cardiff-city 7, clapton-orient 5, coventry-city 9, doncaster-rovers 9, exeter-city 6, millwall-athletic 5, new-brompton 8, newport-county 3, nottingham-forest 7, notts-county 6, reading 6, swindon-town 5, torquay-united 10

## Listed, not merged
- 1934-35 derby-county: Sammy Crooks: several staged ['sammy-crooks-1908', 'sammy-crooks-derby-county-1865']: not added
- 1934-35 leicester-fosse: Adam Black: several staged ['adam-black-1898', 'adam-black-leicester-fosse-1865']: not added
- 1934-35 leicester-fosse: Hugh Adcock: several staged ['hugh-adcock-1903', 'hugh-adcock-leicester-fosse-1865']: not added
- 1934-35 leicester-fosse: Arthur Chandler: several staged ['arthur-chandler-1895', 'arthur-chandler-leicester-fosse-1865']: not added
- 1934-35 leicester-fosse: John Summers: other form of forename ~ ['jack-summers-leicester-fosse-1865']: not added
- 1934-35 sunderland: Charlie Thomson: several staged ['charlie-thomson-1865', 'charlie-thomson-1865-2']: not added
- 1934-35 sunderland: Alex Hastings: other form of forename ~ ['alexander-hastings-1865']: not added
- 1934-35 tottenham-hotspur: Wally Alsford: other form of forename ~ ['walter-alsford-1911']: not added
- 1934-35 grimsby-town: Jackie Bestall: several staged ['jackie-bestall-1900', 'jackie-bestall-grimsby-town-1865']: not added
- 1934-35 huddersfield-town: Jimmy Richardson: other form of forename ~ ['james-richardson-1865']: not added
- 1934-35 stoke: Bob McGrory: several staged ['bob-mcgrory-1891', 'bob-mcgrory-stoke-1891', 'bob-mcgrory-stoke-1865']: not added
- 1934-35 stoke: Harry Sellars: several staged ['harry-sellars-1902', 'harry-sellars-stoke-1865']: not added
- 1934-35 stoke: Bobby Liddle: other form of forename ~ ['robert-liddle-1908']: not added
- 1934-35 stoke: Harry Davies: several staged ['harry-davies-1904', 'harry-davies-stoke-1904', 'harry-davies-stoke-1865']: not added
- 1934-35 stoke: John Bamber: other form of forename ~ ['jack-bamber-stoke-1865']: not added
- 1934-35 leeds-united: Harry Duggan: several staged ['harry-duggan-1903', 'harry-duggan-leeds-united-1865']: not added
- 1934-35 west-bromwich-albion: Billy Richardson: other form of forename ~ ['bill-richardson-1908']: not added
- 1934-35 blackburn-rovers: Jackie Milne: other form of forename ~ ['john-milne-1911']: not added
- 1934-35 royal-arsenal: Les Compton: other form of forename ~ ['leslie-compton-1912']: not added
- 1934-35 portsmouth: Alex Mackie: other form of forename ~ ['alec-mackie-1903']: not added
- 1934-35 liverpool: Berry Nieuwenhuys: nickname/initial: left out
- 1934-35 ardwick: Billy Dale: other form of forename ~ ['bill-dale-1905']: not added
- 1934-35 ardwick: Alex Herd: other form of forename ~ ['alec-herd-1911']: not added
- 1934-35 middlesbrough: Bob Baxter: other form of forename ~ ['bobby-baxter-1911']: not added
- 1934-35 middlesbrough: George Camsell: several staged ['george-camsell-1902', 'george-camsell-middlesbrough-1865']: not added
- 1934-35 middlesbrough: Frederick Gibson: other form of forename ~ ['fred-gibson-middlesbrough-1865']: not added
- 1934-35 aston-villa: Billy Kingdon: several staged ['billy-kingdon-1907', 'billy-kingdon-aston-villa-1865']: not added
- 1934-35 luton-town: Charlie Fraser: other form of forename ~ ['charles-fraser-1907']: not added
- 1934-35 wrexham: Alf Jones: other form of forename ~ ['alfred-jones-1900']: not added
- 1934-35 reading: Albert Hayhurst: other form of forename ~ ['bert-hayhurst-reading-1865']: not added
- 1934-35 doncaster-rovers: Albert Turner: other form of forename ~ ['bert-turner-doncaster-rovers-1865']: not added
- 1934-35 doncaster-rovers: Jim Imrie: other form of forename ~ ['james-imrie-doncaster-rovers-1865']: not added
- 1934-35 hartlepools-united: Ossie Park: nickname/initial: left out
- 1934-35 hartlepools-united: Billy Fairhurst: other form of forename ~ ['bill-fairhurst-hartlepools-united-1865']: not added
- 1934-35 swansea-town: Willie Davies: several staged ['willie-davies-1900', 'willie-davies-swansea-town-1900']: not added
- 1934-35 swansea-town: Dai Lewis: nickname/initial: left out
- 1934-35 newton-heath: Thomas Manley: other form of forename ~ ['tom-manley-1912']: not added
- 1934-35 newton-heath: William Bryant: staged william-bryant-1874 age 60: not added
- 1934-35 newton-heath: Hugh McLenahan: several staged ['hugh-mclenahan-1909', 'hugh-mclenahan-newton-heath-1865']: not added
- 1934-35 barnsley: Ernie Hine: several staged ['ernie-hine-1901', 'ernie-hine-barnsley-1901', 'ernie-hine-barnsley-1865']: not added
- 1934-35 barnsley: Teddy Ashton: several staged ['teddy-ashton-1906', 'teddy-ashton-barnsley-1865']: not added
- 1934-35 blackpool: Albert Watson: several staged ['albert-watson-blackpool-1865', 'albert-watson-1903']: not added
- 1934-35 blackpool: Jimmy Hampson: several staged ['jimmy-hampson-1906', 'jimmy-hampson-blackpool-1865']: not added
- 1934-35 blackpool: William Grant: several staged ['william-grant-1905', 'william-grant-blackpool-1865']: not added
- 1934-35 bradford-city: Charlie Moore: several staged ['charlie-moore-1905', 'charlie-moore-bradford-city-1865']: not added
- 1934-35 bradford-city: William Wilson: other form of forename ~ ['willie-wilson-1865-2']: not added
- 1934-35 bury: Norman Bullock: several staged ['norman-bullock-1900', 'norman-bullock-bury-1900']: not added
- 1934-35 hull-city: Andrew Duncan: other form of forename ~ ['andy-duncan-1911']: not added
- 1934-35 notts-county: Sam Haden: several staged ['sam-haden-1902', 'sam-haden-notts-county-1865']: not added
- 1935-36 chelsea: Tommy Law: several staged ['tommy-law-1908', 'tommy-law-chelsea-1865']: not added
- 1935-36 liverpool: Berry Nieuwenhuys: nickname/initial: left out
- 1935-36 stoke: Harry Sellars: several staged ['harry-sellars-1902', 'harry-sellars-stoke-1865']: not added
- 1935-36 stoke: Bobby Liddle: other form of forename ~ ['robert-liddle-1908']: not added
- 1935-36 stoke: Harry Davies: several staged ['harry-davies-1904', 'harry-davies-stoke-1904', 'harry-davies-stoke-1865']: not added
- 1935-36 stoke: John Bamber: other form of forename ~ ['jack-bamber-stoke-1865']: not added
- 1935-36 grimsby-town: Jackie Bestall: several staged ['jackie-bestall-1900', 'jackie-bestall-grimsby-town-1865']: not added
- 1935-36 leeds-united: Harry Duggan: several staged ['harry-duggan-1903', 'harry-duggan-leeds-united-1865']: not added
- 1935-36 west-bromwich-albion: Billy Richardson: other form of forename ~ ['bill-richardson-1908']: not added
- 1935-36 west-bromwich-albion: Jimmy Adams: other form of forename ~ ['james-adams-1908']: not added
- 1935-36 sunderland: Charlie Thomson: several staged ['charlie-thomson-1865', 'charlie-thomson-1865-2']: not added
- 1935-36 sunderland: Alex Hastings: other form of forename ~ ['alexander-hastings-1865']: not added
- 1935-36 everton: Torry Gillick: nickname/initial: left out
- 1935-36 huddersfield-town: Jimmy Richardson: other form of forename ~ ['james-richardson-1865']: not added
- 1935-36 middlesbrough: Bob Baxter: other form of forename ~ ['bobby-baxter-1911']: not added
- 1935-36 middlesbrough: George Camsell: several staged ['george-camsell-1902', 'george-camsell-middlesbrough-1865']: not added
- 1935-36 middlesbrough: Bob Ferguson: other form of forename ~ ['robert-ferguson-middlesbrough-1865']: not added
- 1935-36 middlesbrough: Frederick Gibson: other form of forename ~ ['fred-gibson-middlesbrough-1865']: not added
- 1935-36 aston-villa: Billy Kingdon: several staged ['billy-kingdon-1907', 'billy-kingdon-aston-villa-1865']: not added
- 1935-36 aston-villa: Jack Palethorpe: other form of forename ~ ['jackie-palethorpe-aston-villa-1865']: not added
- 1935-36 brentford: Jack Burns: other form of forename ~ ['jackie-burns-1906']: not added
- 1935-36 brentford: David McCulloch: other form of forename ~ ['dave-mcculloch-brentford-1865']: not added
- 1935-36 brentford: James Mathieson: other form of forename ~ ['jimmy-mathieson-brentford-1865']: not added
- 1935-36 brentford: Jim Brown: other form of forename ~ ['jimmy-brown-brentford-1865']: not added
- 1935-36 preston-north-end: Joe Beresford: other form of forename ~ ['joseph-beresford-1906']: not added
- 1935-36 wolverhampton-wanderers: Billy Morris: other form of forename ~ ['bill-morris-1913']: not added
- 1935-36 ardwick: Billy Dale: other form of forename ~ ['bill-dale-1905']: not added
- 1935-36 ardwick: Alex Herd: other form of forename ~ ['alec-herd-1911']: not added
- 1935-36 fulham: James Hindson: other form of forename ~ ['jimmy-hindson-fulham-1865']: not added
- 1935-36 fulham: Michael Keeping: other form of forename ~ ['mike-keeping-fulham-1865']: not added
- 1935-36 derby-county: Sammy Crooks: several staged ['sammy-crooks-1908', 'sammy-crooks-derby-county-1865']: not added
- 1935-36 wrexham: Alf Jones: other form of forename ~ ['alfred-jones-1900']: not added
- 1935-36 oldham-athletic: Tom Davis: other form of forename ~ ['tommy-davis-oldham-athletic-1865']: not added
- 1935-36 hartlepools-united: Ossie Park: nickname/initial: left out
- 1935-36 tranmere-rovers: Bunny Bell: nickname/initial: left out
- 1935-36 lincoln-city: Arthur Watson: staged arthur-watson-1870 age 65: not added
- 1935-36 chesterfield-fc: Chick Reed: nickname/initial: left out
- 1935-36 southport-central: Chick Reed: nickname/initial: left out
- 1935-36 southport-central: John Howshall: other form of forename ~ ['jack-howshall-southport-central-1865']: not added
- 1935-36 newton-heath: Thomas Manley: other form of forename ~ ['tom-manley-1912']: not added
- 1935-36 newton-heath: William Bryant: staged william-bryant-1874 age 61: not added
- 1935-36 barnsley: Ernie Hine: several staged ['ernie-hine-1901', 'ernie-hine-barnsley-1901', 'ernie-hine-barnsley-1865']: not added
- 1935-36 barnsley: Teddy Ashton: several staged ['teddy-ashton-1906', 'teddy-ashton-barnsley-1865']: not added
- 1935-36 blackpool: Albert Watson: several staged ['albert-watson-blackpool-1865', 'albert-watson-1903']: not added
- 1935-36 blackpool: Jimmy Hampson: several staged ['jimmy-hampson-1906', 'jimmy-hampson-blackpool-1865']: not added
- 1935-36 bradford-city: Charlie Moore: several staged ['charlie-moore-1905', 'charlie-moore-bradford-city-1865']: not added
- 1935-36 bradford-city: William Wilson: other form of forename ~ ['willie-wilson-1865-2']: not added
- 1935-36 bury: William Chalmers: other form of forename ~ ['willie-chalmers-bury-1865']: not added
- 1935-36 hull-city: Dai Davies: nickname/initial: left out
- 1935-36 swindon-town: Jack Smith: other form of forename ~ ['john-smith-swindon-town-1865']: not added
- 1935-36 doncaster-rovers: Albert Turner: other form of forename ~ ['bert-turner-doncaster-rovers-1865']: not added
- 1935-36 doncaster-rovers: Jim Imrie: other form of forename ~ ['james-imrie-doncaster-rovers-1865']: not added
- 1935-36 reading: Albert Hayhurst: other form of forename ~ ['bert-hayhurst-reading-1865']: not added
- 1935-36 swansea-town: Willie Davies: several staged ['willie-davies-1900', 'willie-davies-swansea-town-1900']: not added
- 1935-36 swansea-town: Dai Lewis: nickname/initial: left out

## Gaps
- Third Division South and Second Division clubs with no per-match XI source and thin Wikidata (Aldershot, Barnsley, Newport County, Exeter City, Millwall, Clapton Orient, Notts County, Nottingham Forest, Bradford PA, Swindon, Torquay, Coventry City 1935-36...) stay under 11.
- Tommy Bamford (Wrexham, tommy-bamford-1905) and Thomas Bamford (Manchester United, printed on mufcinfo): probably one man, two forename forms: not merged (rule: never treat two different first names as one man) - a possible same-man pair for a PM check.
- Manchester United's `newton-heath` 1934-35 and 1935-36 have the whole season squad (mufcinfo prints no XIs).
- Wikidata rows are second-hand (read through the fetch tool's XML-to-TSV conversion); Wikipedia-list men carry no birth (placeholder 1865).

## Next
1. R-601-style: Wikipedia season pages per club (1934-35, 1935-36 'F.C. season') and club-history sites for the 20 still-short Third South / Second Division clubs.
2. Births for the 1865-placeholder men of the 1934-36 squads (method of R-594/R-595).
3. Doncaster Rovers and the other 1935-36 Second Division clubs from FA Cup XIs.
