# R-147: Spain 1940-50 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-147`: 0 errors. Model: Sonnet. Fetch tool only (no curl), no bot check or refusal met.
Counts: people 121 (55 with a Wikidata birth, 66 placeholders: surname/nickname-only men of the Copa XIs), clubs 1 (Real Valladolid, en + es history), grounds 2 (Nuevo Chamartín 1947, Riazor 1944) + 3 staging corrections (Mestalla capacity/notes, Nervión notes), events 48 (10 La Liga champion seasons with full tables, 10 Segunda champions, 11 Copa finals with both XIs, the 1943 semi-final 11-1, Chamartín and Riazor openings, 14 Spain matches), squads in `seasons/1940` ... `1950` (the 22 Copa-final XIs, 2 per year, calendar-year) and `seasons/1940-41` ... `1949-50` (top scorer and Zamora winner per club, with `ground`).

## Sources
en.wikipedia: La Liga 1940-41 to 1949-50 (ten seasons, tables, top scorers, stadiums), Real Valladolid, "1948 Copa del Generalísimo" and "... final". es.wikipedia: "Copa del Generalísimo de fútbol 1940" to "1950" (final XIs, scorers, referee, attendance, semi-finals), Trofeo Pichichi, Trofeo Zamora, Segunda División de España (champions list), Estadio Santiago Bernabéu, Estadio de Mestalla, Estadio Municipal de Riazor, Estadio Ramón Sánchez-Pizjuán, "Anexo:Partidos de la selección de fútbol de España" (matches 59-79). Births: Wikidata SPARQL (query.wikidata.org through the fetch tool; club-label queries, each URL well under 2000 characters; man matched by his name as printed and his club list).
404: es "Anexo:Partidos de la selección ... (1941-1950)", en "List of Spain national football team results (1920-1959)", es "Final de la Copa del Generalísimo de 1948".

## Tables checked in code (rows balance, 2W+D = points, points order, GF = GA)
All ten La Liga tables (1940-41 to 1949-50) balance with no correction (goal totals 569, 741, 712, 694, 656, 611, 704, 696, 739, 773). The fetch tool summarises pages, so the tables were read from its output and checked in code.

## Conflicts and flags
- Top-scorer counts differ between the en match-report list and the es Pichichi list in nine of ten seasons (e.g. 1940-41 Pruden 33 / 30, 1946-47 Zarra 33 / 34, 1947-48 Pahiño 21 / 23, 1949-50 Zarra 24 / 25; 1948-49 César 28 in the en list, 27 in its summary); both are printed in each event.
- 1940 final: the es text credits Martínez Catalá with goals at 30' and 85' and a Quincoces deflection at 110'; the match table lists Jorge 30', 86' and Mas 112'. 1940 venue is "Estadio de Vallecas" on the es page.
- 1947 final semi: Español 5-3 Gimnástico, legs printed 5-3 and 0-1 (do not add up). 1944 semi: Bilbao v Atlético Aviación 3-1, 0-2 and a play-off 2-3 (order as printed).
- 1948 final: the es page is a bracket only; the en page is a stub whose two line-ups sit under ambiguous headings and were assigned by the scorers (Mariano, Arza: Sevilla; Muñoz: Celta). No positions printed.
- Mestalla: the es page gives 17,000 at the opening (1923) and nothing for the 1940s. Riazor: es infobox 28 Oct 1944, text 29 Oct 1944. Nervión (old ground): no date or capacity on the Sánchez-Pizjuán page.
- 1947-48 league page: Real Madrid at the Metropolitano for the first half of the season, then Chamartín (new ground opened 14 Dec 1947, 3-1 v Os Belenenses).
- Spain internationals: the es list gives results, venues and some debutants only; no line-ups or scorers, so no XIs staged. The en results list and an es 1941-50 subpage are 404.
- Segunda División champions: es list of champions (the clubs beside each champion are not labelled runner-up or third; none staged).
- Wikidata birth conflicts left year-only: Pruden (1916: 1 Sep or 1 Dec), Guillermo Pont (1921).

## Unsure id pairs (not merged)
Same-surname same-club men are one placeholder id across 1940-47 (Español: Teruel, Pérez, Arasa, Llimós, Mas, Isidro Rovira, Jorge = Gabriel Jorge) and "Gaínza" / "Gaínza II" are both `agustin-gainza-1922`: the pages do not say. `echevarria-athletic-1865` (Copa 1942) vs `roberto-echevarria-1908` vs `jose-maria-echevarria-1920` (Zamora 1940-41). `gonzalvo-espanyol-1865` (Español 1940) vs `josep-gonzalvo-1920` / `maria-gonzalvo-1922` (Barcelona). `vicente-hernandez-espanyol-1865` (1947) vs `vicente-hernandez-albert-1915` (Valencia 1944). `canito-athletic-1865` vs Wikidata Manuel Martínez Canales (1928); `areta-athletic-1865` vs Serafín Areta (1930); `lesmes1/2` vs Francisco (1924) and Rafael Lesmes (1926); `coque-valladolid-1865` vs Gerardo Coque (1928); `bergareche-athletic-1865` vs José Luis Bergaretxe (1921); `mariscal-espanyol-1865` vs `angel-mariscal-1904` (R-108). `luis-marin-sabater-1906` (R-120, Atlético Madrid) reused for Real Madrid's "Luis Marín" 1940 (Wikidata lists him for both clubs).

## Gaps and next
1. Copa 1940-50 rounds before the semi-finals; La Liga fixtures and squads (only top scorers and Zamora winners named); Segunda tables.
2. Spain internationals 1941-50 with line-ups and scorers (a page that prints them, e.g. a per-match es page or the Spanish federation archive, was not found); Pichichi/Zamora men for clubs outside the six biggest.
3. Grounds Sarriá, Balaídos, Les Corts (1940s capacity), Metropolitano (1940s), San Mamés (1940s), Atotxa; clubs Granada, Real Gijón, Sabadell (staged as ce-sabadell), Alcoyano, Gimnástico de Tarragona, Castellón, Málaga with histories; births for the placeholders (BDFutbol not tried).

## Fold (R-147, 2026-12-02)
- `incoming/R-147/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 121 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940-41/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941-42/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942-43/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943-44/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944-45/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945-46/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946-47/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947-48/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948-49/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949-50/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1950/squads.json: `athletic-club` differs from the top-level record (top-level kept, sources/notes merged)
