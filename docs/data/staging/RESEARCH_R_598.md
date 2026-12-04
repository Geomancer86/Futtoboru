# R-598: PACK E squads 1930-31 and 1931-32

Branch ws/R-R-598, 2026-12-04. Method of R-580/R-582 (RESEARCH_R_580.md, RESEARCH_R_582.md). Participants from staged `seasons/<s>/season.json` (all League editions of each season). Fetch tool only.

## Sources
- Wikidata SPARQL (query.wikidata.org, fetch tool): full `p:P54/ps:P54` statements with P580 and P582 both present, the club by exact English label (F.C./A.F.C. forms), `p:P569/ps:P569` birth, an English Wikipedia article required; a span a-b counts for 1930-31 only when a <= 1930 and b >= 1931, for 1931-32 when a <= 1931 and b >= 1932 (never extended); age 15-45 at the season start. Men with two Wikidata births for one club, implausible births and names with initials or a comma are left out. The queries were run in batches of 6-8 club labels and read through the fetch tool's summary, so the rows were copied from that summary: treat Wikidata-sourced rows as unverified (`confidence: unverified`).
- bounder.friardale.co.uk Results/1930.htm and Results/1931.htm (Chelsea 1930-31 and 1931-32, Division One): the Chelsea XIs and the XI of each First Division opponent (both Birmingham, Manchester City etc. under their staged ids); Tranmere Rovers 1931-32 from the FA Cup tie.
- wrexhamafcarchive.co.uk matchdetails ids 5715-5759 (1930-31) and 5766-5789 (1931-32; first XI printed = home side): Wrexham and the Third Division North opponents (the club that left South Shields as Gateshead AFC is staged as `south-shields`; Wolverhampton Wanderers from the FA Cup tie). The Wellington Town, Ellesmere Port, Colwyn Bay Welsh/FA Cup opponents are not League clubs and were not staged.
- Not used or not reached: lfchistory.net (the friardale pages already give the First Division opposition XIs for both seasons; not probed), mufcinfo.com, Wikipedia 'List of <club> players'. No dead site was hit.

## Rules applied
As R-580: nickname forenames (Jock, Dixie, Paddy, Sandy, Dai, Digger, Bunny, Raich, Sep, Tim, Dally, Farewell...) and initials left out; a man placed at a club-season only by a printed full name with that club and season (friardale/wrexham XI) or a Wikidata span covering the season; a staged man reused only when exactly one staged man of that exact name is in that club's squads (any season) and his birth is the placeholder or the same year; several staged namesakes or another form of the forename are listed, not added; new placeholders are club-suffixed `-1865`, Wikidata men `first-last-birthyear`.

## Counts
1014 new men in people.json. Men per club-season before>after (staged squad + this batch):

1930-31: accrington-stanley 0>19, afc-bournemouth 0>0, ardwick 0>21, aston-villa 0>21, barnsley 0>4, barrow 0>14, blackburn-rovers 0>23, blackpool 0>20, bolton-wanderers 0>22, bradford-city 0>10, bradford-park-avenue 0>0, brentford 0>25, brighton-and-hove-albion 0>7, bristol-city 0>13, bristol-rovers 0>8, burnley 0>19, burslem-port-vale 0>10, bury 0>7, cardiff-city 32>33, carlisle-united 0>17, charlton-athletic 0>6, chelsea 0>29, chesterfield-fc 0>17, clapton-orient 0>9, coventry-city 0>7, crewe-alexandra 0>14, crystal-palace 0>12, darlington 0>19, derby-county 0>25, doncaster-rovers 0>21, everton 0>11, exeter-city 0>5, fulham 0>5, grimsby-town 0>21, halifax-town 0>14, hartlepools-united 0>16, huddersfield-town 27>27, hull-city 0>23, leeds-united 0>22, leicester-fosse 0>19, lincoln-city 0>16, liverpool 0>18, luton-town 0>8, middlesbrough 0>20, millwall-athletic 0>6, nelson 0>29, new-brighton 0>14, new-brompton 0>12, newcastle-united 0>26, newport-county 0>3, newton-heath 0>17, northampton-town 0>7, norwich-city 0>5, nottingham-forest 0>8, notts-county 0>6, oldham-athletic 0>9, plymouth-argyle 0>17, portsmouth 0>14, preston-north-end 0>5, queens-park-rangers 0>5, reading 0>7, rochdale 0>18, rotherham-united 0>15, royal-arsenal 0>24, sheffield-united 0>22, sheffield-wednesday 0>22, small-heath 11>30, south-shields 0>14, southampton 0>25, southend-united 0>6, southport-central 0>16, stockport-county 0>18, stoke 0>23, sunderland 0>17, swansea-town 0>7, swindon-town 0>6, thames-afc 0>5, torquay-united 0>7, tottenham-hotspur 0>24, tranmere-rovers 0>14, walsall 0>6, watford 0>9, west-bromwich-albion 11>17, west-ham-united 0>22, wigan-borough 0>20, wolverhampton-wanderers 0>19, wrexham 0>24, york-city 0>20

  still short 1930-31: afc-bournemouth 0, barnsley 4, bradford-city 10, bradford-park-avenue 0, brighton-and-hove-albion 7, bristol-rovers 8, burslem-port-vale 10, bury 7, charlton-athletic 6, clapton-orient 9, coventry-city 7, exeter-city 5, fulham 5, luton-town 8, millwall-athletic 6, newport-county 3, northampton-town 7, norwich-city 5, nottingham-forest 8, notts-county 6, oldham-athletic 9, preston-north-end 5, queens-park-rangers 5, reading 7, southend-united 6, swansea-town 7, swindon-town 6, thames-afc 5, torquay-united 7, walsall 6, watford 9

1931-32: accrington-stanley 0>11, afc-bournemouth 0>0, ardwick 0>22, aston-villa 0>26, barnsley 0>3, barrow 0>14, blackburn-rovers 0>25, blackpool 0>21, bolton-wanderers 0>22, bradford-city 0>10, bradford-park-avenue 0>0, brentford 0>22, brighton-and-hove-albion 0>6, bristol-city 0>11, bristol-rovers 0>8, burnley 0>24, burslem-port-vale 0>11, bury 0>8, cardiff-city 0>10, carlisle-united 0>13, charlton-athletic 0>9, chelsea 0>28, chester 0>17, chesterfield-fc 0>8, clapton-orient 0>11, coventry-city 0>8, crewe-alexandra 0>11, crystal-palace 0>12, darlington 0>16, derby-county 0>21, doncaster-rovers 0>16, everton 0>19, exeter-city 0>5, fulham 0>7, grimsby-town 0>20, halifax-town 0>15, hartlepools-united 0>12, huddersfield-town 27>27, hull-city 0>13, leeds-united 0>11, leicester-fosse 0>20, lincoln-city 0>15, liverpool 0>20, luton-town 0>10, mansfield-town 0>10, middlesbrough 0>23, millwall-athletic 0>7, new-brighton 0>11, new-brompton 0>10, newcastle-united 11>20, newton-heath 0>10, northampton-town 0>9, norwich-city 0>10, nottingham-forest 0>8, notts-county 0>7, oldham-athletic 0>5, plymouth-argyle 0>21, portsmouth 0>18, preston-north-end 0>7, queens-park-rangers 0>8, reading 0>6, rochdale 0>14, rotherham-united 0>14, royal-arsenal 11>23, sheffield-united 0>20, sheffield-wednesday 0>25, small-heath 0>31, south-shields 0>13, southampton 0>26, southend-united 0>8, southport-central 0>14, stockport-county 0>6, stoke 0>20, sunderland 0>22, swansea-town 0>7, swindon-town 0>5, thames-afc 0>6, torquay-united 0>9, tottenham-hotspur 0>20, tranmere-rovers 0>17, walsall 0>13, watford 0>11, west-bromwich-albion 0>17, west-ham-united 0>20, wigan-borough 0>12, wolverhampton-wanderers 0>11, wrexham 0>20, york-city 0>19

  still short 1931-32: afc-bournemouth 0, barnsley 3, bradford-city 10, bradford-park-avenue 0, brighton-and-hove-albion 6, bristol-rovers 8, bury 8, cardiff-city 10, charlton-athletic 9, chesterfield-fc 8, coventry-city 8, exeter-city 5, fulham 7, luton-town 10, mansfield-town 10, millwall-athletic 7, new-brompton 10, newton-heath 10, northampton-town 9, norwich-city 10, nottingham-forest 8, notts-county 7, oldham-athletic 5, preston-north-end 7, queens-park-rangers 8, reading 6, southend-united 8, stockport-county 6, swansea-town 7, swindon-town 5, thames-afc 6, torquay-united 9

## Gaps
- Second Division, Third Division South and Third Division North clubs whose only source was Wikidata P54 (spans need both a start and an end year) stay thin; Wikipedia season pages and club-history lists were not read. Aberdare-type gaps: none this time, but Barnsley, Charlton, Newport, Hartlepools, Halifax, Crewe, Rochdale are short.
- Wikidata rows are second-hand (read through the fetch tool's summary): a Wikidata man with a wrong club label would be a wrong squad entry; check before promotion.
- Wigan Borough 1931-32: club resigned in October 1931 and its record was expunged; its XI of 24 Oct 1931 is staged because the page prints it.

## Listed, not merged
- ardwick: 'Paddy Wrightson' left out (nickname/initial/form)
- aston-villa: 'Dai Astley' left out (nickname/initial/form)
- lincoln-city: Harry Kitching left out (two Wikidata births ['1905-01-01', '1905-08-02'])
- tranmere-rovers: Billy Murphy left out (two Wikidata births ['1893-05-23', '1895-05-23'])
- barrow: 'Jock Morgan' left out (nickname/initial/form)
- darlington: Reuben Vine left out (two Wikidata births ['1903-01-01', '1903-09-12'])
- darlington: Daniel Cassidy left out (two Wikidata births ['1907-01-01', '1907-06-15'])
- york-city: Sam Johnson left out (two Wikidata births ['1901-01-01', '1901-10-19'])
- rochdale: George Turnbull left out (two Wikidata births ['1911-01-01', '1911-05-25'])
- sunderland: 'Raich Carter' left out (nickname/initial/form)
- everton: Tommy Johnson left out (two Wikidata births ['1900-08-19', '1901-08-19'])
- leicester-fosse: Joe Wiggins left out (two Wikidata births ['1909-01-01', '1909-04-01'])
- bristol-city: 'Jock Taylor' left out (nickname/initial/form)
- bury: Walter Amos left out (two Wikidata births ['1899-01-01', '1899-09-03'])
- bristol-rovers: Ronnie Dix left out (two Wikidata births ['1912-09-05', '1912-09-12'])
- mansfield-town: Fred Fisher left out (two Wikidata births ['1910-01-01', '1910-01-29'])
- walsall: Alf Wheeler left out (two Wikidata births ['1910-01-01', '1910-04-04'])
- walsall: 'Jock Scott' left out (nickname/initial/form)
- thames-afc: Henry Bailey left out (two Wikidata births ['1897-01-01', '1897-12-02'])
- newcastle-united: Mick Burns ~ staged ['micky-burns-1865'] (other form of forename): not added
- newton-heath: Clarrie Hilditch ~ several staged ['clarrie-hilditch-1865', 'clarrie-hilditch-newton-heath-1865']: not added
- liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865']: not added
- huddersfield-town: Tommy Wilson ~ staged ['tom-wilson-1865-2'] (other form of forename): not added
- sunderland: Alex Hastings ~ staged ['alexander-hastings-1865'] (other form of forename): not added
- portsmouth: Alex Mackie ~ staged ['alec-mackie-1903'] (other form of forename): not added
- huddersfield-town: Bonwell Spence ~ staged ['bon-spence-1899'] (other form of forename): not added
- liverpool: Elisha Scott ~ several staged ['elisha-scott-1865', 'elisha-scott-liverpool-1865']: not added
- sunderland: Alex Hastings ~ staged ['alexander-hastings-1865'] (other form of forename): not added
- portsmouth: Alex Mackie ~ staged ['alec-mackie-1903'] (other form of forename): not added
- ardwick: Billy Dale ~ staged ['bill-dale-1905'] (other form of forename): not added
- west-bromwich-albion: Billy Richardson ~ staged ['bill-richardson-1908'] (other form of forename): not added
- wrexham: Alf Jones ~ staged ['alfred-jones-1900'] (other form of forename): not added
- crewe-alexandra: Harold Morris ~ staged ['harry-morris-crewe-alexandra-1865'] (other form of forename): not added
- new-brighton: Kenny Campbell ~ staged ['ken-campbell-new-brighton-1892'] (other form of forename): not added
- wolverhampton-wanderers: 'Dai Richards' left out (nickname/initial)
- crewe-alexandra: Harold Morris ~ staged ['harry-morris-crewe-alexandra-1865'] (other form of forename): not added
- new-brighton: Kenny Campbell ~ staged ['ken-campbell-new-brighton-1892'] (other form of forename): not added
- wrexham: Alf Jones ~ staged ['alfred-jones-1900'] (other form of forename): not added
- york-city: 'Dai Jones' left out (nickname/initial)
- accrington-stanley: 'Tim Williamson' left out (nickname/initial)
- crewe-alexandra: Harold Morris ~ staged ['harry-morris-crewe-alexandra-1865'] (other form of forename): not added

## Fold (R-598, 2026-12-04)
- `incoming/R-598/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1014 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 82 new, 0 identical, 0 differing, 3 squads unioned
- `seasons/1931-32/squads.json`: 83 new, 0 identical, 0 differing, 2 squads unioned
- No conflicts.
