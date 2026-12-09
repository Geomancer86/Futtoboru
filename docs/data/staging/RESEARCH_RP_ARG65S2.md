# RP-ARG65S2: identity evidence and birth dates for RP-ARG65S men (research record only)

Producer D82 Q-6. Output is only `proposed/identities_1965_RP-ARG65S2.json`: no person ids, no pack edits, no Wikidata.

## Method
Per man, one request at a time: the man's own es.wikipedia article, URL guessed from the printed name (surname + first name; accents restored), or found with one WebSearch when the guess was a disambiguation page or the wrong person. A man is confirmed only when his own article states a club span (career table, infobox or stated prose) covering 1965 at THAT club and the name matches the printed line-up name (accent/short-form differences noted per row). Values are as printed on the article. Where a page contradicts itself on a span it is noted in `note`; the span quoted covers 1965 in every confirmed row. Searching stopped at the 45 minute budget, starting with the most-used men of the seven clubs; the other eleven clubs were not touched.

## Flags for the PM
- Rolando Gramari (San Lorenzo): his article gives 9 May 1943 in the text but carries the category Nacidos en 1947; birth_date is left null (neither set).
- David Acevedo (Independiente): weakest evidence in the batch: his page has no year-span table, only prose saying he won the 1964 and 1965 Copa Libertadores with Independiente.
- Vladislao Cap (River): career is a prose list (River Plate 1962-1965), not a table.
- Printed names in RP-ARG65S carry U+FFFD where the PDF accents were lost; `printed` here is copied from that file unchanged so rows key on it.

## Per club
### argentinos-juniors: 0 confirmed of 22
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 22 men

### san-lorenzo-de-almagro: 6 confirmed of 25
- Confirmed: Agustín Irusta, Rolando Gramari, Roberto Telch, Narciso Doval, Fernando Areán, Héctor Veira
- Searched, not confirmed: none
- Not searched (budget): José Albrecht, Raúl Páez, Juan Carotti, Victorio Casa, Alberto Rendo, Omar Norberto Paladino, José Magliolo, Ignacio Santamaría, Oscar Posenatto, Héctor Nielsen, Jorge Castiglia, Juan Crocci, Juan Sconfianza, Rodolfo Fischer, Ernesto Biondi, Luis Díaz, Juan Facio, Pedro Tesone, Ivo Diogo

### boca-juniors: 9 confirmed of 24
- Confirmed: José Silvero, Alfredo Rojas, Oscar Pianetti, Alberto González, Angel Rojas, Antonio Rattín, Carmelo Simeone, Silvio Marzolini, Antonio Roma
- Searched, not confirmed: none
- Not searched (budget): Néstor Martín Errea, Alcides Silveira, Federico Sacchi, Norberto Menéndez, Osvaldo Pérez, Ayres Moraes, César Menotti, Oreste Corbatta, Ernesto Grillo, Mario Ditro, Héctor Marinelli, Julio Alas, Raúl A. Pérez, Jorge Davino, Rubén Magdalena

### velez-sarsfield: 3 confirmed of 21
- Confirmed: Juan Carone, Daniel Willington, Norberto Conde
- Searched, not confirmed: Roberto Canosa, Ricardo Cielinski, Luis Recúpero (guessed article URL returned 404, not retried; no search made)
- Not searched (budget): José Marín, Rogelio Antonio Domínguez, Julio Dalmao, Armando Mareque, Horacio Avalos, Alfredo González, Iselín Ovejero, Luis Atela, Luis Gallo, Eduardo Curia, Néstor Subiat, Osvaldo Fernández, Domingo Lejona, Raúl Valenzuela, Omar Wehbe

### estudiantes-la-plata: 7 confirmed of 21
- Confirmed: Carlos Bilardo, Alberto Poletti, Enry Barale, Raúl Madero, Oscar Malbernat, Juan Verón, Marcos Conigliaro
- Searched, not confirmed: none
- Not searched (budget): Rubén Cheves, Miguel López, Eduardo Flores, Juan Alberto Oleynicky, Roberto Santiago, Enrique Cavoli, Manuel Castillo, Rubén Bedogni, Carlos Pachamé, Andrés Avelino, Angel Nardiello, Luis Leeb, Hugo Spadaro, Francisco Escos

### rosario-central: 0 confirmed of 21
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 21 men

### ferro-carril-oeste: 0 confirmed of 21
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 21 men

### river-plate-buenos-aires: 10 confirmed of 16
- Confirmed: Juan Sarnari, Oscar Mas, Alberto Sainz, Juan Lallana, Roberto Matosas, Vladislao Cap, José Ramos Delgado, Luis Cubilla, Amadeo Carrizo, Ermindo Onega
- Searched, not confirmed: none
- Not searched (budget): Hugo Gatti, José Varacka, Eduardo Grispo, Luis Artime, Mario Bonczuk, Jorge Solari

### club-atletico-huracan: 0 confirmed of 24
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 24 men

### club-atletico-atlanta: 0 confirmed of 21
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 21 men

### club-atletico-lanus: 0 confirmed of 21
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 21 men

### gimnasia-y-esgrima-la-plata: 0 confirmed of 24
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 24 men

### banfield-athletic-club: 0 confirmed of 20
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 20 men

### platense: 0 confirmed of 22
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 22 men

### club-atletico-independiente: 8 confirmed of 28
- Confirmed: Miguel Santoro, Roberto Ferreiro, David Acevedo, Raúl Savoy, Osvaldo Mura, Ricardo Pavoni, Raúl Bernao, Roque Avallay
- Searched, not confirmed: Rubén Navarro, Mario Rodríguez (guessed article URL returned 404, not retried; no search made)
- Not searched (budget): Juan Guzmán, Osvaldo Rubén Toriani, Luis Suárez, Tomás Rolan, Héctor Zerillo, Vicente De la Mata (h), José Paflik, Dante Mírcoli, Juan Grudzien, Enrique Esclavo, Rubén Fernández, Miguel Mori, Eleazar Tercilla, Raúl Salvio, Raúl Decaría, Félix Arámbulo, Antonio O. Sastre, Oscar Abellán

### racing-club-avellaneda: 6 confirmed of 26
- Confirmed: Roberto Perfumo, Oscar Martín, Agustín Mario Cejas, José Pastoriza, Juan Cárdenas, Alfio Basile
- Searched, not confirmed: Juan Rulli (guessed article URL returned 404, not retried; no search made)
- Not searched (budget): Luis Carrizo, Luis Pentrelli, Miguel Vidal, Juan J. Rodríguez, Jaime Martinoli, Carlos Castillo, Benicio Ferreira, Norberto Anido, José Vázquez, Osvaldo Canadell, Lázaro Bouzas, Rubén Díaz, Angel Bargas, Manuel Cáceres, Benedicto Baptista, Juan Mesías, Alfredo Cuervo, Juan Ruíz, Ramón Vilanoba

### chacarita-juniors: 0 confirmed of 21
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 21 men

### newells-old-boys: 0 confirmed of 26
- Confirmed: none
- Searched, not confirmed: none
- Not searched (club not started): all 26 men

## Fold (RP-ARG65S2, 2026-12-08)
- `incoming/RP-ARG65S2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/identities_1965_RP-ARG65S2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
