# R-138: South America 1946-50 (champions, strike, El Dorado, Maracana, Copa America 1946, 1947, 1949)

## Sources read (fetch tool, no block)
es Wikipedia: Campeonato Sudamericano 1946, 1947, 1949 (1947 and 1949 pages cut by the tool at 100,000 characters; second part read with offset), Campeonato Sudamericano de Campeones, Primera Division of Argentina 1946-50, Campeonato Uruguayo 1946-50, Primera Division de Chile 1946-50, Campeonato Paraguayo 1946-50, Futbolistas Argentinos Agremiados, Alfredo Di Stefano, El Dorado (futbol), Estadio Maracana, Club Ciclista Lima, Club Atletico Cerro, Danubio Futbol Club. pt Wikipedia: Campeonato Paulista 1946-50, Campeonato Carioca 1947, 1949, 1950, Expresso da Vitoria, Estadio do Maracana, Olaria Atletico Clube, XV de Novembro (Piracicaba). en Wikipedia: Carioca 1946 and 1948, Peruvian Primera 1946-50, South American Championship squads 1946, 1947, 1949. albicelestes.com: year pages 1946 and 1947 and the 12 Argentina match pages (XIs, substitutions, coach Guillermo Stabile). Wikidata SPARQL (fetch tool, two batches under 2,000 characters) for births of top scorers.
Dead (404, not retried): pt Carioca 1946 and 1948 (en pages used), es Huelga de futbolistas 1948 (the FAA page was used), en Paraguayan Primera 1947, es Sucre FC (Peru; disambiguation), Sol de America (disambiguation), Iberia (Chile; the page found is a Basque rowing club), es River Plate (Paraguay), pt Comercial (SP), pt Nacional (SP), es Campeonato Sudamericano de Campeones 1948 (the general page was used).
Not read: RSSSF, Sucre, Jorge Chavez, Sol de America, Iberia, Comercial, Nacional (SP), Guarani (Campinas), Litoral, Emelec (no club records; they appear in event text only), Wikipedia pages of individual men beyond Di Stefano, the Peru 1949 squad rows between Leonidas Mendoza and Ernesto Morales (page cut) and the other Copa 1949 details the cut hid.

## Counts (incoming/R-138)
events 116 (35 league events: champions of Argentina, Uruguay (1948: a 'season not completed' event), Paulista, Carioca, Chile, Paraguay, Peru 1946-50; 6 hand-written: Di Stefano's breakthrough 1947, the 1948 players' strike, El Dorado 1949, Maracana construction 1948-08-02, Vasco's 1948 South American Championship of Champions (all 21 results), Vasco's Expresso da Vitoria under Flavio Costa; Copa America 1946: 15 matches + summary, 1947: 28 + summary, 1949: 29 + summary = 75 events), 5 clubs (Olaria, Ciclista Lima, Cerro, Danubio, XV de Piracicaba; en + es, Brazil en + pt), 2 grounds (Maracana, Rua Bariri), 276 men (squads of the three Copas with printed births, 20 top scorers; 1865 placeholders where the squads page prints no birth), squads 1946 (38 clubs, 100 men), 1947 (37 clubs, 103 men), 1949 (38 clubs, 99 men) from the en squads pages (only clubs that have a staged id get a row; Bolivian, Ecuadorian and Colombian clubs and other unstaged clubs get none), 1 bio (Di Stefano en + es), 2 probable dedupe pairs (Lele, Domingo Romo).

## Checks in code
Every league table with printed figures was checked: W+D+L = P, points by the 2-1-0 rule (Argentina 1948 with Racing's printed 4-point deduction), goals for = against, wins = losses. Clean: 28 of 31 tables with printed figures. Flags (printed figures kept and written into the event notes): Carioca 1946 goals 449 for v 450 against; Chile 1947 goals 590 v 600; Carioca 1948 America printed 18 (rule gives 16) and Sao Cristovao 14 (rule gives 16), explained on the page by a result awarded for an ineligible player. Argentina 1950 prints Velez Sarsfield with P35 (one more than the rest). The three Copa tables were recomputed from the printed results: 1946 and 1947 match for every team; 1949 matches except Brazil, printed 14 points from 7 matches (the 7 round-robin results give 12; with the 11 May decider won 7-0 it is 14 from 8). The 1948 Champions Cup table matches its 21 printed results. Paraguay 1947-50: the es pages print only the list of clubs (no table, runner-up or scorers); Paraguay 1946 has points and W/D/L but no goals.

## Conflicts and unsure
- Copa America 1949: Argentina withdrew (federation dispute); the page's dates are 3 April to 8 May in the text, 11 May in the infobox (the decider); best player Ademir (infobox) v Jair (end of the page); the page text for the last matches was assembled from the second chunk (Chile-Uruguay scorers Infante 75', 83' pen., Cremaschi 88'; Ayala for Uruguay). Capacities listed unlabelled on the page.
- Copa America 1947: Falero 8 goals in the scorers section v 7 in the infobox and matches; Sarro (4 goals in matches) missing from the top-scorer list; match 1 scorers carry no team; referee names vary (Alvarez Uruguay v Argentina, Rojas v Rivas).
- Copa America 1946: the Uruguay-Paraguay 2-1 goal credited as an own goal (Ramirez) with Uruguay's scorer ambiguous.
- Uruguay 1947: relegated club Miramar (text) v Progreso (infobox); Uruguay 1950: Defensor (infobox) v Bella Vista (text and play-off); Uruguay 1948: no champion, Nacional led 18 to 17 after 10 matches each.
- Argentina 1947: Di Stefano 27 (infobox) v 28 (scorers table). The 1947 Argentine page does not mention a strike; the 1948 page does, and the FAA page gives no dates. The Argentine 1949 page does not mention Colombia.
- Maracana: construction start 2 Aug 1948 (pt text and es infobox) v early 1949 (es text); opening 16 June 1950 (pt, es infobox) v 24 June 1950 official inauguration (es text); capacity 155,000 design.
- Expresso page says Ademir left for Fluminense in 1946 but he is in Vasco's 1946 Copa squad and 1947-50 Carioca scoring lists (kept as printed).
- Existing-id reuse where a squads page prints another birth for the same name and country: Jose Ramos (1918 kept v 1919-02-23 printed), Domingos da Guia (1912 v 1911-12-19), Francisco Las Heras (1914 v 1920-07-04), Santiago Salfate (1912 v 1916-01-12), Angel Perucca (1919 v 1918-08-19), Osvaldo Saez (1923 v 1920-12-29, the 1947 squads page prints 29 Dec 1920 for Chile's Saez of Santiago Wanderers, the 1946 page 13 Aug 1923). Jose Bustamante (Bolivia): new id 1921 beside the staged 1907 (14 years apart, probably two men).
- Peru 1947 squad: Eliseo Morales (no birth, no club; played v Argentina per albicelestes) and Ernesto Morales (17 May 1925, Atletico Chalaco) are kept as two men.

## Next (ideas)
1. 1950 World Cup squads and matches (the later lane the brief names), with Maracana's opening 16 June 1950 and the 16 July 1950 record crowd.
2. Paraguayan 1947-50 tables and scorers, Colombia's 1948-50 Division Mayor (Millonarios, Santa Fe, Deportes Caldas, Junior) and the Pacto de Lima 1951.
3. Bolivian, Ecuadorian and Colombian clubs of the Copa squads (The Strongest, Litoral, Ferroviario, Bolivar; Emelec, Barcelona SC, Aucas; Junior, America de Cali) so their men get squad rows; Peru 1949 squad rows between Mendoza and Morales.

## Fold (R-138, 2026-12-02)
- `incoming/R-138/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 116 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 276 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946/squads.json`: 38 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947/squads.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949/squads.json`: 38 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
