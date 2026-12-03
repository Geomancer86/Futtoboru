# R-328: South American club gap fill 2 (after R-325)

Validated: `python tools/data/staging.py validate --incoming R-328` -> 0 errors. No matches, people or squads.

## Method
The R-325 "remaining" list was re-checked against the current staging (accent-insensitive id/name/fullName/alias/nameHistory match, staged `clubs.json` + core). None of the 48 R-325 clubs was in the list; four list items turned out to exist already or to be one club (below). Each missing club got its es (pt for Brazil) Wikipedia page read with the fetch tool (a model summary: only printed facts staged; "not printed" = missing; pages read to the first 100,000 characters, noted per club). 404 titles retried under other titles: worked: Esporte_Clube_Água_Santa (pt), Guaireña_Fútbol_Club, Orense_Sporting_Club, General_Caballero_Sport_Club (this is the Zeballos Cué club), Club_Social_y_Deportivo_Villa_Española, Deportivo_Garcilaso -> Club_Deportivo_Garcilaso, Alianza_Universidad (page "Alianza Universidad de Huánuco"), Fortaleza_CEIF, Palmaflor (page "Club Atlético Palma Flor").

## Counts (incoming/R-328)
40 clubs (Argentina 6: Barracas Central, Riestra, Independiente Rivadavia, Temperley, Sarmiento (Junín); Bolivia 2: Royal Pari, Atlético Palmaflor; Brazil 5: Água Santa, Portuguesa-RJ, Red Bull Brasil, Capivariano, Maricá; Chile 3: Limache, Copiapó, Melipilla; Colombia 2: Fortaleza CEIF, Tigres; Ecuador 3: Guayaquil City, Orense, Cumbayá; Paraguay 6: Ameliano, Trinidense, Santaní, Guaireña, Resistencia, General Caballero ZC; Peru 8: Mannucci, Cantolao, Atlético Grau, ADT, Alianza Universidad, Comerciantes Unidos, Deportivo Garcilaso, Los Chankas; Uruguay 3: Montevideo City Torque, Villa Teresa, Villa Española; Venezuela 3: Portuguesa FC (Araure), Rayo Zuliano, Deportivo JBL), 32 grounds (capacity/opening only as printed, no coordinates; 5 ground ids reused), en + es histories for all 40, pt for the 5 Brazilian clubs, 5 staging corrections.

## Match decisions
- River Ecuador (R-325 list) = `guayaquil-city` (River Plate Ecuador 2007-13, River Ecuador 2013-17, Guayaquil City from 2017).
- Cusco FC (R-325 list) = existing `real-garcilaso`; the tables' Deportivo Garcilaso is a different Cusco club, staged `deportivo-garcilaso` (the Cusco FC page says the 2019 rename avoided a clash with it).
- General Caballero: the page found is Zeballos Cué (Asunción), NOT the JLM club of the tables; staged as `general-caballero-zeballos-cue` to keep them apart. JLM page not found (titles tried: General_Caballero_Sport_Club_(JLM) 404).
- Portuguesa FC (Venezuela, Araure) is not `portuguesa-sao-paulo`; Fortaleza CEIF (Bogotá) is not `fortaleza-esporte-clube`; Palmaflor is not Universitario de Vinto; Tigres (Colombia) is not Tigres UANL; Red Bull Brasil = B team of `clube-atletico-bragantino`'s owner, closed 22 Nov 2024; Deportivo Rayo Zuliano / JBL are not `zulia-fc`.

## Quilmes (settled)
The es page Quilmes Atlético Club prints one chain: Rover's Polo Club + Athletic Club (ex Quilmes Football Club) -> Quilmes Club 1892; Rover's Athletic Club played the 1895 league and joined the Cricket Club in 1897 (reorganised 5 Nov 1897); Quilmes Athletic Club 14 Oct 1901; Quilmes Atlético Club 1945 (4 Feb) / 1950 (17 Apr); official founding date 27 Nov 1887 (no minutes survive; the club counts 1898 as its true start). So the tables' Quilmes = `quilmes-cricket-club`, no second id. `proposed/staging_corrections.json`: a nameHistory row (Athletic 1901, Atlético 1945) and a notes row with the 1887/1897 conflict; `founded` is NOT changed (1897 per CIHF vs 1887 official: PM decision).

## Itagüí (settled, per season)
The 7 table appearances are Apertura 2011 (11th) to Apertura 2014 (7th), the 2011-13 ones as Itagüí and Apertura 2014 as printed; the Apertura 2014 table page says Itagüí was expelled from its city in May 2014 and relocated to Pereira as Águilas Doradas, and the Finalización 2014 page says Águilas Pereira is the former Itagüí. All 7 = `aguilas-doradas-rionegro`; `itagui-leones` (Deportivo Rionegro in Primera B until 2015) appears in none. Recorded as note rows on both clubs.

## Still without an id (~57)
Argentina 1: Crucero del Norte (es title 404). Bolivia 10: Real Tomayapo (404), Universitario de Vinto (404), Ciclón, GV San José, San Antonio Bulo Bulo, Universitario de Pando, ABB, Libertad Gran Mamoré (404), Real Oruro (404), Vaca Díez. Brazil 8: Sampaio Corrêa (Rio), Tigres do Brasil, Americana, Campos, Catanduvense, Quissamã, Velo Clube (pt Velo_Clube_Rioclarense 404), Audax (open). Chile 2: San Luis de Quillota (404), Barnechea (404). Colombia 1: Llaneros (disambiguation page; the club page title not found). Ecuador 8: Fuerza Amarilla (404), Libertad, 9 de Octubre, Gualaceo, América de Quito (404), Clan Juvenil, Liga de Portoviejo, Vinotinto Ecuador. Paraguay 5: General Caballero JLM, Cerro Porteño (Presidente Franco) (404), Independiente (Campo Grande), Tembetary, Recoleta. Peru 12: Carlos Stein, Cobresol, José Gálvez (Chimbote), CNI, Defensor La Bocana, Llacuabamba, Juan Pablo II College, Los Caimanes, Pacífico FC, Pirata, San Simón, Sport Loreto. Uruguay 3: Sud América (es Club_Sud_América, Sud_América, Club_Atlético_Sud_América, en Club_Sud_América all 404/wrong), Cerrito (4 titles 404), La Luz (404). Venezuela 8: Atlético El Vigía, Angostura, Estudiantes de Caracas (404), Hermanos Colmenárez, Atlético Socopó, Caroní, GV Maracay / Gran Valencia, Inter de Barinas.

## Dead (404) this batch
es: Club_Atlético_Crucero_del_Norte, Club_Real_Tomayapo, Club_Real_Oruro, Club_Universitario_de_Vinto, Club_Deportivo_Cerro_Porteño_(Presidente_Franco), Cerro_Porteño_(Presidente_Franco), Club_Deportivo_Alianza_Universidad, Club_Atlético_Sud_América, Club_Sud_América, Club_Atlético_Cerrito_(Montevideo), Club_Atlético_La_Luz, Club_Deportivo_Fuerza_Amarilla, Club_Deportivo_América_de_Quito, Club_Deportivo_Cumbayá, Club_de_Deportes_San_Luis_de_Quillota, Club_Deportivo_Barnechea, Club_Social_y_Deportivo_Libertad_Gran_Mamoré, Club_Atlético_Estudiantes_de_Caracas, Club_Comerciantes_Unidos (the Club_Deportivo_ title worked), Club_Deportivo_Atlético_Grau, Fortaleza_Club_Deportivo_Escuela_de_Fútbol_Incas, Sociedad_Anónima_Deportiva_Sud_América. pt: Água_Santa_Esporte_Clube, Água_Santa_(clube), Velo_Clube_Rioclarense.

## Next (ideas)
1. The ~57 above with other titles (search the club by city: Cerrito/La Luz/Sud América of Montevideo, Llaneros of Villavicencio, Peruvian Copa Perú clubs).
2. General Caballero JLM page; Universitario de Vinto.
3. Grounds of the R-325/R-328 clubs: coordinates (none read).

## Fold (R-328, 2026-12-03)
- `incoming/R-328/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
