# R-165: Italy and Spain 1954-55 to 1957-58 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-165`: 0 errors (383 new warnings: no position, XI-only squads, placeholders). Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-165)
- `era/events.json` 53: 4 Serie A champions (Milan 1955, Fiorentina 1956, Milan 1957, Juventus 1958) and 4 La Liga champions (Real Madrid 1955, Athletic 1956, Real Madrid 1957 and 1958), all eight with the full table; 4 Copa del Generalísimo finals 1955-58 with both XIs and semi-finals; 11 Real Madrid European Cup ties (1955-56: Servette, Partizan, Milan, the final v Reims 4-3; 1956-57: Rapid Wien with the play-off, Nice, the final v Fiorentina 2-0; 1957-58: Royal Antwerp, Sevilla, Vasas, the final v Milan 3-2 a.e.t.), the final events carry both XIs; 3 Inter-Cities Fairs Cup events (1955-58 format and groups, semi-finals, the London XI v Barcelona XI final 2-2 and 0-6); Kopa to Real Madrid (1956) and Puskás to Real Madrid (1958, neutral wording); 16 Italy and 9 Spain internationals 1954-58 (scores, scorers, venues, crowds and referees for Italy; no XIs).
- `people.json` 92: 56 with a Wikidata birth, 36 placeholders (1865) for surname-only or unmatched names. Reused: Di Stéfano, Kopa, Rial, Lesmes, Miguel Muñoz, Santamaría, Jonquet, Magnini, Cervato, Segato, Julinho, Gratton, Liedholm, Schiaffino, Cedrún, Orúe, Garay, Canito, Gaínza (Piru), Busto, Arza, Doménech, Heriberto Herrera, Francisco Molina, Ramallets, Segarra, Basora, Kubala, Villaverde, Dagoberto Moll, Nordahl, Pivatelli, Badenes, John Charles.
- `seasons/1955..1958/squads.json`: the eight Copa XIs (calendar-year seasons, as R-157). `seasons/1955-56`, `1956-57`, `1957-58`: the six European Cup final XIs (Real Madrid x3, Reims, Fiorentina, Milan) plus 21 league top-scorer entries per club (Nordahl, Pivatelli, Virgili, Da Costa, Charles and Sívori for Juventus 1957-58, Di Stéfano, Arza...). `seasons/1954-55`: scorer entries.
- No clubs, grounds or core corrections.

## Tables checked in code
All eight tables: W+D+L = 34 (Serie A) or 30 (La Liga) for every row, 2W+D = points, points non-increasing, goals for = goals against and wins = losses. Goal totals: Serie A 832 / 838 / 845 / 880; La Liga 899 / 908 / 777 / 792. No page defect found.

## Sources read
en.wikipedia: Serie A and La Liga 1954-55 to 1957-58, European Cup 1955-56, 1956-57, 1957-58 (long pages read in two chunks), the 1956, 1957 and 1958 European Cup finals, Inter-Cities Fairs Cup 1955-58, Raymond Kopa, Ferenc Puskás, Real Madrid CF (summary only), Italy national football team results (1950-1969). es.wikipedia: Copa del Generalísimo 1955, 1956, 1957, 1958, Anexo Partidos de la selección de España. query.wikidata.org SPARQL: four batches (URL under 1,400 characters) with exact en labels, `footballer`, birth and club list.
404 (not retried): it.wikipedia "Incontri ufficiali della nazionale di calcio dell'Italia dal 1950 al 1959", en.wikipedia "Spain national football team results (1950-1969)".

## Conflicts and unsure
- European Cup page chunks: the 1956-57 and 1957-58 pages' first chunks were cut before the ties; the second chunk gave them. The 1956-57 Nice second leg (scorers, crowd, referee), the Sevilla scorers in the 1958 second leg and the Partizan 25 December 1955 first-leg date are as printed.
- 1958 final page prints one mixed scorer line and then corrects it; the corrected scorers are staged. 1958 and 1955 Copa XIs are in page order, no shirt numbers.
- The 1958 final XI for Real Madrid has no Marquitos/Mateos; the XI is as printed.
- Eulogio Martínez has two Wikidata births (11 March and 11 June 1935): year staged. Dagoberto Moll: staged birth 1927-07-22 (reused), Wikidata prints 12 July. Ramón Alberto Villaverde taken as `ramon-villaverde-1930` (Uruguayan, born 1930) by name and club only. Cheché Martín of Atlético (1956) not assumed the same as the Barcelona man of 1951. `luigi-radice-1935` (not `felice-radice-1865`).
- Wikidata namesakes rejected: Manuel Torres (b. 1978, Panama), Enrique Romero (b. 1971), José Hernández (1990s), Mario Bergamaschi b. 1913 (Brescia).
- Not found on Wikidata by exact label (placeholders): Joseíto, Manuel Torres, Chus Pereda, Artetxe (José Luis), Mauri Ugartemendia, Azcárate, Jesús Lorenzo, Marcaida, Etura, the Sevilla 1955 XI (except reused), Cheché Martín, Verde, José Hernández, Miguel González, Agustín Sánchez, Olivella, Brugué, Gensana, Sampedro, the Español 1957 XI (except Train, Argilés, Moll), René-Jean Jacquet, Léon Glowacki.
- Team labels as printed: Atlético Bilbao is staged as `athletic-club`, Atlético Madrid as `athletic-club-de-madrid`, Real Madrid as `madrid-fc`, Inter as `internazionale-milano` (no Inter squads here).
- West Germany staged as `germany`, Yugoslavia as `serbia`, Czechoslovakia as `czech-republic`.

## Gaps
- No XIs for Italy or Spain internationals (the results pages print none; no other source found within the fetch rules).
- Serie A: coaches, Gre-No-Li-style season detail, Latin Cup, Coppa Italia 1958 final; Udinese, Padova, Sampdoria and other table clubs are not staged as clubs. Real Madrid squads beyond XIs, Zamora Trophy, Pichichi ranks below 5, Segunda tables.
- European Cup: Real Madrid ties only (Reims, Fiorentina and Milan ties summarised in route notes); Manchester United ties skipped (staged); no Fairs Cup XIs.
- Kopa's and Puskás's move dates are not on the pages read (month/year placeholders).

## Next
1. Spain and Italy XIs 1954-58 from a per-match source (eu-football.info or a federation archive) if one is fetchable.
2. Serie A coaches and squads 1954-58 (Milan of Gre-No-Li's successors, Fiorentina 1956, Juventus Charles-Sívori), La Liga squads of Real Madrid 1954-58 (Villalonga, Carniglia).
3. The 1958 World Cup (Sweden) for Italy's absence and Spain's qualifiers, and the 1958-59 season (Puskás's first, Barcelona's league and Fairs Cup).

## Fold (R-165, 2026-12-02)
- `incoming/R-165/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 53 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 88 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1954-55/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955-56/squads.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1955/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956-57/squads.json`: 5 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1956/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957-58/squads.json`: 8 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1957/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1958/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `michel-leblond-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ernesto-grillo-1929` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ernesto-cucchiaroni-1927` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eulogio-martinez-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1955-56/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1956-57/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1957-58/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
