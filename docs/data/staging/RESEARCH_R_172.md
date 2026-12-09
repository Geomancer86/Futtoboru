# R-172: Continental Europe 1958-59 to 1961-62 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-172`: 0 errors. Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-172)
- `era/events.json` 88 (all `press`, news-only): 44 league seasons with full tables checked in code (Serie A 4, La Liga 4, Primeira Divisao 4, Division 1 4, Eredivisie 4, Belgium 4, Austria 4, Swiss NLA 4, Hungarian NB I 4, Yugoslav Prva Liga 4, Soviet 1959, DDR 1959, 1960 and 1961-62) plus the Soviet 1960 and 1961 champions (no single table on the pages); 4 West German finals with both XIs and the final-round groups; 4 Copa del Generalisimo finals with both XIs and semi-finals; European Cup 1958-62 (every round, 4 finals with both XIs); Cup Winners' Cup 1960-61 (non-Rangers ties) and 1961-62 (all non-Dunfermline ties, final and replay with XIs); Fairs Cup 1958-60, 1960-61, 1961-62 (non-Scottish ties; the 1960-61 final); European Nations' Cup 1960 (round of 16, quarter-finals, semi-finals, third place, final with both XIs).
- `people.json` 140: 113 with a Wikidata birth (exact label, footballer, birth year 1906-1944; club list checked for 22 of them, the rest by the year window only, said in each note), 27 placeholders (1865). Reused: Di Stefano, Kopa, Puskas, Kubala, Kocsis, Czibor, Fontaine, Piantoni, Hamrin, Yashin, Netto, Jerkovic, Sekularac, Uwe Seeler and about 70 other men already staged (Rogelio Dominguez = `rogelio-antonio-dominguez-1931`, Alfred Schmidt = `aki-schmidt-1935`, Luis Suarez = `luis-suarez-1935`).
- `seasons/1958-59..1961-62/squads.json` 14 club XIs of the four European Cup finals (Real Madrid x3, Reims, Barcelona, Benfica x2), the German finals (Frankfurt x2, Offenbach, Hamburg, Dortmund) and the 1962 Cup Winners' Cup final (Atletico, Fiorentina); `seasons/1959..1962/squads.json` the Copa XIs (7). No Koln, Nurnberg, Granada, USSR or Yugoslavia squads: those clubs are not staged, so the XIs are only in the event notes (no club or national-team records were invented).
- No clubs, grounds, places or core corrections.

## Tables checked in code
44 tables: W+D+L = games, 2W+D = points (except the three noted deductions: Genoa 1959-60 printed 0, Szombathelyi Haladas 1958-59, Wismut 1961-62), points in order, wins = losses, goals for = goals against. One page defect: Yugoslav 1958-59 sums to 402 for and 401 against (not corrected). Stray digits corrected from the printed goal difference or the arithmetic: Austria 1958-59 (Wiener SC 104:350 and 46:60), Austria 1959-60 to 1961-62 (a trailing zero on goals against), the Swiss pages 1959-60 to 1961-62 and the DDR pages (every goals-against value, points as 39:13).

## Sources read (fetch tool)
en.wikipedia: European Cup 1958-59, 1959-60, 1960-61, 1961-62 (two chunks each) and the four finals; Cup Winners' Cup 1960-61, 1961-62 (two chunks) and the 1962 final; Inter-Cities Fairs Cup 1958-60, 1960-61, 1961-62 (two chunks); 1960 European Nations' Cup, its final, squads and qualifying; Serie A and La Liga 1958-59 to 1961-62, Primeira Divisao, French Division 1, Eredivisie, Belgian First Division, Hungarian NB I, Yugoslav First League 1958-59 to 1961-62, Soviet Top League 1959-61; 1961 Ballon d'Or; the Copa del Generalisimo finals 1959-62 (en). es.wikipedia: Copa del Generalisimo 1959-62. de.wikipedia: Deutsche Fussballmeisterschaft 1958/59 to 1961/62, Osterreichische Fussballmeisterschaft and Schweizer Fussballmeisterschaft 1958/59 to 1961/62, DDR-Fussball-Oberliga 1959, 1960, 1961/62. query.wikidata.org SPARQL: three batches of births (URLs under 1,900 characters) and two club-list checks. 404 (not retried): es.wikipedia "Copa del Generalisimo 1959" under the shorter title (the long title `Copa_del_Generalisimo_de_futbol_1959` works).

## Skipped on purpose
Intercontinental Cup (R-170); every tie of Tottenham (staged) and of Scottish clubs (Hearts, Hibernian, Rangers, Dunfermline: R-171), including Rangers' CWC final legs v Fiorentina (named only as a winner line in the Cup Winners' Cup 1960-61 event); every match v England, Scotland, Wales, Northern Ireland, Ireland (the Ireland v Czechoslovakia Nations' Cup tie); every 1962 World Cup match and qualifier.

## Conflicts and unsure
- Copa 1959 final: Granada's scorer is Arsenio on the Spanish page, Ramon Carranza on the English page. 1961 final referee: Lloris (es, infobox) or Llopis (match box). 1962 Copa final and the CWC replay XIs: the pages list the squads without marking starters (11 names each). 1960 and 1959 headings over the XIs are scrambled on the English pages; assigned by managers and scorers. 1959 European Cup final XIs likewise.
- 1962 European Cup final: Eusebio's second goal at 67' (final page) or 69' (season page); the CWC 1962 final attendance 29,066 (final page) or 27,000 (season page).
- Nations' Cup: the qualifying page prints no leg dates, scorers or venues; the round-of-16 and quarter-final events carry scores only (the quarter-final qualification dates are the infobox's). Semi-finals and the third-place match have no XIs.
- Wikidata births: `Vladimir Durkovic` (two dates on one item), `Can Bartu`, `Gianfranco Petris` and `Jose Manuel Moya` staged as YYYY-01-01 with a note. `Foncho` is staged as Alfonso Rodriguez Salas, `Rodri` as Francisco Rodriguez Garcia (names printed on the final pages).
- Placeholders (id year 1865, 27): Antonio Ruiz, Costa Pereira, Santana, Germano (Germano de Figueiredo), Jose Neto, Felo, Isidro, Pantaleon, Miche, Chus Herrera, Alvarito, Ramiro, Chuzo, Polo, Jorge Mendonca, Vicente Diaz, Rafael Piris, Ramoni, Jose Maria Pellejero, Juan Vazquez, Loren, Jose Luque, Marcelino Campanal, Amilcare Ferretti, Istvan Sztani and others without an exact-label item. `germano-1911` (staged, Brazilian) and `jose-neto-academica-1865` were not reused (different men).
- Event dates: the 1958-59 first round and the 1958-59 quarter-final/semi-final event have no printed dates on the chunk read and carry `season` certainty (31 Dec 1958, 31 May 1959); the Fairs Cup 1961-62 second round and the Nations' Cup round of 16 are staged on the last printed or season date.
- The 1960-61 Fairs Cup final (27 Sep and 11 Oct 1961) and the 1962 Cup Winners' Cup replay (5 Sep 1962) fall in the next season by date but belong to the edition.
- Period countries as in STAGING_SCHEMA_PROPOSALS section 8: Yugoslavia `serbia`, USSR `russia`, Czechoslovakia `czech-republic`, West/East Germany `germany`; Northern Ireland club ties are tagged `ireland`.

## Gaps (source ceiling)
- Hungary: no 1958-62 national XI; no Hungarian, Dutch, Belgian, Portuguese, Austrian, Swiss, Yugoslav, DDR or Soviet club XIs or squads; no coaches for most champions (the pages print none). The Latin Cup, Mitropa Cup and Coppa Italia, Taca de Portugal, Belgian Cup, Coupe de France 1959-62, Dutch KNVB Cup and the national cup finals of the smaller countries are not staged.
- European Cup 1958-59 first round and later rounds have no dates, venues or scorers on the chunk read; the final 55,000 characters of the 1958-59 page were not read.
- Nations' Cup 1960: no semi-final XIs (the squads are in the semi-final event note); qualifying dates and scorers not on the pages read.
- Koln, Nurnberg and Granada have no club records (so no squads); Segunda tables, Zamora trophies, Serie A coaches and Fairs Cup XIs are not staged. Grounds with coordinates (Hampden, Wankdorf, Neckarstadion, Heysel) not reached.

## Next
1. Club records for 1. FC Koln, 1. FC Nurnberg and Granada CF, then their final XIs (already in the event notes) as squads; Soviet 1960 and 1961 tables from a single-table source.
2. Domestic cups 1958-62 (Coppa Italia, Coupe de France, Taca de Portugal, Belgian and Dutch cups) and the Mitropa and Latin Cup.
3. The 1962-63 season: Juventus-Inter-Milan Serie A, the 1962 World Cup aftermath (excluded here), the Fairs Cup 1962 final legs.

## Fold (R-172, 2026-12-02)
- `incoming/R-172/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 130 new, 0 identical, 10 differing, 0 squads unioned
- `seasons/1958-59/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1959-60/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1959/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1960-61/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1960/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1961-62/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1961/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1962/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `pachin-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-maria-vidal-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `canario-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luis-del-sol-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fernando-cruz-1940` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-augusto-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mario-coluna-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `domiciano-cavem-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eusebio-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonio-simoes-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1960/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
