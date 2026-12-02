# R-215: the 1986 World Cup (Mexico)

Validated: `python tools/data/staging.py validate --incoming R-215` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1986 FIFA World Cup" (hosts, draw, venues, awards; first 100,000 characters only), "... Group A" to "... Group F" (every match: referee, assistant referees where printed, crowd, scorers, cards, substitutions, both XIs), "... knockout stage" (all 16 matches, read in three slices), "... squads" (22 of 24 squads in full), "... qualification", "... qualification (UEFA)", "(CONMEBOL)", "(CONCACAF)" (the page is the 1985 CONCACAF Championship), "(AFC)", "(CAF)", "(OFC)", "1985 Wales v Scotland football match", "Scotland national football team results (1980-1999)", "Northern Ireland national football team results (1980-1999)", and the seven stadium pages (six read; the Monterrey Estadio Universitario page is "Estadio Universitario (UANL)").
rsssf.org "eng-intres80.html": England's eight qualifiers (dates, scorers, referees, XIs with clubs).
Dead: en.wikipedia "Estadio Universitario (Monterrey)" (404), "Scotland/England national football team results (1970-1989)" and "(1980-1989)" (404), "Portugal at the 1986 FIFA World Cup" (404). Wikidata SPARQL was not tried (R-209 found it dead); births come from the squads page.

## Counts (incoming/R-215)
- events 198: 52 finals matches (every match with referee, assistant referees where printed, crowd, scorers, cautions and sending-offs, substitutions, both XIs by shirt number with captain and manager; Argentina 2-1 England in neutral wording with Maradona's two goals as the 'Hand of God' goal and the solo goal; Denmark 1-5 Spain; Brazil v France and West Germany v Mexico and Spain v Belgium with every penalty; the final Argentina 3-2 West Germany, 29 Jun 1986, Estadio Azteca); 7 hosts/draw/result events (Colombia 5 Nov 1982, the three-way bid 11 Mar 1983, the FIFA committee 31 Mar and 20 May 1983, the qualifying draw 7 Dec 1983, the September 1985 earthquake in one neutral line, the final draw 15 Dec 1985, the tournament result with Lineker's 6 goals); 13 per-group qualifying events (UEFA 7, CONMEBOL 3, AFC first round 2, CAF walkovers 1) with every score and table; 18 dated UEFA matches (England's 8 with XIs and clubs, Northern Ireland's 5 others, Scotland's 5 others), Wales 1-1 Scotland (10 Sep 1985, Ninian Park, Cardiff) with both XIs and a note pointing at `press-1985-0910-jock-stein-dies-after-wales-v-scotland` (the death is not restaged), the two UEFA play-off legs Belgium-Netherlands and the two Scotland-Australia legs (20 Nov and 4 Dec 1985); CONCACAF 24 dated matches (18 first-round, 6 final-round), CONMEBOL play-offs 6, AFC second and final rounds 12, CAF 48 legs of the first to final rounds, OFC 12 round-robin matches.
- people 350 new (168 of the 506 squad men reused: `oleg-blokhin-1952`, `aleksandre-chivadze-1955`, `malachy-donaghy-1957`, `lobo-carrasco-1959`, `wadysaw-zmuda-1954`, `gary-stevens-1963` and `gary-stevens-1962` and others, matched by birth date and family name); 16 Portugal men as 1865 placeholders (the Portugal table of the squads page was cut off; names from the XIs); grounds 7 new (Olímpico Universitario, Universitario San Nicolás de los Garza, La Corregidora, Tecnológico, Neza 86, Sergio León Chávez, Tres de Marzo) with openings and coordinates as printed; `seasons/1986/squads.json` 129 club rows (303 men; only clubs staged under some id; early-name ids used for newton-heath, ardwick, royal-arsenal, leicester-fosse, madrid-fc, athletic-club-de-madrid, curcc, palestra-italia-sao-paulo).
- corrections 5: ground note rows for Azteca, Jalisco, Nemesio Díez (`estadio-luis-dosal-toluca`), Nou Camp León and Cuauhtémoc with their 1986 matches.

## Already staged and reused
Grep of era/events.json by date (1983-86) found the England, Scotland, Wales and Northern Ireland friendlies and the Jock Stein death, but no 1986 finals match, no 1986 qualifier and no host event. Grounds reused: Azteca, Jalisco, Nemesio Díez (as `estadio-luis-dosal-toluca`), Nou Camp León, Cuauhtémoc. Country slugs: West Germany and East Germany `germany`, Soviet Union `russia`, Northern Ireland and Republic of Ireland `ireland`, Czechoslovakia `czech-republic`, Yugoslavia `serbia`, Libya `lybia`, North and South Yemen `yemen`; Chinese Taipei `taiwan`; Hong Kong and Macau have no core country (left out of scope lists). Iraq, Canada, Morocco, Algeria and South Korea are all core countries.

## Conflicts and unsure
- Every group and knockout page prints team headings beside the wrong line-ups; XIs were assigned by manager and by the printed names (flagged in each event). Several substitution lines do not balance on the page (Belgium-Mexico, Iraq-Mexico, Denmark-Uruguay, Denmark-Spain, Spain-Belgium, West Germany-Mexico) and are staged as printed with a note; South Korea-Italy substitution markers were ambiguous and only the two clear changes are staged.
- Attendances: Wales-Scotland 34,247 (match article) v 39,500 (Scotland results page); Estadio Neza 86 page 26,000 v group page 26,500 (Denmark-Uruguay); Tres de Marzo page 24,000 v group page 28,000 (Morocco-Portugal); 1 June matches (Canada-France, Spain-Brazil): a page footnote says FIFA's technical report interchanged attendance figures. England v Northern Ireland: 13 Nov 1985 (RSSSF) v 12 Nov 1985 (Northern Ireland results page).
- England-Paraguay goal minutes come from the page's bracket section (Lineker 31', 73'; Beardsley 56'); the Denmark-Spain bracket section and match section differ on date and venue (match section used). Brazil-Poland date differs between bracket and match section (match section used).
- Tecnológico stadium page names Poland among its England opponents while the Group F page puts England-Poland at the Estadio Universitario (the Group F page is used).
- Soviet Union spellings: the squads page prints Oleksandr Zavarov, Pavlo Yakovenko and Vasyl Rats where the group pages print Aleksandr, Pavel and Vasiliy; people use the group-page spelling for the id (Zavarov, Yakovenko, Rats matched existing records by birth date where staged).
- Group E page: Scotland v Denmark substitution marker unclear (Bannon or Strachan made way); Arnesen's card at 88' is printed as a straight red with a yellow also at 36'; Uruguay-Scotland has one yellow at 87' whose owner the layout leaves open. Group F: Wilkins's yellow 40' and red 42' (the prose says a straight red).
- Unsure id pairs kept as the existing staged record (same id and birth year, differing day): Cha Bum-kun 1953-05-21 v 1953-05-22 (staged), Alain Giresse 1952-09-02 v 1952-08-02 (staged), Rogelio Delgado and Miguel Bossio (staged records have year-only births).
- The qualifying match counts on the main qualification page (308 matches) were not reconciled with the 198 events; UEFA group matches without a printed date sit in per-group events (the dated ones also have their own events).

## Gaps
- Portugal squad (not readable: only goalkeeper Manuel Bento appears before the fetch cut off): 16 XI men are 1865 placeholders; no Portugal club rows.
- Clubs of the squads page not staged under any id (for example Sampdoria, Lecce, Avellino, Udinese, Cremonese, Monaco, Paris Saint-Germain, Auxerre, Toulouse (the staged `toulouse-fc-1937` is a different club), Racing Paris, Rouen, Standard Liège, Gent, Lokeren, the Algerian, Moroccan, Iraqi, Korean, Bulgarian, Hungarian, Polish, Danish and American clubs, América and Tecos of Mexico, Mexican and Soviet clubs such as Dnipro) have no squad row; no new club records were made, so there is no Spanish or Portuguese text.
- Referees, assistant referees and managers are named in event notes only (no officials staged); births not read.
- Qualifying: UEFA group matches other than England's, Northern Ireland's, Scotland's and Wales-Scotland have no dates, venues, crowds or scorers (the UEFA page prints none); AFC first-round matches and CONMEBOL group matches have no dates; CAF preliminary and any pre-first-round ties were not on the page read. Scotland-Australia first-leg scorers have no minutes. The Mexico earthquake day is not printed.
- Capacities for the seven new grounds are stated only where a page prints a 1986 figure (Tecnológico 38,000, Tres de Marzo 30,015); the tournament page's venue capacity table is unpaired and is quoted only in notes.
- The main tournament page was read only to character 100,000 of 293,488: the group-stage summaries, full scorer list and statistics were not read.

## Next
1. Club records (en + es) for the unstaged 1986 squad clubs (Belgian, Hungarian, Polish, Danish, Algerian, Moroccan and Iraqi clubs first) and the Portugal squad from another page.
2. 1986-87 English First Division and the 1986-87 European club season.
3. 1990 World Cup qualifiers and finals in the same model.

## Fold (R-215, 2026-12-02)
- `incoming/R-215/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 198 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 324 new, 0 identical, 26 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1986/squads.json`: 127 new, 0 identical, 2 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `aldo-serena-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andoni-zubizarreta-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonio-alzamendi-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `chendo-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claudio-borghi-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `emilio-butragueno-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gyozo-burcsa-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hector-enrique-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ivan-yaremchuk-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jorge-burruchaga-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-zalazar-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `julio-alberto-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `julio-salinas-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `laszlo-disztl-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `michael-laudrup-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `michel-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nestor-clausen-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `oscar-ruggeri-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `peter-disztl-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `quique-setien-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ramon-caldere-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ricardo-giusti-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-cabanas-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergio-batista-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `viktor-chanov-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wolfgang-rolff-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1986/squads.json: `america-de-cali` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1986/squads.json: `river-plate-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
