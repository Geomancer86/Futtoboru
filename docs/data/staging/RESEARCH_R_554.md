# R-554: PACK C, squads 1914-15 (League clubs)

Branch ws/R-R-554, 2026-12-04. Participants: the 40 League clubs (First + Second Division) of staged seasons/1914-15/season.json. Method of R-549/R-551.

## Sources (fetch tool, free)
- lfchistory.net/games/3996-4033: all 38 Liverpool 1914-15 league games (3996 = 2 Sep 1914 v Bolton, 4033 = 24 Apr 1915 v Oldham); opposition XI for each First Division club, and Liverpool's own men. Names as printed; typo `Willilam Carr` left out.
- bounder.friardale.co.uk/Results/1914.htm: 46 Chelsea matches (league, FA Cup rounds, final), both XIs; Chelsea men and First Division / Arsenal / Manchester City opponents to their clubs. Swindon Town (non-League) left out. Chelsea names taken from this page (full forms); the short forms lfchistory prints for Chelsea (Jimmy Molyneux, Bobby McNeil...) not added.
- footballandthefirstworldwar.org `<club>-squad-1914-15` pages (the site's per-club 1914/15 squad tables, players with positions/apps): fetched for the 19 Second Division clubs (Bury, Fulham, Stockport, Forest, Leicester, Glossop, Lincoln, Grimsby, Leeds, Hull, Orient, Blackpool, Bristol City, Barnsley, Wolves, Preston, Huddersfield, Arsenal, Birmingham, Derby). The club results pages (`-results-`) print fixtures only, no line-ups. URLs per club are in each squad row's notes. The First Division clubs' squad pages were not fetched (line-ups already give 14-30 men each).
- Wikidata SPARQL (query.wikidata.org, fetch tool): full `p:P54/ps:P54` statements with start AND end dates covering 1914-15, club label equal to the club, birth `P569`; used only where the Wikidata label equals the printed name and Wikidata has one birth for the man. Wikidata gives only the year (1 Jan) for many: staged as the year (`born: "1889"`). Rows with two different Wikidata births (Michael Dowling, Jack Goldsborough, Pat Burke, Sam Hardy, Lot Jones, Fred Howard, George Anderson, Ralph Rodgerson, Elisha Scott, Tom Miller, Jimmy Revill, Jimmy Campbell, George Livingstone), `Sam Anderson` (1801), Freddy Capper (1911), and a label that differs from the printed name were not staged. Births only for new men; reused staged men were not touched (R-553).
- footballandthefirstworldwar.org prints nothing for 1912-13 or 1913-14: the club pages (checked Stockport County) link a 1914/15 squad and results page only. Task part (2) therefore not possible from this site; the short Second Division clubs of 1912-14 stay as in RESEARCH_R_549.md.

## Rules applied
As R-549: nickname forenames (Jock, Fanny, Blakey), initials (L Brooks, G.A Dawson) and single words left out; a staged man reused only when exactly one staged man of that exact name is in the club's squads (any season) and a real birth fits 15-45; a short/long form of a name already staged at the club, or both printed in this batch (longer form wins), is listed not added; new men get first-last-birthyear (club-suffixed when taken).

## Sourced men per club, 1914-15, before -> after
ardwick 26->30; aston-villa 15->22; barnsley 0->20; blackburn-rovers 0->16; blackpool 0->21; bolton-wanderers 0->19; bradford-city 0->18; bradford-park-avenue 0->16; bristol-city 0->24; burnley 0->14; bury 0->21; chelsea 11->21; clapton-orient 0->20; derby-county 0->18; everton 0->15; fulham 0->25; glossop-north-end 0->19; grimsby-town 0->23; huddersfield-town 25->26; hull-city 0->18; leeds-city 0->28; leicester-fosse 0->23; lincoln-city 0->22; liverpool 22->23; middlesbrough 0->18; newcastle-united 0->18; newton-heath 12->22; nottingham-forest 0->21; notts-county 0->16; oldham-athletic 0->16; preston-north-end 0->24; royal-arsenal 0->24; sheffield-united 21->22; sheffield-wednesday 0->15; small-heath 23->27; stockport-county 0->25; sunderland 0->14; tottenham-hotspur 0->19; west-bromwich-albion 0->22; wolverhampton-wanderers 0->24

Still short (< 11): none.

## Listed, not merged
- 1914-15 ardwick: Ted Hughes ~ teddy-hughes-ardwick-1865 (short/long form of one surname in this batch): not added
- 1914-15 aston-villa: Charles Wallace ~ charlie-wallace-1865 (short/long form of one surname in this batch): not added
- 1914-15 aston-villa: William Morris ~ staged bill-morris-1865 at this club: not added
- 1914-15 aston-villa: Harry Edgley ~ harold-edgley-1865 (short/long form of one surname in this batch): not added
- 1914-15 aston-villa: Tommy Lyons ~ staged tom-lyons-1865 at this club: not added
- 1914-15 barnsley: Jack Bethune ~ staged john-bethune-1888 at this club: not added
- 1914-15 blackburn-rovers: 'Jock Simpson' left out (initial/single word/nickname forename)
- 1914-15 blackpool: 'L Brooks' left out (initial/single word/nickname forename)
- 1914-15 bolton-wanderers: Billy Jennings ~ staged william-jennings-1865 at this club: not added
- 1914-15 bolton-wanderers: Alex Donaldson ~ alec-donaldson-1865 (short/long form of one surname in this batch): not added
- 1914-15 bradford-city: 'Jock Ewart' left out (initial/single word/nickname forename)
- 1914-15 bradford-park-avenue: 'Jock Stirling' left out (initial/single word/nickname forename)
- 1914-15 bristol-city: Fred Chapple ~ staged frederick-chapple-1880 at this club: not added
- 1914-15 bristol-city: John Picken ~ staged jack-picken-bristol-city-1880 at this club: not added
- 1914-15 burnley: Bertie Freeman ~ staged bert-freeman-1865 at this club: not added
- 1914-15 burnley: David Taylor: 2 staged men of that name at this club, skipped
- 1914-15 burnley: Tommy Boyle ~ staged tommy-boyle-1865 at this club: not added
- 1914-15 bury: 'Jock Goldie' left out (initial/single word/nickname forename)
- 1914-15 chelsea: William Bridgeman ~ staged billy-bridgeman-1865 at this club: not added
- 1914-15 chelsea: Frederick Taylor ~ staged fred-taylor-1865 at this club: not added
- 1914-15 chelsea: Wally Bettridge ~ staged walter-bettridge-1865 at this club: not added
- 1914-15 chelsea: James Molyneux ~ staged jim-molyneux-1865 at this club: not added
- 1914-15 chelsea: Robert Thomson ~ staged bob-thomson-1865 at this club: not added
- 1914-15 chelsea: Robert McNeil ~ staged bob-mcneil-1865 at this club: not added
- 1914-15 chelsea: Andrew Walker ~ staged andy-walker-1865 at this club: not added
- 1914-15 chelsea: James Sharp ~ staged jimmy-sharp-1865 at this club: not added
- 1914-15 chelsea: Jimmy Croal ~ staged james-croal-1885 at this club: not added
- 1914-15 chelsea: Tom Logan ~ staged thomas-logan-1865 at this club: not added
- 1914-15 clapton-orient: Richard McFadden ~ staged dickie-mcfadden-1865 at this club: not added
- 1914-15 derby-county: Jimmy Bagshaw ~ staged james-bagshaw-1865 at this club: not added
- 1914-15 derby-county: Bob Waugh ~ staged robert-waugh-derby-county-1865 at this club: not added
- 1914-15 everton: 'Jock Maconnachie' left out (initial/single word/nickname forename)
- 1914-15 everton: Tommy Fleetwood ~ staged tom-fleetwood-1865 at this club: not added
- 1914-15 everton: Bob Thompson ~ staged robert-thompson-1865 at this club: not added
- 1914-15 everton: Tom Fern ~ tommy-fern-1865 (short/long form of one surname in this batch): not added
- 1914-15 glossop-north-end: 'Blakey Martin' left out (initial/single word/nickname forename)
- 1914-15 glossop-north-end: 'G.A Dawson' left out (initial/single word/nickname forename)
- 1914-15 grimsby-town: Willie Andrews ~ staged billy-andrews-grimsby-town-1886 at this club: not added
- 1914-15 grimsby-town: John Scott ~ staged jackie-scott-1933 at this club: not added
- 1914-15 huddersfield-town: Willie McLaren ~ staged william-mclaren-1865 at this club: not added
- 1914-15 huddersfield-town: Tom Elliott ~ staged thomas-elliott-1865 at this club: not added
- 1914-15 liverpool: Robert Crawford ~ staged bob-crawford-1865 at this club: not added
- 1914-15 liverpool: Wilf Bartrop ~ staged wilfred-bartrop-1865 at this club: not added
- 1914-15 liverpool: Bill Lacey ~ staged billy-lacey-1865 at this club: not added
- 1914-15 newcastle-united: Jimmy Spink ~ james-spink-1865 (short/long form of one surname in this batch): not added
- 1914-15 newcastle-united: 'Jock Finlay' left out (initial/single word/nickname forename)
- 1914-15 newcastle-united: James Hay ~ jimmy-hay-1865 (short/long form of one surname in this batch): not added
- 1914-15 newcastle-united: Wilf Low ~ staged wilf-low-1884 at this club: not added
- 1914-15 newton-heath: Jim Montgomery ~ james-montgomery-1865 (short/long form of one surname in this batch): not added
- 1914-15 newton-heath: Pat O'Connell ~ staged patrick-o-connell-1887 at this club: not added
- 1914-15 notts-county: Dick Allsebrook ~ richard-allsebrook-1892 (short/long form of one surname in this batch): not added
- 1914-15 preston-north-end: Bill Henderson ~ staged william-henderson-preston-north-end-1865 at this club: not added
- 1914-15 preston-north-end: Jim MacAuley ~ staged james-macauley-preston-north-end-1865 at this club: not added
- 1914-15 preston-north-end: Joe McCall ~ staged joe-mccall-1886 at this club: not added
- 1914-15 royal-arsenal: 'Jock Rutherford' left out (initial/single word/nickname forename)
- 1914-15 sheffield-united: Frederick Hawley ~ staged fred-hawley-1865 at this club: not added
- 1914-15 sheffield-united: Jim Simmons ~ staged jimmy-simmons-1865 at this club: not added
- 1914-15 sheffield-united: Bobby Evans ~ robert-evans-1865 (short/long form of one surname in this batch): not added
- 1914-15 sheffield-united: Bill Cook ~ staged billy-cook-1890 at this club: not added
- 1914-15 sheffield-wednesday: Robert McSkimming ~ staged bob-mcskimming-1865 at this club: not added
- 1914-15 sheffield-wednesday: Teddy Glennon ~ staged ted-glennon-1865 at this club: not added
- 1914-15 sheffield-wednesday: Andy Wilson ~ andrew-wilson-1879 (short/long form of one surname in this batch): not added
- 1914-15 small-heath: Charles Duncan ~ staged charlie-duncan-1865 at this club: not added
- 1914-15 small-heath: Jim Bumphrey ~ staged james-bumphrey-1865 at this club: not added
- 1914-15 small-heath: Alex McClure ~ staged alec-mcclure-1865 at this club: not added
- 1914-15 small-heath: Willie Robb ~ staged william-robb-1865 at this club: not added
- 1914-15 small-heath: Billy Ball ~ staged william-ball-1865 at this club: not added
- 1914-15 sunderland: Charlie Thomson: 2 staged men of that name at this club, skipped
- 1914-15 sunderland: Charlie Buchan ~ staged charlie-buchan-1891 at this club: not added
- 1914-15 sunderland: Harry Martin ~ staged henry-martin-1865-2 at this club: not added
- 1914-15 tottenham-hotspur: Edward Lightfoot ~ staged teddy-lightfoot-1865 at this club: not added
- 1914-15 tottenham-hotspur: 'Fanny Walden' left out (initial/single word/nickname forename)
- 1914-15 tottenham-hotspur: Bobby Steel ~ staged robert-steel-1865 at this club: not added
- 1914-15 west-bromwich-albion: Bobby McNeal ~ staged bobby-mcneal-1891 at this club: not added

## Unsure
- lfchistory prints `Robert Abrams` for Chelsea (13 Feb 1915) where friardale prints `Lol Abram` in the same slot: different first names, treated as different spellings of one surname and not added.
- lfchistory `Frank Jefferies` (Everton, 3 Oct 1914) v friardale `Frank Jefferis`: spelling variant, only Jefferis added (Wikidata label).
- `Nils Middleboe` (lfchistory) v `Nils Middelboe` (friardale, Wikidata): only Middelboe added.
- A man who moved clubs in 1914-15 (Bob Hewison Newcastle then Leeds; Billy Jennings Bolton and Notts County `Bill Jennings`) is staged separately under each club.

## Next
1. footballandthefirstworldwar.org squad pages of the 20 First Division clubs for fuller 1914-15 squads (apps and positions printed).
2. Births for the remaining 1865 placeholders of 1914-15 (Wikidata P54 where the label equals the printed name; player articles).
3. 1912-14 Second Division short clubs need a different free source (club history sites; this site has no pre-1914 pages).

## Fold (R-554, 2026-12-04)
- `incoming/R-554/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 318 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 32 new, 0 identical, 8 differing, 8 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1914-15/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `huddersfield-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
