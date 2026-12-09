# R-594: births for the 1865-placeholder men of the 1925-26 squads (PACK E start state)

Branch `ws/R-R-594`, 2026-12-04. Sonnet lane. Method of R-557/R-561.

## Method
- Placeholder men listed by script (people.json `born` 1865, in a squad of `seasons/1925-26/squads.json`): 807 men in 86 clubs (list per club below). Foreign clubs: 10 clubs, 69 men (club-label filter used; LONGA not queried; only Ferencvaros Q1243412 hit, two births, not written; AS Valentigney Q63375636 hit without a usable birth).
- Wikidata SPARQL (fetch tool, 14 queries of ~50-85 names (first 3 by name list, then name+club pairs), club filter by club-label substring of the staged club: Manchester United = newton-heath, Manchester City = ardwick, Arsenal = royal-arsenal, Birmingham = small-heath, Leicester City = leicester-fosse, Leyton Orient = clapton-orient, Bradford (Park Avenue) = bradford-park-avenue): `?i rdfs:label ?n` (exact staged name, `@en`), full statements `p:P54/ps:P54` (club label holds the staged club), `p:P569/ps:P569`. A row counts only when the item is the only one holding that name at that club, it has one birth statement, there is one staged man of that name at the club, and the birth gives age 15-45 in every season the staged id appears in any squad (script over all seasons/*/squads.json). `-01-01` is written as year only. Source = the Wikidata item URL.
- Applied to a scratch copy of people.json and run `tools/data/squad_age_check.py`: implausible 0 (people.json restored).
- No player articles were fetched in this lane: the Wikidata misses (nickname/short labels and men without an item) stay placeholders.

## Result
- `proposed/staging_corrections.json`: 219 `born` rows + 219 `confidence` placeholder -> unverified rows (`old` copied by script).
- Per club (done / placeholder men): queens-park-rangers 2/36, wrexham 6/27, newton-heath 8/18, chelsea 5/18, barrow 2/17, rochdale 3/15, rotherham-united 1/14, walsall 2/14, liverpool 9/13, burnley 10/13, nottingham-forest 3/13, fulham 5/13, preston-north-end 3/13, stockport-county 3/13, middlesbrough 7/13, southport-central 1/13, notts-county 1/12, leeds-united 3/12, sunderland 5/12, bury 2/12, clapton-orient 3/12, south-shields 2/12, wolverhampton-wanderers 4/12, coventry-city 0/12, hartlepools-united 1/12, as-valentigney 0/11, longa 0/11, west-bromwich-albion 6/11, swansea-town 3/11, bradford-park-avenue 1/11, halifax-town 1/11, durham-city 1/11, wigan-borough 0/11, fc-bern 0/10, leicester-fosse 7/10, bradford-city 5/10, barnsley 2/10, hull-city 4/10, oldham-athletic 4/10, portsmouth 1/10, derby-county 3/10, crewe-alexandra 1/10, accrington-stanley 0/10, bolton-wanderers 1/9, fk-austria-wien 0/9, west-ham-united 4/9, blackburn-rovers 5/9, brighton-and-hove-albion 5/9, northampton-town 1/9, ashington 1/9, new-brighton 1/9, everton 4/8, sheffield-united 5/8, burslem-port-vale 4/8, sheffield-wednesday 6/8, st-mirren 0/7, cardiff-city 0/7, stoke 5/7, blackpool 5/7, crystal-palace 4/7, swindon-town 1/7, ferencvarosi-tc 0/6, newcastle-united 1/6, aston-villa 4/6, darlington 5/6, luton-town 0/6, watford 2/6, juventus 0/5, bologna-fc-1909 0/5, grasshopper-club-zurich 0/5, sparta-prague 0/5, royal-arsenal 3/5, small-heath 3/5, norwich-city 2/5, charlton-athletic 1/5, tottenham-hotspur 4/4, plymouth-argyle 2/4, grimsby-town 4/4, chesterfield-fc 2/3, huddersfield-town 0/2, olympique-de-marseille 0/2, doncaster-rovers 2/2, aberdare-athletic 0/2, ardwick 1/1, celtic 0/1, southampton 1/1.
- Placeholders left: 588 of 807.

## Two-birth items skipped (more than one birth statement on the item, or two items hold the club; not written)
- `arpad-potz-nagy-1865` (ferencvarosi-tc): two births 1890-11-17,1893-11-17 {'Q1243412'}
- `james-mccrae-newton-heath-1865` (newton-heath): two births 1894-09-02,1894-10-02 {'Q978320'}
- `joe-astley-newton-heath-1865` (newton-heath): two births 1899-01-01,1899-04-01 {'Q6208408'}
- `len-hughes-burnley-1865` (burnley): two births 1899-01-01,1899-02-27 {'Q6521823'}
- `jimmy-porter-bury-1865` (bury): two births 1901-01-01,1901-07-31 {'Q61480571'}
- `tommy-gale-barnsley-1865` (barnsley): two births 1895-01-01,1895-10-12 {'Q60685169'}
- `albert-newton-barnsley-1865` (barnsley): two births 1894-01-01,1894-03-13 {'Q62056656'}
- `frank-penn-fulham-1865` (fulham): two births 1896-01-01,1896-04-05 {'Q5488959'}
- `cyril-hunter-south-shields-1865` (south-shields): two births 1898-01-01,1898-02-08 {'Q18715764'}
- `tom-gillespie-preston-north-end-1865` (preston-north-end): two births 1901-01-01,1901-02-28 {'Q7815932'}
- `joe-sykes-swansea-town-1865` (swansea-town): two births 1898-01-01,1898-01-08 {'Q25238477'}
- `sam-johnson-stoke-1865` (stoke): two births 1901-01-01,1901-10-19 {'Q7407705'}
- `sandy-cochrane-middlesbrough-1865` (middlesbrough): two births 1900-08-08,1903-01-01 {'Q7417200'}
- `syd-reid-luton-town-1865` (luton-town): age [('1922-23', -78), ('1925-26', -75)] {'Q7659721'}
- `joe-spottiswood-queens-park-rangers-1865` (queens-park-rangers): two births 1893-01-01,1893-03-16 {'Q6212466'}
- `billy-smith-rochdale-1865` (rochdale): two items hold club {'Q1179736', 'Q4913320'}
- `tom-lilley-hartlepools-united-1865` (hartlepools-united): two births 1899-12-13,1900-01-01 {'Q7816588'}

## Possible conflations (written, but check)
- One Wikidata item written to two staged ids (one man at two clubs in 1925-26, merge candidates): `jimmy-gill-blackpool-1865` + `jimmy-gill-derby-county-1865` (Q6200187, 1894-11-09), `albert-pape-newton-heath-1865` + `albert-pape-fulham-1865` (Q4710960, 1897-06-13), `tommy-walker-bradford-city-1865` + `tommy-walker-sheffield-wednesday-1865` (Q16073484, year 1903).
- Not written, age implausible: `syd-reid-luton-town-1865` (Q7659721 holds Luton Town but is born 2000: a namesake of a 1920s man).
- Namesake items kept apart: Tommy Roberts Q7819810 (Tottenham/Burnley, 1895) written for the Burnley id only; Q7819808 (Blackburn, b. 1927) is another man. Harry Hooper: Leicester Q5669794 (1900) written; West Ham Q219348 (b. 1933) is another man. George Taylor (West Ham Q19325836, b. 1920), Jimmy Walsh (Leicester Q6201494, b. 1930; Liverpool Q6201491, 1901 written), Tom Smith (Leicestershire cricketer Q7817619) not used.
- Same-name staged men at two clubs where only one club hit: not written for the other.

## Gaps / next
1. Misses (Wikidata has no item with the exact staged name at the club): mostly short names and men without an item. A player-article pass (full name equals staged name, career box covers 1925-26) per club: Wrexham, QPR, Burnley, Nottingham Forest, Preston, Walsall are the biggest.
2. Foreign clubs (69 men) with the club's own Wikipedia squad pages.
3. Two-birth items: read the player article for one decision (list above).

## Fold (R-594, 2026-12-04)
- `incoming/R-594/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 438 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
