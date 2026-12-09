# R-164: South America 1955-58 (champions with tables, Copa América 1955-57, Pelé's debut, the 'caras sucias' to Italy)

## Sources read (fetch tool, no block)
es Wikipedia: Campeonato de Primera División 1955-58 (Argentina), Campeonato Uruguayo 1955-58, Primera División de Chile 1955-58, Campeonato Paraguayo 1955-58, Campeonato colombiano 1955-58, Campeonato Sudamericano 1955, 1956, 1957, Independiente Medellín, Deportivo Pereira, Club de Deportes La Serena, Omar Sívori. pt Wikipedia: Campeonato Paulista 1955-58, Campeonato Carioca 1955-58, Esporte Clube XV de Novembro (Jaú). en Wikipedia: Peruvian Primera División 1955-58, South American Championship 1955-57 and their squads pages, Pelé (first 100,000 of 218,895 characters), Omar Sívori, Humberto Maschio, Antonio Valentín Angelillo (first 100,000 characters each). Wikidata SPARQL (fetch tool, one batch under 2,000 characters, exact label + footballer + a club in his club list).
Dead or empty: pt Esporte Clube XV de Novembro without the 'Jaú' qualifier of the first title tried (404), es Club Sud América (404, no record), es Los Carasucias (a different group: San Lorenzo 1964, not used). The 1956 Paulista page prints no final table; the Paraguay 1956-58 pages print no table at all. 1958 World Cup matches and qualifiers skipped as briefed.
Not read: RSSSF, the rest of the Pelé, Sívori and Maschio pages, club pages beyond the first 100,000 characters.

## Counts (incoming/R-164)
events 89: 32 league/champion events (Argentina, Uruguay, Paulista, Carioca, Chile, Paraguay, Peru, Colombia, each 1955-58), 15 + 15 + 21 Copa América matches with a summary event per tournament (3), Pelé's Santos debut and first goal (7 Sep 1956), Pelé's first Brazil cap (7 Jul 1957), and one event for the move of Sívori (Juventus), Maschio (Bologna) and Angelillo (Inter) to Italy in 1957. 4 clubs (Independiente Medellín, Deportivo Pereira, Deportes La Serena: en + es; XV de Jaú: en + es + pt), 4 grounds, 220 men (216 from the three squads pages with printed births, 41 of them 1865 placeholders where none is printed, plus 4 league top scorers with Wikidata births: Manfredini, Massei, Rojas, Callá), squads 1955 (35 clubs), 1956 (39), 1957 (53) in the style of R-138/R-156 (national-team squads listed against club ids).

## Checks in code
Every league table with W/D/L printed (30 of 32 events; Paulista 1956 and Paraguay 1956-58 print none, Paraguay 1957-58 not even a list) was checked: W+D+L = P, points by the 2-1-0 rule (printed deductions applied: River Plate 1958 minus 2, San Luis 1957 minus 13), goals for = against, wins = losses. Clean: Argentina 1955-58, Uruguay 1955-58, Paulista 1955, 1957, 1958, Carioca 1958, Chile 1955-58, Peru 1955-56, Colombia 1955-58. Peru 1957-58 and Chile 1955 and Paulista 1957 print only one group or the aggregate of stages, so only W+D+L = P and the points rule apply. Flags (printed figures kept and written into the event notes): Carioca 1955 Bangu prints 31 points, the rule gives 29, and the clubs played 22, 27 or 30 matches; Carioca 1956 goals for 455 v against 445; Carioca 1957 goals for 456 v against 457 (possible page errors or transcription slips in the fetch summary); Paraguay 1955 Presidente Hayes prints 16 points, the rule gives 14. The three Copa América tables (15, 15 and 21 matches) were recomputed from the printed match results and equal the printed tables exactly for every team. The tables come through the fetch tool's page summary, not raw page text: a transcription error there would not be caught by the checks that balance.

## Conflicts and unsure
- Colombia 1957: final dated 19 and 23 March with no year, tie-break 15 March 1958 on the same page; staged as a season-level date, 23 March 1958. The Independiente Medellín page says its 1955 title was clinched 23 October (the 1955 page lists matches to 6 November, staged).
- Uruguay: relegation inconsistent on every page (1955 River Plate v Miramar; 1956 Sud América v River Plate; 1957 Racing v Sud América; 1958 Fénix v Racing), noted in each event; runner-up of 1958 'per the infobox' because Nacional and Rampla finished level on 23 points.
- Chile 1955: relegated Universidad Católica (table) v Iberia (promotion section); 1956 Santiago Morning (table) v Universidad Católica (section, a club absent from the table); 1958 Green Cross (averages) v San Luis (table). Top scorer 1958 Carlos Verdejo 27 (championship page) v 23 (La Serena page).
- Chile 1955 champion date from a La Nación citation on the page (4 December 1955); 1957 closed 18 January 1958 per the page.
- Paulista 1955 dated 30 July 1955 to 31 May 1956 on the page but the title was settled 15 January 1956; Paulista 1957 Pelé 36 goals in the championship (pt page) v the Série Azul 17.
- Carioca 1955: two rival leagues (Botafogo under the AMF, América under the Liga); the page's table lists Vasco third on 42 points above América's 40.
- Argentina 1957: Angelillo birth 5 September 1937 (squads page, page lead) v 13 September (infobox); staged men keep the squads page value.
- Squad births: the pages differ between tournaments for Escuti (1926 v 1928), Isaac Carrasco (14 v 12 August 1928), Ernesto Gutiérrez (5 v 9 November 1927), Alfredo Bonnard (1930 v 1931), Cantos (1925 v 1936; the 1957 page seems to shift the Ecuador rows), Vernazza (1928-09-23 here; staged year-only 1928 kept). Staged men are kept where one exists: Ernesto Gutiérrez 1927-11-09, Enrique Cantos 1925-01-18, Djalma Santos 1929-02-27 (page 23rd), Carlos Tello 1928-03-28 (page 1929). New men take the first season's value.
- Unsure id pairs (one man = one id): Salvador Villalba (squad page) matched to staged `juan-bautista-villalba-1924` by the exact birth date 1924-08-29, last name and club Libertad; Eduardo Robledo to `ted-robledo-1928`; Jorge Robledo to `george-robledo-1926`; Néstor Raul Rossi to `nestor-rossi-1925`; Carlos Castilho to `castilho-1927`; Luizinho (1930-03-07, 1957 Corinthians) to the placeholder `luizinho-1865` (not corrected: several Brazilians are called Luizinho); Mario Torres (Chile, 1931) is a new id `mario-torres-1931-2` because `mario-torres-1931` is a Portuguese man.
- Clubs printed on the squads pages that are not staged get no squad rows (Valdez/Unión Valdez, Nueve de Octubre, Norte América, Patria, Mariscal Sucre, Sud América, América Mineiro, Atlético Quindío, Deportivo Manizales); 'Sporting Cristal' (1956-57 squads) is staged under `sporting-tabaco-lima` (renamed for 1956 per the en 1955 Peru page). The 1957 squads page prints 'Atlético Quindío' where the league page has Deportes Quindío: left unmapped.
- Pelé: the debut and first-goal date and the 7-1 over Corinthians of Santo André come from one sentence of the en page; no goal minute, no line-up. His first cap is 7 July 1957 in a 2-1 loss to Argentina (competition not printed). No other source read.
- The three Italy moves have no month on any page read; the event is dated 31 December 1957 as a year. Sívori's last River match was 5 May 1957 (es page).

## Next (ideas)
1. Copa América 1959 (Argentina, two tournaments, 1959 extraordinary in Ecuador) and Brazil's Copa Roca 1957 (Pelé's cap), plus the Taça Brasil 1959 start.
2. Peru, Chile and Colombia club depth: Mariscal Sucre, Carlos Concha, Porvenir Miraflores, Rangers, O'Higgins, San Luis, Ferrobádminton, Deportes Tolima, Atlético Bucaramanga, Atlético Manizales, Libertad de Barranquilla, Sud América (Montevideo), Fénix, Valdez, Patria (club records + es histories).
3. RSSSF or another source for Paraguay 1956-58 tables and the 1956 Paulista table; Wikidata births for the rest of the league top scorers (Loiácono, Sanfilippo, Bayo, Albella, Moreno, Villarroel, Marino, Hernández, Pedersen: the single batch returned no usable club match for them).

## Fold (R-164, 2026-12-02)
- `incoming/R-164/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 89 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 212 new, 0 identical, 8 differing, 0 squads unioned
- `seasons/1955/squads.json`: 35 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956/squads.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957/squads.json`: 53 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `carlos-borges-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luis-cruz-1925` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-leopardi-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maurinho-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `julio-maceiras-1926` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `indio-1931` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paulinho-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `omar-mendez-1934` differs from the top-level record (top-level kept, sources/notes merged)
