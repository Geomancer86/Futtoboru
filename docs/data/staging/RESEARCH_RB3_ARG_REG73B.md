# RB3-ARG-REG73B: second reads of the 1973-80 champions, new leagues, route rulings

Builds on RB3-ARG-REG73 (origin/research). No Wikidata. Pages read with the fetch tool (small-model summaries): `sourced` = a different page agrees; `unverified` = one read; `differs` = reads disagree. Clubs only. Dead URLs (404/503) were not retried and no variants guessed (a few club-page titles tried once returned 404: Central Norte, Desamparados, Independiente Rivadavia, San Martin and Gimnasia of Mendoza, Atletico Boxing Club, Atletico de Rafaela honours was cut).

## Files
- `champions_second_read_1973-80.csv`: all 251 REG73 champion rows, plus `second_read` (`sourced` / `differs` / `no_second_read`), the second page and a note. 61 rows lifted to `sourced`, 4 set to `differs` (new), 186 stay as they were (`unverified`, or the 5 original `differs` rows).
- `champions_new_leagues_1973-80.csv`: 45 rows, 5 leagues (Jujuy, Rafaela, Concordia, Formosa, Confluencia).
- `entrant_route_rulings_1973-80.csv`: 10 rows; 1 league with the printed tournament name, 2 pattern cases confirmed on a second source, 7 `not_found`.

## Second reads lifted (61 sourced)
- Cordobesa 8 of 8: Talleres page (1974-79: Zonal+Oficial 1974, Apertura/Clausura/Oficial 1975, both 1976 championships, 1977, 1978, 1979 "sixth straight"), Belgrano page (1973), Racing page (1980, Apertura and Oficial final over Instituto). Runner-ups agree where printed (1974 Belgrano).
- Tucumana 13 of 13: es San Martin page (Honor, Absoluto 1973; Anual, Absoluto, Preparacion 1974; Preparacion 1975; Anual 1976 and 1980) and the en Liga Tucumana table (one champion a year: Atletico 1973, 75, 77-79, San Martin 1974, 76, 80). The en table cannot tell the Anual from other tournaments, so Atletico's rows rest on it plus San Martin's runner-up marks.
- Mendocina 8 of 8 (RSSSF Provincia de Mendoza champions list, with runner-ups; 1980 final also on RSSSF arg-mendoza80).
- Rosarina 8 of 8 (RSSSF Rosario professional champions; 1978 also the en Renato Cesarini page).
- Marplatense 3 of 8 (Aldosivi 1973-75). 1977 Alvarado `differs`: Alvarado's page says its first top-division title was won on 25 Sep 1977 (4-1 over General Mitre), while the Aldosivi page mentions a 1977 title for Club Ministerio.
- Santiagueña 9 of 14 (Estudiantes en page 1973 (2), 1974, 1977, 1980; Central Cordoba en page 1974, 1975 (2), 1976, 1978, 1980).
- Salteña 4 of 8 (Juventud Antoniana 1974, 75; Gimnasia y Tiro 1977, 80).
- del Sur 5 of 8 (Olimpo 1976-80). Chaqueña 3 of 8 (Chaco For Ever 1976, 78, 79).
- Not lifted (pages not reached or no honours list in the part read): Sanjuanina, Santafesina, Correntina, Posadena, Paranaense, Catamarquena, Riojana, Sanluisena, Cultural, Rionegrina, Valle del Chubut, Comodoro, Rio Cuarto, Villamariense, and the rest of the leagues above. Palmares of big club pages sit past the first 100k characters; the ones read with an offset worked (Chaco For Ever, Antoniana, Gimnasia y Tiro).

## Santiagueña 1975-76 (the `differs` rows)
Neither Sarmiento (La Banda) en page (titles 1932, 34, 37, 47, 1982, ...) nor the REG73 table's logic holds: Sarmiento lists no 1975 or 1976 title. Central Cordoba lists 1974, 1975 (2), 1976, 1978, 1980. So the two 1975 CC titles are the Honor and the Clasificacion, and the 1976 CC title is most likely the 1976 Anual that REG73 gave to Sarmiento. The 1975 Anual has no claimant on the pages read; the 1976 "otro torneo" (Guemes) and the 1979 Guemes are unverified. The 1980 Apertura (table: Mitre) is `differs`: CC lists a 1980 title and Mitre lists none. REG73 rows 1975/1976 Sarmiento stay `differs`, with the evidence in `note`.

## New leagues
- Jujuy 1973-80 (en Football League Jujena table; one champion a year, 1971 "no competition"): Zapla 1973, 74, 78; Gimnasia y Esgrima 1975, 76, 77, 79, 80. The es Gimnasia page confirms 1975, 76, 77, 78 (Zapla), 80 (5 rows `sourced`); 1973, 74, 79 have one read. The es Altos Hornos Zapla page is the steelworks, with no football honours; the en Zapla page prints only "15" titles.
- Rafaela (es league page): Atletico 1973, 75, 76, 77; Penarol 1974; Brown (San Vicente) 1978; Argentino Quilmes 1979, 80. All `unverified` (the Atletico list "1973, 1975, 1976, 1977" came only through a search snippet, not a fetched page, so it is not counted).
- Concordia (es league page, Oficiales table): Ferrocarril 1973-75, 77; Libertad 1976, 79, 80; Wanderers 1978. The page's palmares by club does not match 1976 and 1978 (`differs`).
- Formosa (es league page): Estrada 1973, Sol de America 1974, Textil Formosa 1975, 77, Sportivo Patria 1976, 78, 79, San Martin 1980. One read.
- "Liga Deportiva Confluencia" (Alto Valle: Cipolletti, Deportivo Roca): Oficial/Petit/Apertura rows 1975-80, nothing for 1973-74. One read.
- Not found: Santa Cruz (no league page located; search gave nothing), Neuquen city league and Gualeguaychu (es league page titles tried 404 or search empty). These are still gaps.

## Route rulings (task 3)
Very little found. The es Comodoro table names the tournament that carried Huracan's Regional place (Definitorio R.C. 1974-77, Oficial 1978, Clasificatorio R.C. 1979-80) but no page says so in words. Valle del Chubut: the Diario Jornada champions gallery and Regionales article both returned 503 and are not retried. Catamarca, Corrientes, Posadas, Parana, La Rioja, Rio Cuarto, San Luis: no page read prints which tournament decided the place. Two pattern cases are now on two sources (Mendoza 1975/76 and Tucuman 1976: the plaza by league did not follow the league champion), but the deciding tournament is still unstated. For Mendoza the RSSSF champions page lists separate "Campeonato Provincial" winners (Indep. Rivadavia 1975, Pacifico of General Alvear 1976-77, Gimnasia 1980) that are not the plaza route.

## Sources
es.wikipedia: Talleres (Cordoba), Belgrano, Racing (Cordoba), San Martin (Tucuman), Aldosivi, Alvarado (Mar del Plata), Olimpo, Chaco For Ever, Juventud Antoniana, Gimnasia y Tiro (Salta), Gimnasia y Esgrima de Jujuy, Liga Rafaelina, Liga Formosena, Liga Concordiense, Liga Deportiva Confluencia. en.wikipedia: Liga Tucumana de Futbol, Football League Jujena, Sarmiento (La Banda), Central Cordoba (SdE), Estudiantes (SdE), Mitre (SdE), Renato Cesarini, Huracan (Comodoro), Sportivo Patria, Altos Hornos Zapla. rsssf.org: arg-mendozachamp, arg-rosario-champ, arg-mendoza80. Pages returning 404/503: listed at the top.

## Next
1. Palmares sections (past 100k characters) of Atletico Tucuman, Newell's, Rosario Central, Talleres of Cordoba for Cordobesa/Rosarina ties; San Juan, Santa Fe, Corrientes, Posadas, Parana, Catamarca club pages with offsets.
2. Diario Jornada (Chubut) once available, and Ascenso del Interior Regional pages for the route per league.
3. Santa Cruz, Neuquen, Gualeguaychu champions need a page located by search, not by guessed title.

## Fold (RB3-ARG-REG73B, 2026-12-09)
- `incoming/RB3-ARG-REG73B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): second-read and new-league CSVs fold beside the REG73 files (not merged into them), as REG67B.
