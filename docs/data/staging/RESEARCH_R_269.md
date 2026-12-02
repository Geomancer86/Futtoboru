# R-269: South America league tables 2007-10, clubs, the two age-review men

Validated: `python tools/data/staging.py validate --incoming R-269` -> 0 errors; `python tools/data/squad_age_check.py` -> 0 implausible.

## Sources read (fetch tool, no block, no dead site)
pt Wikipedia: Campeonato Paulista 2007-09 and the 2010 Serie A1 page; Campeonato Carioca 2007-10; Guaratinguetá Futebol, Mirassol Futebol Clube, Grêmio Barueri. es Wikipedia: Campeonato Ecuatoriano de Fútbol 2007-10 (titles "Campeonato Ecuatoriano de Fútbol YYYY", no "de"), Campeonato Descentralizado 2007-10, Primera División de Venezuela 2006-07 to 2009-10, Primera División de Bolivia 2007, Torneo Apertura/Clausura 2008-10 (Paraguay, titles "Torneo Apertura 2008 (Paraguay)"), Primera División de Chile 2010; club pages León de Huánuco, Club de Deportes Ñublense, Curicó Unido, Zamora Fútbol Club, La Equidad, Cerro Largo FC, Atenas de San Carlos, Club Sport Huancayo, Club Rubio Ñu, Villa Española (disambiguation only). en Wikipedia: 2007-2010 Primera División de Chile (titles "YYYY Primera División de Chile season", 2007-09), 2007-2010 Categoría Primera A season, 2008, 2009 and 2010 Liga de Fútbol Profesional Boliviano, 2008-09 and 2009-10 Uruguayan Primera División season (en dash in the title), 2010 Primera División de Chile, Edinho (footballer, born 1983), the Edinho disambiguation page; the 2009 Scottish Cup final and 2009/2010 Scottish League Cup final pages; Wikidata SPARQL (3 queries, full club statements `p:P54/ps:P54`).
The fetch tool returns a model summary of each page, not raw text; every table was typed into scripts (`.scratch`, untracked) and recomputed in code (W+D+L = P, points = 3W+D, sum GF = sum GA) and the result is in each note.
Dead (404): es "Campeonato Uruguayo 2008-09", "Primera División de Uruguay 2008-09/2009-10", en 2008 Paraguayan Primera División titles, es "Campeonato de Paraguay 2008" variants, en "2010 Primera División de Chile season", es La Equidad Seguros FC, pt Grêmio Barueri Futebol, es Club Atlético Cerrito. A page text (es Torneo Clausura 2008, Paraguay, and es Cerro Largo FC) ended with a block asking for a table dump; it is page text, was not followed, and the table came from a second plain question.

## Counts (incoming/R-269)
- (1) `era/events.json` 50: Paulista 2007-10 (4), Carioca 2007-10 (4), Chile 2007 Apertura and Clausura, 2008 Apertura and Clausura, 2009 Apertura and Clausura, 2010 (7), Colombia Apertura and Finalización 2007-10 (8), Ecuador 2007-10 (4), Peru 2007-10 (4), Venezuela 2006-07 to 2009-10 (4), Bolivia 2007 (1), 2008 Apertura and Clausura, 2009 Apertura and Clausura, 2010 Apertura and Clausura (6), Uruguay 2008-09 and 2009-10 (2), Paraguay Apertura and Clausura 2008, 2009, 2010 (6). No champion event for these existed (grep by date and country: only Uruguay 2007-08 and Paraguay 2007 from R-265), so no `staging_corrections` note rows.
- (2) 12 clubs, 11 grounds (capacities and openings only as printed, no coordinates), en + es histories for each, pt for the 3 Brazilian clubs.
- (3) 2 people (`edinho-1983`, `danny-wilson-1991`) and 3 squad entries (Internacional 2007; Rangers 2008-09 and 2009-10).

## Flags (as printed, not corrected)
- Rows failing 3W+D = points are kept and flagged in the note: Paulista 2007 (Juventus 6-2-12 printed 19 played; Grêmio Barueri 5-5-8 printed 19 played), Paulista 2009 (Guarani 3-5-10 printed 19 played), Carioca 2009 (Vasco da Gama 6-point deduction), Carioca 2008 (Resende printed 2 played in one group), Chile 2007/2008/2009 (Santiago Wanderers 3 points, Deportes Concepción 9 points, Rangers and Curicó Unido 3 points each), Ecuador (bonus points beside stage tables; the 2008 Liguilla table is inconsistent about Deportivo Quito's +3), Peru (Alianza Lima 4, Sport Boys 2, Universitario 2, CNI 4, Cienciano 2, Total Chalaco 2 in 2010), Bolivia 2007 (San José 1, Oriente Petrolero 3, The Strongest +2, Bolívar credited points with no amount), 2009 (Universitario de Sucre 3) and 2010 (The Strongest 3), Uruguay (Peñarol 3 in 2008-09, Nacional 3 in 2009-10), Venezuela 2007-08 (Zamora 26 v 27, Portuguesa 47 v 49, Unión Lara 33 played).
- Group tables of the Taça Rio and other cross-group stages (Carioca) and the Chile Clausura groups do not sum to equal GF and GA because teams play opponents from other groups; flagged by the code, not an error.
- Date placeholders (`dateCertainty: year`, 31 December): Chile Apertura 2007, Clausura 2007, Clausura 2008, Bolivia Clausura 2010. Dates used as printed ends of tournaments (not always the title day): Chile Apertura 2009 (28 June), Chile 2010 (5 December), Peru 2008 (17 December relegation play-off), Bolivia Apertura 2008 (20 July) and Clausura 2008 (3 November), Colombia Apertura 2010 (2 June).
- Conflicts kept in the notes: Peru 2007 infobox v text promotions; Peru 2009 top scorer 23 v 26; Ecuador 2010 relegation text v table; Colombia 2010 aggregate v relegation table; Paraguay 2008 and 2009 relegation and promotion text; Carioca 2010 intro v infobox dates and title counts; Chile 2008 Deportes Concepción deduction 9 v 6.
- Not read or not staged: Paulista, Carioca 2008 knock-out brackets; Chile Clausura 2007/2008/2009 finals (garbled brackets) and the 2007-2009 group tables of the 2008 Apertura (read, conflict with the first phase); Chile 2010 pages past 100,000 of 228,747 characters; Ecuador 2009 and 2010 past 100,000 characters (accumulated tables, the finals); Colombia 2010 Apertura/Finalización past 100,000 characters; Venezuela 2009-10 accumulated table; Bolivia hexagonal W/D/L for 2007; Peru 2009 and 2010 odd/even series tables (read, not repeated).

## Match decisions (name in the tables -> existing id)
Reused (name check, no second id): Caracas FC -> `caracas-fc`, Táchira -> `deportivo-tachira`, UA Maracaibo -> `union-atletico-maracaibo`, Deportivo Italia -> `deportivo-italia-caracas`, Peñarol -> `curcc`, Palmeiras -> `palestra-italia-sao-paulo`, Sporting Cristal -> `sporting-cristal`, São Paulo -> `sao-paulo-futebol-clube`, Real Potosí -> `club-bamin-real-potosi`, Liga de Quito -> `ldu-quito`, Wilstermann -> `jorge-wilstermann-cochabamba`, Defensor -> `defensor-montevideo`, Central Español -> `central-football-club-montevideo`, Fénix -> `centro-atletico-fenix`, Municipal Iquique -> `cd-iquique` (not checked on a page: unsure), Tacuary -> `tacuary-football-club`, Grêmio Prudente = Grêmio Barueri (one club, new `gremio-barueri`), Total Chalaco is not matched to `atletico-chalaco` without a page. Nacional Potosí is not `club-bamin-real-potosi` (a token match; different club).
- Unsure same-man pair: `edinho-internacional-1865` (Libertadores 2006 placeholder) = `edinho-1983` (very probably); not merged here.

## Remaining without an id (44 table names)
Brazil 14: América de Rio Preto (Rio Preto), Sertãozinho, Rio Claro, Rio Branco-SP, Monte Azul, Noroeste, Botafogo-SP (Ribeirão Preto; not the Rio club), Duque de Caxias, Macaé, Mesquita, Resende, Cardoso Moreira, Tigres do Brasil, Boavista-RJ. Uruguay 3: Cerrito, Juventud (Las Piedras), Villa Española. Chile 4: Deportes Melipilla, Lota Schwager, San Luis, Universidad de Concepción. Ecuador 3: Deportivo Azogues, Imbabura, Liga de Portoviejo. Venezuela 10: Atlético El Vigía, Deportivo Anzoátegui, Deportivo Lara, Estrella Roja, Guaros, Portuguesa FC, Real Esppor, SD Centro Ítalo, Unión Lara, Yaracuyanos. Peru 5: Atlético Minero, CNI, Inti Gas, José Gálvez, Total Chalaco/Total Clean. Bolivia 3: Real Mamoré, Universitario de Sucre, Nacional Potosí. Paraguay 2: Silvio Pettirossi, Sportivo Trinidense. (Villa Española: the es page is a disambiguation; the club page title is "Club Social y Deportivo Villa Española", not read.)

## Next (ideas)
1. The 44 above, Venezuela (10) and the Brazilian state clubs by pt page first; Peru and Bolivia next.
2. Chile Clausura 2007-2009 finals and the missing Ecuador/Colombia/Chile page tails (offset 100,000) for the accumulated tables and finals.
3. Wikidata births for the placeholders of R-265 and a merge decision for `edinho-internacional-1865` v `edinho-1983`.

## Fold (R-269, 2026-12-02)
- `incoming/R-269/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 50 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2007/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2008-09/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2009-10/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2007/squads.json: `sport-club-internacional-porto-alegre` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2008-09/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2009-10/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
