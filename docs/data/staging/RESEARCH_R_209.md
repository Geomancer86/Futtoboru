# R-209: the 1982 World Cup (Spain)

Validated: `python tools/data/staging.py validate --incoming R-209` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1982 FIFA World Cup" (venues, draw date, awards, scorers, three slices), "... Group 1" to "... Group 6" (first round, line-ups by shirt number, cards, substitutions), "... Group A/B/C/D" (second round), "... knockout stage" (semi-finals, third place, final), "... squads" (all squads except the Soviet Union, whose table was cut off).
de.wikipedia: "Fußball-Weltmeisterschaft 1982" (Kuwait protest, Gijón, Schumacher-Battiston, top scorers) and "Fußball-Weltmeisterschaft 1982/Qualifikation" (every qualifying result with half-time score; dates only for the AFC/OFC final round and the play-off).
en.wikipedia player pages (birth dates) for 13 Soviet Union men: Dasayev, Sulakvelidze, Chivadze, Baltacha (b. 1958), Demyanenko, Bal, Bezsonov, Daraselia, Shengelia, Oganesian (Hovhannisyan), Borovsky, Rodionov, Susloparov.
Dead: Wikidata SPARQL (no answer in 30 s), "1982 FIFA World Cup second round" and "second group stage" (404), de "Vorrunde" and "Kader" (404), en "Fahad Al-Ahmad Al-Sabah" (404), "Soviet Union at the 1982 FIFA World Cup" (404), "Yuri Gavrilov (footballer)" and "Sergey Andreyev (footballer, born 1956)" (404).

## Counts (incoming/R-209)
- events 90: 52 finals matches (every match with referee, linesmen, crowd, scorers, cautions and sending-offs, substitutions, both XIs by shirt number with captain and manager; the semi-final shoot-out, Kuwait-France, West Germany-Austria, Hungary 10-1 El Salvador, Northern Ireland 1-0 Spain in one neutral line each); 24 qualifying events (one per qualifying group or round, all scores with half-time where printed, final tables; 7 UEFA groups, 3 CONMEBOL, 5 CONCACAF, 4 CAF rounds, 4 AFC/OFC groups/intermediate rounds); 12 dated AFC/OFC final-round matches and the 10 Jan 1982 play-off New Zealand 2-1 China; the draw (16 Jan 1982, Madrid) and the tournament result (standings 1-4, top scorers, awards, qualification summary).
- people 334 new (185 of the 519 squad men and Soviet Union men reused); grounds 11 new (Camp Nou, Sánchez Pizjuán, Vicente Calderón, Nuevo Estadio Elche, Benito Villamarín, El Molinón, La Rosaleda, La Romareda, José Rico Pérez, José Zorrilla, Carlos Tartiere); `seasons/1982/squads.json` 130 club rows (333 men, calendar-year season 1982, men at staged or core clubs only).
- corrections 11: 6 ground note rows (Balaídos, Riazor, Mestalla, San Mamés, Sarrià, Nuevo Chamartín = the Bernabéu, final and three second-round matches) and 5 person birth dates (Rummenigge, Escobar year-only; Falcão, Leandro, Luizinho from 1865 placeholders).

## Already staged and reused
Grep of era/events.json by date (1980-82) for World Cup, qualifier and 1982 finals matches found none; only unrelated club events and the 1982 Home Championship match. Grounds reused: Balaídos, Riazor, Mestalla, San Mamés, Sarrià, and the Bernabéu as `nuevo-chamartin-madrid-1947` (renamed Santiago Bernabéu 1955). Club ids: Real Madrid `madrid-fc`, Atlético Madrid `athletic-club-de-madrid`, Arsenal `royal-arsenal`, Manchester United `newton-heath`, Manchester City `ardwick`, Leicester City `leicester-fosse`; core ids `aston-villa`, `nottingham-forest`, `stoke`, `burnley`, `blackburn-rovers`, `everton`, `linfield`. Country slugs: West Germany/East Germany `germany`, Yugoslavia `serbia`, Soviet Union `russia`, Czechoslovakia `czech-republic`, Northern Ireland and Republic of Ireland `ireland`, Zaire `democratic-republic-of-the-congo`, Gambia `the-gambia`, Netherlands Antilles `netherlands`, Libya `lybia`, United States `united-states`; Hong Kong and Macau have no core country (left out of the scope). Kuwait, Honduras, El Salvador, Cameroon, Algeria, New Zealand are all core countries.

## Conflicts and unsure
- The group pages print lineup headings misplaced in several matches (Group 2 Algeria-Chile, Group 3 Argentina-El Salvador, Group 4 France-Czechoslovakia and England-Kuwait, Group 5, Group 6); XIs were assigned by manager, captain or player names (flagged in each event). Second-round Group D Austria-Northern Ireland: the relayed XIs look wrong (Jim Platt in goal, Austrian men the squads page lists as substitutes); staged as relayed with a FLAG. Group A Poland-Belgium and Group C subs are as printed (Causio and Valdano named without minute).
- Peru 22 June: three substitutes on at 50' with two off; New Zealand 23 June: three on at 78' with two off; Algeria-Austria Tlemçani. Scotland v Brazil: the page prints ten starters; Asa Hartford (shown going off at 68') is added as the eleventh by the compiler (flagged). Maradona's red card against Brazil and Gallego's against Italy are as printed.
- Hrubesch's goal in Gijón is the 10th minute (group page) or the 11th (de.wikipedia). The Schumacher-Battiston collision is 57' on de.wikipedia; the knockout page lists Battiston on 50', off 60'. Nobody on the pages read states the referee's decision. Kuwait-France account is from de.wikipedia only (no minute printed; the en pages read do not mention it).
- Third-place match: no substitute name for the Poland change at 46' (the page printed only the minute).
- Qualifier dates are not printed except the AFC/OFC final round and the play-off: the other 24 qualifying events are placed at 1981-12-31 with year certainty. AFC/OFC group 4 (Far East) results before the intermediate rounds are cut off; only Hong Kong 0-1 China is listed, plus the intermediate groups, semi-finals and final. CAF walkovers are listed (Ghana, Uganda withdrew; Libya-Egypt awarded).
- Squads: West Germany, Chile 1-11 and the Soviet Union came from the page's other slices; the Soviet Union squad table was cut off, so 13 Soviet men have births from their own pages, Gavrilov and Andreyev are 1865 placeholders, Blokhin reuses `oleg-blokhin-1952`; Soviet men are in no club row except spartak-moscow, dinamo-tbilisi, dynamo-kyiv, torpedo-moscow (Oganesian at Ararat Yerevan and Borovsky at Dinamo Minsk have no staged club).
- Unsure id pairs (not merged): `mario-soto-1950` v `mario-soto-1933`/`mario-soto-1865`; `jos-daerden-1954` v `jos-daerden-tongeren-1865`; `joaquin-1956` v `joaquin-sevilla-1865`; `john-o-neill-1958` v `john-oneill-1865-2`; `ricardo-gallego-1959` v `gallego-1944`; `renato-1957` v `renato-1944`. Existing `waldir-peres-1951` (born 1951-01-02) and `viv-anderson-1956` (1956-07-29) differ from the squads page (2 Feb 1951, 29 Aug 1956): kept, not corrected. Falcão, Leandro and Luizinho are corrected on the assumption that the staged mononym placeholders are the same men (country brazil).
- KSV Waregem (squads page) is not mapped to the staged `sv-waregem`; Honduran Platense and Olimpia are not mapped to the Argentine `platense` or Paraguayan `olimpia-asuncion`.

## Gaps
- Clubs of the squads page not staged under any id (Monaco, Paris Saint-Germain, Beveren, Lokeren, Kortrijk, Videoton, Győr, Debrecen, Admira/Wacker, Widzew Łódź, Lech Poznań, Arka Gdynia, the Algerian, Kuwaiti, Honduran, Salvadoran and New Zealand clubs, Athletic Bilbao, Sporting Gijón, Sporting CP, Toulouse, Tours, Auxerre, Laval, Cesena, Udinese and about 40 more) have no squad row; no new club records, so no Spanish or Portuguese text.
- Referees, linesmen and managers are named in the event notes only (no officials staged); their births are not read.
- Capacities and coordinates of the new grounds are not staged (the tournament page's venue table came through the fetch tool unlabelled by layout).
- 1982 qualifying: no line-ups, referees or crowds anywhere read.

## Next
1. Club records (en + es) for the unstaged 1982 squad clubs listed under Gaps (Algerian, Kuwaiti, Honduran, Salvadoran, New Zealand and Belgian/Hungarian/Polish clubs first).
2. 1982-83 English First Division and the 1982-83 European club season.
3. 1986 World Cup qualifiers and finals in the same model (Scotland, England, Northern Ireland).

## Fold (R-209, 2026-12-02)
- `incoming/R-209/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 317 new, 0 identical, 17 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/squads.json`: 128 new, 0 identical, 2 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `thomas-allofs-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `walter-meeuws-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerard-plessers-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `guy-vandersmissen-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `stanislav-seman-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ladislav-vizek-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-berger-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `libor-radimec-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frantisek-stambachr-1953` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonio-maceda-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `zlatko-krmpotic-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nikola-jovanovic-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `milos-sestic-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tengiz-sulakvelidze-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `aleksandre-chivadze-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vitaly-daraselia-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ramaz-shengelia-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1982/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1982/squads.json: `cobreloa` differs from the top-level record (top-level kept, sources/notes merged)
