# R-97: births via Wikidata for the 1865 placeholders at British and Irish clubs (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-97`: 0 errors. Model: Sonnet. Fetch tool only (query.wikidata.org SPARQL, no curl, no bot check met).

## Method
- Scope: every staged person still at `confidence: placeholder` / born 1865 who sits in a squad of an English, Scottish, Welsh or Irish club (3119 men, 86 clubs). A throwaway script (job temp dir, not committed) listed them with their clubs and surnames.
- One SPARQL query per club group (all footballers with member-of-sports-team = the club item, born 1850-1899, with birth-date precision and the English Wikipedia article); the rows were filtered to the staged surnames of those clubs, then matched by surname + first name or diminutive + the club in the man's club list. Only unambiguous matches are applied. Club items used: the club's own item (Ardwick = Manchester City, Newton Heath = Manchester United, Royal Arsenal = Arsenal, Leicester Fosse = Leicester City, Loughborough Town = Loughborough F.C., Burslem Port Vale = Port Vale).
- Checks before a man is applied: no two different Wikidata men for the same staged id; the Wikipedia article title year (the "born 18xx" disambiguator) equals the Wikidata year; no conflicting day-level dates in Wikidata; the man is at least 15 at his first staged season and at most 46 at his last. Birth precision is kept: year only, year-month, or full date.
- Country: the birthplace item's P131 chain (England, Scotland, Wales, Northern Ireland) for each matched man; a `country` correction only where it differs from the staged value.

## Output
- `proposed/staging_corrections.json`: 507 men (1077 rows: born 507, confidence placeholder -> unverified 507, country 63). Born: 320 full date, 23 year-month, 164 year only.
- `proposed/dedupe.json`: 108 certain pairs (same name or diminutive, the same Wikidata man with a full or month birth date, never in the same season squad; or the same name and date as an already dated staged id, which is then the keep).

## Matches applied per club (staged placeholders in squads -> births found)
| Club | placeholders | births applied |
|---|---|---|
| liverpool | 71 | 49 |
| ardwick | 149 | 46 |
| newton-heath | 59 | 31 |
| tottenham-hotspur | 38 | 26 |
| celtic | 70 | 21 |
| queens-park | 125 | 20 |
| rangers | 100 | 19 |
| burslem-port-vale | 70 | 19 |
| huddersfield-town | 21 | 17 |
| bradford-city | 30 | 16 |
| queens-park-rangers | 61 | 16 |
| st-mirren | 126 | 14 |
| raith-rovers | 55 | 12 |
| oldham-athletic | 21 | 12 |
| third-lanark | 111 | 11 |
| barnsley | 14 | 11 |
| dundee | 99 | 10 |
| hibernian | 109 | 10 |
| newcastle-united | 59 | 10 |
| clyde | 128 | 10 |
| partick-thistle | 98 | 9 |
| sunderland | 13 | 8 |
| greenock-morton | 95 | 8 |
| heart-of-midlothian | 235 | 7 |
| dumbarton | 42 | 7 |
| airdrieonians | 64 | 7 |
| st-bernards | 185 | 6 |
| blackpool | 62 | 6 |
| falkirk | 45 | 6 |
| aberdeen | 42 | 6 |
| motherwell | 59 | 5 |
| hamilton-academical | 51 | 5 |
| ayr-united | 17 | 5 |
| royal-arsenal | 19 | 4 |
| port-glasgow-athletic | 63 | 4 |
| hull-city | 33 | 4 |
| brighton-and-hove-albion | 7 | 4 |
| leicester-fosse | 18 | 3 |
| rotherham-town | 11 | 3 |
| middlesbrough-ironopolis | 6 | 3 |
| bury | 11 | 3 |
| kilmarnock | 78 | 3 |
| renton | 17 | 2 |
| sheffield-united | 11 | 2 |
| lincoln-city | 17 | 2 |
| southampton | 8 | 2 |
| chelsea | 16 | 2 |
| dunfermline-athletic | 11 | 2 |
| vale-of-leven | 15 | 1 |
| cambuslang | 17 | 1 |
| shrewsbury-town | 1 | 1 |
| loughborough-town | 14 | 1 |
| doncaster-rovers | 1 | 1 |
| burton-swifts | 1 | 1 |
| middlesbrough | 6 | 1 |
| leith-athletic | 114 | 1 |
| bristol-city | 2 | 1 |

Clubs with placeholders but no match at all (not in Wikidata, or the man has no club link or no article): abercorn, alloa-athletic, arbroath, bangor, belfast-ymca, boness, broxburn-shamrock, burton-wanderers, chester, chirk, cliftonville, cowdenbeath, cowlairs, darwen, distillery, druids, east-stirlingshire, erin-rovers, kings-park, leeds-city, newcastle-east-end, rhostyllen-victoria, ruthin, st-johnstone, stenhousemuir, ulster, wednesbury-old-athletic, wellington-park, wynnstay.
A man in two clubs is counted at each; Hearts rows (the first batch) carry no Wikidata id in the notes.

## Not applied: ambiguous (more than one Wikidata man for the staged id)
- john-robertson-1865: John Robertson 1884-01-01 Q6255224; John Tait Robertson 1877-01-25 Q1078039
- robert-roberts-1865-2: Robert Roberts 1865-01-01 Q10499403; Robert Roberts 1864-07-01 Q7349314
- john-cameron-1865-3: Jock Cameron 1879-02-16 Q10468938; John Cameron 1872-04-13 Q10386815
- bill-keech-1865: Bill Keech 1872-04-30 Q20811103; William Keech 1872-02-22 Q8013876
- bill-keech-1865-2: Bill Keech 1872-04-30 Q20811103; William Keech 1872-02-22 Q8013876
- jack-parkinson-1865-2: Jack Parkinson 1869-08-27 Q6114523; Jack Parkinson 1883-09-21 Q1179206
- tommy-robertson-1865: Thomas Robertson 1875-01-01 Q19586208; Tom Robertson 1873-10-17 Q10380998
- jack-jones-1865-2: Jack Jones 1874-10-24 Q6113362; Jack L. Jones 1869-01-01 Q6113547
- george-henderson-1865: Geordie Henderson 1897-04-15 Q5535606; George Henderson 1880-05-02 Q5540405
- david-wilson-1865-5: David Wilson 1884-01-14 Q4470036; David Wilson 1875-01-01 Q5293741
- robert-campbell-1865-3: Robert Campbell 1882-01-01 Q7342716; Robert Campbell 1883-01-27 Q7342717
- john-mckenna-1865: John McKenna 1882-01-01 Q6247995; John McKenna 1855-01-03 Q704657

## Not applied: year or date conflict between Wikidata and the article title, or inside Wikidata
- john-gillespie-1865-2: John Gillespie 1872-01-19 (Q19885293) John_Gillespie_(footballer,_born_1870)
- james-smith-1865-2: James Smith 1895-03-01 (Q10464499) James_Smith_(footballer,_born_1873)
- alex-brown-1865: Sandy Brown 1879-04-07 (Q7417179) Sandy_Brown_(footballer,_born_1877)
- james-stevenson-1865-2: James Stevenson 1875-01-01 (Q19663426) James_Stevenson_(footballer,_born_1872)
- george-allan-1865-3: George Allan 1875-08-23 (Q729436) DATE-CONFLICT George_Allan_(footballer,_born_1875)
- james-logan-1865-4: James Logan 1885-08-08 (Q6138169) James_Logan_(footballer,_born_1884)
- george-livingstone-1865-2: George Livingstone 1876-05-05 (Q4261027) DATE-CONFLICT George_Livingstone
- jimmy-millar-1865: Jimmy Millar 1877-01-01 (Q16066898) Jimmy_Millar_(footballer,_born_1876)
- john-dick-1865: John Dick 1877-01-29 (Q366710) John_Dick_(footballer,_born_1876)
- john-christie-1865-2: John Christie 1883-02-08 (Q6226038) John_Christie_(footballer,_born_1881)
- jimmy-whitehouse-1865-2: Jimmy Whitehouse 1871-04-09 (Q6201561) Jimmy_Whitehouse_(footballer,_born_1873)
- archie-gray-1865: Archie Gray 1878-08-24 (Q2860156) Archie_Gray_(footballer,_born_1877)
- bill-berry-1865: Bill Berry 1884-01-01 (Q2578036) Bill_Berry_(footballer,_born_1882)
- sam-hardy-1865-2: Sam Hardy 1882-08-26 (Q1398910) DATE-CONFLICT Sam_Hardy_(footballer)
- jimmy-mcdonald-1865: Jimmy McDonald 1882-01-01 (Q6200761) Jimmy_McDonald_(footballer,_born_1883)
- frank-newton-1865: Frank Newton 1883-10-28 (Q10429790) Frank_Newton_(footballer,_born_1882)
- peter-logan-1865: Peter Logan 1890-01-01 (Q7175508) Peter_Logan_(footballer,_born_1889)
- bill-hunter-1865: William Hunter 1888-01-01 (Q8012691) William_Hunter_(footballer,_born_1887)
- james-millar-1865: Jimmy Millar 1877-01-01 (Q16066898) Jimmy_Millar_(footballer,_born_1876)
- archibald-taylor-1865: Archie Taylor 1882-01-01 (Q4786809) Archie_Taylor_(footballer,_born_1879)
- john-fleming-1865-2: John Fleming 1890-01-01 (Q21997515) John_Fleming_(footballer,_born_1889)
- jock-mcconnell-1865: John McConnell 1890-12-09 (Q6247530) John_McConnell_(footballer,_born_1885)
- tom-miller-1865: Tom Miller 1890-06-30 (Q3437225) DATE-CONFLICT Tom_Miller_(footballer,_born_1890)
- james-scott-1865-2: James Scott 1892-01-01 (Q6142864) James_Scott_(footballer,_born_1882)
- archie-taylor-1865: Archie Taylor 1882-01-01 (Q4786809) Archie_Taylor_(footballer,_born_1879)
- robert-houston-1865-2: Bobby Houston 1888-01-01 (Q60761615) Bobby_Houston_(footballer,_born_1889)
- bob-ferguson-1865: Robert Ferguson 1886-06-01 (Q7344303) Robert_Ferguson_(footballer,_born_1884)
- harry-taylor-1865: Harry Taylor 1889-08-07 (Q5672763) Harry_Taylor_(footballer,_born_1892)
- william-hunter-1865-3: William Hunter 1888-01-01 (Q8012691) William_Hunter_(footballer,_born_1887)
- james-logan-1865-5: James Logan 1885-08-08 (Q6138169) James_Logan_(footballer,_born_1884)

## Not applied: age check failed (matched man too young or too old for the staged seasons)
- paddy-gallacher-1865: Patsy Gallacher 1891-03-16 (Q388831) 1888-89
- patrick-gallacher-1865: Patsy Gallacher 1891-03-16 (Q388831) 1889-90
- billy-bridgewater-1865: Billy Bridgewater 1886-09-14 (Q4912276) 1889-90
- john-scott-1865: Jack Scott 1875-09-25 (Q6115058) 1889-90
- will-lilley-1865: Will Lilley 1885-01-01 (Q8002943) 1892-93
- william-cox-1865-2: Bill Cox 1880-01-01 (Hbillcox) 1893-94
- john-mcdonald-1865: John McDonald 1886-01-01 (Q6247639) 1895-96
- robert-archibald-1865: Bobby Archibald 1894-11-06 (Q4934723) 1897-98
- david-reid-1865-3: David Reid 1850-01-01 (Q744051) old 1903-04
- william-mccartney-1865: Bill McCartney 1850-01-01 (Q4910083) old 1902-03
- george-anderson-1865-5: George Anderson 1887-06-06 (Q16821472) 1899-1900
- joe-french-1865: Joe French 1885-01-01 (Q6209924) 1899-1900
- john-henderson-1865-3: Jock Henderson 1895-01-01 (Q6207355) 1901-02
- frank-pearson-1865: Frank Pearson 1894-05-18 (Q16198170) 1903-04
- william-mccartney-1865-2: Bill McCartney 1850-01-01 (Q4910083) old 1911-12
- willie-porter-1865: Willie Porter 1894-01-01 (Q16198192) 1905-06
- frank-pearson-1865-3: Frank Pearson 1894-05-18 (Q16198170) 1906-07
- james-ferguson-1865-2: Jim Ferguson 1896-08-30 (Q18715735) 1907-08
- robert-davies-1865: Robert Davies 1863-01-01 (Q7343425) old 1911-12

## Same-man pairs not applied (year-only birth, or both ids in one season)
- keep tom-waddell-1865 / drop thomas-smith-waddell-1865: Q16066742 1870-09-09 (d) - both in one season squad
- keep bill-smith-1865 / drop william-smith-1865-7: Q8018549 1875 (y)
- keep bill-smith-1865 / drop william-smith-1865-8: Q8018549 1875 (y)
- keep billy-dunlop-1865-3 / drop william-dunlop-1865: Q4912500 1869-08-16 (d) - both in one season squad
- keep billy-wood-1865 / drop willie-wood-1865: Q63761300 1880 (y)
- keep tommy-mckenzie-1865 / drop thomas-mckenzie-1865: Q20641170 1883 (y)
- keep george-brooks-1865 / drop george-brooks-1865-2: Q22017344 1887 (y)
- keep john-mcdonald-1865-3 / drop john-mcdonald-1865-4: Q6247639 1886 (y)
- keep willie-mcandrew-1865 / drop willie-mcandrew-1865-2: Q20641164 1887-09-03 (d) - both in one season squad
- keep james-stewart-1865 / drop jimmy-stewart-1865: Q6143652 1885 (y)
- keep tommy-callaghan-1865 / drop thomas-callaghan-1865: Q22017380 1886 (y)
- keep tommy-callaghan-1865 / drop thomas-callaghan-1865-2: Q22017380 1886 (y)

## Gaps
- Placeholders without a Wikidata match: the rest of the 3119 (reserve and one-appearance men, initials-only names like "J. Gow", men without a club link or article, Scottish juniors). Wikidata covers roughly one placeholder in six at the Scottish clubs and one in four at the English ones.
- Clubs not queried (no Wikidata club item found or one or two men each): Ulster, Erin Rovers, Bangor, Broxburn Shamrock, Rhostyllen Victoria, Wellington Park, Chirk, Druids, Wynnstay, Belfast YMCA, Ruthin, Wednesbury Old Athletic, Chester and Darwen (queried, no rows).
- The rows returned by the fetch tool were filtered to the staged surnames by the tool's summariser; a man missing from its output is simply not applied.

## Next
- R-98: the same pass for the placeholders of 1865-born men at Football League clubs not in this list (Spain/Latin America excluded) through Wikipedia "List of ... players" tables.
- Resolve the date-conflict and title-year list above by reading the article infobox for each man (about 60 articles).

## Fold (R-97, 2026-12-02)
- `incoming/R-97/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 105 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1069 new, 0 identical, 8 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'james-blessington-1865', 'james-blessington-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'alex-raisbeck-1865', 'alex-raisbeck-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'finlay-speedie-1865', 'finlay-speedie-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-marshall-1865-2', 'born', '"1872-11-24"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'harry-marshall-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'born', '"1874-02-28"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'james-blessington-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'born', '"1874-11-17"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bob-birkett-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alex-raisbeck-1865-2', 'born', '"1878-12-26"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alex-raisbeck-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
