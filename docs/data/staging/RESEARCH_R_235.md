# R-235: South America 1995-98 follow-up to R-232 (placeholder births, clubs, league tables)

Validated: `python tools/data/staging.py validate --incoming R-235` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
Wikidata SPARQL (query.wikidata.org; 12 batches of 11 to 22 labels plus 7 retry batches in pt/es labels, each query under 760 characters; the club check sits inside the query: only rows whose club list holds the man's staged R-232 club come back, with the English Wikipedia sitelink). es Wikipedia club pages: Trujillanos, ESPOLI, Atlético Bucaramanga, Minervén, Mineros de Guayana, Guabirá, Atlético Zulia. es Wikipedia season pages: Campeonato de Primera División 1997-98 (Argentina), Primera División de Chile 1995, Campeonato colombiano 1995, Campeonato Ecuatoriano 1995, Campeonato Paraguayo 1995, Campeonato Descentralizado 1995 (Peru), Primera División de Bolivia 1995; pt Wikipedia: Campeonato Brasileiro 1995 Série A, Campeonato Carioca 1995, Campeonato Paulista 1995; en Wikipedia: 1995 Uruguayan Primera División. The fetch tool returns a model summary of each page, not raw text; every table was recomputed in code (W+D+L, 3 points a win, sum GF = sum GA).
Dead (404): es Primera División de Uruguay 1995, es Primera División de Venezuela 1994-95, en 1994-95 Venezuelan Primera División,.

## Counts (incoming/R-235)
- (a) 14 `dedupe.json` rows (12 certain: Mauricio Serna, Víctor Aristizábal, Hernán Díaz, Ariel Ortega, Edwin van der Sar, Frank and Ronald de Boer, Finidi George, Marc Overmars, Ramón Medina Bello, Stéphane Chapuisat, Fernando Redondo, each with the same name, the same Wikidata birth date as the staged R-230 man and the R-232 club in his Wikidata club list; 2 probable: Óscar Córdoba, Wikidata prints two dates, one equals the staged man; Luis Herrera = Luis Fernando Herrera b. 1962, name differs). `staging_corrections.json`: 124 men with a Wikidata birth (born + confidence rows) and 20 country rows where Wikidata gives one citizenship that differs from the club's country (e.g. Catalino Rivarola, Celso Ayala, Pedro Garay: paraguay; Marcelo Salas: chile; Roberto Palacios: peru; Finidi/Kanu: nigeria).
- (b) 7 clubs (trujillanos-fc, espoli, atletico-bucaramanga, minerven, mineros-de-guayana, guabira, atletico-zulia), 7 grounds, en + es histories. Deportivo Cali was already staged.
- (c) event corrections (notes) on 3 existing events: Argentina Apertura 1997 and Clausura 1998 full 20-row tables, Brasileiro 1995 (all stage tables, qualification and overall table, final legs); 9 new champion events 1995: Chile, Colombia, Ecuador (partial), Paraguay, Peru, Bolivia, Carioca, Paulista, Uruguay. 34 league tables in all.

## Checks in code and flags (kept as printed in the notes)
Bolivia 1995 group tables (sum GF differs from GA), Brasileiro 1995 second-stage groups and the semi-final qualification table, Carioca 1995 octagonal (Flamengo 32, Botafogo 30, Vasco 22 against 3W+D = 29, 29, 21; probably bonus points, not printed), Paulista 1995 A-1 sums and Portuguesa 10 against 9, Colombia 1995 Cortuluá 35 (footnote: two points deducted), Ecuador Apertura Delfín (5-point penalty), Uruguay 1995 Apertura Peñarol 25 and Nacional 24 (footnote "2 points deducted?").

## Conflicts and unsure
- Emerson (Grêmio 1995) stays a placeholder: the Wikidata Emerson with Grêmio in his club list is b. 1976; the staged man also played for Middlesbrough in 1996-97 (R-231 note), a different career. José Francisco Cevallos: the first batch returned the b. 1995 namesake, a retry with the es label returned the goalkeeper b. 1971; the 1971 row is staged.
- Left placeholders (no row for the exact label with the club, or two different dates): Danrlei, Roger, Goiano, Mário Jardel, Nildo, Luciano Dias, Murilo, Gelson, Magno, Carlos Gutiérrez, Jaime Pabón, William Matamba, Foad Maziri, Álex Escobar, Vítor, Fabinho, Ricardinho, Cleisson, Tico, Marcelo Asteggiano, Alfredo Carmona, Julinho, Ismael Abrahamson, Vágner, Luisinho, Felipe, Nasa, Donizete (x2), Márcio Cazorla, Alex, Válber, Ramon, Márcio, Holger Quiñonez, Roberto Macías, Julio Rosero, Washington Aires, Ángel Sotelo, Carlos Yanes, Julio Cruz, João Carlos, Gonçalves, Jean, Alberto, Donizete Amorim, Eduardo Almansa, Alex Pinho (no row); Víctor Marulanda, Mauricinho, Luis Gómez, Sergio Berti (two dates). Andriy Demchenko (Ukraine and Russia) and Sávio (Brazil and France): born staged, country left as it was.
- Same-name dated men that do not fit (Dida b. 1934, Goiano b. 1935, Luisinho b. 1911, Julinho b. 1929) are not merged; Dida (Cruzeiro) gets the Wikidata b. 1973 row.
- Mononym matches rest on the Wikidata club check only (no second page read); a wrong man is possible for common names (Dinho, Alex, Jean, Da Silva).
- Peru 1995: the Octogonal Final table came back without team names beside the rows (header abbreviations only), so it is not staged. Ecuador 1995: page cut at 100,000 of 134,195 characters. Paulista 1995 Série A-2 not staged.
- Mineros de Guayana: Libertadores list may be incomplete (page cut). Trujillanos, ESPOLI, Bucaramanga, Guabirá, Mineros: only the first 100,000 characters of each page read.

## Gaps (not reached in the time budget)
- League tables 1996, 1997, 1998 for Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela, Uruguay, Paulista, Carioca; all of Venezuela and the Brasileiro 1995 semi-final legs; Colombia 1995 has no play-off page.
- Clubs: the Brazilian and Argentine league clubs of the R-232 tables not yet staged (Coritiba, Goiás, Paraná, Juventude, Atlético Paranaense, União São João, América-MG, América-RN, Deportivo Español, Sport, Vitória as Brazilian clubs).

## Next (ideas)
1. Tables 1996-98 for the ten leagues above (the same page patterns work: es `Primera_División_de_Chile_1996`, `Campeonato_colombiano_1996`, pt `Campeonato_Carioca_de_Futebol_de_1996`).
2. Clubs of the R-232 Brasileiro tables from pt club pages.
3. A second Wikidata pass for the left placeholders with the Spanish/Portuguese full names.

## Fold (R-235, 2026-12-02)
- `incoming/R-235/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 271 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
