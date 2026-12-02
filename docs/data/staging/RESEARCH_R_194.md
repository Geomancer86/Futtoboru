# R-194: Continental Europe 1970-71 to 1973-74 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-194`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-194)
- `era/events.json` 166 (all `press`, news-only): 44 league-season events with the full table checked in code (Bundesliga, Serie A, La Liga, Eredivisie, Primeira Divisao, French Division 1, Belgian First Division, Hungarian NB I, Polish Ekstraklasa, Czechoslovak First League, Yugoslav First League, 1970-71 to 1973-74); 81 European Cup ties (one event per tie, both legs with scorers, venues, attendances where printed; preliminary round to semi-finals, no British/Irish/Albanian/Cypriot club); the five finals matches (Ajax 2-0 Panathinaikos 1971, Inter 0-2 Ajax 1972, Ajax 1-0 Juventus 1973, Atletico 1-1 Bayern 1974 and the 0-4 replay) with both XIs and subs; the 1974 Cup Winners' Cup final (Magdeburg 2-0 Milan) with XIs; Euro 1972 (final with XIs, two semi-finals, third place, three non-British quarter-finals incl. the Hungary-Romania play-off, 8 qualifying-group events); the 1971 Bundesliga bribery scandal (one neutral event); 20 national cup finals (DFB-Pokal, Copa del Generalisimo, Coppa Italia, Coupe de France, KNVB Cup 1971-74; Copa XIs printed in the event notes).
- `people.json` 105 new men: 91 with a birth (Wikidata for 90, the Euro 1972 squads page for Schwarzenbeck), 14 placeholders (1865). 32 men reused by id (Cruyff, Beckenbauer, Gerd Muller, Keizer, Swart, Suurbier, Hulshoff, Vasovic, Facchetti, Burgnich, Boninsegna, Mazzola, Bedin, Zoff, Altafini, Pizzaballa, Schnellinger, Anquilletti, Rivera, Salvadore, Reina, Adelardo, Ufarte, Maier, Hottges, Dzodzuashvili, Khurtsilava, Banishevskiy, and Jair da Costa, Bertini, Furino, Haller found by id).
- `clubs.json` 2 new: `panathinaikos`, `magdeburg` (no founding dates on the pages read). Existing ids reused: ajax-amsterdam, internazionale-milano, juventus, ac-milan, fc-bayern-muenchen, athletic-club-de-madrid (Atletico Madrid).
- `seasons/1970-71..1973-74/squads.json` 10 club-season entries from the final XIs and substitutes (Ajax x3, Panathinaikos, Inter, Juventus, Atletico, Bayern, Magdeburg, Milan).

## Tables checked in code
44 tables: W+D+L = games, 2W+D = points (with the deductions the pages print), points in order, wins = losses, goals for = goals against. Page defects or exceptions, all recorded in the event notes:
- Serie A 1973-74: Sampdoria -3, Foggia -6 (bribery); Hellas Verona demoted to last place for bribery with 25 points (order check waived).
- Hungary 1971-72: Ferencvaros, MTK, Egyetertes -2 each; two matches recorded as losses for both sides (wins 169, losses 173).
- Hungary 1970-71: points include the 1970 Spring Championship bonus (2W+D not checked).
- France 1973-74: the points column is the bonus-point system of that year (2W+D not checked).
- Belgium 1970-71: Sint-Truidense footnote "2 points deducted?"; wins 184 v losses 182 as printed. La Liga 1973-74: wins 232 v losses 236 as printed (the refetch gave the same rows).

## Sources read (fetch tool)
en.wikipedia: European Cup 1970-71 to 1973-74 season pages (chunks 0-200,000), the four finals pages, 1974 Cup Winners' Cup final, UEFA Euro 1972 (finals), Euro 1972 final, qualifying, quarter-finals and squads pages, the league season pages listed above, 1971 Bundesliga scandal, DFB-Pokal, Copa del Generalisimo (season and final pages), Coppa Italia, Coupe de France, KNVB Cup 1970-71 to 1973-74. query.wikidata.org SPARQL (eight batches, 410-523 characters each): exact en label, footballer, birth and club list.

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Arsenal, Celtic, Everton, Derby, Liverpool and the Irish sides), and ties with Albanian or Cypriot clubs (17 Nentori, Partizani, Olympiakos Nicosia, Omonia, APOEL); Chelsea/Leeds/Rangers/Spurs finals; the Intercontinental Cups; England v West Germany at Euro 1972 and every Euro 1972 qualifier v Wales, England, Scotland, Northern Ireland, Ireland; 1974 World Cup matches and qualifiers. The UEFA Cup finals 1972-74 all had a British club.

## Conflicts and unsure
- Page summaries came through the fetch tool (a small model): scores are `unverified`.
- 1971-72 second round: the page prints 3 November for both CSKA Moscow-Standard legs (first-leg date not verified). 1972-73: the Arges-Aris second leg and some second-leg dates are inferred from the other legs of the round; Panathinaikos-CSKA Sofia second leg annulled and replayed 26 October 1972; the Ajax-Real Madrid first leg Pirri goal sat in the second-leg column of the summary (kept with the 2-1 score). 1973-74: Atvidaberg v Bayern 3-1 aet, Bayern through on penalties (printed 3-4).
- 1971 final route table could not be read cleanly; the 1974 final page: last 5,293 characters not read.
- Euro 1972: the page prints no match dates for the group games (dated by the first quarter-final day, 29 April 1972); Kremers' and Kaplychnyi's birth day differ between the squads page and Wikidata (Wikidata kept); the Hungary-Romania aggregate printed 3-3 over two legs, play-off 2-1.
- Placeholders (14): Tomaras, Vlachos, Sourpis, Grammos (no Wikidata row for the label), Kapsis (two Wikidata rows), Mitropoulos, Dimitriou, Kaligeris (not queried), Melo, Aragones, "Eusebio" (surname not printed), Alberto Fernandez (row without clubs), Heine, Hermann (rows without clubs).
- Existing duplicate not merged: `pietro-anastasi-italy-euro-1865` (placeholder) and the new `pietro-anastasi-1948`; Sandro Mazzola and Bedin are reused under their old `-1865` ids (Mazzola has 1942-11-08, Bedin no birth).
- Country slugs: Soviet Union men and Dynamo Kyiv under `russia`, Yugoslavia under `serbia`, East Germany under `germany`, Czechoslovakia under `czech-republic`/`slovakia` (as earlier lanes).

## Gaps (source ceiling and time)
- XIs of the national cup finals (only the Copa finals print them) are in event notes only, no people or squads; Taca de Portugal and Soviet, Romanian, Bulgarian, East German, Greek, Turkish, Austrian, Swiss and Nordic leagues 1970-74 not read; Belgian Cup and Taca de Portugal finals not read (Taca 1971-72 page 404, not retried).
- Cup Winners' Cup and UEFA Cup rounds other than the 1974 final (non-British ties) not read; Euro 1972 semi-final XIs not printed.
- Ajax 1970-71 and Bayern 1973-74 are final-XI squads only; no full club squads.

## Next
1. Cup Winners' Cup 1970-71 to 1973-74 and UEFA Cup 1971-72 to 1973-74 non-British ties round by round; Austrian, Swiss, Greek, Turkish, Romanian, Bulgarian, East German, Soviet and Nordic league tables 1970-74.
2. National cup finals with XIs (Copa 1971-74 men with Wikidata births, KNVB, DFB-Pokal from German Wikipedia) and Taca de Portugal / Belgian Cup finals.
3. Full club-season squads for Ajax 1971-73, Bayern 1973-74, Gladbach 1970-71, Juventus 1972-73 from season pages (squad tables place men at a club, so Wikidata births apply).

## Fold (R-194, 2026-12-02)
- `incoming/R-194/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 166 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 73 new, 0 identical, 32 differing, 0 squads unioned
- `seasons/1970-71/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971-72/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972-73/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1973-74/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `panathinaikos` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `heinz-stuy-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johan-neeskens-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerrie-muhren-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `horst-blankenburg-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arie-haan-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `takis-ikonomopoulos-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kostas-eleftherakis-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `aristidis-kamaras-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `totis-filakouris-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonis-antoniadis-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mimis-domazos-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ruud-krol-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johnny-rep-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arnold-muhren-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gianpietro-marchetti-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `francesco-morini-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `silvio-longobucco-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `franco-causio-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fabio-capello-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pietro-anastasi-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-bettega-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antonello-cuccureddu-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-luis-capon-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ramon-heredia-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-eulogio-garate-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `javier-irureta-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ignacio-salcedo-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `heraldo-bezerra-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `domingo-benegas-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `herbert-wimmer-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gunter-netzer-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jupp-heynckes-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1972-73/squads.json: `ajax-amsterdam` differs from the top-level record (top-level kept, sources/notes merged)
