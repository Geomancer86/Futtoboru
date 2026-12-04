# R-575: PACK D, squads 1923-24 and 1924-25

Branch ws/R-R-575, 2026-12-04. Method of R-571/R-573 (RESEARCH_R_571.md).

## Sources (fetch tool only)
- lfchistory.net Liverpool league pages: 1923-24 block 3550-3591 (read 3550, 3551, 3560, 3570, 3575, 3580, 3585, 3590), 1924-25 block 3592-3633 (all 42 read). Ids found by probing (3500 = 1 Apr 1922, 3550 = 25 Aug 1923, 3592 = 30 Aug 1924).
- bounder.friardale.co.uk Results/1923.htm (Chelsea 1923-24: 44 matches, Chelsea XI and every opposition XI) and Results/1924.htm (Chelsea 1924-25 in Division Two: 43 matches, reaching 20 Second Division clubs and Birmingham in the FA Cup).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full p:P54/ps:P54 statements with P580/P582 and birth P569, label queries of 5-9 clubs each; years only, so a season counts when start <= season start year and end >= season end year. Men with two Wikidata births (James McCrae, Stan Hillier, Arthur Ecclestone, Frank Hoddinott, Tom Lilley, Charles McGuigan, Frank Burton, George Smith (Gillingham), Charlie Petrie, John Cooper, Sandy Cochrane) and implausible births (2000-01-01, 1911) left out.
- Wikipedia 'List of <club> players' spans (Wrexham, Hull City, Coventry City, Grimsby Town, Northampton Town, Swindon Town, Luton Town, Brighton & Hove Albion, Norwich City); no page for Southport, Hartlepool, Barrow, Walsall, Exeter, Bournemouth; Accrington's list holds only modern men; pages longer than 100000 characters read only to that point.

## Rules applied
As R-571: nickname forenames (Jock, Fanny, Geordie, Dixie, Tot, Skilly), initials and one-word names left out; Liverpool men from lfchistory only, Chelsea men from friardale only; a staged man reused only when exactly one staged man of the exact name is at the club with a real birth fitting 15-45 in the season, else a new club-suffixed -1865 id (or first-last-birthyear for Wikidata births); a different forename form of a man already staged at the club or in this batch is listed, not added. Squad rows hold only men a fetched page places there (not full squads).

## Counts
1150 new men (614 placeholder births, 536 Wikidata births).

## Men per club-season, before -> after (staged squad, all League clubs of the season)

### 1923-24
huddersfield-town 21>23, cardiff-city 24>25, sunderland 0>15, bolton-wanderers 0>11, sheffield-united 0>11, aston-villa 11>15, everton 0>11, blackburn-rovers 0>12, newcastle-united 11>18, notts-county 0>16, ardwick 0>18, liverpool 0>18, west-ham-united 0>13, small-heath 0>15, tottenham-hotspur 0>23, west-bromwich-albion 0>18, burnley 0>11, preston-north-end 0>9, royal-arsenal 0>14, nottingham-forest 0>15, chelsea 0>24, middlesbrough 0>15, leeds-united 0>11, bury 0>9, derby-county 0>6, blackpool 0>16, southampton 0>26, stoke 0>26, oldham-athletic 0>7, sheffield-wednesday 0>13, south-shields 0>3, clapton-orient 0>8, barnsley 0>8, leicester-fosse 0>11, stockport-county 0>8, newton-heath 0>17, crystal-palace 0>11, burslem-port-vale 0>23, hull-city 0>7, bradford-city 0>18, coventry-city 0>6, fulham 0>13, nelson 0>25, bristol-city 0>15, wolverhampton-wanderers 0>10, rochdale 0>7, chesterfield-fc 0>12, rotherham-county 0>3, bradford-park-avenue 0>6, darlington 0>15, southport-central 0>2, ashington 0>8, doncaster-rovers 0>6, wigan-borough 0>9, grimsby-town 0>8, tranmere-rovers 0>8, accrington-stanley 0>4, halifax-town 0>9, durham-city 0>5, wrexham 0>13, walsall 0>6, new-brighton 0>6, lincoln-city 0>12, crewe-alexandra 0>8, hartlepools-united 0>3, barrow 0>4, portsmouth 0>5, plymouth-argyle 0>14, millwall-athletic 0>6, swansea-town 0>9, brighton-and-hove-albion 0>12, swindon-town 0>12, luton-town 0>10, northampton-town 0>11, bristol-rovers 0>10, newport-county 0>5, norwich-city 0>14, aberdare-athletic 0>4, merthyr-town 0>4, charlton-athletic 0>9, new-brompton 0>10, exeter-city 0>6, brentford 0>20, reading 0>5, southend-united 0>7, watford 0>8, afc-bournemouth 0>0, queens-park-rangers 0>6

### 1924-25
huddersfield-town 23>26, west-bromwich-albion 0>11, bolton-wanderers 0>14, liverpool 0>23, bury 0>14, newcastle-united 0>14, sunderland 0>17, small-heath 0>16, notts-county 0>14, ardwick 0>15, cardiff-city 11>17, tottenham-hotspur 0>24, west-ham-united 0>12, sheffield-united 11>15, aston-villa 0>15, blackburn-rovers 0>13, everton 0>14, leeds-united 0>23, burnley 0>15, royal-arsenal 0>12, preston-north-end 0>16, nottingham-forest 0>17, leicester-fosse 0>16, newton-heath 0>21, derby-county 0>15, portsmouth 0>16, chelsea 0>26, wolverhampton-wanderers 0>16, southampton 0>25, burslem-port-vale 0>23, south-shields 0>14, hull-city 0>15, clapton-orient 0>17, fulham 0>20, middlesbrough 0>19, sheffield-wednesday 0>23, barnsley 0>18, bradford-city 0>25, blackpool 0>21, oldham-athletic 0>17, stockport-county 0>17, stoke 0>33, crystal-palace 0>18, coventry-city 0>18, darlington 0>14, nelson 0>22, new-brighton 0>7, southport-central 0>2, bradford-park-avenue 0>7, rochdale 0>11, chesterfield-fc 0>11, lincoln-city 0>9, halifax-town 0>5, ashington 0>6, wigan-borough 0>7, grimsby-town 0>8, durham-city 0>5, barrow 0>4, crewe-alexandra 0>6, wrexham 0>9, accrington-stanley 0>3, doncaster-rovers 0>8, walsall 0>5, hartlepools-united 0>4, tranmere-rovers 0>11, rotherham-county 0>5, swansea-town 0>7, plymouth-argyle 0>15, bristol-city 0>12, swindon-town 0>14, millwall-athletic 0>8, newport-county 0>5, exeter-city 0>7, brighton-and-hove-albion 0>11, northampton-town 0>14, southend-united 0>10, watford 0>6, norwich-city 0>11, new-brompton 0>10, reading 0>6, charlton-athletic 0>9, luton-town 0>13, bristol-rovers 0>8, aberdare-athletic 0>4, queens-park-rangers 0>7, afc-bournemouth 0>0, brentford 0>24, merthyr-town 0>5

## Still short (under 11 after this batch)
- 1923-24: preston-north-end 9, bury 9, derby-county 6, oldham-athletic 7, south-shields 3, clapton-orient 8, barnsley 8, stockport-county 8, hull-city 7, coventry-city 6, wolverhampton-wanderers 10, rochdale 7, rotherham-county 3, bradford-park-avenue 6, southport-central 2, ashington 8, doncaster-rovers 6, wigan-borough 9, grimsby-town 8, tranmere-rovers 8, accrington-stanley 4, halifax-town 9, durham-city 5, walsall 6, new-brighton 6, crewe-alexandra 8, hartlepools-united 3, barrow 4, portsmouth 5, millwall-athletic 6, swansea-town 9, luton-town 10, bristol-rovers 10, newport-county 5, aberdare-athletic 4, merthyr-town 4, charlton-athletic 9, new-brompton 10, exeter-city 6, reading 5, southend-united 7, watford 8, afc-bournemouth 0, queens-park-rangers 6
- 1924-25: new-brighton 7, southport-central 2, bradford-park-avenue 7, lincoln-city 9, halifax-town 5, ashington 6, wigan-borough 7, grimsby-town 8, durham-city 5, barrow 4, crewe-alexandra 6, wrexham 9, accrington-stanley 3, doncaster-rovers 8, walsall 5, hartlepools-united 4, rotherham-county 5, swansea-town 7, millwall-athletic 8, newport-county 5, exeter-city 7, southend-united 10, watford 6, new-brompton 10, reading 6, charlton-athletic 9, bristol-rovers 8, aberdare-athletic 4, queens-park-rangers 7, afc-bournemouth 0, merthyr-town 5

## Gaps
- Third Division clubs and Second Division clubs 1923-24 depend on Wikidata P54 only (Chelsea's 1923-24 table reaches First Division clubs only); AFC Bournemouth: Wikidata label not found, no list page. No free page with line-ups for Third Division clubs found.
- Most men are 1865 placeholders; Wikidata births only for the clubs queried.
- lfchistory 1923-24 Liverpool pages: 8 of 42 read; the rest would add opposition men.

## Listed, not merged
- 1923-24 chelsea: Tommy Meehan: id tommy-meehan-chelsea-1865 taken: not added
- 1923-24 chelsea: Robert McNeil ~ Bob McNeil (bob-mcneil-1865): not added
- 1923-24 chelsea: Willie Brown ~ Billy Brown (billy-brown-1865): not added
- 1923-24 blackburn-rovers: Ronnie Sewell: id ronnie-sewell-blackburn-rovers-1865 taken: not added
- 1923-24 blackburn-rovers: Dave Rollo ~ David Rollo (david-rollo-1865): not added
- 1923-24 blackburn-rovers: Tom Wylie: id tom-wylie-blackburn-rovers-1865 taken: not added
- 1923-24 sheffield-united: Bill Cook ~ Billy Cook (billy-cook-1890): not added
- 1923-24 sheffield-united: Harry Johnson: id harry-johnson-sheffield-united-1865 taken: not added
- 1923-24 sunderland: Bobby Marshall: id bobby-marshall-sunderland-1865 taken: not added
- 1923-24 sunderland: Charlie Buchan ~ Charles Buchan (charlie-buchan-1891): not added
- 1923-24 bolton-wanderers: Billy Jennings ~ William Jennings (william-jennings-1865): not added
- 1923-24 bolton-wanderers: John Smith ~ Jack Smith (jack-smith-1895): not added
- 1923-24 middlesbrough: Andy Wilson: id andy-wilson-middlesbrough-1865 taken: not added
- 1923-24 middlesbrough: Tommy Urwin: id tommy-urwin-middlesbrough-1865 taken: not added
- 1923-24 preston-north-end: Tommy Hamilton ~ Tom Hamilton (tom-hamilton-1865): not added
- 1923-24 preston-north-end: Joe McCall ~ Joseph McCall (joe-mccall-1886): not added
- 1923-24 preston-north-end: Archie Rawlings ~ Archibald Rawlings (archibald-rawlings-1891): not added
- 1923-24 preston-north-end: Tommy Roberts: id tommy-roberts-preston-north-end-1865 taken: not added
- 1923-24 preston-north-end: Roland Woodhouse: id roland-woodhouse-preston-north-end-1865 taken: not added
- 1923-24 burnley: David Taylor: id david-taylor-burnley-1865 taken: not added
- 1923-24 southampton: Albert Shelley ~ Bert Shelley (bert-shelley-1899): not added
- 1923-24 southampton: Art Dominy ~ Arthur Dominy (arthur-dominy-1893): not added
- 1923-24 huddersfield-town: Tommy Wilson ~ Tom Wilson (tom-wilson-1865-2): not added
- 1923-24 notts-county: Jack Cook: id jack-cook-notts-county-1865 taken: not added
- 1923-24 everton: William Brown: id william-brown-everton-1865 taken: not added
- 1923-24 everton: David Reid: id david-reid-everton-1865 taken: not added
- 1923-24 west-bromwich-albion: Fred Reed: id fred-reed-west-bromwich-albion-1865 taken: not added
- 1923-24 newcastle-united: Wilf Low ~ Wilfred Low (wilf-low-1884): not added
- 1923-24 newcastle-united: Jimmy Low ~ James Low (james-low-1894): not added
- 1924-25 chelsea: Willie Brown ~ Billy Brown (billy-brown-1865): not added
- 1924-25 chelsea: Robert McNeil ~ Bob McNeil (bob-mcneil-1865): not added
- 1924-25 oldham-athletic: Elliot Pilkington ~ Elliott Pilkington (elliott-pilkington-1865): not added
- 1924-25 sheffield-wednesday: George Wilson: id george-wilson-sheffield-wednesday-1865 taken: not added
- 1924-25 southampton: Albert Shelley ~ Bert Shelley (bert-shelley-1899): not added
- 1924-25 southampton: Art Dominy ~ Arthur Dominy (arthur-dominy-1893): not added
- 1924-25 fulham: Alec Chaplin ~ Alex Chaplin (alex-chaplin-fulham-1892): not added
- 1924-25 stockport-county: Albert Waterall: id albert-waterall-stockport-county-1865 taken: not added
- 1924-25 hull-city: 'Jock Gibson' left out (initial/single word/nickname forename)
- 1924-25 derby-county: Harry Storer: id harry-storer-derby-county-1865 taken: not added
- 1924-25 derby-county: George Thornewell: id george-thornewell-derby-county-1865 taken: not added
- 1924-25 middlesbrough: Walter Holmes: id walter-holmes-middlesbrough-1865 taken: not added
- 1924-25 newton-heath: Joe Spence ~ Joseph Spence (joseph-spence-1865): not added
- 1923-24 liverpool: Elisha Scott: id elisha-scott-liverpool-1865 taken: not added
- 1923-24 liverpool: Bill Lacey ~ William Lacey (billy-lacey-1865): not added
- 1923-24 west-bromwich-albion: Bobby McNeal ~ Robert McNeal (bobby-mcneal-1891): not added
- 1923-24 small-heath: Alex McClure ~ Alec McClure (alec-mcclure-1865): not added
- 1923-24 newcastle-united: Billy Hampson: id billy-hampson-newcastle-united-1865 taken: not added
- 1923-24 newcastle-united: William Aitken ~ Willie Aitken (willie-aitken-1865): not added
- 1924-25 liverpool: Elisha Scott: id elisha-scott-liverpool-1865 taken: not added
- 1924-25 royal-arsenal: Sid Hoar ~ Syd Hoar (syd-hoar-1895): not added
- 1924-25 blackburn-rovers: Ronnie Sewell: id ronnie-sewell-blackburn-rovers-1865 taken: not added
- 1924-25 blackburn-rovers: Tom Wylie: id tom-wylie-blackburn-rovers-1865 taken: not added
- 1924-25 everton: Alf Harland ~ Alfie Harland in this batch: not added
- 1924-25 everton: William Brown: id william-brown-everton-1865 taken: not added
- 1924-25 everton: David Reid: id david-reid-everton-1865 taken: not added
- 1924-25 newcastle-united: Charles Spencer ~ Charlie Spencer (charlie-spencer-1899): not added
- 1924-25 sheffield-united: Dave Mercer ~ David Mercer (david-mercer-1893): not added
- 1924-25 sheffield-united: Bill Cook ~ Billy Cook (billy-cook-1890): not added
- 1924-25 sunderland: Bobby Marshall: id bobby-marshall-sunderland-1865 taken: not added
- 1924-25 sunderland: Charlie Buchan ~ Charles Buchan (charlie-buchan-1891): not added
- 1924-25 preston-north-end: Tommy Hamilton ~ Tom Hamilton (tom-hamilton-1865): not added
- 1924-25 preston-north-end: Joe McCall ~ Joseph McCall (joe-mccall-1886): not added
- 1924-25 preston-north-end: Roland Woodhouse: id roland-woodhouse-preston-north-end-1865 taken: not added
- 1924-25 huddersfield-town: Tommy Wilson ~ Tom Wilson (tom-wilson-1865-2): not added
- 1924-25 burnley: Albert Freeman ~ Bertie Freeman (bertie-freeman-burnley-1865): not added
- 1924-25 small-heath: Edward Linley ~ Ted Linley (ted-linley-1894): not added
- 1924-25 west-bromwich-albion: Fred Reed: id fred-reed-west-bromwich-albion-1865 taken: not added
- 1924-25 bolton-wanderers: John Smith ~ Jack Smith (jack-smith-1895): not added
- 1924-25 bolton-wanderers: Billy Jennings ~ William Jennings (william-jennings-1865): not added
- 1924-25 notts-county: Robert Platts ~ Bob Platts in this batch: not added
- 1924-25 aston-villa: Thomas Smart ~ Tommy Smart (tommy-smart-1865): not added
- 1924-25 west-ham-united: Syd Bishop ~ Sid Bishop (sid-bishop-1865): not added
- 1923-24 bury: Tom Adamson (Wikidata, born 1901-02-12) ~ Thomas Adamson in this batch: not added
- 1924-25 bury: Tom Adamson (Wikidata, born 1901-02-12) ~ Thomas Adamson in this batch: not added
- 1923-24 bury: Walter Amos (Wikidata, born 1899-09-03) ~ Wally Amos in this batch: not added
- 1924-25 bury: Walter Amos (Wikidata, born 1899-09-03) ~ Wally Amos in this batch: not added
- 1923-24 derby-county: Jackie Whitehouse (Wikidata, born 1897-03-04) ~ Jack Whitehouse in this batch: not added
- 1924-25 derby-county: Jackie Whitehouse (Wikidata, born 1897-03-04) ~ Jack Whitehouse in this batch: not added
- 1923-24 derby-county: James Moore (Wikidata, born 1889-05-11) ~ Jim Moore (jim-moore-derby-county-1865): not added
- 1924-25 derby-county: James Moore (Wikidata, born 1889-05-11) ~ Jim Moore (jim-moore-derby-county-1865): not added
- 1923-24 stoke: Bill Sawers (Wikidata, born 1871-06-13) ~ William Sawers (william-sawers-1865): not added
- 1924-25 stoke: Bill Sawers (Wikidata, born 1871-06-13) ~ William Sawers (william-sawers-1865): not added
- 1923-24 stoke: Tommy Howe (Wikidata, born 1892-05-06) ~ Tom Howe in this batch: not added
- 1924-25 stoke: Tommy Howe (Wikidata, born 1892-05-06) ~ Tom Howe in this batch: not added
- 1923-24 queens-park-rangers: James Birch (Wikidata, born 1888-01-01) ~ Jimmy Birch (jimmy-birch-1865): not added
- 1924-25 queens-park-rangers: James Birch (Wikidata, born 1888-01-01) ~ Jimmy Birch (jimmy-birch-1865): not added
- 1923-24 clapton-orient: Bertie Rosier (Wikidata, born 1893-03-21) ~ Bert Rosier in this batch: not added
- 1924-25 clapton-orient: Bertie Rosier (Wikidata, born 1893-03-21) ~ Bert Rosier in this batch: not added
- 1923-24 clapton-orient: John Townrow (Wikidata, born 1901-03-28) ~ Jack Townrow in this batch: not added
- 1924-25 clapton-orient: John Townrow (Wikidata, born 1901-03-28) ~ Jack Townrow in this batch: not added
- 1923-24 oldham-athletic: Leslie Adlam (Wikidata, born 1897-06-24) ~ Les Adlam in this batch: not added
- 1924-25 oldham-athletic: Leslie Adlam (Wikidata, born 1897-06-24) ~ Les Adlam in this batch: not added
- 1924-25 oldham-athletic: Robert Gillespie (Wikidata, born 1904-10-04) ~ Bob Gillespie in this batch: not added
- 1923-24 sheffield-wednesday: Robert Brown (Wikidata, born 1873-01-01) ~ Bob Brown (bob-brown-1870): not added
- 1924-25 sheffield-wednesday: Robert Brown (Wikidata, born 1873-01-01) ~ Bob Brown (bob-brown-1870): not added
- 1924-25 sheffield-wednesday: Ted Richardson (Wikidata, born 1902-07-04) ~ Eddie Richardson in this batch: not added
- 1924-25 sheffield-wednesday: William Collier (Wikidata, born 1890-12-11) ~ Bill Collier in this batch: not added
- 1923-24 southampton: Sammy Meston (Wikidata, born 1902-05-30) ~ Samuel Meston (samuel-meston-1865): not added
- 1924-25 southampton: Sammy Meston (Wikidata, born 1902-05-30) ~ Samuel Meston (samuel-meston-1865): not added
- 1923-24 bradford-city: Donald Duckett (Wikidata, born 1894-01-01) ~ Don Duckett (don-duckett-1865): not added
- 1923-24 bradford-city: Jim McLaren (Wikidata, born 1897-07-12) ~ Jimmy McLaren in this batch: not added
- 1924-25 bradford-city: Jim McLaren (Wikidata, born 1897-07-12) ~ Jimmy McLaren in this batch: not added
- 1924-25 bradford-city: John Poole (Wikidata, born 1892-01-01) ~ Jack Poole in this batch: not added
- 1923-24 coventry-city: Jack Randle (Wikidata, born 1902-08-23) ~ Jackie Randle in this batch: not added
- 1924-25 coventry-city: Jack Randle (Wikidata, born 1902-08-23) ~ Jackie Randle in this batch: not added
- 1923-24 coventry-city: Ted Winship (Wikidata, born 1901-01-01) ~ Teddy Winship in this batch: not added
- 1924-25 crystal-palace: Billy Blake (Wikidata, born 1902-01-01) ~ William Blake in this batch: not added
- 1923-24 crystal-palace: Charles Cross (Wikidata, born 1900-05-15) ~ Charlie Cross in this batch: not added
- 1924-25 crystal-palace: Charles Cross (Wikidata, born 1900-05-15) ~ Charlie Cross in this batch: not added
- 1924-25 crystal-palace: Frederick Groves (Wikidata, born 1892-05-06) ~ Fred Groves in this batch: not added
- 1924-25 burslem-port-vale: Alfred Strange (Wikidata, born 1900-04-02) ~ Alf Strange in this batch: not added
- 1923-24 burslem-port-vale: Bob Connelly (Wikidata, born 1901-01-01) ~ Robert Connelly in this batch: not added
- 1924-25 burslem-port-vale: Bob Connelly (Wikidata, born 1901-01-01) ~ Robert Connelly in this batch: not added
- 1924-25 burslem-port-vale: Tom Cooper (Wikidata, born 1904-04-09) ~ Tommy Cooper in this batch: not added
- 1923-24 newton-heath: Joe Spence (Wikidata, born 1898-12-15) ~ Joseph Spence (joseph-spence-1865): not added
- 1923-24 newton-heath: John Grimwood (Wikidata, born 1898-10-25) ~ Jack Grimwood (jack-grimwood-1865): not added
- 1924-25 newton-heath: John Grimwood (Wikidata, born 1898-10-25) ~ Jack Grimwood (jack-grimwood-1865): not added
- 1923-24 portsmouth: Reginald Davies (Wikidata, born 1897-09-30) ~ Reg Davies in this batch: not added
- 1924-25 portsmouth: Reginald Davies (Wikidata, born 1897-09-30) ~ Reg Davies in this batch: not added
- 1924-25 south-shields: Alex Trotter (Wikidata, born 1893-01-01) ~ Sandy Trotter in this batch: not added
- 1924-25 blackburn-rovers: Henry Healless (Wikidata, born 1893-02-10) ~ Harry Healless (harry-healless-1893): not added
- 1923-24 everton: Alex Troup (Wikidata, born 1895-05-04) ~ Alec Troup in this batch: not added
- 1924-25 everton: Alex Troup (Wikidata, born 1895-05-04) ~ Alec Troup in this batch: not added
- 1923-24 everton: Doug Livingstone (Wikidata, born 1898-02-25) ~ Duggie Livingstone in this batch: not added
- 1924-25 everton: Doug Livingstone (Wikidata, born 1898-02-25) ~ Duggie Livingstone in this batch: not added
- 1923-24 everton: Tom Fern (Wikidata, born 1886-04-01) ~ Tommy Fern (tommy-fern-everton-1865): not added
- 1923-24 middlesbrough: Bill Ellerington (Wikidata, born 1892-01-01) ~ William Ellerington (william-ellerington-1865): not added
- 1923-24 sunderland: John Poole (Wikidata, born 1892-01-01) ~ Jack Poole (jack-poole-sunderland-1865): not added
- 1923-24 brighton-and-hove-albion: Jimmy Hopkins ~ James Hopkins in this batch: not added
- 1924-25 brighton-and-hove-albion: Jimmy Hopkins ~ James Hopkins in this batch: not added

## Next
1. Remaining lfchistory 1923-24 pages (3552-3591) for First Division opposition men.
2. Wikipedia club season pages and further 'List of players' pages for the Third Division clubs; Wikidata queries with other label spellings (A.F.C. Bournemouth, Southport).

