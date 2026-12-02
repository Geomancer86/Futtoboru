# R-195: the 1974 World Cup (West Germany)

Validated: `python tools/data/staging.py validate --incoming R-195` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1974 FIFA World Cup" (three slices), "... Group 1/2/3/4", "... Group A", "... Group B" (the second-round groups; the title "second round" is a 404), "... final",
"... squads" (all 16 squads), and the stadium pages Olympiastadion (Munich), Westfalenstadion, Volksparkstadion, Neckarstadion, Parkstadion, Rheinstadion, Heinz von Heiden Arena (Niedersachsenstadion).
de.wikipedia: "Fussball-Weltmeisterschaft 1974/Qualifikation" (two slices: every qualifier with date, city and score and half-time) and "Fussball-Weltmeisterschaft 1974/Finalrunde" (third-place match only).
No dead site, no Wikidata (the squads page prints every birth date).

## Counts (incoming/R-195)
- events 251 new: 35 finals matches (every match of the 38 except the three Scotland matches already staged), each with referee, linesmen, crowd, goals, cautions, substitutions and both XIs by shirt
  number with captain and manager (group matches 21 of 24, second round 12, third place, final); 212 qualifiers as news-only events (UEFA groups 1-9 incl. the Sweden-Austria and Yugoslavia-Spain play-offs,
  CONMEBOL groups 1-3 with the Chile-Peru play-off, CONCACAF first round and the Port-au-Prince final round, AFC/OFC allocation, groups A-D, the Australia-Iran final round and the three Australia-South Korea
  matches, CAF rounds 1-4); the Chile-Soviet Union walkover is one neutral line inside the 21 November 1973 event (the 26 September 1973 Moscow 0-0 is its own event); 4 summary events (host vote 6 July 1966,
  the draw 5 January 1974, the qualification summary with the firsts of Haiti, Zaire and Australia, the tournament result with the ranking, top scorers and venues).
- people 254 new (98 of the 352 squad men already staged and reused, including 22 of Scotland's); grounds 7 new (Olympiastadion Munich, Westfalenstadion, Volksparkstadion, Neckarstadion, Parkstadion Gelsenkirchen,
  Rheinstadion, Niedersachsenstadion); clubs 7 new with en + es histories (TP Mazembe, AS Vita Club, Stal Mielec, FC Carl Zeiss Jena, 1. FC Magdeburg, Atletico Madrid, Real Madrid; en.wikipedia club articles); `seasons/1974/squads.json` 85 club rows (calendar-year season 1974, men of the squads at staged clubs, not full club squads).
- corrections 19: note rows on the three staged Scotland matches (group-page crowd, linesmen, cautions, both XIs by number), on the 14 qualifiers already staged (Scotland v Denmark/Czechoslovakia, Wales,
  England-Wales-Poland, Ireland v USSR/France: half-time and city from the German page) and on the grounds Waldstadion Frankfurt and Olympiastadion Berlin (1974 matches).

## Already staged and reused
Events: press-1974-0614-scotland-v-zaire, press-1974-0618-scotland-v-brazil-1974, press-1974-0622-scotland-v-yugoslavia and the 14 qualifiers above (found by date and both team names in the notes).
Not staged by other lanes, so staged here: the Northern Ireland v Bulgaria/Portugal/Cyprus qualifiers. Clubs, grounds: Waldstadion Frankfurt and Olympiastadion Berlin reused. People: ids reused by slug and year or by exact
birth date and surname. Manchester United = `newton-heath`, Manchester City = `ardwick`, Palmeiras = `palestra-italia-sao-paulo`, Peñarol = `curcc`, Levski-Spartak = `levski-sofia`.
Country slugs: Yugoslavia `serbia`, Zaire `democratic-republic-of-the-congo`, both Germanys `germany`, Northern Ireland and Ireland `ireland`, Czechoslovakia `czech-republic`, Soviet Union `russia`, Netherlands Antilles `netherlands`;
Puerto Rico, Hong Kong and South Vietnam have no core country and are left out of the scope of their matches.

## Conflicts and unsure
- The group pages print the XIs under headings in the wrong order for several matches; the fetch assigned them by manager name and goal scorers.
- Crowds differ between pages: Zaire-Scotland 27,000 (Group 2 page), 25,000 (Westfalenstadion page) and 25,800 (londonhearts, already staged); the final 78,200 (final page) v 75,200 (stadium page);
  Netherlands-Bulgaria 53,300 v 52,100; Netherlands-Brazil 53,700 v 52,500; Hanover and Frankfurt matches also differ by a few hundred to a thousand. The group-page figure is staged, the other listed in the ground notes.
- Goal minutes: Scotland-Zaire Lorimer 26' (group page) v 27' (londonhearts, staged); Yugoslavia-Scotland Karasi 81' and Jordan 88' as printed.
- The final page prints no half-time score (1-2 derived from the goals at 2', 25', 43'); the cautions on the final page (van Hanegem 23', Neeskens 40', Cruyff 45', Vogts 4') are as printed.
- The third-place match is from de.wikipedia only (names without numbers, no linesmen); the numbers were taken from the squads page by name; the Brazil XI there lists Marinho Peres as captain and "Francisco Marinho" = Marinho Chagas.
- Yugoslavia v West Germany (26 June) and Poland v West Germany (3 July) are printed with the home side on either end on different pages; staged as Yugoslavia v West Germany, Poland v West Germany.
- Haiti: Joseph-Marion Leandré and Claude Barthélemy have the same birth date (9 May 1945) on the squads page; staged as printed.
- Unsure id pairs (not merged): `jim-stewart-1954` (Kilmarnock goalkeeper) v placeholder `jim-stewart-1865`; `mario-gonzalez-1950` v placeholder `mario-gonzalez-1865` (Uruguay); `jan-olsson-1942` v `jan-olsson-1944` (Sweden);
  `alfredo-1946` v `alfredo-1920`/`alfredo-1924`; `cesar-1945` v `cesar-1920`; `rafael-gonzalez-1950` v `rafael-gonzalez-1903`; `peter-wilson-1947` v `peter-wilson-1905`; `harry-williams-1951` v `harry-williams-1865`.
- Zaire names are staged in the order printed (surname-first by Congolese custom is not assumed): first token = firstName.

## Gaps
- Qualifier line-ups, referees and crowds are not printed anywhere read; only date, city, score and half-time.
- Squads: only men whose club is already staged have a 1974 row; the men of unstaged clubs (e.g. Gwardia Warszawa, Violette, Lokomotive Leipzig, the Australian clubs and about 50 more) have none.
- "Total Football" is not described on any page read, so it is not staged; no pre-tournament friendlies of the finalists other than the staged Scotland and England ones.
- Wikidata not used (the squads page prints births).

## Next
1. Club records (en + es) for the other unstaged 1974 squad clubs: Violette, Racing Club Haitien, Aigle Noir, Gwardia Warszawa, Odra Opole, Lokomotive Leipzig, Dynamo Dresden, Hansa Rostock, the Australian clubs (St George-Budapest, Marconi, Safeway, Hakoah), Zeljeznicar, Velez Mostar, Olimpija Ljubljana, Twente, Hammarby, Oesters, Atvidaberg, Las Palmas, Levante, Sporting CP, Sao Paulo, Atletico Mineiro (all with 1974 men in the squads page).
2. 1974-75 European club season and the 1974-75 English First Division.
3. 1978 World Cup qualifiers and finals in the same model.

## Fold (R-195, 2026-12-02)
- `incoming/R-195/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 251 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 220 new, 0 identical, 34 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1974/squads.json`: 84 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `as-vita-club` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `waldir-peres-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carlos-caszely-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergio-ahumada-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leonardo-veliz-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rafael-gonzalez-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alfonso-lara-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mario-galindo-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `guillermo-paez-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `adolfo-nef-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jurgen-pommerenke-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jurgen-sparwasser-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wolfgang-seguin-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `martin-hoffmann-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paul-breitner-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-georg-schwarzenbeck-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jupp-kapellmann-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arie-haan-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ruud-krol-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johan-neeskens-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johnny-rep-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `conny-torstensson-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luis-garisto-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `zbigniew-gut-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jerzy-gorgon-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kazimierz-deyna-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `zygmunt-maszczyk-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-gadocha-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `romeo-benetti-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `giuseppe-sabadini-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mauro-bellugi-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ruben-ayala-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `agustin-balbuena-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ramon-heredia-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `francisco-sa-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1974/squads.json: `club-atletico-independiente` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `as-vita-club` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `as-vita-club` differs (the longer text kept, sources unioned)
