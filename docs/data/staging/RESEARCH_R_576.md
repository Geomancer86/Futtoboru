# R-576: PACK D, squads 1921-22 and 1922-23 (lfchistory Liverpool pages, Wikipedia player lists)

Branch ws/R-R-576, 2026-12-04. Method of R-573 (RESEARCH_R_573.md).

## Sources (fetch tool only)
- lfchistory.net/games/3467-3507 (1921-22: Liverpool league games 31 Aug 1921 to 6 May 1922; 3466 was R-573) and 3508-3549
  (1922-23: 26 Aug 1922 to 5 May 1923; ids were consecutive and in date order in both blocks, anchored on the printed dates).
  Starting XIs of Liverpool and of the opposition (all 21 First Division opponents of each season, both fixtures).
  Where the fetch summary swapped labels (3482) the page was asked again for the headings printed above each XI.
- Wikipedia 'List of <club> players' (years at the club): Norwich City, Rochdale, Wrexham, Grimsby Town, Northampton Town,
  Chesterfield, Halifax Town, Brighton & Hove Albion, Swindon Town, Watford, Queens Park Rangers, Tranmere Rovers,
  Coventry City, Portsmouth, Luton Town, Charlton Athletic, Bristol Rovers. A span a-b places a man in seasons
  a-(a+1) .. (b-1)-b only (never extended); a man with two spans is placed by the span that covers the season.

## Rules applied
Forenames Jock/Fanny and nicknames printed instead of a forename (Tug Wilson, Tober Weston) left out; single words and initials out.
A staged man reused only when exactly one staged man of that exact name is at the club with a real birth fitting 15-45;
else a club-suffixed `first-last-club-1865` id (placeholder birth, England as the staged default, nationality unsourced).
A man whose exact name is already in that club-season squad is not added again. A staged man of the same surname at the
club with a short/long or nickname form of the first name (Bill/William, Jack/John, Jimmy/James, Sandy/Alex ...) is listed, not added.
A staged man of the exact name with a real birth outside 15-45 or two staged candidates is listed, not added.
New squad entries hold only the new men per club (fold appends per club).

## Counts
Football League clubs per season, men per club-season before > after (changed clubs, then still under 11; "after" counts
the staged squad plus this batch; Cardiff City, Nottingham Forest etc. come from the staged season.json editions):

```
1921-22 changed: tottenham-hotspur 23>25, burnley 11>17, cardiff-city 31>32, aston-villa 12>14, bolton-wanderers 12>17, newcastle-united 10>15, middlesbrough 12>15, chelsea 24>26, ardwick 13>18, sheffield-united 11>14, west-bromwich-albion 13>15, huddersfield-town 15>19, blackburn-rovers 9>15, preston-north-end 15>18, royal-arsenal 12>17, small-heath 14>18, oldham-athletic 16>18, everton 13>19, bradford-city 13>18, newton-heath 12>16, coventry-city 5>8, grimsby-town 4>6, wrexham 3>11, chesterfield-fc 5>6, halifax-town 6>7, rochdale 3>5, luton-town 11>14, queens-park-rangers 7>10, swindon-town 8>17, watford 8>11, norwich-city 0>8, charlton-athletic 8>9, northampton-town 3>9, brighton-and-hove-albion 7>13
  STILL SHORT: bradford-park-avenue 0>0, derby-county 0>0, accrington-stanley 1>1, hartlepools-united 1>1, newport-county 2>2, crewe-alexandra 3>3, durham-city 3>3, nottingham-forest 3>3, southend-united 3>3, southport-central 3>3, stalybridge-celtic 3>3, exeter-city 4>4, merthyr-town 4>4, reading 4>4, ashington 5>5, barrow 5>5, rochdale 3>5, stockport-county 5>5, chesterfield-fc 5>6, grimsby-town 4>6, notts-county 6>6, portsmouth 6>6, rotherham-county 6>6, swansea-town 6>6, aberdare-athletic 7>7, halifax-town 6>7, south-shields 7>7, coventry-city 5>8, fulham 8>8, new-brompton 8>8, norwich-city 0>8, walsall 8>8, barnsley 9>9, bury 9>9, charlton-athletic 8>9, clapton-orient 9>9, northampton-town 3>9, tranmere-rovers 9>9, wigan-borough 9>9, hull-city 10>10, leicester-fosse 10>10, millwall-athletic 10>10, queens-park-rangers 7>10
1922-23 changed: sunderland 9>13, huddersfield-town 10>18, newcastle-united 11>15, everton 12>17, aston-villa 13>14, ardwick 11>12, cardiff-city 27>30, sheffield-united 11>17, royal-arsenal 9>16, tottenham-hotspur 25>26, bolton-wanderers 15>19, blackburn-rovers 11>20, burnley 11>13, preston-north-end 9>13, small-heath 9>17, middlesbrough 9>13, chelsea 25>26, nottingham-forest 16>18, stoke 36>40, oldham-athletic 12>17, coventry-city 5>9, chesterfield-fc 5>7, halifax-town 10>11, wrexham 3>11, rochdale 4>7, grimsby-town 4>7, brighton-and-hove-albion 5>13, luton-town 7>12, northampton-town 2>8, swindon-town 5>13, watford 7>10, queens-park-rangers 7>9, charlton-athletic 9>12, norwich-city 3>12
  STILL SHORT: bradford-city 0>0, bradford-park-avenue 0>0, derby-county 0>0, newton-heath 0>0, durham-city 1>1, ashington 3>3, barrow 3>3, hartlepools-united 3>3, merthyr-town 3>3, stalybridge-celtic 3>3, crewe-alexandra 4>4, reading 4>4, southport-central 4>4, aberdare-athletic 5>5, accrington-stanley 5>5, exeter-city 5>5, south-shields 5>5, swansea-town 5>5, barnsley 6>6, millwall-athletic 6>6, newport-county 6>6, chesterfield-fc 5>7, fulham 7>7, grimsby-town 4>7, notts-county 7>7, portsmouth 7>7, rochdale 4>7, walsall 7>7, clapton-orient 8>8, northampton-town 2>8, southend-united 8>8, stockport-county 8>8, bristol-rovers 9>9, coventry-city 5>9, hull-city 9>9, queens-park-rangers 7>9, tranmere-rovers 9>9, bristol-city 10>10, leeds-united 10>10, leicester-fosse 10>10, watford 7>10, wolverhampton-wanderers 10>10
```

## Gaps
- Football League clubs 1921-22/1922-23 not covered by either source stay short (see STILL SHORT): Hartlepools, Accrington, Newport, Crewe, Durham City, Southend, Southport, Stalybridge, Exeter, Merthyr, Reading, Ashington, Barrow, Stockport, Aberdare, South Shields, Swansea, Walsall and the Second Division clubs outside the Liverpool fixtures. No Wikipedia list page (404) for Hartlepool, Exeter, Barrow, Southport, Walsall, Stockport, Millwall; Accrington, Newport, Crewe, Southend and Reading lists hold no man covering 1921-23.
- Long Wikipedia pages were read only in their first 100000 characters (fetch tool limit); alphabetical pages (Rochdale, Wrexham, Northampton, Coventry, Charlton, QPR, Bristol Rovers, Watford, Luton, Swindon, Newport, Crewe) may have rows after that cut still unread.
- Manchester United and Bradford City 1922-23 (Second Division) and Derby, Bradford PA have no source in these pages.
- lfchistory prints Clem Stephenson for Aston Villa on 3 Dec and 10 Dec 1921 and for Huddersfield from 27 Dec 1921 (pages 3482, 3483, 3487), and Tim Williamson for Arsenal 1921-22 and 1922-23 and for Middlesbrough 1922-23 (3494, 3498, 3508, 3532, 3533): staged as printed, one of each pair is probably a page error. Not corrected from memory.
- Birth years: all new men are 1865 placeholders; the births are a later sweep.

## Listed, not merged
- 1921-22 liverpool: John Bamber ~ staged ['jack-bamber-1895'] at this club (short/long or nickname form): not added
- 1921-22 liverpool: Bill Lacey ~ staged ['billy-lacey-1865'] at this club (short/long or nickname form): not added
- 1921-22 liverpool: Francis Checkland ~ staged ['frank-checkland-1865', 'frank-checkland-liverpool-1865'] at this club (short/long or nickname form): not added
- 1921-22 ardwick: Billy Meredith ~ staged ['billy-meredith-1874'] at this club (real birth, age outside 15-45 or ambiguous): not added
- 1921-22 sunderland: Charlie Buchan ~ staged ['charlie-buchan-1891'] at this club (short/long or nickname form): not added
- 1921-22 sunderland: Harry Martin ~ staged ['henry-martin-1891'] at this club (short/long or nickname form): not added
- 1921-22 sheffield-united: James McCourt ~ staged ['jimmy-mccourt-sheffield-united-1865'] at this club (short/long or nickname form): not added
- 1921-22 sheffield-united: Dave Mercer ~ staged ['david-mercer-1893'] at this club (short/long or nickname form): not added
- 1921-22 chelsea: Jimmy Molyneux ~ staged ['jim-molyneux-1865'] at this club (short/long or nickname form): not added
- 1921-22 chelsea: Bobby McNeil ~ staged ['bob-mcneil-1865'] at this club (short/long or nickname form): not added
- 1921-22 chelsea: Jimmy Croal ~ staged ['james-croal-1885'] at this club (short/long or nickname form): not added
- 1921-22 preston-north-end: Tommy Hamilton ~ staged ['tom-hamilton-1865'] at this club (short/long or nickname form): not added
- 1921-22 preston-north-end: Sandy Doolan ~ staged ['alex-doolan-1865'] at this club (short/long or nickname form): not added
- 1921-22 preston-north-end: Joe McCall ~ staged ['joe-mccall-1886'] at this club (short/long or nickname form): not added
- 1921-22 preston-north-end: Archie Rawlings ~ staged ['archibald-rawlings-1891'] at this club (short/long or nickname form): not added
- 1921-22 everton: George Brewster ~ staged ['george-brewster-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 everton: Stan Fazackerley ~ staged ['stan-fazackerley-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 everton: Stan Davies ~ staged ['stan-davies-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 middlesbrough: William Ellerington ~ staged ['bill-ellerington-1865'] at this club (short/long or nickname form): not added
- 1921-22 aston-villa: Thomas Smart ~ staged ['tommy-smart-1865'] at this club (short/long or nickname form): not added
- 1921-22 aston-villa: Lew Price ~ staged ['lew-price-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 newton-heath: John Mew ~ staged ['jack-mew-1865', 'jack-mew-newton-heath-1865'] at this club (short/long or nickname form): not added
- 1921-22 newton-heath: John Silcock ~ staged ['jack-silcock-1865', 'jack-silcock-newton-heath-1865'] at this club (short/long or nickname form): not added
- 1921-22 newton-heath: Joe Myerscough ~ staged ['joe-myerscough-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 newton-heath: Joseph Spence ~ staged ['joe-spence-1865'] at this club (short/long or nickname form): not added
- 1921-22 newton-heath: Ted Partridge ~ staged ['ted-partridge-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 newcastle-united: Billy McCracken ~ staged ['william-mccracken-1883'] at this club (short/long or nickname form): not added
- 1921-22 newcastle-united: Wilf Low ~ staged ['wilf-low-1884'] at this club (short/long or nickname form): not added
- 1921-22 huddersfield-town: Tommy Wilson ~ staged ['tom-wilson-1865-2'] at this club (short/long or nickname form): not added
- 1921-22 bradford-city: Algernon Wilkinson ~ staged ['algernon-wilkinson-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 bradford-city: Tom Robb ~ staged ['tommy-robb-bradford-city-1865'] at this club (short/long or nickname form): not added
- 1921-22 small-heath: Jack Whitehouse ~ staged ['jackie-whitehouse-1897', 'jackie-whitehouse-small-heath-1897'] at this club (short/long or nickname form): not added
- 1921-22 small-heath: George Davies ~ staged ['george-davies-1900', 'george-davies-small-heath-1900'] at this club (real birth, age outside 15-45 or ambiguous): not added
- 1921-22 small-heath: Joseph Roulson ~ staged ['joe-roulson-1865'] at this club (short/long or nickname form): not added
- 1921-22 royal-arsenal: John Graham ~ staged ['jack-graham-1873'] at this club (short/long or nickname form): not added
- 1921-22 royal-arsenal: Reginald Boreham ~ staged ['reg-boreham-royal-arsenal-1865'] at this club (short/long or nickname form): not added
- 1921-22 blackburn-rovers: Ernest Hawksworth ~ staged ['ernest-hawksworth-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 bolton-wanderers: Ted Vizard ~ staged ['ted-vizard-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1921-22 liverpool: Bill Cunningham ~ staged ['willie-cunningham-1865'] at this club (short/long or nickname form): not added
- 1921-22 oldham-athletic: Reginald Freeman ~ staged ['reg-freeman-oldham-athletic-1865'] at this club (short/long or nickname form): not added
- 1921-22 oldham-athletic: Elliott Pilkington ~ staged ['elliot-pilkington-1865'] at this club (short/long or nickname form): not added
- 1921-22 burnley: Eddie Mosscrop ~ staged ['eddie-mosscrop-1892'] at this club (short/long or nickname form): not added
- 1921-22 west-bromwich-albion: Bobby McNeal ~ staged ['bobby-mcneal-1891'] at this club (short/long or nickname form): not added
- 1922-23 liverpool: Bill Lacey ~ staged ['billy-lacey-1865'] at this club (short/long or nickname form): not added
- 1922-23 royal-arsenal: Clem Voysey ~ staged ['clem-voysey-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1922-23 royal-arsenal: Reginald Boreham ~ staged ['reg-boreham-royal-arsenal-1865'] at this club (short/long or nickname form): not added
- 1922-23 sunderland: Charlie Buchan ~ staged ['charlie-buchan-1891'] at this club (short/long or nickname form): not added
- 1922-23 preston-north-end: Tommy Hamilton ~ staged ['tom-hamilton-1865'] at this club (short/long or nickname form): not added
- 1922-23 preston-north-end: George Speak ~ staged ['george-speak-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1922-23 preston-north-end: Joe McCall ~ staged ['joe-mccall-1886'] at this club (short/long or nickname form): not added
- 1922-23 preston-north-end: James Ferris ~ staged ['jimmy-ferris-preston-north-end-1865'] at this club (short/long or nickname form): not added
- 1922-23 preston-north-end: Archie Rawlings ~ staged ['archibald-rawlings-1891'] at this club (short/long or nickname form): not added
- 1922-23 preston-north-end: Sandy Doolan ~ staged ['alex-doolan-1865'] at this club (short/long or nickname form): not added
- 1922-23 burnley: Eddie Mosscrop ~ staged ['eddie-mosscrop-1892'] at this club (short/long or nickname form): not added
- 1922-23 aston-villa: Thomas Smart ~ staged ['tommy-smart-1865'] at this club (short/long or nickname form): not added
- 1922-23 newcastle-united: Wilf Low ~ staged ['wilf-low-1884'] at this club (short/long or nickname form): not added
- 1922-23 newcastle-united: William Aitken ~ staged ['willie-aitken-1865', 'willie-aitken-newcastle-united-1865'] at this club (short/long or nickname form): not added
- 1922-23 nottingham-forest: Jackie Belton ~ staged ['jackie-belton-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1922-23 oldham-athletic: Reginald Freeman ~ staged ['reg-freeman-oldham-athletic-1865'] at this club (short/long or nickname form): not added
- 1922-23 oldham-athletic: Elliott Pilkington ~ staged ['elliot-pilkington-1865'] at this club (short/long or nickname form): not added
- 1922-23 liverpool: John Bamber ~ staged ['jack-bamber-1895'] at this club (short/long or nickname form): not added
- 1922-23 chelsea: Fred Linfoot ~ staged ['frederick-linfoot-1865', 'frederick-linfoot-chelsea-1865'] at this club (short/long or nickname form): not added
- 1922-23 chelsea: Jimmy Armstrong ~ staged ['james-armstrong-chelsea-1865'] at this club (short/long or nickname form): not added
- 1922-23 chelsea: Bobby McNeil ~ staged ['bob-mcneil-1865'] at this club (short/long or nickname form): not added
- 1922-23 middlesbrough: William Ellerington ~ staged ['bill-ellerington-1865'] at this club (short/long or nickname form): not added
- 1922-23 west-bromwich-albion: William Adams ~ staged ['billy-adams-west-bromwich-albion-1865'] at this club (short/long or nickname form): not added
- 1922-23 west-bromwich-albion: Bobby McNeal ~ staged ['bobby-mcneal-1891'] at this club (short/long or nickname form): not added
- 1922-23 blackburn-rovers: Richard Walmsley ~ staged ['richard-walmsley-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1922-23 bolton-wanderers: Billy Jennings ~ staged ['william-jennings-1865'] at this club (short/long or nickname form): not added
- 1922-23 bolton-wanderers: John Smith ~ staged ['jack-smith-1895'] at this club (short/long or nickname form): not added
- 1922-23 bolton-wanderers: Ted Vizard ~ staged ['ted-vizard-1865'] at this club (placeholder/ambiguous/age): new club-suffixed id used
- 1922-23 blackburn-rovers: David Rollo ~ staged ['dave-rollo-blackburn-rovers-1865'] at this club (short/long or nickname form): not added
- 1922-23 sheffield-united: Bill Cook ~ staged ['billy-cook-1890'] at this club (short/long or nickname form): not added
- 1922-23 sheffield-united: Dave Mercer ~ staged ['david-mercer-1893'] at this club (short/long or nickname form): not added
- 1922-23 huddersfield-town: Tommy Wilson ~ staged ['tom-wilson-1865-2'] at this club (short/long or nickname form): not added
- 1922-23 stoke: Valentine Rouse ~ staged ['val-rouse-stoke-1865'] at this club (short/long or nickname form): not added
- 1921-22 queens-park-rangers: James Birch ~ staged ['jimmy-birch-1865'] at this club (short/long or nickname form): not added
- 1921-22 queens-park-rangers: John Gregory ~ staged ['jack-gregory-1865'] at this club (short/long or nickname form): not added
- 1922-23 queens-park-rangers: James Birch ~ staged ['jimmy-birch-1865'] at this club (short/long or nickname form): not added
- 1922-23 queens-park-rangers: John Gregory ~ staged ['jack-gregory-1865'] at this club (short/long or nickname form): not added
- 1921-22 tranmere-rovers: Tommy Stuart ~ staged ['tom-stuart-1893'] at this club (short/long or nickname form): not added
- 1922-23 tranmere-rovers: Tommy Stuart ~ staged ['tom-stuart-1893'] at this club (short/long or nickname form): not added
- 1922-23 charlton-athletic: Fred Wood ~ staged ['freddy-wood-1889'] at this club (short/long or nickname form): not added
## Next
- R-576b: Wikipedia list pages for the remaining Third Division clubs (second read at offset 100000), clubs without a list page via club history sites.
- lfchistory pages for 1920-21 and 1923-24+ Liverpool seasons (opposition XIs).

## Fold (R-576, 2026-12-04)
- `incoming/R-576/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 76 new, 0 identical, 63 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 1 new, 0 identical, 33 differing, 33 squads unioned
- `seasons/1922-23/squads.json`: 0 new, 0 identical, 34 differing, 34 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `andrew-young-royal-arsenal-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bertie-davies-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bertie-denyer-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bertram-goode-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-jennings-luton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-pease-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-wareing-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-williams-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-archer-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-graham-luton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-bradbrook-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-dennington-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-smith-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `clem-voysey-royal-arsenal-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dave-rogers-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dickie-dale-small-heath-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `elias-ashurst-small-heath-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-mckenna-grimsby-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fred-herbert-coventry-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-coomber-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-godding-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-martin-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-sapsford-preston-north-end-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-savage-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-stephenson-aston-villa-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-brough-stoke-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-jenkins-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-johnson-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-nightingale-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-thompson-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-warner-ardwick-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jackie-belton-nottingham-forest-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-stoakes-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jerry-best-coventry-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-carmichael-grimsby-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-dougall-coventry-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-evans-cardiff-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-walker-luton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-waugh-sheffield-united-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joe-hannah-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-blair-oldham-athletic-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-bradford-small-heath-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kenny-campbell-stoke-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maurice-webster-middlesbrough-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `noel-edwards-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `phil-hope-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `reggie-cooper-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rob-millar-luton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-dennison-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sam-austin-norwich-city-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ted-nash-swindon-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ted-regan-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ted-vizard-bolton-wanderers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-jeffs-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-cook-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-matthias-wrexham-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wally-clark-small-heath-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wally-little-brighton-and-hove-albion-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `walter-tinsley-nottingham-forest-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wilf-chadwick-everton-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wilf-gillow-grimsby-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-lockett-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `willie-watson-northampton-town-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `bradford-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `brighton-and-hove-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `cardiff-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `charlton-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `chesterfield-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `coventry-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `halifax-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `huddersfield-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `middlesbrough` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `northampton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `oldham-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `queens-park-rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `rochdale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `swindon-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `watford` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1921-22/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `brighton-and-hove-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `cardiff-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `charlton-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `chesterfield-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `coventry-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `halifax-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `huddersfield-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `middlesbrough` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `northampton-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `norwich-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `oldham-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `queens-park-rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `rochdale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `swindon-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `watford` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1922-23/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
