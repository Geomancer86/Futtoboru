# R-176: Continental Europe 1962-63 to 1965-66 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-176`: 0 errors. Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-176)
- `era/events.json` 164 (all `press`, news-only): European Cup 1962-63 to 1965-66 (every tie read, preliminary round to semi-finals, one event per tie, plus the four finals with both XIs); Intercontinental Cup 1963 (three matches with XIs), 1964 (three matches, play-off XIs), 1965 (two legs with XIs), 1966 (two legs with XIs); Cup Winners' Cup 1964 final and replay with XIs; Fairs Cup finals 1963, 1964, 1965 and 1966 (scores, scorers, venues; XIs only for 1966, which the page garbles) with semi-final notes; European Nations' Cup 1964 (semi-finals, third place, final with both XIs, qualifying scores); 23 league seasons (full tables, checked in code: Serie A 1962-66, La Liga 1962-66, Bundesliga 1963-66; top-four tables: Primeira Divisao, French Division 1 1962-63, 1964-65 and 1965-66, Eredivisie, Belgian First Division 1962-66), with the Bologna play-off in the 1963-64 Serie A event; the 1963 German championship final with both XIs and the final-round groups; Copa del Generalisimo finals 1963-66 with XIs; DFB-Pokal finals 1964-66, Coppa Italia finals 1964-66 (no XIs on the pages).
- `people.json` 119 new men: 75 with a Wikidata birth (exact label, footballer, birth year 1906-1944, club list holding a club a staged page places him at, said in each note), 44 placeholders (1865). About 70 existing men reused (Di Stefano, Puskas, Pele, Eusebio, Kocsis, Altafini, Gento, Jusufi, Galic...).
- `seasons/1962-63..1965-66/squads.json` 24 club-season entries of the final XIs (Benfica, Milan, Inter, Real Madrid, Partizan, Santos, Independiente, Borussia Dortmund, Sporting, MTK, Barcelona, Zaragoza, Atletico Madrid, Athletic Bilbao).
- No clubs, grounds, places or core corrections.

## Tables checked in code
23 tables: W+D+L = games, 2W+D = points, points in order; the 11 full tables also wins = losses and goals for = goals against. 0 defects found.

## Sources read (fetch tool)
en.wikipedia: European Cup 1962-63 to 1965-66 (three 100,000-character chunks each) and the four finals; 1963-66 Intercontinental Cup pages; 1964 Cup Winners' Cup final; Fairs Cup 1962-63 to 1965-66 (two chunks each) and the 1966 final page; UEFA Euro 1964 and its qualifying; Serie A, La Liga, Bundesliga 1962-63 to 1965-66, Primeira Divisao, French Division 1, Belgian First Division, Eredivisie; Copa del Generalisimo finals 1963-66; DFB-Pokal 1963-66; Coppa Italia 1963-66; 1963 German championship. es.wikipedia: Eurocopa 1964 (the XIs of the final). query.wikidata.org SPARQL: three batches of births (URLs under 1,900 characters, club lists returned). 404 (not retried): en `UEFA_Euro_1964_final`.

## Skipped on purpose
Every tie v England (Everton, Ipswich, Liverpool, Manchester United, Leeds, Chelsea, West Ham, Tottenham; the Liverpool-Inter and Manchester United-Partizan semi-finals, the Fairs Cup semi-finals Leeds-Zaragoza, Chelsea-Barcelona and Manchester United-Ferencvaros are named only inside other events' notes); the Tottenham 1963 and West Ham 1965 Cup Winners' Cup finals (R-175); the 1964-65 Cup Winners' Cup and 1965-66 Cup Winners' Cup (Dortmund v Liverpool is v England); every 1962 and 1966 World Cup match and qualifier; ties with an Albanian or Cypriot club (no country slug staged); Ireland v Spain/Austria qualifiers.

## Conflicts and unsure
- 1963 final: Altafini's second goal 66' (final page) or 69' (season page). 1966 Intercontinental Cup: first-leg and second-leg attendances swapped between infobox and match sections. 1966 Fairs Cup final: the page's XI headings contradict its own scorers; assigned by scorers and managers (Barcelona manager Roque Olsen, Zaragoza Daucik). 1966 Copa final, 1965 Copa final and the 1963 Intercontinental Cup XIs: headings swapped, assigned by scorers and managers. 1966 European Cup semi-final first leg attendance 54,232 repeats the quarter-final figure.
- Coin tosses: Dukla-Gornik 1964-65 and Anderlecht-Bologna 1964-65 (winner inferred from the next round's pairing). Two Wikidata dates for Raul Bernao (1941-01-01 staged).
- No qualifying Wikidata item returned (placeholders): Sandro Mazzola, Gianfranco Bedin, Pirri (born 1945, outside the window), Paco Santamaria, Manuel Sanchis and others (see people.json notes). Trapattoni's item was returned but its club list holds no Milan (Juventus, Varese, Italy), so he is a placeholder by the rule.
- Victor Benitez (Milan) is reused as `victor-benitez-1935`; `victor-benitez-1936` is probably a duplicate of the same Peruvian (two ids already staged, not merged here).
- Existing placeholders reused: Costa Pereira, Santana, Jose Neto (Benfica), Felo, Isidro, Pereda (`chus-pereda-real-madrid-1865`), Ramiro, Calvet, Geraldino, Mengalvio, Lima, Coutinho, Dalmo (Santos), Konietzka.
- Event dates: league tables carry `season` certainty on 30 June (no final-day date on the pages); preliminary-round and second-leg dates that are not printed use the last printed date with `month` certainty.
- Period countries: Yugoslavia `serbia`, USSR `russia`, Czechoslovakia `czech-republic`, West/East Germany `germany`.

## Gaps (source ceiling and time)
- Austria, Switzerland, Hungary, Yugoslavia, USSR and Czechoslovakia league seasons 1962-66 not read; Portugal, France 1963-64 (champions only on the page), Belgium and Netherlands are top-four only; Taca de Portugal, Coupe de France 1963-66 and the Cup Winners' Cup 1962-63 and 1964-65 ties (other than the 1964 final) not read.
- Fairs Cup final XIs 1963-65 and the Fairs Cup rounds before the quarter-finals not staged; European Cup first-round second-leg dates for some preliminary ties are not printed.
- 1964 Intercontinental Cup first and second leg XIs not printed on the page; Dortmund and Koln 1963 final: Koln has no club record so its XI is only in the event note.

## Next
1. League seasons 1962-66 for Austria, Switzerland, Hungary, Yugoslavia, USSR, Czechoslovakia plus the Taca de Portugal and Coupe de France finals.
2. Cup Winners' Cup 1962-63 and 1964-65 ties (non-English) and Fairs Cup rounds 1962-66 (non-English, non-Scottish).
3. Club records for 1. FC Koln, Penarol, Dukla Prague, Gornik Zabrze, Dinamo Zagreb, Ferencvaros squads (Fairs 1965 XIs from the final page).

## Fold (R-176, 2026-12-02)
- `incoming/R-176/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 164 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 110 new, 0 identical, 9 differing, 0 squads unioned
- `seasons/1962-63/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1963-64/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1964-65/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `bruno-mora-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gianni-rivera-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `istvan-nagy-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jair-da-costa-1940` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `laszlo-bodor-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mario-david-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `milutin-soskic-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `severino-reija-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vladica-kovacevic-1940` differs from the top-level record (top-level kept, sources/notes merged)
