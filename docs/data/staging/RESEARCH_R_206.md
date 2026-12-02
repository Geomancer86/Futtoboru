# R-206: South America 1979-82 (champions with tables, Copa América 1979, Copa Libertadores 1979-82, Intercontinental Cup 1979-82)

## Sources read (fetch tool, no block)
en Wikipedia: 1979-82 Copa Libertadores (season and Finals pages), 1979 Copa América, 1979-82 Intercontinental Cup, 1979-82 Argentine Primera División, 1979-82 Campeonato Brasileiro Série A, 1979-82 Uruguayan Primera División, List of Peruvian football champions, Paraguayan and Bolivian Primera División (champion lists), C.D. Cobreloa, Estadio Defensores del Chaco, Estádio Beira-Rio, Japan National Stadium (1958). es Wikipedia: Primera División de Chile 1979-82, Campeonato colombiano 1979-82, Campeonato Ecuatoriano de Fútbol 1979-82. pt Wikipedia: Campeonato Paulista 1979-82, Campeonato Carioca 1979-82. Wikidata SPARQL (query.wikidata.org, fetch tool, 11 batches of 4-18 labels, each query under 540 characters, club filter on the club the page places the man at).
Not read: the last 20,237 characters of the 1981 Libertadores page, 37,179 of the 1979 and 18,631 of the 1980 Brasileiro pages (the 1979 final was recovered with offset 100,000), the last 3-57 thousand characters of the Paulista 1979-82 and Carioca 1981 pages, the Peru/Paraguay/Bolivia season pages, the Ecuador 1982 final-stage table (the page text was cut off before it), RSSSF. Skipped as briefed: every 1982 World Cup match and qualifier.

## Counts (incoming/R-206)
- events 90: 56 league champion events (Argentina Metropolitano and Nacional 1979-82 = 8 with all group tables and knockout scores; Uruguay 4; Brasileiro 4; Paulista 4; Carioca 4; Chile 4 with liguillas; Colombia 4 with every stage table; Ecuador 4; Peru, Paraguay, Bolivia 12 champion-list lines); 4 Copa Libertadores champion events carrying every stage table (28 stage tables recomputed in code from the printed match grids) and all group matches; 9 Libertadores final matches (1979 x2, 1980 x2, 1981 play-off with both XIs and the two legs without line-ups as the page prints none, 1982 x2); Intercontinental Cup 1979 (2 legs), 1980 (Tokyo, 11 Feb 1981), 1981 (Tokyo, Flamengo 3-0 Liverpool), 1982 (Tokyo, Peñarol 2-0 Aston Villa), all with both XIs where printed (1980 to 1982 match XIs, 1979 legs both XIs and substitutes); Copa América 1979 = 25 matches (scorers, referees, attendances; the page prints no line-ups) + the champion event with the three group tables recomputed in code (equal).
- people 120 new (about 70 with Wikidata births, the rest placeholders 1865), 48 men of the XIs reuse a staged id. clubs 1 (Cobreloa, en + es history). grounds 3 (Defensores del Chaco, Beira-Rio, National Stadium Tokyo 1958; coordinates and openings from pages read). squads: seasons 1979, 1980, 1981, 1982.

## Checks in code
- Libertadores 1979-82: 28 stage tables recomputed from the printed grids (2-1-0 points, row = home team). All equal the printed standings except 1982 first-round group 1 (River Plate, The Strongest, Jorge Wilstermann, Boca Juniors): the printed grid gives The Strongest 1-0 River Plate while the table has River unbeaten (5-1-0, 11 points), and the goals of Wilstermann (3-5) and Boca (5-9) are swapped between table and grid; both kept as printed in the event.
- Copa América 1979: 3 group tables equal.
- League tables clean (W+D+L = P, 2W+D = points, GF = GA) unless flagged inside each event: Argentine Nacional group tables 1979-82 (GF v GA do not balance, as printed), Chile 1979-82 (bonus points for the Copa Chile in the points column), Colombia Finalización groups (cross-group matches), Colombia 1981 Apertura and Reclasificación (off by 2 and 12 goals), Ecuador final stages (bonus points inside the totals), Paulista 1980-82 and Carioca 1979 and 1981 (points as printed, rows with errors named), Brazil partial tables (top rows only).

## Conflicts and unsure
- Libertadores 1981: Group 3 first-place play-off Flamengo 0-0 Atlético Mineiro (21 August, Goiânia) on the page is described as suspended with a walkover to Flamengo; the page's own final-standings text says Brasileiro 1981 table lists São Paulo above Grêmio (kept: final results make Grêmio champion). Brasileiro 1979 final standings row of Vasco da Gama (14 played, 20 points) looks inconsistent. Argentine Metropolitano 1980 and Nacional pages note Tigre listed as both relegated and promoted; 1982 Quilmes the same.
- The Copa América 1979 page gives tournament end 11 December (finals table) and 12 December (introduction).
- All 1979 Intercontinental and Libertadores XIs: team headings are swapped on the pages; XIs were assigned by nationality and manager. Malmö's 1979 first-leg and second-leg XIs share only part of their names; John Hansen (Malmö) is a placeholder and the staged namesakes (1924, 1950) may be the same man.
- Unsure id pairs (one man = one id): the two Jairs (Internacional and Peñarol) are separate placeholders/ids; Toninho of Internacional is a new placeholder (staged `toninho-1948` not confirmed to be him); `mario-soto-1933`, `mark-jones-1933`, `eduardo-ortiz-1929` and `luis-torres-1865` were not reused (different eras or unconfirmed); `john-robertson-1953` is the Forest winger; Brazilian mononyms (Falcão, Gasperin, Mozer, Lico, Peu, Baroninho, Figueiredo, Anselmo, Marinho, Leandro, Adílson, Berreta) are placeholders.
- Births: no Wikidata match with the club filter for Ever Almeida, Rubén Jiménez, Miguel Ángel Piazza, Roberto Paredes, Hugo Talavera, Armando Capurro, José Palacios, Jorge Benítez, Miguel Bordón (staged), José Moreira, Dardo Pérez, Julio César Morales, Gasperin, André Luís, Falcão, Adílson, Berreta, Cláudio Mineiro, Adavílson, Nei Dias, Mozer, Leandro, Lico, Peu, Baroninho, Figueiredo, Hugo Tabilo, Juan Páez, Eduardo Jiménez, Víctor Merello, Oscar Muñoz, Rubén Gómez, Sergio Martínez, Mario Soto, Jair x2, Walkir Silva, Daniel Rodríguez, Miguel Michelagnoli (two years), Eduardo Ortiz, Mauro Céspedes, Di Bartolomeo, Yaluk, Luis Torres, John Hansen, Mark Jones, Marinho, Anselmo; four men with two dates in the same year keep the year only.

## Gaps
Group-match dates and venues of the Libertadores 1979-82 (no dates on the en pages); line-ups of the 1981 final legs, of the Copa América 1979 and of the Brasileiro 1979 final; Brasileiro first and second phases; Paulista/Carioca early rounds; the Ecuador 1982 final stage; Peru, Paraguay and Bolivia tables; coaches as people; grounds other than the three above (Centenario, Monumental, Maracanã, Morumbi, Amalfitani, Estadio Nacional Santiago, Bombonera are already staged under other ids or not yet added); clubs of the groups still unstaged (O'Higgins, Melgar, Deportes Tolima, Emelec? staged, Técnico Universitario, Estudiantes de Mérida, Atlético Chalaco, Bella Vista, Palestino staged).

## Next (ideas)
1. Group-match dates, scorers and venues for the Libertadores 1979-82 from es pages, and the Copa América 1979 squads page.
2. Peru, Paraguay and Bolivia 1979-82 season tables; Ecuador 1982 final stage; Brasileiro 1979-82 phase groups.
3. South America 1983-86 (Libertadores 1983-86, Intercontinental Cups 1983-86, Copa América 1983).

## Fold (R-206, 2026-12-02)
- `incoming/R-206/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 99 new, 0 identical, 21 differing, 0 squads unioned
- `seasons/1979/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1981/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alan-hansen-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `allan-evans-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `anders-ljungberg-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bruce-grobbelaar-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claes-malmberg-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-needham-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gary-shaw-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gary-williams-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-olov-kindvall-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kent-jonsson-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mark-lawrenson-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mats-arvidsson-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `peter-ward-1955` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-prytz-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ronnie-whelan-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sammy-lee-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `steve-ogrizovic-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-andersson-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-hansson-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tony-morley-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tore-cervin-1950` differs from the top-level record (top-level kept, sources/notes merged)
