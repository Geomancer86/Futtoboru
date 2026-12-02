# R-213: South America 1983-86 (champions with tables, Copa América 1983, Copa Libertadores 1983-86, Intercontinental Cup 1983-86)

## Sources read (fetch tool, no block)
en Wikipedia: 1983-86 Intercontinental Cup, 1983-86 Copa Libertadores (season and Finals pages), 1983 Copa América, 1983-86 Campeonato Brasileiro Série A, 1983-85 and 1985-86 Argentine Primera División, Uruguayan Primera División (champion list), List of Peruvian football champions, Paraguayan and Bolivian Primera División (champion lists), FC Steaua București, Estádio Olímpico Monumental. es Wikipedia: Primera División de Chile 1983-86, Campeonato colombiano 1983-86, Campeonato Uruguayo de Primera División 1983-86, Campeonato Ecuatoriano de Fútbol 1983-86. pt Wikipedia: Campeonato Paulista 1983-86, Campeonato Carioca 1983-86. Wikidata SPARQL (query.wikidata.org, fetch tool, four batches of 10 to 27 labels, each query under 1,000 characters, club list returned with every row).
Not read: the last 6,966 characters of the 1986 Intercontinental Cup page, the last 10,571 of the 1985 Brasileiro, 1,818 of the 1986 Brasileiro and 2,938 of the 1985 Paulista pages, 208,921 of the Steaua page, the Peru/Paraguay/Bolivia/Uruguay list pages beyond the 1983-86 rows, RSSSF. Skipped as briefed: every 1986 World Cup match and qualifier.

## Counts (incoming/R-213)
- events 88: Intercontinental Cup 1983-86 (4, Tokyo, both XIs and the substitutes who came on, referees, attendances, penalty kicks in 1985); Copa Libertadores 1983-86: 4 champion events each carrying every first-round group, semi-final group and tie-break table with every group match (28 stage tables recomputed in code) and 9 final matches with both XIs (1983 x2, 1984 x2, 1985 x3 with the penalty shoot-out, 1986 x2); Copa América 1983: 24 matches (scorers, venues, referees, attendances; the page prints no line-ups) and the champion event with the three group tables; 34 league champion events (Argentina Metropolitano and Nacional 1983, 1984, Nacional 1985, 1985-86 River Plate; Uruguay 4; Brasileiro 4; Paulista 4; Carioca 4; Chile 4; Colombia 4; Ecuador 4) and 12 champion-list lines (Peru, Paraguay, Bolivia).
- people 106 new (67 with Wikidata births, 39 placeholders 1865); 40 men of the XIs reuse a staged id. clubs 1 (Steaua București, en + es history). grounds 1 (Estádio Olímpico Monumental, Porto Alegre; coordinates, opening and capacity from the page read). squads: seasons 1983, 1984, 1985, 1986 (3 clubs each; XIs plus the substitutes who came on).
- `python tools/data/staging.py validate --incoming R-213`: 0 errors.

## Checks in code
- Libertadores 1983-86: 28 stage tables (first-round groups, semi-final groups) recomputed from the printed match grids (2-1-0 points, row = home team); 27 equal the printed standings, one flagged: 1986 first-round group 4, Cobresal printed 5 goals for, the grid gives 6 (the page itself disagrees with its grid). 1983 group 4: the grid has no Barcelona v Táchira match, matching the table's five games each.
- Copa América 1983: three group tables equal.
- League tables checked W+D+L = P, points = 2W+D, sum GF = sum GA; every flag is written into the event: Argentine Nacional 1983 second-step groups C-H (goals for and against do not balance as printed), 1985-86 (one goal), Chile 1983 (Copa Chile bonus points), Chile 1984 zone tables (goal sums off by 3), Colombia Copa de la Paz groups and octagonals (bonus fractions), Ecuador 1983-86 (bonus points in the totals; 1983 Barcelona 18 points from 13 wins and 4 draws, 1985 Filanbanco W+D+L = 34 of 30 games, 1986 Emelec 7 of 10), Paulista 1984 (São Paulo 53 and Palmeiras 50 points against 51 and 52), Brasileiro 1985 top 8 (mixed whole-season figures).

## Conflicts and unsure
- Copa Libertadores 1983 second leg: the Finals page says 28 July 1983, the Estádio Olímpico ground page says 29 July (28 used).
- Libertadores 1985 first leg: the América de Cali XI is printed with ten names and no goalkeeper (left empty); the Argentinos bench block there names Julio Falcioni (GK 12), whom the later blocks give to América. The play-off América XI has ten names too (González Aquino not printed in that block). Not filled.
- Heading swaps: the Finals pages of 1983-86 print the team headings above the wrong line-up blocks; each XI assigned by manager, nationality and scorers (as R-206).
- One man = one id, merged on same club and shirt, spelling differing: Anthony / Antony de Ávila, Juan / Juan Manuel Battaglia, Julio / Julio César Falcioni, Alexander / Álex Escobar, Miguel A. / Miguel Peirano, Rubén D. / Rubén Darío Gómez. Unsure but merged.
- Steaua București: Wikidata matches for Stângaciu, Iovan, Bumbescu, Weissenbacher, Bărbulescu, Stoica, Bălan and Majearu list FCSB, not CSA Steaua, so no birth was taken (candidate Q-ids named in each note); Lăcătuș, Belodedici and Pițurcă list CSA Steaua București and have births. Funes (River) has two birth years on Wikidata: placeholder. Ereros, Gilson Gênio, González Aquino, Viáfara, Soto: Wikidata rows do not place them at the club: placeholders.
- Reused ids, confirmed by Wikidata club lists in this batch: nelson-gutierrez-1962 (Peñarol and River Plate), mario-sergio-1950 and hugo-de-leon-1958 (Grêmio), juan-jose-lopez-1950, jorge-olguin-1952 (Argentinos Juniors), americo-gallego-1955 (River Plate), tita-1958 (Grêmio and Flamengo). `china-1865` is reused as the Grêmio man (Wikidata Q5099553 b. 1964-12-09 lists Grêmio; the staged record is a 1968 placeholder of different era, so the staged note and this one may belong to two men: core/placeholder upgrade candidate). Not reused (different era): `caju-1915`, `cesar-1945`, `osvaldo-1865` (1962), `victor-espinoza-1865` (Peru 1944).
- Brasileiro 1983: the page lists Santos with 36 points above Flamengo with 35; 1985 and 1986 standings tables mix whole-season figures with the final-stage order. The 1986 final second leg (3-3 and shoot-out) scorers/penalties are inconsistent on the page and not staged.
- Argentina 1984 Nacional final: bracket table lists the second leg 0-1 from River's side while the prose gives Ferro 1-0; 4-0 aggregate agrees.

## Gaps
Group-match dates and venues of the Libertadores 1983-86 (no dates on the en pages); line-ups of the Copa América 1983 and of the league finals; Brasileiro phase tables (44, 41 and 80-team formats), Paulista 1983 and 1985 and Carioca 1983-85 round tables; Argentine Nacional 1984-85 group tables (only points); Peru, Paraguay and Bolivia tables (champion lists only); coaches as people; grounds other than the one added (Centenario, Monumental, Pascual Guerrero, Defensores del Chaco, Fonte Nova, Serra Dourada, Maracanã, Morumbi, Libertadores de América, Brígido Iriarte, the Chilean and Colombian grounds); clubs of the groups still unstaged (Ferro Carril Oeste is staged; unstaged: Blooming, Universidad Católica (CHI), Sportivo Luqueño, Danubio and others as club records with histories).

## Next (ideas)
1. Copa Libertadores 1983-86 group-match dates, scorers and venues (es pages), Copa América 1983 squads page, and the unstaged group clubs and grounds with en + es (+ pt) histories.
2. Peru, Paraguay and Bolivia 1983-86 season tables; Brasileiro 1983-86 phase tables; Argentine Nacional 1984-85 group tables.
3. South America 1987-90 (Libertadores 1987-90, Intercontinental Cups 1987-90, Copa América 1987 and 1989).

## Fold (R-213, 2026-12-02)
- `incoming/R-213/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 98 new, 0 identical, 8 differing, 0 squads unioned
- `seasons/1983/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1984/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1986/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gary-gillespie-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-molby-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luciano-favero-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `massimo-bonini-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `massimo-briaschi-1958` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergio-brio-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `stefano-tacconi-1957` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `steve-nicol-1961` differs from the top-level record (top-level kept, sources/notes merged)
