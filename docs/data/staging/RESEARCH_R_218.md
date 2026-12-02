# R-218: South America 1987-90 (champions with tables, Copa América 1987 and 1989, Copa Libertadores 1987-90, Intercontinental Cup 1987-90)

Validated: `python tools/data/staging.py validate --incoming R-218` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en Wikipedia: 1987-90 Intercontinental Cup, 1987-90 Copa Libertadores (season and Finals pages), 1987 and 1989 Copa América, 1986-87 to 1989-90 Argentine Primera División, 1987-90 Campeonato Brasileiro Série A, List of Peruvian football champions, Paraguayan and Bolivian Primera División (champion lists). es Wikipedia: Campeonato Uruguayo 1987-90, Primera División de Chile 1987-90, Campeonato colombiano 1987-90, Campeonato Ecuatoriano 1987-90. pt Wikipedia: Campeonato Paulista and Campeonato Carioca 1987-90. Wikidata SPARQL (query.wikidata.org, fetch tool, 6 batches of 15 to 25 labels, each query under 1,000 characters, club list returned with every row). The fetch tool returns a model summary of each page, not the raw text; tables were recomputed in code to catch transcription slips.
Not read: the last 1,675 characters of the 1989 Copa Libertadores page, the last 3,700-6,300 characters of the Ecuador 1989 and 1990 and Paulista 1990 pages, Peru/Paraguay/Bolivia tables (champion lists only), RSSSF, any club or ground page. Skipped as briefed: every 1990 World Cup match and qualifier.

## Counts (incoming/R-218)
- events 102: Intercontinental Cup 1987-90 (4, Tokyo, both XIs, the men who came on, referees, attendances; the 1988 shoot-out kick by kick); Copa Libertadores finals 1987 (3 incl. the Santiago play-off), 1988 (2), 1989 (2, with the shoot-out) and 1990 (2), each with both XIs; 4 champion events carrying every group, semi-final group and tie with legs (1987: 7 stage tables and 72 group matches; 1988: 5 tables and the tie-break; 1989 and 1990: 5 tables each); Copa América 1987 (13 matches) and 1989 (26 matches) with scorers, venues, referees, attendances (the pages print no line-ups) and 2 champion events with every group table; league champion events: Argentina 4, Uruguay 4, Chile 4, Colombia 3 plus the 1989 cancellation line, Ecuador 4, Brasileiro 4, Paulista 4, Carioca 4, and 12 champion-list lines (Peru, Paraguay, Bolivia).
- people 120 new (81 with Wikidata births, 39 placeholders 1865); 37 men of the XIs reuse a staged id. clubs 3 (Progreso, Sport Recife, Bragantino; en + es, Brazil also pt). squads: seasons 1987, 1988, 1989, 1990 (3 clubs each; XIs plus the men who came on). proposed/staging_corrections.json: 4 (born for Augusto Inácio, António André, Hernán Herrera; country of Fernando Gomes).

## Checks in code
- Libertadores 1987-90: 22 stage tables (first-round groups, semi-final groups) recomputed from the printed match grids (2-1-0 points). 20 equal the printed standings, 2 are flagged. Flags (all in the champion event): 1989 group 4 Racing (printed 2-3-1, grid 3-1-2, points agree); 1989 group 5 Peñarol (printed 11:9, 7 points, grid 10:10, 5 points) and The Strongest (printed 3:4, 5 points, grid 4:3, 7 points), because the page prints Peñarol-The Strongest as 1-1 in one cell and 1-2 in the other.
- Copa América 1987 (three group tables) and 1989 (two groups and the final round): all equal.
- League tables W+D+L = P, points = 2W+D, sum GF = sum GA: each flag is written into its event. Argentina 1988-89 prints 84, 76, 68... points (2W+D gives 55, 48...): the page points are as printed; Colombia 1987, 1988 and 1990 final tables carry bonus fractions (24.50 etc.); Ecuador 1989 and 1990 as printed; Paulista 1990 and Carioca accumulations are as printed (Paulista 1990 mixes stage figures).

## Conflicts and unsure
- Brasileiro 1987: neutral line only (Copa União Green Module v Yellow Module; CBF ruling, 2011 co-champion decision revoked, 16 March 2018 final decision for Sport). Brazil Campeonato Brasileiro 1988 and 1990 standings tables of the pages mix whole-season figures with the knock-out order and are not staged as tables (1988 final only; 1990 first-stage table).
- Colombia: the brief's "Atlético Nacional" is the 1989 Libertadores and Intercontinental side; the Colombian league titles of 1987-88 went to Millonarios and 1990 to América de Cali (Atlético Nacional runners-up in 1988 and 1990). 1989: cancelled after the killing of the referee Álvaro Ortega (15 November 1989); no champion.
- Libertadores 1989 first leg: Finals page 24 May and 40,000, season page 25 May and 50,000 (Finals page used). Second leg attendance 50,000 (Finals) v 60,000 (season page). Shoot-out lists differ between the two pages (both in the event).
- The 1987 first-leg XI headings, the 1988 and 1989 and 1990 second-leg headings are swapped against the line-ups on the Finals pages; each XI assigned by manager and nationality (as R-206 and R-213).
- Intercontinental Cup 1987: the page text read does not mention snow; none staged. The 1988 page lists William Castro off at 70' and booked at 102'.
- Same-man merges, unsure: Daniel Revélez (Intercontinental) = Felipe Reveléz (Libertadores 1988, shirt 4); José Daniel Carreño = Daniel Carreño; Mario Ramírez = Mario C. Ramírez (Olimpia); Mario Saralegui in Barcelona SC 1990 reused the staged Uruguayan (name and position only); Hernán Darío Herrera = staged hernan-herrera-1865; Augusto Inácio and António André reuse their R-215 World Cup placeholders (name and club only).
- Placeholders (no Wikidata row with the club, or two rows with different dates): Luis Fajardo (three rows), Orlando Maturana (two rows), Freddy Bravo (two rows), Jorge Cabrera (three rows without Peñarol), Eduardo da Silva, Ricardo Viera, Daniel Vidal and José Herrera (rows exist only for other men), Jairo Ampudia (row lists Millonarios and Junior, not América), Cristóbal Cubilla (Independiente F.B.C.), Remigio Fernández (Antofagasta), Jorge Pautasso, Mario Ramírez, and the unlisted men.
- Wikidata duplicates: Alfonso Domínguez has a Chilean (b. 1916, staged) and a Uruguayan (b. 1965, new id alfonso-dominguez-1965); Carlos Muñoz: Mexican b. 1962 (staged) and Ecuadorian b. 1964 (new carlos-munoz-1964, club list Barcelona S.C.); Juan José Rossi b. 1963 (new) is not the 1908 `juan-rossi-1865`; Fernando Gomes' staged country 'spain' (club-based) corrected to Portugal in a correction.
- Bench players who did not play are named only in the event notes (Zé Beto, Frasco, Festas, Óscar Ferro, Coquito, Carobbi, Luis Fernando Suárez, Rossi, Nava, Coronel, Franco and others), never as people.

## Gaps
Group-match dates and venues of the Libertadores 1987-90 (only group 4 of 1989 has dates); line-ups of the Copa América matches and of every league final; coaches as people; grounds (none staged: Centenario, Pascual Guerrero, Defensores del Chaco, Fonte Nova, Maracanã, Morumbi, National Stadium Tokyo...); clubs of the groups still unstaged beyond the three added (Danubio, Defensor, Bella Vista, Newell's and others exist; unstaged: Sol de América exists, Filanbanco, Pepeganga Margarita, Mineros de Guayana, Marítimo, Estudiantes de Mérida, Unión Atlético Táchira); full Brasileiro, Paulista 1987-90 and Carioca round tables; Peru, Paraguay and Bolivia tables (champion lists only); Chilean/Argentine/Uruguayan club histories for the champions.

## Next (ideas)
1. Libertadores 1987-90 group-match dates and scorers from es pages; grounds and the unstaged group clubs with en + es (+ pt) histories.
2. Copa América 1987 and 1989 line-ups (RSSSF or es pages), the Peru/Paraguay/Bolivia 1987-90 tables, Brasileiro 1988-90 phase tables.
3. Europe 1987-90 (R-214 follow-up: European Cup finals 1987-90 Porto, PSV, Milan x2 with XIs, the clubs behind the Intercontinental Cups).

## Fold (R-218, 2026-12-02)
- `incoming/R-218/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 102 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 100 new, 0 identical, 20 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1987/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1988/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1989/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1990/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `sport-club-do-recife` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `adick-koot-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alberico-evani-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alessandro-costacurta-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andrea-pazzagli-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `berry-van-aerle-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `filippo-galli-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-rijkaard-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerald-vanenburg-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-gillhaus-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-van-breukelen-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-heintze-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marco-simone-1969` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marco-van-basten-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mauro-tassotti-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paolo-maldini-1968` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `quim-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-donadoni-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ronald-koeman-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ruud-gullit-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wim-kieft-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `sport-club-do-recife` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `sport-club-do-recife` differs (the longer text kept, sources unioned)
  - text/pt/history.json: club `sport-club-do-recife` differs (the longer text kept, sources unioned)
