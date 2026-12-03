# R-346: South America 2025 squads, part 2

Model: Sonnet 5.5. Method of R-343 (RESEARCH_R_343.md): the squad section of the club's English Wikipedia "2025 <club> season" page, read through the fetch tool; a small model copied the name | nationality-code list, so everything is `unverified`.

## 1. The 36 mononym placeholders of R-343
A script listed every R-343 placeholder whose normalised name equals a dated staged man born 1985+ (36). Evidence: Wikidata full club statements (`p:P54/ps:P54`, fetch tool) and, for four, the Wikipedia article.
- Dedupe rows written (certain, `proposed/dedupe.json`, 6): `oscar-1991` = Oscar at São Paulo (Wikipedia: 2025-26 São Paulo); `fagner-1989` = Fagner at Cruzeiro (Wikipedia: 2025 loan to Cruzeiro); `franco-mastantuono-2007` at River Plate (Wikidata: River 2024-01 to 2025-08-14); `willian-1988` at Grêmio (Wikipedia: Grêmio 2025-26); `gabriel-1992` at Sport Recife (Wikipedia: 2025 loan to Sport); `lucas-zelarayan-1992` at Belgrano (Wikipedia: 2025- Belgrano). Note: the staged `lucas-zelarayan-1992` has country `united-states`; he was born in Argentina and plays for Armenia, so the PM should check that country.
- Left (30): the dated man's club list shows another club in 2025 (Weverton: Palmeiras; Danilo 1991: Flamengo; Allan 1991: Botafogo, Allan 2004: Palmeiras; Marcelo: Fluminense; Walace: Grêmio; Marlon: Fluminense; Alan Franco: Atlético Mineiro; Santiago Rodríguez: Nacional/Columbus; André Silva, Otávio, João Paulo, Marquinhos 1994 (PSG), Rafael (Botafogo), Alisson (Liverpool), Rômulo (Flamengo), Fernandinho 1985, Éder 1987, Erick 1997 (Athletico), Abner, Claudinho 1997, Marcão 1996, Brenno 1999, Paulinho 1988/2000, Danilo 2001) or no club list for 2025 holds the placeholder's club. Different men.

## 2. Red Bull Bragantino
The English page gives the founding as 1 January 2020 and says the rebrand of Clube Atlético Bragantino (1928) was "de facto becoming a new club". Written: club `red-bull-bragantino` (founded 2020; no ground, the page gives two without reconciling them), en + es histories, and the 2025 squad row (13 men, identical to the old one) under the new id. **To drop by the PM: the `clube-atletico-bragantino` row of `seasons/2025/squads.json`** (the placeholder ids keep their `-clube-atletico-bragantino-` suffix; ids never change).

## 3. Squads
`seasons/2025/squads.json`: 4 new club rows (plus the Bragantino move): Godoy Cruz (30, table dated 1 Feb 2025), Atlético Nacional (29, 2 Feb 2025; 28 listed by the page's table), Colo-Colo (28, 10 Mar 2025), Universidad Católica (28, 6 Dec 2025, first team + transferred out + on loan; the reserve table is not staged). `people.json`: 106 new men, 8 with a Wikidata birth (full statements, club in the list, one birth date: Roberto Ramírez, Edwin Cardona, Marino Hinestroza, Royer Caicedo, Esteban Pavez, Marcos Bolados, Lucas Cepeda, Branco Ampuero), 98 placeholders; 10 reused dated men (Ospina, Uribe, Morelos, Campuzano, D. Asprilla, Isla, Vidal, Mena, Medel, Jara). Country = the printed code. Placeholder check: no staged/core dated man of the same name in that country was left unreused.

## Source ceiling (clubs left)
English season pages of these clubs print only transfer tables (no squad): Vélez (9 men in R-343), Talleres, Sarmiento, Atlético Tucumán, Instituto, Riestra, San Martín (SJ), Aldosivi (transfers in only); Peñarol, Cerro Porteño, Universidad de Chile, Palestino, Atlético Bucaramanga (transfers only or no table). Spanish Wikipedia has no "Temporada 2025 del <club>" pages for any of them (search returned none). No en/es season page found at all for Nacional, Defensor, Liverpool, Danubio, Wanderers (Uruguay), Millonarios, Junior, Santa Fe, Deportivo Cali, Medellín (Colombia), Olimpia, Libertad (Paraguay), Huachipato, Cobresal (Chile). Transfer lists are not a squad, so none was staged.

## Next
1. Club "Plantel" pages or the clubs' own sites may print 2025 squads; Spanish-language team-page sources other than Wikipedia (not tried: bot checks decide).
2. Wikipedia player-page births for the 98 placeholders here and the R-343 ones (batches by club).
3. Re-read the Colo-Colo and Atlético Nacional pages past character 100,000 for any second squad table.

## Fold (R-346, 2026-12-03)
- `incoming/R-346/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 106 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2025/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
