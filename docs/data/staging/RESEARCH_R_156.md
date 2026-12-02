# R-156: South America 1951-54 (champions with tables, Copa Rio 1951, Colombia's El Dorado end, Copa América 1953, Panamerican Championship 1952)

## Sources read (fetch tool, no block)
es Wikipedia: Primera División Argentina 1951-54, Campeonato Uruguayo 1951-54, Primera División de Chile 1951-54, Campeonato Paraguayo 1951-54, Campeonato colombiano 1951-54, Campeonato Sudamericano 1953, Historia de Millonarios Fútbol Club (first 100,000 of 215,849 characters), Deportes Quindío, Boca Juniors de Cali, Club Deportivo Palestino, Cúcuta Deportivo, Club Sol de América (Asunción), Eduardo Ricagni/Vernazza/Pizzuti/Borello/Conde/Rial (via Wikidata only). pt Wikipedia: Campeonato Paulista 1952-54, Carioca 1951, 1953, 1954, Copa Rio de 1951 (characters 0-200,000 of 305,021), Campeonato Sul-Americano de 1953, Ponte Preta, Guarani. en Wikipedia: 1951 Campeonato Paulista, 1952 Campeonato Carioca, Peruvian Primera División 1951-54, 1952 Panamerican Championship (+ squads), 1953 South American Championship (+ squads, first 100,000 of 122,874 characters), Millonarios F.C. Wikidata SPARQL (fetch tool, 2 batches under 2,000 characters, exact label + footballer, article cited) for births of top scorers.
Dead (404, not retried): pt Paulista 1951 and Carioca 1952 (en pages used), es Campeonato Panamericano 1952, es/en Pacto de Lima, es Club Mariscal Sucre (Peru) and Club Mariscal Sucre alt title, es Cuc​uta spelled without accent (the accented title worked). One SPARQL call timed out (30 s, not retried).
Not read: RSSSF, the Millonarios page beyond the first 100,000 characters, Copa Rio's last 105,000 characters, Wikipedia pages of individual men, Mariscal Sucre, Ferrobádminton, Iberia, Rangers (Talca), Sporting Tabaco beyond the staged record, Paraguayan tables with W/D/L and goals, Colombian clubs Pereira, Bucaramanga, Samarios, Manizales, Sporting, Independiente Medellín, Brazilian Radium, Comercial, Linense, XV de Jaú, Nacional (SP).

## Counts (incoming/R-156)
events 77: 32 league/champion events (Argentina, Uruguay, Paulista, Carioca, Chile, Paraguay [partial points only], Peru, Colombia, each 1951-54), Copa Rio 1951, Pacto de Lima (October 1951), Bodas de Oro (March 1952), Small Club World Cups 1952 and 1953, Di Stéfano to Real Madrid, Copa América 1953 (22 matches incl. the play-off + summary), Panamerican Championship 1952 (15 matches + summary). 7 clubs (Deportes Quindío, Boca Juniors de Cali, Palestino, Cúcuta Deportivo, Sol de América of Asunción: en + es; Ponte Preta, Guarani of Campinas: en + es + pt), 4 grounds (Centenario de Armenia, General Santander, Brinco de Ouro da Princesa, Moisés Lucarelli), 150 men (squads of the 1953 Copa and 1952 Panamerican Championship with printed births, 1865 placeholders where none is printed; 8 league top scorers with Wikidata births), squads 1953 (42 clubs) and 1952 (33 clubs) in the style of R-138 (national-team squads listed against club ids), 3 dedupe pairs, 3 placeholder birth corrections.

## Checks in code
Every league table with W/D/L printed was checked (W+D+L = P, points by the 2-1-0 rule, goals for = against, wins = losses; the two-group Chilean tables of 1951 and 1954 are aggregates, so only W+D+L = P and points). 31 of 33 tables clean. Flags (printed figures kept and written into the event notes): Paulista 1953 XV de Jaú prints 24 points, the rule gives 25; Carioca 1953 Fluminense prints 43 points (the rule gives 41) and goals for 504 v against 514. The Copa América 1953 and Panamerican 1952 tables were recomputed from the printed match results (Copa: 21 round-robin matches plus the two awarded results Peru-Paraguay and Chile-Bolivia): both match the printed tables exactly. Paraguay 1951-52 print only points and matches played, so no checks possible (Nacional's 13 points in 3rd place in 1951 is a page error). Carioca 1953/54 and Colombia 1954 combine stages or have unplayed matches, which the notes say.

## Conflicts and unsure
- Copa América 1953: es page Peru 0-1 Bolivia (Ugarte 86') v en page Bolivia 1-0 Peru (Ugarte 53'); Bolivia-Ecuador scorer Ugarte (es) v Alcón (en); Chile-Uruguay referee Maddison (es) v Dean (en); Molina 7 goals (matches) v 8 (infobox); the pt page gives Paraguay 10 pts, Brazil 8 pts (7 matches each, play-off included) while es/en give 8-8 before the play-off. Line-ups are not printed on any page read, so there are no XIs (no albicelestes pages exist: Argentina did not play).
- Panamerican 1952: no referees per match, attendances or line-ups on the en page; the es page title is 404.
- Uruguay: 1951 relegated club Montevideo Wanderers (text/table) v Bella Vista (relegation section); 1953 Central (text) v Sud América (infobox); 1954 Miramar (table) v Central (section); Peñarol title counts disputed by the pages.
- Colombia: Pacto de Lima now month-dated (October 1951, en + es Millonarios pages), not a day; Bodas de Oro date 30 March from the es Historia page only; Small Club World Cup 1952 placing: es 'runner-up' (7 points level with Botafogo, Real Madrid 8) v en 'third'.
- Chile 1952: infobox start 24 May 1952 v text 24 April.
- Carioca 1953/54 and Paulista 1954 pages are marked as lacking sources; Paulista 1954 prints no table.
- Santiago Vernazza: Wikidata lists two birth dates (23 Sept and 29 Dec 1928); only 1928 is kept.
- Birth conflicts with staged men (staged kept, page value noted): Víctor Brown 1927-03-07 v 1927-07-07; Manuel Álvarez 1928-05-23 v 1928-05-03; Victoriano Leguizamón 1922-03-23 v 22; Rafael Asca 1924-10-24 v 28; Carlos Romero (Uruguay) 1927-09-07 v 17; Ademir 1922-11-08 v 06 (1952 page); Alfredo 1920 v 1920-01-01 (1953 page).
- Unsure id pairs: fernando-roldan-1921 / fernando-roldan-1930 (probable, one man, in dedupe); Cláudio matched to claudio-pinho-1922, Alfredo to alfredo-1920, Danilo Alvim to danilo-1920, Carlos Castilho to castilho-1927 (one-name Brazilians matched by name and year).
- The Paraguayan players Atilio López (Atlético Chalaco, Peru) and Heriberto Herrera are as the 1953 squads page prints them; Mariscal Sucre and other unstaged clubs get no squad rows (Unión Maestranza, Jorge Wilstermann, Ingavi, Always Ready, Ferroviario, Norte América, Valdez, Everest, 9 de Octubre, San Lorenzo and River Plate of Paraguay, Sud América, Oro, Tampico, San Sebastián and the Panamanian clubs).

## Next (ideas)
1. Peru and Chile club depth: Mariscal Sucre, Ferrobádminton, Iberia, Rangers (Talca), Carlos Concha, Unión Callao, Association Chorrillos (club records + es histories) and RSSSF/another source for Paraguay's 1951-54 tables with W/D/L and goals.
2. Copa América 1955-59 and the 1954 World Cup qualifying (Peru/Chile/Paraguay), 1956 Deportes Quindío title, Colombia's 1955 return of Di Stéfano-era foreigners (Pacto deadline October 1954).
3. Brazil: Ponte Preta/Guarani 1950s squads, Paulista 1951 and Carioca 1952 tables on pt pages under another title, Brazilian clubs XV de Jaú, Radium, Comercial, Linense, Nacional (SP).

## Fold (R-156, 2026-12-02)
- `incoming/R-156/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 77 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 150 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952/squads.json`: 33 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953/squads.json`: 42 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
