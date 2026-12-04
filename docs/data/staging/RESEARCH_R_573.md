# R-573: PACK D, squads 1919-20 to 1922-23 (Second/Third Division clubs, Chelsea-page opposition XIs)

Branch ws/R-R-573, 2026-12-04. Method of R-571.

## Sources (fetch tool only)
- Wikidata SPARQL (query.wikidata.org): full `p:P54/ps:P54` statements with P580 and P582 both present, birth P569, club label per club, 5-6 clubs per query (Stoke, Leicester, Forest, Coventry; West Ham, Bristol City, South Shields, Port Vale, Orient, Stockport; Wolves, Lincoln, Grimsby, Rotherham, Notts County, Sheffield Wednesday; Swindon, Southampton, QPR, Palace, Millwall, Watford; Swansea, Merthyr, Luton, Bristol Rovers, Plymouth, Portsmouth; Northampton, Newport, Norwich, Southend, Brighton, Exeter; Reading, Brentford, Gillingham, Charlton, Aberdare, Hull; Darlington, Hartlepool, Accrington, Crewe, Stalybridge, Walsall; Southport, Ashington, Durham City, Wrexham, Chesterfield, Barrow; Nelson, Wigan Borough, Tranmere, Halifax, Rochdale, New Brighton; Tottenham, Leeds, Bury, Barnsley, Fulham, Blackpool). Years only: a span a-b places a man in seasons a-(a+1) .. (b-1)-b only; spans with an equal start and end year, with no end date, or with a man who has two Wikidata birth years are left out. Age 15-45 in the season, birth from Wikidata.
- bounder.friardale.co.uk Results/1921.htm and 1922.htm: Chelsea XIs and opposition XIs (1922 page read as the union of names per club).
- lfchistory.net/games/3466 (27 Aug 1921 Sunderland away: Liverpool and Sunderland XIs). Probe: 3466 starts the 1921-22 block; 3423 is 1939. Not read further.

## Rules applied
Forenames Jock/Fanny, comma names (Jr), single words and initials left out; a staged man reused only when exactly one staged man of that exact name is at the club with a real birth fitting 15-45, else a new id (Wikidata men `first-last-birthyear`, friardale/lfchistory men club-suffixed `-1865`); short/long form of one staged man at a club listed, not added; Wikidata man whose exact name is a staged placeholder-birth man at the club listed, not added; "Dr. John Bell" (Chelsea) staged as John Bell.

## Counts
League clubs per season, men per club-season before > after (changed clubs, then still under 11):

```
1919-20 league clubs 44 short(<11) before 22 after 15
  sheffield-wednesday 21>26, tottenham-hotspur 0>16, bury 6>7, fulham 7>8, west-ham-united 0>11, bristol-city 0>12, south-shields 0>7, stoke 0>23, hull-city 5>7, barnsley 6>7, burslem-port-vale 0>19, leicester-fosse 0>9, clapton-orient 0>8, stockport-county 0>5, rotherham-county 0>6, nottingham-forest 0>4, wolverhampton-wanderers 0>13, coventry-city 0>10, lincoln-city 0>13, grimsby-town 0>6
  STILL SHORT: west-bromwich-albion 10>10, newcastle-united 10>10, bradford-park-avenue 9>9, bury 6>7, fulham 7>8, south-shields 0>7, hull-city 5>7, barnsley 6>7, leicester-fosse 0>9, clapton-orient 0>8, stockport-county 0>5, rotherham-county 0>6, nottingham-forest 0>4, coventry-city 0>10, grimsby-town 0>6
1920-21 league clubs 66 short(<11) before 41 after 31
  tottenham-hotspur 17>25, bristol-city 0>13, west-ham-united 0>12, notts-county 0>6, clapton-orient 0>5, south-shields 0>8, fulham 8>9, sheffield-wednesday 0>12, leicester-fosse 0>10, hull-city 8>12, leeds-united 0>8, wolverhampton-wanderers 11>15, burslem-port-vale 0>23, nottingham-forest 0>3, rotherham-county 0>5, stoke 0>24, coventry-city 0>9, stockport-county 0>6, crystal-palace 0>9, southampton 0>22, queens-park-rangers 0>9, swindon-town 0>7, swansea-town 0>6, watford 0>12, millwall-athletic 0>8, merthyr-town 0>6, luton-town 0>10, bristol-rovers 0>10, plymouth-argyle 0>15, portsmouth 0>6, grimsby-town 0>4, northampton-town 0>4, newport-county 0>3, norwich-city 0>2, southend-united 0>6, brighton-and-hove-albion 0>5, exeter-city 0>2, reading 0>5, brentford 0>21, new-brompton 0>7
  STILL SHORT: liverpool 10>10, notts-county 0>6, clapton-orient 0>5, south-shields 0>8, fulham 8>9, bury 4>4, leicester-fosse 0>10, leeds-united 0>8, barnsley 5>5, nottingham-forest 0>3, rotherham-county 0>5, coventry-city 0>9, stockport-county 0>6, crystal-palace 0>9, queens-park-rangers 0>9, swindon-town 0>7, swansea-town 0>6, millwall-athletic 0>8, merthyr-town 0>6, luton-town 0>10, bristol-rovers 0>10, portsmouth 0>6, grimsby-town 0>4, northampton-town 0>4, newport-county 0>3, norwich-city 0>2, southend-united 0>6, brighton-and-hove-albion 0>5, exeter-city 0>2, reading 0>5, new-brompton 0>7
1921-22 league clubs 86 short(<11) before 81 after 49
  liverpool 22>24, tottenham-hotspur 0>23, burnley 0>11, aston-villa 0>12, bolton-wanderers 0>12, newcastle-united 0>10, middlesbrough 0>12, chelsea 0>24, ardwick 0>13, sheffield-united 0>11, sunderland 0>16, west-bromwich-albion 0>13, huddersfield-town 11>15, blackburn-rovers 0>9, preston-north-end 11>15, royal-arsenal 0>12, small-heath 0>14, oldham-athletic 0>16, everton 0>13, bradford-city 0>13, newton-heath 0>12, nottingham-forest 0>3, stoke 0>21, barnsley 0>9, west-ham-united 0>17, hull-city 0>10, south-shields 0>7, fulham 0>8, leeds-united 0>11, leicester-fosse 0>10, sheffield-wednesday 0>11, bury 0>9, notts-county 0>6, crystal-palace 0>11, clapton-orient 0>9, rotherham-county 0>6, wolverhampton-wanderers 0>12, burslem-port-vale 0>27, blackpool 0>11, coventry-city 0>5, bristol-city 0>15, stockport-county 0>5, darlington 0>18, grimsby-town 0>4, hartlepools-united 0>1, accrington-stanley 0>1, crewe-alexandra 0>3, stalybridge-celtic 0>3, walsall 0>8, southport-central 0>3, ashington 0>5, durham-city 0>3, wrexham 0>3, chesterfield-fc 0>5, lincoln-city 0>13, barrow 0>5, nelson 0>21, wigan-borough 0>9, tranmere-rovers 0>9, halifax-town 0>6, rochdale 0>3, southampton 14>23, plymouth-argyle 0>16, portsmouth 0>6, luton-town 0>11, queens-park-rangers 0>7, swindon-town 0>8, watford 0>8, aberdare-athletic 0>7, brentford 0>18, swansea-town 0>6, merthyr-town 0>4, millwall-athletic 0>10, reading 0>4, bristol-rovers 0>12, charlton-athletic 0>8, northampton-town 0>3, new-brompton 0>8, brighton-and-hove-albion 0>7, newport-county 0>2, exeter-city 0>4, southend-united 0>3
  STILL SHORT: newcastle-united 0>10, blackburn-rovers 0>9, nottingham-forest 0>3, barnsley 0>9, hull-city 0>10, south-shields 0>7, fulham 0>8, leicester-fosse 0>10, bury 0>9, derby-county 0>0, notts-county 0>6, clapton-orient 0>9, rotherham-county 0>6, coventry-city 0>5, bradford-park-avenue 0>0, stockport-county 0>5, grimsby-town 0>4, hartlepools-united 0>1, accrington-stanley 0>1, crewe-alexandra 0>3, stalybridge-celtic 0>3, walsall 0>8, southport-central 0>3, ashington 0>5, durham-city 0>3, wrexham 0>3, chesterfield-fc 0>5, barrow 0>5, wigan-borough 0>9, tranmere-rovers 0>9, halifax-town 0>6, rochdale 0>3, portsmouth 0>6, queens-park-rangers 0>7, swindon-town 0>8, watford 0>8, aberdare-athletic 0>7, swansea-town 0>6, merthyr-town 0>4, millwall-athletic 0>10, reading 0>4, norwich-city 0>0, charlton-athletic 0>8, northampton-town 0>3, new-brompton 0>8, brighton-and-hove-albion 0>7, newport-county 0>2, exeter-city 0>4, southend-united 0>3
1922-23 league clubs 86 short(<11) before 81 after 55
  liverpool 19>20, sunderland 0>9, huddersfield-town 0>10, newcastle-united 0>11, everton 0>12, aston-villa 0>13, west-bromwich-albion 0>15, ardwick 0>11, sheffield-united 0>11, royal-arsenal 0>9, tottenham-hotspur 0>25, bolton-wanderers 11>15, blackburn-rovers 0>11, burnley 0>11, preston-north-end 0>9, small-heath 0>9, middlesbrough 0>9, chelsea 0>25, nottingham-forest 0>16, stoke 0>36, oldham-athletic 0>12, notts-county 0>7, west-ham-united 11>17, leicester-fosse 0>10, blackpool 0>12, bury 0>13, leeds-united 0>10, sheffield-wednesday 0>11, barnsley 0>6, fulham 0>7, southampton 0>25, hull-city 0>9, south-shields 0>5, crystal-palace 0>16, burslem-port-vale 0>21, coventry-city 0>5, clapton-orient 0>8, stockport-county 0>8, rotherham-county 0>17, wolverhampton-wanderers 0>10, nelson 19>21, walsall 0>7, chesterfield-fc 0>5, wigan-borough 0>11, crewe-alexandra 0>4, halifax-town 0>10, accrington-stanley 0>5, darlington 0>18, wrexham 0>3, stalybridge-celtic 0>3, rochdale 0>4, lincoln-city 0>14, grimsby-town 0>4, hartlepools-united 0>3, tranmere-rovers 0>9, southport-central 0>4, barrow 0>3, ashington 0>3, durham-city 0>1, bristol-city 0>10, plymouth-argyle 0>16, swansea-town 0>5, brighton-and-hove-albion 0>5, luton-town 0>7, millwall-athletic 0>6, portsmouth 0>7, northampton-town 0>2, swindon-town 0>5, watford 0>7, queens-park-rangers 0>7, charlton-athletic 0>9, bristol-rovers 0>9, brentford 0>20, southend-united 0>8, new-brompton 0>11, merthyr-town 0>3, norwich-city 0>3, reading 0>4, exeter-city 0>5, aberdare-athletic 0>5, newport-county 0>6
  STILL SHORT: sunderland 0>9, huddersfield-town 0>10, royal-arsenal 0>9, preston-north-end 0>9, small-heath 0>9, middlesbrough 0>9, notts-county 0>7, leicester-fosse 0>10, newton-heath 0>0, leeds-united 0>10, barnsley 0>6, fulham 0>7, hull-city 0>9, south-shields 0>5, derby-county 0>0, bradford-city 0>0, coventry-city 0>5, clapton-orient 0>8, stockport-county 0>8, wolverhampton-wanderers 0>10, bradford-park-avenue 0>0, walsall 0>7, chesterfield-fc 0>5, crewe-alexandra 0>4, halifax-town 0>10, accrington-stanley 0>5, wrexham 0>3, stalybridge-celtic 0>3, rochdale 0>4, grimsby-town 0>4, hartlepools-united 0>3, tranmere-rovers 0>9, southport-central 0>4, barrow 0>3, ashington 0>3, durham-city 0>1, bristol-city 0>10, swansea-town 0>5, brighton-and-hove-albion 0>5, luton-town 0>7, millwall-athletic 0>6, portsmouth 0>7, northampton-town 0>2, swindon-town 0>5, watford 0>7, queens-park-rangers 0>7, charlton-athletic 0>9, bristol-rovers 0>9, southend-united 0>8, merthyr-town 0>3, norwich-city 0>3, reading 0>4, exeter-city 0>5, aberdare-athletic 0>5, newport-county 0>6
```

## Gaps
- lfchistory Liverpool 1921-22/1922-23 pages beyond 3466 not read (84 pages), so First Division clubs 1921-23 rest on the Chelsea pages; Cardiff City 1921-22 is not a participant in the staged season.json (First Division 1921-22 has it in reality: check R-565 file).
- Wikidata has thin or no dated spans for many Third Division clubs; Third North clubs 1921-23 mostly under 11.
- Born years: friardale men are 1865 placeholders; births for them are a later sweep.

## Listed, not merged
- 1920-21 west-ham-united: Syd Bishop ~ staged sid-bishop-1865 at this club (short/long form): not added
- 1921-22 west-ham-united: Syd Bishop ~ staged sid-bishop-1865 at this club (short/long form): not added
- 1922-23 west-ham-united: Syd Bishop ~ staged sid-bishop-1865 at this club (short/long form): not added
- 1921-22 west-ham-united: Jimmy Collins ~ staged james-collins-1983 at this club (short/long form): not added
- 1922-23 west-ham-united: Jimmy Collins ~ staged james-collins-1983 at this club (short/long form): not added
- 1919-20 bristol-city: Billy Wedlock ~ staged billy-wedlock-1880 at this club (short/long form): not added
- 1920-21 bristol-city: Billy Wedlock ~ staged billy-wedlock-1880 at this club (short/long form): not added
- 1919-20 bristol-city: Bob Young ~ staged robert-young-bristol-city-1865 at this club (short/long form): not added
- 1919-20 bristol-city: Edwin Jones ~ staged eddie-jones-1865 at this club (short/long form): not added
- 1920-21 bristol-city: Edwin Jones ~ staged eddie-jones-1865 at this club (short/long form): not added
- 1921-22 bristol-city: Edwin Jones ~ staged eddie-jones-1865 at this club (short/long form): not added
- 1922-23 bristol-city: Edwin Jones ~ staged eddie-jones-1865 at this club (short/long form): not added
- 1921-22 nelson: Clem Rigg ~ staged clement-rigg-1865 at this club (short/long form): not added
- 1922-23 nelson: Clem Rigg ~ staged clement-rigg-1865 at this club (short/long form): not added
- 1922-23 nelson: John Black ~ staged ['john-black-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 nelson: James Price ~ staged ['james-price-1865'] at this club (placeholder/ambiguous birth): not added
- 1922-23 nelson: James Price ~ staged ['james-price-1865'] at this club (placeholder/ambiguous birth): not added
- 1919-20 bury: Joe Kissock ~ staged ['joe-kissock-bury-1893', 'joe-kissock-1893'] at this club (placeholder/ambiguous birth): not added
- 1920-21 bury: Joe Kissock ~ staged ['joe-kissock-bury-1893', 'joe-kissock-1893'] at this club (placeholder/ambiguous birth): not added
- 1919-20 fulham: Harry Bagge ~ staged ['harry-bagge-1896', 'harry-bagge-fulham-1896'] at this club (placeholder/ambiguous birth): not added
- 1920-21 fulham: Harry Bagge ~ staged ['harry-bagge-1896', 'harry-bagge-fulham-1896'] at this club (placeholder/ambiguous birth): not added
- 1921-22 fulham: Harry Bagge ~ staged ['harry-bagge-1896', 'harry-bagge-fulham-1896'] at this club (placeholder/ambiguous birth): not added
- 1922-23 fulham: Harry Bagge ~ staged ['harry-bagge-1896', 'harry-bagge-fulham-1896'] at this club (placeholder/ambiguous birth): not added
- 1919-20 fulham: George Bertram ~ staged ['george-bertram-fulham-1896', 'george-bertram-1896'] at this club (placeholder/ambiguous birth): not added
- 1920-21 fulham: George Bertram ~ staged ['george-bertram-fulham-1896', 'george-bertram-1896'] at this club (placeholder/ambiguous birth): not added
- 1919-20 fulham: Alex Chaplin ~ staged ['alex-chaplin-fulham-1892', 'alex-chaplin-1892'] at this club (placeholder/ambiguous birth): not added
- 1920-21 fulham: Alex Chaplin ~ staged ['alex-chaplin-fulham-1892', 'alex-chaplin-1892'] at this club (placeholder/ambiguous birth): not added
- 1921-22 fulham: Alex Chaplin ~ staged ['alex-chaplin-fulham-1892', 'alex-chaplin-1892'] at this club (placeholder/ambiguous birth): not added
- 1922-23 fulham: Alex Chaplin ~ staged ['alex-chaplin-fulham-1892', 'alex-chaplin-1892'] at this club (placeholder/ambiguous birth): not added
- 1919-20 fulham: Donald Cock ~ staged ['donald-cock-fulham-1896', 'donald-cock-1896'] at this club (placeholder/ambiguous birth): not added
- 1920-21 fulham: Donald Cock ~ staged ['donald-cock-fulham-1896', 'donald-cock-1896'] at this club (placeholder/ambiguous birth): not added
- 1921-22 fulham: Donald Cock ~ staged ['donald-cock-fulham-1896', 'donald-cock-1896'] at this club (placeholder/ambiguous birth): not added
- 1919-20 tottenham-hotspur: Harry Lowe ~ staged ['harry-lowe-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1920-21 tottenham-hotspur: Harry Lowe ~ staged ['harry-lowe-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 tottenham-hotspur: Harry Lowe ~ staged ['harry-lowe-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1922-23 tottenham-hotspur: Harry Lowe ~ staged ['harry-lowe-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1919-20 tottenham-hotspur: Jimmy Archibald ~ staged james-archibald-1865 at this club (short/long form): not added
- 1920-21 tottenham-hotspur: Jimmy Archibald ~ staged james-archibald-1865 at this club (short/long form): not added
- 1919-20 tottenham-hotspur: Alex Lindsay ~ staged ['alex-lindsay-1865'] at this club (placeholder/ambiguous birth): not added
- 1920-21 tottenham-hotspur: Alex Lindsay ~ staged ['alex-lindsay-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 tottenham-hotspur: Alex Lindsay ~ staged ['alex-lindsay-1865'] at this club (placeholder/ambiguous birth): not added
- 1922-23 tottenham-hotspur: Alex Lindsay ~ staged ['alex-lindsay-1865'] at this club (placeholder/ambiguous birth): not added
- 1919-20 tottenham-hotspur: Charlie Wilson ~ staged ['charlie-wilson-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1920-21 tottenham-hotspur: Charlie Wilson ~ staged ['charlie-wilson-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 tottenham-hotspur: Charlie Wilson ~ staged ['charlie-wilson-tottenham-hotspur-1865'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Matt Barrass ~ staged ['matt-barrass-1899', 'matt-barrass-blackpool-1899'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Matt Barrass ~ staged ['matt-barrass-1899', 'matt-barrass-blackpool-1899'] at this club (placeholder/ambiguous birth): not added
- 1921-22 blackpool: Matt Barrass ~ staged ['matt-barrass-1899', 'matt-barrass-blackpool-1899'] at this club (placeholder/ambiguous birth): not added
- 1922-23 blackpool: Matt Barrass ~ staged ['matt-barrass-1899', 'matt-barrass-blackpool-1899'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Jimmy Heathcote ~ staged ['jimmy-heathcote-1894', 'jimmy-heathcote-blackpool-1894'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Jimmy Heathcote ~ staged ['jimmy-heathcote-1894', 'jimmy-heathcote-blackpool-1894'] at this club (placeholder/ambiguous birth): not added
- 1921-22 blackpool: Jimmy Heathcote ~ staged ['jimmy-heathcote-1894', 'jimmy-heathcote-blackpool-1894'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Len Baker ~ staged ['len-baker-blackpool-1897', 'len-baker-1897'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Len Baker ~ staged ['len-baker-blackpool-1897', 'len-baker-1897'] at this club (placeholder/ambiguous birth): not added
- 1921-22 blackpool: Len Baker ~ staged ['len-baker-blackpool-1897', 'len-baker-1897'] at this club (placeholder/ambiguous birth): not added
- 1922-23 blackpool: Len Baker ~ staged ['len-baker-blackpool-1897', 'len-baker-1897'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Horace Fairhurst ~ staged ['horace-fairhurst-1893', 'horace-fairhurst-blackpool-1893'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Horace Fairhurst ~ staged ['horace-fairhurst-1893', 'horace-fairhurst-blackpool-1893'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Cecil Marsh ~ staged ['cecil-marsh-blackpool-1895', 'cecil-marsh-1895'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Cecil Marsh ~ staged ['cecil-marsh-blackpool-1895', 'cecil-marsh-1895'] at this club (placeholder/ambiguous birth): not added
- 1919-20 blackpool: Harry Mingay ~ staged ['harry-mingay-1895', 'harry-mingay-blackpool-1895'] at this club (placeholder/ambiguous birth): not added
- 1920-21 blackpool: Harry Mingay ~ staged ['harry-mingay-1895', 'harry-mingay-blackpool-1895'] at this club (placeholder/ambiguous birth): not added
- 1921-22 blackpool: Harry Mingay ~ staged ['harry-mingay-1895', 'harry-mingay-blackpool-1895'] at this club (placeholder/ambiguous birth): not added
- 1922-23 blackpool: Harry Mingay ~ staged ['harry-mingay-1895', 'harry-mingay-blackpool-1895'] at this club (placeholder/ambiguous birth): not added
- 1919-20 nottingham-forest: Robert Firth ~ staged bob-firth-1865 at this club (short/long form): not added
- 1920-21 nottingham-forest: Robert Firth ~ staged bob-firth-1865 at this club (short/long form): not added
- 1919-20 nottingham-forest: Frederick Banks ~ staged fred-banks-1865 at this club (short/long form): not added
- 1920-21 sheffield-wednesday: Johnny McIntyre ~ staged ['johnny-mcintyre-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 sheffield-wednesday: Johnny McIntyre ~ staged ['johnny-mcintyre-1865'] at this club (placeholder/ambiguous birth): not added
- 1920-21 sheffield-wednesday: George Wilson ~ staged ['george-wilson-sheffield-wednesday-1865'] at this club (placeholder/ambiguous birth): not added
- 1921-22 sheffield-wednesday: George Wilson ~ staged ['george-wilson-sheffield-wednesday-1865'] at this club (placeholder/ambiguous birth): not added
- 1922-23 sheffield-wednesday: George Wilson ~ staged ['george-wilson-sheffield-wednesday-1865'] at this club (placeholder/ambiguous birth): not added
- wolverhampton-wanderers: 'Dickie Baugh, Jr' left out (comma/nickname/single word)
- 1920-21 notts-county: James Bagshaw ~ staged jimmy-bagshaw-1865 at this club (short/long form): not added
- 1922-23 grimsby-town: Walter Smith ~ staged ['walter-smith-grimsby-town-1865'] at this club (placeholder/ambiguous birth): not added
- 1919-20 queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- 1920-21 queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- 1921-22 queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- 1922-23 queens-park-rangers: James Birch ~ staged jimmy-birch-1865 at this club (short/long form): not added
- 1922-23 southampton: Sammy Meston ~ staged samuel-meston-1865 at this club (short/long form): not added
- brighton-and-hove-albion: 'Abe Jones, Jr.' left out (comma/nickname/single word)
- reading: 'Abe Jones, Jr.' left out (comma/nickname/single word)
- 1919-20 hull-city: Arthur Charlesworth ~ staged ['arthur-charlesworth-hull-city-1898', 'arthur-charlesworth-1898'] at this club (placeholder/ambiguous birth): not added
- 1920-21 hull-city: Arthur Charlesworth ~ staged ['arthur-charlesworth-hull-city-1898', 'arthur-charlesworth-1898'] at this club (placeholder/ambiguous birth): not added
- 1919-20 hull-city: Bobby Hughes ~ staged ['bobby-hughes-1892', 'bobby-hughes-hull-city-1892'] at this club (placeholder/ambiguous birth): not added
- 1920-21 hull-city: Bobby Hughes ~ staged ['bobby-hughes-1892', 'bobby-hughes-hull-city-1892'] at this club (placeholder/ambiguous birth): not added
- 1921-22 chelsea: James Molyneux ~ staged jim-molyneux-1865 at this club (short/long form): not added
- 1921-22 chelsea: Jimmy Croal ~ staged james-croal-1885 at this club (short/long form): not added
- 1921-22 chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club (short/long form): not added
- 1921-22 chelsea: Ken McKenzie ~ staged kenneth-mckenzie-1865 at this club (short/long form): not added
- 1921-22 blackburn-rovers: Dave Rollo ~ staged david-rollo-1865 at this club (short/long form): not added
- 1921-22 small-heath: Alex McClure ~ staged alec-mcclure-1865 at this club (short/long form): not added
- 1921-22 small-heath: Jack Whitehouse ~ staged jackie-whitehouse-1897 at this club (short/long form): not added
- 1921-22 newton-heath: Joe Spence ~ staged joseph-spence-1865 at this club (short/long form): not added
- 1921-22 liverpool: Billy Lacey ~ staged billy-lacey-1865 at this club (short/long form): not added
- 1921-22 newcastle-united: Billy McCracken ~ staged william-mccracken-1883 at this club (short/long form): not added
- 1921-22 newcastle-united: Wilf Low ~ staged wilf-low-1884 at this club (short/long form): not added
- 1921-22 burnley: Tommy Boyle ~ staged tommy-boyle-1865 at this club (short/long form): not added
- 1921-22 burnley: Eddie Mosscrop ~ staged eddie-mosscrop-1892 at this club (short/long form): not added
- 1921-22 preston-north-end: Tommy Hamilton ~ staged tom-hamilton-1865 at this club (short/long form): not added
- 1921-22 preston-north-end: Sandy Doolan ~ staged alex-doolan-1865 at this club (short/long form): not added
- 1921-22 preston-north-end: Joe McCall ~ staged joe-mccall-1886 at this club (short/long form): not added
- 1921-22 preston-north-end: Archie Rawlings ~ staged archibald-rawlings-1891 at this club (short/long form): not added
- 1921-22 west-bromwich-albion: Bobby McNeal ~ staged bobby-mcneal-1891 at this club (short/long form): not added
- 1921-22 bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club (short/long form): not added
- 1921-22 bolton-wanderers: Ted Vizard ~ staged ted-vizard-1889 at this club (short/long form): not added
- 1921-22 bolton-wanderers: Alex Donaldson ~ staged alec-donaldson-1865 at this club (short/long form): not added
- 1921-22 oldham-athletic: Elliot Pilkington ~ staged elliott-pilkington-1865 at this club (short/long form): not added
- 1921-22 everton: Tom Fern ~ staged tommy-fern-1865 at this club (short/long form): not added
- 1921-22 everton: Tommy Fleetwood ~ staged tom-fleetwood-1865 at this club (short/long form): not added
- 1921-22 huddersfield-town: Tommy Wilson ~ staged tom-wilson-1865-2 at this club (short/long form): not added
- 1921-22 huddersfield-town: Alex Mutch ~ staged sandy-mutch-1884 at this club (short/long form): not added
- 1921-22 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- 1922-23 chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club (short/long form): not added
- 1922-23 small-heath: Alex McClure ~ staged alec-mcclure-1865 at this club (short/long form): not added
- 1922-23 small-heath: Jack Whitehouse ~ staged jackie-whitehouse-1897 at this club (short/long form): not added
- 1922-23 middlesbrough: Bill Ellerington ~ staged william-ellerington-1865 at this club (short/long form): not added
- 1922-23 oldham-athletic: Elliot Pilkington ~ staged elliott-pilkington-1865 at this club (short/long form): not added
- 1922-23 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- 1922-23 preston-north-end: Tommy Hamilton ~ staged tom-hamilton-1865 at this club (short/long form): not added
- 1922-23 preston-north-end: Jack Marshall ~ staged john-marshall-preston-north-end-1865 at this club (short/long form): not added
- 1922-23 burnley: Eddie Mosscrop ~ staged eddie-mosscrop-1892 at this club (short/long form): not added
- 1922-23 huddersfield-town: Tommy Wilson ~ staged tom-wilson-1865-2 at this club (short/long form): not added
- 1922-23 liverpool: Billy Lacey ~ staged billy-lacey-1865 at this club (short/long form): not added
- 1922-23 newcastle-united: Billy McCracken ~ staged william-mccracken-1883 at this club (short/long form): not added
- 1922-23 newcastle-united: Wilf Low ~ staged wilf-low-1884 at this club (short/long form): not added
- 1922-23 newcastle-united: Jimmy Low ~ staged james-low-1894 at this club (short/long form): not added
- 1922-23 southampton: Albert Shelley ~ staged bert-shelley-1899 at this club (short/long form): not added
- 1922-23 southampton: Art Dominy ~ staged arthur-dominy-1893 at this club (short/long form): not added
- 1922-23 everton: Tommy Fleetwood ~ staged tom-fleetwood-1865 at this club (short/long form): not added
- 1922-23 west-bromwich-albion: Bobby McNeal ~ staged bobby-mcneal-1891 at this club (short/long form): not added
- 1922-23 bolton-wanderers: John Smith ~ staged jack-smith-1895 at this club (short/long form): not added
- 1922-23 bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club (short/long form): not added
- 1922-23 bolton-wanderers: Ted Vizard ~ staged ted-vizard-1889 at this club (short/long form): not added
- 1922-23 blackburn-rovers: Dave Rollo ~ staged david-rollo-1865 at this club (short/long form): not added
- 1921-22 liverpool: John Bamber ~ staged jack-bamber-1895 at this club (short/long form): not added
- 1921-22 liverpool: Bill Lacey ~ staged billy-lacey-1865 at this club (short/long form): not added
- 1921-22 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club (short/long form): not added
- 1921-22 sunderland: Harry Martin ~ staged henry-martin-1865-2 at this club (short/long form): not added

## Next
1. lfchistory 3467-3507 and 3508-3549 (Liverpool 1921-22 and 1922-23, opposition XIs); 2. Wikipedia "List of <club> players" spans for the Third Division clubs still under 11; 3. births for the new 1865 men (Wikidata exact label + club).

## Fold (R-573, 2026-12-04)
- `incoming/R-573/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 973 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 30 new, 0 identical, 5 differing, 5 squads unioned
- `seasons/1920-21/squads.json`: 39 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1921-22/squads.json`: 78 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1922-23/squads.json`: 78 new, 0 identical, 4 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1919-20/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `fulham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `barnsley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1919-20/squads.json: `hull-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `fulham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1920-21/squads.json: `hull-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `southampton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `huddersfield-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `west-ham-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `nelson` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
