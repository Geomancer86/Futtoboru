# RP-PR67: club presidents 1967-72 (Argentina)

**Part (b): 22 Primera A 1967 clubs: 20 found with named presidents covering 1967-72, River found for 1967-68 and 1968-71 only (entries 22 and 25 unnamed on the page), Newell's/Rosario Central/Boca carry flagged points. Interior Nacional 1967: 1 of 4 found (Central Córdoba SdE); Chaco For Ever, San Lorenzo MdP, San Martín (Mendoza) not found. Belgrano (1968+) also found; San Martín (Tucumán) es page 404, Talleres es page is a disambiguation; other 1968-72 interior and part (a) not reached.**

Rows: `proposed/presidents_1967_72_RP-PR67.json` (77 rows, `seasons_covered` per row; a season counts only if printed from <= season <= to). All single-source (one page read with an exact-row request; the page text is the quote). person is null everywhere. Terms are as printed; nothing inferred or linked by name + year.

## Per club
| Club | Result | Source | Notes |
|---|---|---|---|
| Racing | found 1967-72 | es Anexo:Presidentes_del_Racing_Club (list + statistics table) | Saccol 1964-67, Pico 1967-68, Saccol 1968-70, Ramos Ruiz 1970-71, Sordelli 1971-74 |
| Independiente | found | es Anexo:Presidentes_del_Club_Atlético_Independiente | Sande 1964-66, Radrizzani abril 1967-marzo 1968, Arias 1969-10 mayo 1970, Cortés 1970-72. 1966 end vs 1967 April start leaves no printed name for the gap. |
| Boca | found; conflict row | es Anexo Boca | Armando 1960-1980; page also prints Miguel Zappino (1960-1973), kept flagged |
| River | partial | es Anexo River | 22 (1964-67) and 25 (1971-73) names missing in extracted text; Llauró 1967-68, Kent 1968-71. Liberti question stays as PR01C |
| San Lorenzo | found | es Anexo San Lorenzo | Colacino 1966/69, Propato 1969/72, Valiño 1972/76 |
| Vélez | found | es Anexo Vélez | Amalfitani 1941-69, Pareja 1969, Trimarco 1969-70, Feijóo 1970-76 |
| Estudiantes LP | found | es Presidentes_del_Club_Estudiantes_de_La_Plata (+ main page prose Mangano 1960-70) | Mangano 1960-70, Martínez 1971, Bernales 1972, Lentini 1972 |
| Gimnasia LP | found | es Anexo Gimnasia | Durán 1957-67, Soria 1967-68, Venturino 1968-79 |
| Rosario Central | found; conflict note | es Anexo:Presidentes_del_Rosario_Central + main page prose | Boerio 1965/68, Rizzo 1969, Vesco 1970/92. Annex prints Flynn 1951/1963; prose says Flynn president in 1965 |
| Newell's | found | es Presidentes Newell's | Lucente 1965-68, Garrone 1968-72, Botti 1972-77; 1965 handover date still open |
| Colón | found | es Colón (Presidentes list) | Giménez 1964-70, Relañez Passini 1970, Salerno 1970-74 |
| Unión | found | es Unión (Presidentes list) | Casabianca 1964-69, Maciel 1969, Baldi 1970-71, "Súper" Corral 1972-75 |
| Quilmes | found | es Quilmes | Acosta 1965-66, Vázquez 1967-69, Destéfano 1970, Budeisky 1971-74 |
| Deportivo Español | found | es Club_Deportivo_Español_(Argentina) | Rodríguez Vázquez 1966/70, García Rebón 1971/77 |
| Platense | found | es Platense | Brennan 1960-67, Razzeni 1967-69, Santiago 1969-71, Marcovecchio 1971-72 |
| Lanús | found | es Lanús | Rotili 1964/67, Chiappara 1967/71, Bosso 1971/73 |
| Huracán | found | primeradivision.com.ar/club-atletico-huracan/ | Marotta 1964-67, Seijo 1967-73 |
| Atlanta | found | es Atlanta | Kolbowski 1959-68, Altamura 1969-71, Davilman 1972-74 |
| Banfield | found | en Banfield | Suárez 1966-68, Fontela 1969, Soler 1970-71, Suárez 1972-74 |
| Argentinos | found | en Argentinos Juniors | Deker 1966-70, Gracía Vázquez 1970-73 |
| Chacarita | found | en Chacarita Juniors | Nader 1967-70, Gómez 1971-72 |
| Ferro | found (prose only) | en Ferro | Leyden 1964-1993 |
| Central Córdoba (SdE) | found | es Central Córdoba (SdE) | Alegre 1963-71, Alfano (hijo) 1972-73 |
| Belgrano (1968+ interior, bonus) | found | es Belgrano (offset 100000) | Escuti 1965-67, García 1968-69, Escuti 1970-71, Correa 1971-73 |
| Chaco For Ever | not found | es Chaco For Ever (0-200000) | no list in the text; names López Lotero (1960 stadium) and García, no years |
| San Lorenzo (MdP) | not found | es San_Lorenzo_de_Mar_del_Plata | infobox only, no list |
| San Martín (Mendoza) | not found | none | the two page names tried both 404 |

## Searched / dead (not retried)
- 404: es Racing_Club_(Avellaneda), es Anexo Estudiantes (twice tried, my mistake), es Anexo Rosario Central (two variants), es Club_Atlético_San_Lorenzo_de_Almirante_Brown, es Club_Atlético_San_Martín_(Mendoza), es Club_Deportivo_San_Martín_(Mendoza), es Club_Deportivo_Español (disambiguation page, no list).
- Main club pages cut at 100000-character ranges: Independiente, Racing (names without years), Estudiantes, Rosario Central (names, no years), Huracán es not read again.
- No Wikidata, no curl, no elgrafico; nothing inferred.
- Not reached: 1968-72 interior Nacional clubs, part (a) (Newell's handover, River 1964-67, Primera B 1965).

## Fold (RP-PR67, 2026-12-09)
- `incoming/RP-PR67/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/presidents_1967_72_RP-PR67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
