# R-580: PACK E start state, squads 1925-26 (the start season of D56)

Branch ws/R-R-580, 2026-12-04. Method of R-575/R-576 (RESEARCH_R_575.md, RESEARCH_R_576.md). Participants from staged `seasons/1925-26/season.json` (88 League clubs).

## Sources (fetch tool only)
- lfchistory.net Liverpool league games ids 3634-3675 (29 Aug 1925 to 1 May 1926; 3676 = 28 Aug 1926, all 42 read; anchored on the printed dates): Liverpool XI and the opposition XI of all 21 First Division opponents, both fixtures where played.
- bounder.friardale.co.uk Results/1925.htm: Chelsea 1925-26 in Division Two, matches 686-729: Chelsea XI and the XI of 20 Second Division clubs, plus Plymouth Argyle and Crystal Palace (FA Cup R3/R4).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full p:P54/ps:P54 statements with P580 and P582 both present (start year <= 1925 and end year >= 1926, never extended), birth P569, enwiki article; club labels in batches of 5-6 (all Third Division clubs, Brighton, Brentford, Bristol, Charlton, Millwall, Gillingham, QPR, Southend ...). Men with two Wikidata births for one club (Charlie Petrie, Tom Lilley, Jimmy Dunne) and implausible births (2000-01-01: Syd Reid, Fred Sheldon) left out.
- Wikipedia 'List of <club> players' spans: Northampton, QPR, Wrexham, Norwich, Halifax, Swindon, Watford, Coventry, Luton, Brighton, Rochdale, Grimsby, Chesterfield, Bristol Rovers, Charlton, Doncaster, Swansea, Southampton. A span a-b is used only when a-b covers 1925-26 as one span (gapped spells and spans printed with ? left out). No page (404 or no men for the period): Halifax (first name), Millwall, Hartlepool, Exeter, Barrow, Walsall, Newport, Crewe, Bradford PA, Reading (100+ apps only).
- Dead and not used: none hit in this batch.

## Rules applied
As R-575/R-576: nickname forenames (Jock, Dixie, Baggy, Duggie, Geordie, Lacky, Paddy, Wattie, Tot, Tober, Skilly, Tug, Yaffer, Dai), initials and single words left out; Liverpool men from lfchistory only, Chelsea men from friardale only (opposition men from the same page of their own club); a staged man reused only when exactly one staged man of that exact name is in that club's squads (any season) with a real birth fitting 15-45 in 1925, or when several staged men share the name and exactly one has a real birth fitting; else a new club-suffixed `-1865` id (Wikidata births: `first-last-birthyear`, same man re-used when the id exists with the same birth). A staged man of the same surname at the club with another form of the forename (Bill/William, Jack/John, Mike/Michael...) is listed, not added.

## Counts
259 new men in people.json (51 with a Wikidata birth, 208 placeholder births 1865). Men per club-season before > after (staged squad + this batch):

barrow 0>1, aberdare-athletic 0>1, durham-city 0>2, bradford-park-avenue 0>4, halifax-town 0>4, hartlepools-united 0>4, new-brighton 0>4, rotherham-united 0>4, walsall 0>4, afc-bournemouth 0>5, merthyr-town 0>5, exeter-city 0>5, ashington 0>6, southport-central 0>6, newport-county 0>6, queens-park-rangers 0>6, coventry-city 0>8, accrington-stanley 0>8, reading 0>8, millwall-athletic 0>8, rochdale 0>9, crewe-alexandra 0>9, wigan-borough 0>9, norwich-city 0>9, newton-heath 0>10, wrexham 0>10, northampton-town 0>10, watford 0>10, royal-arsenal 0>11, newcastle-united 0>11, everton 0>11, hull-city 0>11, grimsby-town 0>11, plymouth-argyle 0>11, swindon-town 0>11, crystal-palace 0>11, bristol-rovers 0>11, small-heath 0>12, ardwick 11>12, sheffield-wednesday 0>12, south-shields 0>12, stoke 0>12, chesterfield-fc 0>12, doncaster-rovers 0>12, new-brompton 0>12, southend-united 0>12, sunderland 0>13, tottenham-hotspur 0>13, leicester-fosse 0>13, derby-county 0>13, blackpool 0>13, portsmouth 0>13, southampton 0>13, barnsley 0>13, fulham 0>13, clapton-orient 0>13, bury 0>14, sheffield-united 0>14, aston-villa 0>14, blackburn-rovers 0>14, west-bromwich-albion 0>14, leeds-united 0>14, notts-county 0>14, swansea-town 0>14, oldham-athletic 0>14, middlesbrough 0>14, preston-north-end 0>14, darlington 0>14, nottingham-forest 0>14, lincoln-city 0>14, luton-town 0>14, wolverhampton-wanderers 0>15, burslem-port-vale 0>15, bradford-city 0>15, stockport-county 0>15, charlton-athletic 0>15, west-ham-united 0>16, burnley 0>16, tranmere-rovers 0>16, bristol-city 0>16, brighton-and-hove-albion 0>16, brentford 0>17, chelsea 0>19, bolton-wanderers 11>20, liverpool 0>23, huddersfield-town 25>25, nelson 0>25, cardiff-city 28>28

## Still short (under 11 after this batch)
barrow 1, aberdare-athletic 1, durham-city 2, bradford-park-avenue 4, halifax-town 4, hartlepools-united 4, new-brighton 4, rotherham-united 4, walsall 4, afc-bournemouth 5, merthyr-town 5, exeter-city 5, ashington 6, southport-central 6, newport-county 6, queens-park-rangers 6, coventry-city 8, accrington-stanley 8, reading 8, millwall-athletic 8, rochdale 9, crewe-alexandra 9, wigan-borough 9, norwich-city 9, newton-heath 10, wrexham 10, northampton-town 10, watford 10

## Gaps
- Third Division clubs with no free line-up page: Wikidata P54 needs both a start and an end year, so most Third Division clubs hold only 4-10 men; Aberdare, Barrow, Durham City stay far below 11.
- Wikipedia lists of long pages were read only to 100000 characters (alphabetical pages QPR, Grimsby, Watford may hold rows after the cut).
- Opposition men from lfchistory/friardale sit only where the page prints their club; most men are 1865 placeholders; nationalities unsourced (England default).
- Rotherham County is staged as `rotherham-united`; Wikidata label 'Rotherham County F.C.' used for the 1925-26 club.

## Listed, not merged
- luton-town: Syd Reid left out (implausible Wikidata birth 2000-01-01)
- swindon-town: Charlie Petrie left out (two Wikidata births ['1895-01-01', '1898-08-08'])
- swindon-town: Charlie Petrie left out (two Wikidata births ['1895-01-01', '1898-08-08'])
- hartlepools-united: Tom Lilley left out (two Wikidata births ['1899-12-13', '1900-01-01'])
- hartlepools-united: Tom Lilley left out (two Wikidata births ['1899-12-13', '1900-01-01'])
- aberdare-athletic: Fred Sheldon left out (implausible Wikidata birth 2000-01-01)
- new-brighton: Jimmy Dunne left out (two Wikidata births ['1905-03-09', '1905-09-03'])
- new-brighton: Jimmy Dunne left out (two Wikidata births ['1905-03-09', '1905-09-03'])
- liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865'] at this club: not added
- liverpool: 'Jock McNab' left out (nickname forename)
- leicester-fosse: Johnny Duncan ~ several staged ['johnny-duncan-1896', 'johnny-duncan-leicester-fosse-1896', 'johnny-duncan-leicester-fosse-1865'] at this club: not added
- notts-county: George Streets ~ several staged ['george-streets-1865', 'george-streets-notts-county-1865'] at this club: not added
- west-ham-united: Jimmy Collins ~ staged james-collins-1983 at this club (short/long form): not added
- royal-arsenal: 'Jock Robson' left out (nickname forename)
- royal-arsenal: Sid Hoar ~ staged syd-hoar-1895 at this club (short/long form): not added
- royal-arsenal: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- royal-arsenal: 'Jock Rutherford' left out (nickname forename)
- newton-heath: John Silcock ~ staged jack-silcock-1898 at this club (short/long form): not added
- newton-heath: Clarrie Hilditch ~ several staged ['clarrie-hilditch-1865', 'clarrie-hilditch-newton-heath-1865'] at this club: not added
- newton-heath: John Mew ~ staged jack-mew-1889 at this club (short/long form): not added
- newton-heath: James Bain ~ staged jimmy-bain-1899 at this club (short/long form): not added
- newton-heath: Ted Partridge ~ several staged ['ted-partridge-1865', 'ted-partridge-newton-heath-1865'] at this club: not added
- everton: Alf Harland ~ staged alfie-harland-everton-1865 at this club (short/long form): not added
- everton: Joe Peacock ~ several staged ['joe-peacock-1865', 'joe-peacock-everton-1865'] at this club: not added
- everton: 'Dixie Dean' left out (nickname forename)
- everton: 'Duggie Livingstone' left out (nickname forename)
- everton: 'Jock McDonald' left out (nickname forename)
- ardwick: 'Baggy Coupland' left out (nickname forename)
- sunderland: Ernie England ~ several staged ['ernie-england-1865', 'ernie-england-sunderland-1865'] at this club: not added
- sunderland: Billy Ellis ~ several staged ['billy-ellis-1865', 'billy-ellis-sunderland-1865'] at this club: not added
- sunderland: Charlie Parker ~ several staged ['charlie-parker-1865', 'charlie-parker-sunderland-1865'] at this club: not added
- west-bromwich-albion: Sammy Richardson ~ several staged ['sammy-richardson-1865', 'sammy-richardson-west-bromwich-albion-1865'] at this club: not added
- west-bromwich-albion: Fred Reed ~ several staged ['fred-reed-1865', 'fred-reed-west-bromwich-albion-1865'] at this club: not added
- west-bromwich-albion: 'Jock Carter' left out (nickname forename)
- small-heath: Edward Linley ~ staged ted-linley-1894 at this club (short/long form): not added
- huddersfield-town: Tommy Wilson ~ staged tom-wilson-1865-2 at this club (short/long form): not added
- huddersfield-town: Billy Watson ~ several staged ['billy-watson-1865-2', 'billy-watson-huddersfield-town-1865'] at this club: not added
- huddersfield-town: Willie Devlin ~ staged william-devlin-1899 at this club (short/long form): not added
- bury: Tom Bradshaw ~ several staged ['tom-bradshaw-1904', 'tom-bradshaw-bury-1904', 'tom-bradshaw-bury-1865'] at this club: not added
- bury: Norman Bullock ~ several staged ['norman-bullock-1900', 'norman-bullock-bury-1900'] at this club: not added
- blackburn-rovers: James Forrest ~ staged jimmy-forrest-1864 at this club (short/long form): not added
- blackburn-rovers: Peter Holland ~ several staged ['peter-holland-1865', 'peter-holland-blackburn-rovers-1865'] at this club: not added
- cardiff-city: Hugh Ferguson ~ staged hughie-ferguson-1898 at this club (short/long form): not added
- sheffield-united: Dave Mercer ~ staged david-mercer-1893 at this club (short/long form): not added
- sheffield-united: Thomas Boyle ~ staged tommy-boyle-1901 at this club (short/long form): not added
- newcastle-united: Billy Hampson ~ several staged ['billy-hampson-1865', 'billy-hampson-newcastle-united-1865'] at this club: not added
- newcastle-united: Charles Spencer ~ staged charlie-spencer-1899 at this club (short/long form): not added
- newcastle-united: Tom Mitchell ~ several staged ['tom-mitchell-1865', 'tom-mitchell-newcastle-united-1865'] at this club: not added
- newcastle-united: Tom Curry ~ several staged ['tom-curry-1865', 'tom-curry-newcastle-united-1865'] at this club: not added
- aston-villa: Cyril Spiers ~ several staged ['cyril-spiers-1865', 'cyril-spiers-aston-villa-1865'] at this club: not added
- aston-villa: 'Jock Johnstone' left out (nickname forename)
- bolton-wanderers: Ted Vizard ~ several staged ['ted-vizard-1865', 'ted-vizard-bolton-wanderers-1865'] at this club: not added
- bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club (short/long form): not added
- chelsea: John Priestley ~ several staged ['john-priestley-1865', 'john-priestley-chelsea-1865'] at this club: not added
- chelsea: Fred Barrett ~ several staged ['fred-barrett-1865', 'fred-barrett-chelsea-1865'] at this club: not added
- chelsea: Harry Wilding ~ several staged ['harry-wilding-1865', 'harry-wilding-chelsea-1865'] at this club: not added
- chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club (short/long form): not added
- chelsea: Willie Brown ~ staged billy-brown-1865 at this club (short/long form): not added
- nottingham-forest: Jackie Belton ~ several staged ['jackie-belton-1865', 'jackie-belton-nottingham-forest-1865'] at this club: not added
- barnsley: Jack Gittins ~ several staged ['jack-gittins-1865', 'jack-gittins-barnsley-1865'] at this club: not added
- barnsley: Ernie Hine ~ several staged ['ernie-hine-1901', 'ernie-hine-barnsley-1901', 'ernie-hine-barnsley-1865'] at this club: not added
- clapton-orient: Jack Galbraith ~ several staged ['jack-galbraith-1898', 'jack-galbraith-clapton-orient-1898', 'jack-galbraith-clapton-orient-1865'] at this club: not added
- clapton-orient: Danny Shea ~ staged danny-shea-1887 at this club (short/long form): not added
- clapton-orient: Bill Henderson ~ staged bill-henderson-1878 (real birth, age outside 15-45): not added
- fulham: Alec Chaplin ~ staged alex-chaplin-1892 at this club (short/long form): not added
- fulham: Harry Bagge ~ several staged ['harry-bagge-1896', 'harry-bagge-fulham-1896', 'harry-bagge-fulham-1865'] at this club: not added
- darlington: Jamie Crumley ~ staged james-crumley-1890 at this club (short/long form): not added
- darlington: Davie Brown ~ staged david-brown-1887 at this club (short/long form): not added
- preston-north-end: Tommy Hamilton ~ staged tom-hamilton-1865 at this club (short/long form): not added
- preston-north-end: Willie Aitken ~ staged william-aitken-preston-north-end-1865 at this club (short/long form): not added
- oldham-athletic: Harry Grundy ~ several staged ['harry-grundy-1865', 'harry-grundy-oldham-athletic-1865'] at this club: not added
- stockport-county: Ted Critchley ~ staged edward-critchley-1903 at this club (short/long form): not added
- wolverhampton-wanderers: Fred Price ~ staged freddie-price-1865 at this club (short/long form): not added
- wolverhampton-wanderers: Albert Kay ~ several staged ['albert-kay-1895', 'albert-kay-wolverhampton-wanderers-1895'] at this club: not added
- swansea-town: Harry Deacon ~ several staged ['harry-deacon-1900', 'harry-deacon-sheffield-wednesday-1900'] at this club: not added
- swansea-town: Len Thompson ~ staged leonard-thompson-1901 at this club (short/long form): not added
- sheffield-wednesday: Billy Felton ~ several staged ['billy-felton-1900', 'billy-felton-sheffield-wednesday-1900', 'billy-felton-sheffield-wednesday-1865'] at this club: not added
- sheffield-wednesday: Fred Kean ~ several staged ['fred-kean-1898', 'fred-kean-sheffield-wednesday-1898', 'fred-kean-sheffield-wednesday-1865'] at this club: not added
- stoke: Bob McGrory ~ several staged ['bob-mcgrory-1891', 'bob-mcgrory-stoke-1891', 'bob-mcgrory-stoke-1865'] at this club: not added
- stoke: Jack Walker ~ staged john-walker-1900 at this club (short/long form): not added
- stoke: Alex McClure ~ staged alec-mcclure-1892 at this club (short/long form): not added
- stoke: Harry Davies ~ several staged ['harry-davies-1904', 'harry-davies-stoke-1904', 'harry-davies-stoke-1865'] at this club: not added
- middlesbrough: Billy Birrell ~ several staged ['billy-birrell-1865', 'billy-birrell-middlesbrough-1865'] at this club: not added
- portsmouth: David Watson ~ several staged ['david-watson-1865-2', 'david-watson-portsmouth-1865'] at this club: not added
- derby-county: Harry Wightman ~ several staged ['harry-wightman-1865', 'harry-wightman-derby-county-1865'] at this club: not added
- derby-county: Bernard McLaverty ~ several staged ['bernard-mclaverty-1865', 'bernard-mclaverty-derby-county-1865'] at this club: not added
- southampton: Mike Keeping ~ staged michael-keeping-1902 at this club (short/long form): not added
- southampton: Bill Henderson ~ several staged ['bill-henderson-1865', 'bill-henderson-southampton-1865'] at this club: not added
- southampton: Art Dominy ~ staged arthur-dominy-1893 at this club (short/long form): not added
- southampton: Jim Bullock ~ staged jimmy-bullock-1902 at this club (short/long form): not added
- southampton: Sammy Meston ~ staged samuel-meston-1865 at this club (short/long form): not added
- reading: 'Dai Evans' left out (nickname forename)
- swindon-town: 'Tober Weston' left out (nickname forename)
- watford: Fred Pagnam ~ several staged ['fred-pagnam-1891', 'fred-pagnam-watford-1891'] at this club: not added
- watford: 'Skilly Williams' left out (nickname forename)
- brentford: Thomas Howarth ~ several staged ['thomas-howarth-1879', 'thomas-howarth-brentford-1879'] at this club: not added
- bristol-city: 'Tot Walsh' left out (nickname forename)
- millwall-athletic: Jack Fort ~ several staged ['jack-fort-1888', 'jack-fort-millwall-athletic-1888'] at this club: not added
- millwall-athletic: Richard Hill ~ several staged ['richard-hill-1893', 'richard-hill-millwall-athletic-1893'] at this club: not added
- new-brompton: 'Jock Robertson' left out (nickname forename)
- queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- doncaster-rovers: 'Paddy McConnell' left out (nickname forename)
- grimsby-town: 'Jock Archibald' left out (nickname forename)
- lincoln-city: 'Paddy McConville' left out (nickname forename)
- lincoln-city: 'Yaffer Ward' left out (nickname forename)
- rochdale: David Parkes ~ several staged ['david-parkes-1892', 'david-parkes-rochdale-1892'] at this club: not added
- halifax-town: Ernie Dixon ~ several staged ['ernie-dixon-1901', 'ernie-dixon-halifax-town-1901'] at this club: not added
- nelson: 'Duggie Humphrey' left out (nickname forename)
- wrexham: Tom Griffiths ~ several staged ['tom-griffiths-1906', 'tom-griffiths-wrexham-1906'] at this club: not added
- merthyr-town: 'Dai Richards' left out (nickname forename)
- new-brighton: Jimmy Jones ~ several staged ['jimmy-jones-1889', 'jimmy-jones-new-brighton-1889'] at this club: not added
- queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- watford: Fred Pagnam ~ several staged ['fred-pagnam-1891', 'fred-pagnam-watford-1891'] at this club: not added
- brighton-and-hove-albion: Jimmy Hopkins ~ james (short/long form of one man in this batch): not added
- rochdale: David Parkes ~ several staged ['david-parkes-1892', 'david-parkes-rochdale-1892'] at this club: not added
- charlton-athletic: Charles Preedy ~ charlie (short/long form of one man in this batch): not added
- swansea-town: Harry Deacon ~ several staged ['harry-deacon-1900', 'harry-deacon-sheffield-wednesday-1900'] at this club: not added
- swansea-town: Leonard Thompson ~ several staged ['leonard-thompson-1901', 'leonard-thompson-swansea-town-1901'] at this club: not added
- southampton: Alec Campbell ~ several staged ['alec-campbell-1865', 'alec-campbell-southampton-1865'] at this club: not added
- southampton: Bill Henderson ~ several staged ['bill-henderson-1865', 'bill-henderson-southampton-1865'] at this club: not added

## Fold (R-580, 2026-12-04)
- `incoming/R-580/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 259 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 84 new, 0 identical, 0 differing, 2 squads unioned
- No conflicts.
