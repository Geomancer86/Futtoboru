# R-173: the 1962 World Cup (Chile)

Validated: `python tools/data/staging.py validate --incoming R-173` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1962 FIFA World Cup", "... Group 1/2/3/4", "... knockout stage", "... squads" (read in four slices), "... qualification" and its
zone pages (UEFA, CONMEBOL, CAF, AFC, CCCF and NAFC), "Estadio Sausalito", "Estadio Carlos Dittborn", "Estadio El Teniente" (first 100,000 characters),
"Estadio Nacional Julio Martínez Prádanos" (first 100,000 characters), "Dukla Prague", "FC Torpedo Moscow", "Vasas SC", "OFK Beograd", "1. FC Köln", "FC Dynamo Kyiv".
de.wikipedia: "Fußball-Weltmeisterschaft 1962/Qualifikation" (every qualifier with date, city and half-time).
Not used / dead: "FK Dukla Prague" (the modern club, not the historic one), "FC Dukla Prague" (404). The en inter-confederation play-off page was not fetched (dates came from de.wikipedia).
Wikidata SPARQL not used (the squads page prints every birth date).

## Counts (incoming/R-173)
- events 128: 32 finals matches (24 group, 4 quarter-finals, 2 semi-finals, third place, final) each with both XIs by shirt number, manager, referee, crowd, goals
  and sendings-off; the Battle of Santiago (Chile 2-0 Italy, 2 June) in neutral wording; Pelé's injury as a line of Brazil 0-0 Czechoslovakia; 92 qualifiers as news-only
  events (UEFA groups 1-6, 8, 9, 10 and the three neutral-ground play-offs, the Middle East ties and the Israel-Italy play-off, AFC, CAF, CONMEBOL, CCCF/NAFC with the
  Costa Rica-Honduras play-off, and the Spain-Morocco, Yugoslavia-South Korea and Mexico-Paraguay play-offs); the unplayed Netherlands v East Germany tie; the
  Romania withdrawal (Group 7); a qualification summary; the tournament summary.
- people 204 new (148 of the 352 squad men were already staged and are reused); grounds 3 new (Estadio Sausalito, Estadio Carlos Dittborn, Estadio El Teniente);
  clubs 6 new (Dukla Prague, Torpedo Moscow, Vasas, OFK Belgrade, 1. FC Köln, Dynamo Kyiv) with en + es histories; `seasons/1962/squads.json` 104 club rows (World Cup squad
  men of each staged club); corrections 6 (Coutinho and Mengálvio births and confidence, Humberto Maschio's year, a note on Estadio Nacional).
- No Brazilian club needed: Santos, Palmeiras (as palestra-italia-sao-paulo), Botafogo, Bangu, Fluminense, São Paulo and Portuguesa were staged.

## 1960-62 events already staged
None of the 1962 qualifiers or finals matches was staged; the only 1960-62 England games staged are Home Championship and friendlies, so no note rows were needed
for qualifiers. The two R-170 Santos placeholders Coutinho and Mengálvio are the same men as the 1962 squad (corrections propose their births). Estadio Nacional
(`estadio-nacional-santiago-chile`) was staged by R-135: a correction row appends its 1962 facts.

## Conflicts and unsure
- Qualifier dates: de.wikipedia gives dates for every tie, the en pages give none for UEFA/CONMEBOL/CAF play-offs. Where they differ the de date is used and the other noted: United
  States v Mexico (6 Nov v 3 Nov 1960) and Mexico v United States (13 Nov v 6 Nov), the Costa Rica-Honduras play-off (4 v 14 January 1961), Guatemala-Honduras (de: 0-2 at Tegucigalpa; en: awarded to Honduras, Guatemala City).
  en lists some home sides differently (Sweden-Switzerland order, Wales-Spain order): de order used.
- Netherlands-East Germany was not played (de: no entry permit); en prints a dash.
- Group pages print mislabelled lineup headings in Groups 1, 3 and the knockout page; XIs assigned by names and managers (same as R-167). Mexico v Czechoslovakia: Mašek 1' in the goal
  list and "after 15 seconds" in the text. Hungary v Bulgaria: Bulgaria's goal is Sokolov 64' on the page, Asparuhov per RSSSF (noted in the event).
- Squad number 13 is absent from Uruguay (as printed). Staged birth kept where the squads page differs: Horacio Troche (14 v 4 Feb 1936), Mario Bergara (1 Dec v 12 Jan 1937),
  Efraín Sánchez (27 v 26 Feb), Francisco Zuluaga (4 v 2 Feb), Eladio Rojas (8 Nov v 11 Aug 1934), Sergio Valdés (11 May v 9 Mar 1933), Norbert Eschmann (19 Mar v 19 Sep 1933), Ján Popluhár (12 Aug v 12 Sep),
  Guillermo Sepúlveda (29 Nov v 28 Feb 1934), Ferenc Puskás (2 v 1 Apr), José Ramos Delgado (26 v 25 Aug), Rogelio Domínguez (1932 v staged 1931), Jimmy Armfield (2 v 21 Sep), Luis Maidana and John Connelly (staged year only).
  Humberto Maschio: staged 1937 against 1933 on this page: correction proposed.
- Duplicate staged men found: `omar-sivori-1935` and `sivori-1935` are one man (a dedupe pass should pair them; the 1962 squad row uses omar-sivori-1935).
- Name matches deliberately NOT made: Jurandir (jurandir-1865 is the 1937 Palestra man; new jurandir-1940), Zequinha (zequinha-1938 differs by years; new zequinha-1934), Alberto González (1922 staged), George Eastham (1914 staged, his father), Óscar López, Héctor Hernández, Pedro Romero, Oscar Rossi.
- Mononym men (Gilmar, Didi, Vavá, Amarildo, Castilho, Pepe...) carry firstName "" and knownAs as in the staged pack. Soviet men of Dynamo Kyiv and Georgia are staged under russia; Slovaks under czech-republic.
- Clubs not staged (men have a record, no squad row): SKA Rostov; Rijeka, Vojvodina, Velež, Sloboda Tuzla; Sud América; Tolima; Westfalia Herne, Greuther Fürth, Catania, BC Augsburg, Mönchengladbach, 1. FC Nürnberg, 1. FC Saarbrücken (FV Saarbrücken is staged but is a different club), TSG Ulm;
  Atalanta, Palermo, Mantova; Luzern, La Chaux-de-Fonds (3), Grenchen, Zürich, Stade Français (2); Dynamo Praha, Spartak Trnava, TJ Slovnaft Bratislava (3), RH Brno, Spartak Praha Sokolovo (2), CKD Praha, Baník Ostrava, SONP Kladno, Tatran Prešov;
  Zacatepec, Oro, Monterrey; Tatabánya, Salgótarján, Dorog (2); Lokomotiv Sofia, Spartak Sofia (2), Spartak Plovdiv (2), Botev Plovdiv (2), Cherno More (2). Club mapping: Manchester United = newton-heath, Arsenal = royal-arsenal, Real Madrid = madrid-fc, Atlético Madrid = athletic-club-de-madrid, Atlético Bilbao = athletic-club, Peñarol = curcc, CDNA Sofia = cska-sofia, Independiente Santa Fe = santa-fe.

## Gaps
- Qualifiers: scorers only where en.wikipedia prints them (AFC, CAF, CONMEBOL, CCCF/NAFC); UEFA scorers, referees, crowds and line-ups are not printed on the pages read. The en pages print no dates for the three inter-confederation play-offs (de used).
- Venues: no opening date for El Teniente beyond 1947 and no 1962 capacity on the stadium pages (tournament-page capacities used). Estadio El Teniente page read only to character 100000.
- Substitutes: the group and knockout pages list none.

## Next
1. New club records (en + es) for the clubs above that supplied three or more men: La Chaux-de-Fonds, TJ Slovnaft Bratislava (check the Slovan Bratislava naming first), Mantova and others.
2. UEFA qualifier detail: scorers, referees and crowds from federation or national-team match archives (Scotland v Czechoslovakia play-off in Brussels, England v Portugal, the Wales-Spain ties).
3. The 1966 World Cup (England) as the next in the series.

## Fold (R-173, 2026-12-02)
- `incoming/R-173/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 128 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 190 new, 0 identical, 14 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1962/squads.json`: 101 new, 0 identical, 3 differing, 1 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `givi-chokheli-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `slava-metreveli-1936` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `viktor-ponedelnik-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vladimir-durkovic-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fahrudin-jusufi-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `milan-galic-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leo-wilden-1936` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `engelbert-kraus-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `heinz-strehl-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `enrico-albertosi-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `enzo-robotti-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-araquistain-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sigfrid-gracia-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `feliciano-rivilla-1936` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1962/squads.json: `curcc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1962/squads.json: `santos-futebol-clube` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1962/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
