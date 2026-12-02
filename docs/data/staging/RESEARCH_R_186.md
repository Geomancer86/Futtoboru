# R-186: the 1970 World Cup (Mexico)

Validated: `python tools/data/staging.py validate --incoming R-186` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1970 FIFA World Cup", "... Group 1/2/3/4", "... knockout stage", "... final", "... squads" (four slices), "... qualification",
"Football War", "Estadio Azteca", "Estadio Jalisco", "Estadio Nemesio Diez", "Estadio Leon", "Estadio Cuauhtemoc", and the club pages Cagliari Calcio, Cruz Azul,
FC Dinamo Bucuresti, FC Spartak Trnava, Sporting Cristal, Club Brugge KV, Borussia Monchengladbach, C.D. FAS, Atletico Marte, AS FAR.
de.wikipedia: "Fussball-Weltmeisterschaft 1970/Qualifikation" (every qualifier with date, city and score; no half-times).
The en "Estadio Nou Camp (Leon)" URL gave a 404 (the page is "Estadio Leon"). Wikidata SPARQL not used (the squads page prints every birth date). No dead site.

## Counts (incoming/R-186)
- events 210: 32 finals matches (24 group, 4 quarter-finals, 2 semi-finals, third place, final), each with both XIs by shirt number, manager, referee and assistants, crowd, goals,
  cautions and substitutions (first World Cup with substitutes and cards); 172 qualifiers as news-only events (UEFA groups 1-8 incl. the Hungary-Czechoslovakia play-off at
  Marseille, CONMEBOL groups 1-3, CONCACAF first round, semi-final round, final round with both play-offs, AFC/OFC groups A and B and final, CAF first, second and final rounds);
  6 summary lines: opening day (first substitute and cards), tournament result, qualification summary, the Honduras-El Salvador matches and the Football War in one neutral
  line, North Korea's withdrawal and Israel's route, Morocco's route.
- people 253 new (96 of the 349 squad men were already staged and are reused); grounds 5 (Azteca, Jalisco, Luis Dosal Toluca, Nou Camp Leon, Cuauhtemoc Puebla);
  clubs 10 new with en + es histories (Cagliari, Cruz Azul, Dinamo Bucuresti, Spartak Trnava, Sporting Cristal, Club Brugge, Borussia Monchengladbach, FAS, Atletico Marte,
  AS FAR); `seasons/1970/squads.json` 93 club rows (calendar-year season 1970); corrections 4 (Carlos Alberto birth; birth discrepancies of Borja, Isidoro Diaz, Pedro Pablo Leon).
- Reused ids: Peñarol at `curcc`, Manchester United at `newton-heath`, Manchester City at `ardwick`, Palmeiras at `palestra-italia-sao-paulo`, TJ Slovan CHZJD at `slovan-bratislava`,
  Levski-Spartak Sofia at `levski-sofia`, CSKA SZ Sofia at `cska-sofia`.

## 1968-70 events already staged
No 1970 World Cup qualifier or finals match was staged by other lanes (grep of era/events.json by date and by "world cup"). Only England's 1969-70 friendlies and the Home
Championship, and the European club finals exist; no note rows were needed. The only existing ground record touched is none (all five grounds are new).

## Conflicts and unsure
- The group pages print the first XI of every match under the opposing team's heading; XIs were assigned by managers, goal scorers and shirt numbers (same as R-173/R-179).
  The knockout bracket on the page shows dates/venues that differ from the match sections (Brazil-Peru 21 June, Italy-Mexico 17 June a.e.t., an "England 2-0 Uruguay" third place);
  the match sections (14 June Guadalajara, 14 June Toluca 4-1, West Germany 1-0 Uruguay) are used and agree with the stadium pages.
- The final's "Rivellino 45'" and "Burgnich 27'" cautions are as printed. Half-time scores are not printed on any page read.
- Same man, different birth dates between pages (staged id and birth kept, note rows in proposed): Enrique Borja (30 Dec 1945 here, 20 Dec 1945 in 1966), Isidoro Diaz (1938, 1940 in 1962),
  Pedro Pablo Leon (26 Mar 1943, 29 Jun 1943 in 1963).
- Unsure pair: `carlos-alberto-1865` (R-177 placeholder from Santos' 1965 Taca Brasil final XI) is taken as Carlos Alberto Torres (born 17 Jul 1944, Santos) and its birth corrected.
  Not reused (different men): Marco Antonio 1951 vs `marco-antonio-1940`, Ze Maria 1949 vs `ze-maria-1931`, Mario Perez 1946 vs `mario-perez-1927`, Jorge Vasquez 1945 vs `jorge-vasquez-1922`.
- Pelé/Jairzinho/Gérson/Tostão/Müller etc. reused by exact birth date; mononym Brazilians have empty firstName as in R-179.
- Football War: the play-off date is 26 June 1969 on the German qualification page, 27 June in one place of the Football War page; staged 26 June. Casualty counts differ widely and are not staged.
- Estadio Luis Dosal is the name used by the tournament pages; the stadium page lists Luis Gutierrez Dosal (1959 to 1969 or 1970) and renamed it Nemesio Diez in 2000. Capacities come from the tournament
  page table (107,247 Azteca confirmed by the Azteca page; the others fit the crowds). Cuauhtemoc: opened 8 or 6 October 1968, first match 13 October 1968. Nou Camp: 1 February or 1 March 1967.
- Qualifier scopes: Northern Ireland and Republic of Ireland both `ireland`, East/West Germany `germany`, Czechoslovakia `czech-republic`, Yugoslavia `serbia`, Soviet Union `russia`,
  Netherlands Antilles `netherlands`, Libya `lybia` (core spelling), Rhodesia `zimbabwe`, Suriname (printed Dutch Guiana) `suriname`; Bermuda has no core country and is left out of the scope.
  North Korea, Israel, Morocco and El Salvador exist in core countries. Slovan Bratislava and Spartak Trnava are staged as `slovakia`.
- The German page prints "Rotterdam" for Luxembourg v Netherlands (4 Sep 1968); kept as printed.
- Staged men whose clubs are not staged have no 1970 squad row: Hammarby, Östers, Örebro, Djurgården, Atlante San Alejo, Veracruz, SKA Rostov, Chornomorets, RWD Molenbeek, Sint-Truiden, Charleroi,
  Alianza/Águila/Universidad/ADLER/Juventud Olímpica (El Salvador), Steaua, Petrolul, Dinamo Bacău, Argeș, Steagul Roșu, Farul, Braunschweig, Juan Aurich, the Israeli clubs other than three,
  Grêmio, Atlético Mineiro, Bulgarian Trakia/Lokomotiv Plovdiv/Akademik, Czechoslovak Košice/Trenčín/Malinois/Internacionál, and the Moroccan clubs other than FAR.

## Gaps
- Qualifier line-ups, referees and crowds are not printed; no 1970 pre-tournament friendlies of the finalists staged; match officials are in event notes only (no officials rows).
- No Wikidata check of births (the squads page prints them all); El Salvador's Pipo Rodriguez is shirt 7 Mauricio Rodriguez.

## Next
1. Club records for the unstaged 1970 squad clubs (Hammarby, Steaua, Alianza and Aguila of El Salvador, Grêmio, Atlético Mineiro, Maccabi Netanya, Hapoel Kfar Saba, Trakia Plovdiv, Lokomotiv Plovdiv).
2. 1970-71 European club season and the 1970-71 English First Division (Arsenal double).
3. 1974 World Cup qualifiers and finals in the same model.

## Fold (R-186, 2026-12-02)
- `incoming/R-186/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 210 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 239 new, 0 identical, 14 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1970/squads.json`: 92 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gigi-riva-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pierino-prati-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ove-kindvall-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `atilio-ancheta-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `julio-montero-castillo-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ildo-maneiro-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alexander-horvath-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `karol-jokl-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vladimir-hrivnak-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-zlocha-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ivan-hrdlicka-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-capkovic-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alexander-vencel-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerd-muller-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1970/squads.json: `curcc` differs from the top-level record (top-level kept, sources/notes merged)
