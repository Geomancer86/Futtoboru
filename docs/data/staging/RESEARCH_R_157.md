# R-157: Italy and Spain 1950-54 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-157`: 0 errors. Model: Sonnet. Fetch tool only (no curl), no bot check or refusal met.

## Counts (incoming/R-157)
events 51: Serie A champions 1950-51 to 1953-54 (Milan, Juventus, Inter, Inter) and La Liga champions (Atlético Madrid, Barcelona, Barcelona, Real Madrid), all eight with full tables; Segunda group winners 1950-51 to 1953-54; Coppa Italia not held 1943-58 (one note); Barcelona "five cups" 1952; Kubala signing (15 Jun 1950, FIFA ban); the 1953 Di Stéfano dispute (one neutral event, en and es pages, figures that differ are both given); Copa del Generalísimo finals 1951-54 with both XIs; 17 Italy matches 1951-54 (skipping v England 18 May 1952 and the two staged Olympic games) with XIs for the three 1954 World Cup games; 14 Spain matches no. 86-99 (no XIs: the es list prints none). People 55 (Kubala, César Rodríguez Álvarez, 16 Italy 1954 World Cup men, Czeizler, Benito Díaz, Antonio Barrios, Copa XI men; 18 of them placeholders). Squads: `1951`-`1954` (Copa XIs, 8 clubs), `1954` (Italy World Cup men by club, 6 clubs), `1950-51` to `1953-54` (league top scorers per club, 15 entries). Reused ids: Boniperti, J. Hansen, K. A. Hansen, Nordahl, Jeppson, Lorenzi, Zarra, Di Stéfano, Ramallets, Basora, Gonzalvo III (`maria-gonzalvo-1922`), Velasco, Daučík, Quincoces.

## Tables checked in code
All eight tables: W+D+L = P, 2W+D = points, points non-increasing, goals for = goals against and wins = losses. Goal totals: Serie A 1,192 / 1,101 / 830 / 825; La Liga 1,038 / 987 / 935 / 844. No page defect found (unlike 1948-49).

## Sources read
en.wikipedia: Serie A 1950-51 to 1953-54, La Liga 1950-51 to 1953-54, Coppa Italia, Alfredo Foni, Helenio Herrera, László Kubala, Alfredo Di Stéfano, 1951-52 FC Barcelona season, 1953 Copa del Generalísimo final, Segunda División, Italy results 1950-1969, 1954 World Cup Group 4 and squads, Football at the 1952 Summer Olympics (no XIs). es.wikipedia: Copa del Generalísimo 1951-54, Segunda División de España, Anexo:Partidos de la selección de España, Alfredo Di Stéfano. query.wikidata.org SPARQL (club-label batches, each URL about 1,000 to 1,300 characters) for the Copa XI men, plus one for three coaches.
404 (not retried): en "1954 FIFA World Cup qualification (UEFA)", en "Football at the 1952 Summer Olympics - Men's tournament", es "Final de la Copa del Generalísimo de 1953", es "Temporada 1950-51 de la Segunda División".

## Conflicts and unsure
- Spain internationals: the es page's score column is read through a summariser; scores were kept only where the printed scorer list agrees (all 14 do). Referees, attendances and XIs are not on the page. How the 17 Mar 1954 Spain-Turkey play-off was settled is not printed.
- Mariano Gonzalvo: Wikidata prints 22 Jan and 22 Mar 1922; the staged 22 Mar is kept. Francisco Calvet: two Wikidata births (1921, 1922): placeholder, no birth. Josep Seguer: two birth places.
- Barinaga (Real Sociedad 1951) is reused from the Real Madrid man `sabino-barinaga-1922`; Epifanio Fernández reused (Wikidata with Real Sociedad gives the same birth). Not confirmed on a page that names both clubs. "Alsúa II" is not `antonio-alsua-1919`.
- `serafin-areta-1930` (Wikidata) is probably the `areta-athletic-1865` of R-147; `canito-athletic-1865` kept as a placeholder (Wikidata Canito born 1931, R-147 had 1928). `andreu-bosch-1865` vs `andres-bosch-1865` (Barcelona 1928): not merged. "Luis Suárez" in the 1954 XI taken as Luis Suárez Miramontes (1935) only by club list.
- The Serie A 1950-51 and 1951-52 scorer lists have misaligned ranks in the fetch output; only the legible top ranks are printed. 1953 Copa en page has swapped XI headings (assigned by the players).
- Di Stéfano fees: en 150 million lire / $200,000 (reported), es $108,000 cut to $87,000 (2017 documents). The en page gives his Madrid arrival as 22 Sep, the es page the Nancy friendly on 23 Sep; both agree on 27 Sep league debut (4-2 v Racing).
- Yugoslavia staged as `serbia`, Czechoslovakia as `czech-republic`, West Germany as `germany`, Republic of Ireland as `ireland` (no historical slugs).

## Gaps
- Serie A: no coaches or squads beyond scorers (Milan 1951 coach not read), Gre-No-Li season counts, Serie B, Latin Cup; Italy XIs for 1951-53 matches (the results page prints none; the 1952 Olympic page prints none).
- La Liga: no squads, Zamora trophy winners (not on the pages), Pichichi names only as printed lists; Segunda tables; the 1953 Copa en page is the only XI source (es 404).
- Spain internationals 1951-54 XIs and referees; Copa rounds before the semi-finals; Atlético 1951 line-ups and Herrera's team.

## Next
1. Spain 1951-54 line-ups from a per-match page and the 1954 World Cup qualifiers; Copa Latina 1951-54 and Copa Eva Duarte.
2. Serie A coaches and squads 1950-54 (Milan, Juventus, Inter) from club or season pages; Gre-No-Li and Boniperti/Hansen season detail.
3. Clubs without a staged record that appear in these tables (Atalanta, Como, Padova, Pro Patria, Palermo, Lucchese, Sampdoria, SPAL, Legnano, Udinese, Genoa; Sevilla's staged id exists; Real Santander, Málaga, Murcia, Alcoyano, Lérida, Las Palmas, Real Gijón, Jaén, Atlético Tetuán).

## Fold (R-157, 2026-12-02)
- `incoming/R-157/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 51 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
