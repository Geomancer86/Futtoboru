# R-202: the 1978 World Cup (Argentina)

Validated: `python tools/data/staging.py validate --incoming R-202` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1978 FIFA World Cup" (three slices), "... Group 1/2/3/4", "... Group A", "... Group B" (second round), "... final", "... squads" (all 16 squads), "1978 FIFA World Cup qualification (UEFA)" (final group tables only),
"Wales national football team home stadium" (Anfield), stadium pages Gigante de Arroyito, Estadio Malvinas Argentinas, Estadio Mario Alberto Kempes, Estadio José María Minella, Estadio José Amalfitani.
de.wikipedia: "Fußball-Weltmeisterschaft 1978/Qualifikation" (every qualifier with date, city, score, half-time, two slices) and "Fußball-Weltmeisterschaft 1978/Finalrunde" (third place and final summaries).
Dead: "1978 FIFA World Cup third place play-off" (404); the third-place match has no line-ups on any page read. No Wikidata (the squads page prints every birth date).

## Counts (incoming/R-202)
- events 293: 252 qualifiers as news-only events (UEFA groups 1-9 and the Hungary-Bolivia play-off, CONMEBOL groups 1-3 and the Cali final round, CONCACAF zones and the Mexico final round, AFC/OFC groups 1-5 and the final round, CAF rounds preliminary to final);
  36 finals matches of the first round and second round with referee, linesmen where printed, crowd, goals, cautions, substitutions and both XIs by shirt number with captain and manager; the third-place match (score, scorers, referee, crowd, cautions, no XIs); the final (XIs, referee and linesmen, crowd, goals, cautions);
  three summary events (qualification complete 11 Dec 1977, the result with top scorers, firsts and venues and one neutral line on the military government, Argentina 6-0 Peru as the match that decided the final place).
- people 260 new (92 of the 352 squad men were already staged and reused); grounds 5 new (Gigante de Arroyito, Ciudad de Mendoza, Chateau Carreras, Minella, Amalfitani); clubs 0 new; `seasons/1978/squads.json` 94 club rows (248 men at staged clubs, not full club squads).
- corrections 2: note rows on `estadio-monumental-river-plate` (all nine 1978 matches there) and on `press-1966-0706-fifa-awards-1974-world-cup-west-germany` (1978 host awarded at the same meeting).

## Already staged and reused
Grep of era/events.json by date for 1976-1978 found no World Cup qualifier or 1978 finals match: only R-198 England friendlies and the R-198/R-199 club events, none overlapping. Grounds: Monumental reused (id estadio-monumental-river-plate). People reused by id or exact birth date and surname.
Club ids: Real Madrid `madrid-fc`, Atlético Madrid `athletic-club-de-madrid`, Manchester United `newton-heath`, Manchester City `ardwick`, Palmeiras `palestra-italia-sao-paulo`, Sporting Cristal `sporting-cristal` (a duplicate `sporting-cristal-lima` exists in staging).
Country slugs: West Germany and East Germany `germany`, Yugoslavia `serbia`, Soviet Union `russia`, Czechoslovakia `czech-republic`, Northern Ireland and Republic of Ireland `ireland`, Netherlands Antilles `netherlands`, Upper Volta `burkina-faso`, Congo `republic-of-the-congo`, Libya `lybia` (the core id as spelled), Chinese Taipei `taiwan`. Hong Kong has no core country and is left out of its matches' scope.

## Conflicts and unsure
- The group pages print team headings and XIs out of order in places; the fetch assigned lineups by manager and goal scorers (as in R-195). The page text was relayed through a summary tool: names and minutes are as relayed.
- Crowds: Brazil-Spain 34,771 (Group 3 page) v 31,278 (Minella page); Italy-France and the other Mar del Plata matches agree. Capacities: Monumental/Amalfitani/Córdoba unlabelled in the tournament page's venue table (74,624, 49,318, 46,986), so only the labelled ones are staged.
- Argentina-Hungary 2 June: red cards printed as second yellows for Törőcsik 88' and Nyilasi 89' under the headings of their earlier cautions.
- Brazil-Sweden: the caution "Oscar (Sweden) 87'" is printed that way (Oscar is a Brazil shirt). Austria-Spain: "2 Toño" is not on the squads page (shirt 2 there is Antonio de la Cruz). Tunisia shirt 8: Hamadi Agrebi printed, linked to Mohamed Ben Rehaiem (staged as Ben Rehaiem).
- Final: the substitution pairing (Houseman/Larrosa for Ardiles/Ortiz) and cautions differ between the final page and de.wikipedia (the German page adds Neeskens); staged as printed, flagged.
- Third place: Dirceu 71' (tournament page) v 72' (de.wikipedia).
- Qualifiers: AFC/OFC group 4 (Arabia) prints no city; Chinese Taipei-New Zealand is dated 23 Jul 1977 on the page, out of sequence (March); the four African walkovers are named from the page's notes and not staged. Wales' "home" match v Scotland is "Liverpool" on the German page; Anfield comes from the Wales stadium page (no crowd printed).
- "England eliminated by Italy on goal difference" is the final Group 2 table (+14 v +11, both 10 points), derived and stated in the 16 Nov 1977 event; the Argentina-Peru "needed four goals" line is derived from the printed Group B table.
- Unsure id pairs (not merged): same-name pairs may exist where an older placeholder (name-1865) differs; birth-date and surname were the only matching keys for reuse. `pirri-madrid-fc-1865` (born 1945-03-11) was reused for Pirri.

## Gaps
- Qualifier line-ups, referees and crowds are not printed anywhere read; only date, city, score and half-time (the Wales-Scotland Anfield crowd and scorers are missing).
- Third-place match: no line-ups, linesmen or substitutions. Draw date not read.
- Squads: only men at staged clubs have a 1978 row; 58 clubs of the squads are not staged (Újpesti Dózsa, Saint-Étienne, Lyon, Monaco, Bastia, Roda JC, Twente, Sporting Gijón, MSV Duisburg, SSW Innsbruck, Zagłębie Sosnowiec, ŁKS Łódź, Legia Warsaw, the Tunisian and Iranian clubs and about 40 more). Hugo Hovenkamp's club is not shown on the page.
- Referee and coach births are not staged (no officials staged for this batch).

## Next
1. Club records (en + es) for the unstaged 1978 squad clubs: Újpesti Dózsa, Saint-Étienne, Lyon, Monaco, Bastia, Roda JC, Twente, Sporting Gijón, MSV Duisburg, SSW Innsbruck, Legia Warsaw, ŁKS Łódź, Zagłębie Sosnowiec, Club Africain, CS Sfaxien, Persepolis, Taj, Shahbaz, Pas.
2. 1978-79 English First Division and European club season (Nottingham Forest's European Cup; Liverpool).
3. 1982 World Cup qualifiers and finals in the same model (Scotland, England and Northern Ireland all qualified).

## Fold (R-202, 2026-12-02)
- `incoming/R-202/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 293 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 234 new, 0 identical, 26 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1978/squads.json`: 94 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gerard-janvion-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `christian-lopez-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dominique-bathenay-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claude-papi-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dominique-rocheteau-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tibor-nyilasi-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gyozo-martos-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tibor-rab-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gaetano-scirea-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marco-tardelli-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `manfred-kaltz-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rudi-kargus-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-sara-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `erich-obermayer-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `herbert-prohaska-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-pirkner-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ernst-baumeister-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hubert-baumgartner-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-poortvliet-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `adrie-van-kraay-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-lubse-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ernie-brandts-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `don-masson-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jim-blyth-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `stuart-kennedy-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `graeme-souness-1953` differs from the top-level record (top-level kept, sources/notes merged)
