# RB3-ARG-REG67C: regional leagues 1967-72, part 3

Builds on REG67 / REG67B (origin/research). No Wikidata. All pages read with the fetch tool (small-model summaries; `sourced` = two different pages agree, otherwise `unverified`). Clubs only, no men.

## Files
- `regional_champions_1967-72_RB3-ARG-REG67C.csv`: 27 rows, 3 leagues new to staging. Comodoro Rivadavia 15 (every tournament the es Wikipedia table prints, `unverified`), Río Cuarto 6 and Villa María 6 (`sourced`, two reads each). No runner-ups printed anywhere.
- `champions_second_read_RB3-ARG-REG67C.csv`: 14 REG67B champion rows lifted to `sourced`: Valle del Chubut 8 (El Chubut official honours list), Paraná 3 (Patronato club page: 1968, 1969, 1972), Catamarca 3 (Sarmiento club page: 1967, 1969, 1970). 0 `differs`.
- `qualifiers_second_read_RB3-ARG-REG67C.csv`: 46 rows, every REG67 qualifier row (Nacional and Promocional 1967-72) re-read in the Ascenso del Interior "Torneo Regional <year>" pages: all 46 `sourced`, 0 `differs`, with the group / round route as printed.
- `regional_route_1967-72_RB3-ARG-REG67C.csv`: 50 rows, Regional participants of Neuquén, Río Negro, Chubut, Santa Cruz, La Pampa, Bahía Blanca / Punta Alta / other Buenos Aires interior, Entre Ríos, Río Cuarto, Formosa, with stage and result as printed (`unverified`, one page each; the pages are by Ascenso del Interior). Clubs that qualified are already in the REG67 qualifiers.
- `proposed/new_clubs.json`: 13 `-ar-unresolved` clubs.
- Rows by confidence: sourced 6+6+14+46 = 72 (champions 12, second reads 14, qualifier second reads 46); unverified 15+50 = 65; differs 0.
- Second reads lifted: 60 (14 champion rows + 46 qualifier rows); the 12 Río Cuarto / Villa María rows are new `sourced` rows, not lifts.

## Sources
- es Wikipedia: Liga de Fútbol de Comodoro Rivadavia (first 100k chars read, 1967-72 tables complete), Liga Regional de Fútbol de Río Cuarto, Liga Villamariense de Fútbol, Club Atlético Patronato, Club Atlético Sarmiento (Catamarca).
- altoquedeportes.com.ar (Río Cuarto champions list); puntalvillamaria.com.ar (Villa María list 1965-75); elchubut.com.ar (Valle del Chubut official honours, 2025).
- ascensodelinterior.com.ar, "Campeonatos Históricos del Interior: Te contamos el TORNEO REGIONAL 1967 .. 1972" (six pages; ids 13398, 13508, 13675, 13754, 13884, 14109).

## Findings worth a human look
- Torneo Regional entry: 1967-69 the groups were A-D; 1970 pages print Tucumán and Mar del Plata as plaza directa (Kimberley, San Martín); 1971 four plazas directas (Gimnasia y Esgrima Mendoza, San Martín Tucumán, Belgrano, Kimberley); 1972 four direct (San Lorenzo MdP, San Martín Mendoza, San Martín Tucumán, Belgrano) plus a Repechaje; Gimnasia y Esgrima (Mendoza) entered the 1972 Regional by the Repechaje route after the 1971 Nacional (page caption calls it Group 3 winner, text says Repechaje).
- Chubut sent one club per Regional through a provincial play-off the pages do not describe: 1968 Comferpet (beat Guillermo Brown), 1971 Huracán (Comodoro) over Racing (Trelew) and San Martín (Esquel), 1972 Independiente (Trelew). In 1971 the Comodoro league's "Clasificatorio" champion was Tiro Federal, not Huracán, and the Valle Oficial champion was Independiente (Trelew): the Chubut representative is not simply a league champion.
- Comferpet = earlier name of Petroquímica (printed footnote); mapped to `petroquimica-comodoro-rivadavia`. The Regional pages print "Comferpet" (1968, 69) and "Conferpet" (1970).
- 1967 page: Atlético Policial (Catamarca) "advanced by coin toss" per the page, a reader correction says Américo Tesorieri did; not used in any row.
- 1969: Independiente of Jujuy appears as "San Pedro - Jujuy" with a note that it is from San Salvador de Jujuy.
- Sarmiento (Catamarca) club page prints "Clasificación Regional 1968" next to the Liga titles; B's 1968 champion is Atlético Policial. Not a contradiction, but 1968 Catamarca is one read only.
- Valle del Chubut: REG67B has two rows for 1968 and 1969 (Racing + Independiente, Racing + Ferrocarril Patagónico); El Chubut shows these are the Oficial and the Preparación winners, so the league title is the Oficial (Racing both years). B's 1970 and 1971 and 1972 single rows match.
- Torneo Regional 1971 page: the Neuquén entry Petroleros de Huincul is described as a provincial pass, "provincial y no parte del regional" for an earlier playoff.

## Ids and unsure pairs
Used existing ids wherever one exists. Unsure: `alem-villa-maria` for "Alem de Villa Nueva" (the Puntal list prints that name for 1966 and 1968); `petroquimica-comodoro-rivadavia` for Comferpet; `estrella-berisso` vs `estrella-de-berisso-la-plata` (used the first); `cipolletti` vs `san-martin-cipolletti` (the Regional pages print Cipolletti / Atlético Cipolletti); `rosario-puerto-belgrano` vs `-punta-alta` (kept REG67's pick); `atletico-parana` vs `atletico-parana-san-nicolas` / `-zarate` (Entre Ríos one used); `el-chocon-neuquen` vs new `chocon-lauquen-ar-unresolved`.

## Gaps
- Neuquén (LIFUNE / Liga de Fútbol del Neuquén), Alto Valle / Liga Deportiva Confluencia, Río Gallegos, Trelew-Rawson runner-ups: the es pages read start in 1975 (Confluencia) and 1980 (Neuquén); one search found no page for the earlier Neuquén or Alto Valle champions. Only their Regional participation is staged (Independiente, Pacífico, Tiro y Gimnasia, Chocón Lauquen, Petroleros de Huincul; Cipolletti, Villa Congreso, Sol de Mayo; Talleres Cañadón Seco, YCF Río Gallegos).
- No runner-up and no member list printed on any page read, for any league (only champions). Río Cuarto's and Villa María's Regional entry for 1967-71 is not on the Regional pages (neither league sent a club, except Estudiantes 1972).
- Not read: Santiago del Estero, Santa Fe, Liga del Sur, Salta 1968/69/71, Marplatense 1971/72 second reads (the Wikipedia club pages read were cut at 100k characters before their honours sections); Bahía Blanca and Mar del Plata member lists; Paraná Campaña and the Mar del Plata Regional route pages 1973+.

## Next
1. Neuquén / Alto Valle: the Liga Deportiva Confluencia predecessors (Liga Confluencia de Fútbol, Liga Deportiva Río Negro) and the Neuquén provincial play-off 1967-72 from Neuquén / Río Negro newspapers or club pages (Cipolletti, Independiente).
2. Read the rest of the long club pages (Central Córdoba SdE, Chaco For Ever, Unión and Colón of Santa Fe) with an offset to reach the palmarés for the not-lifted Santiago / Chaco / Santa Fe rows.
3. Torneo Regional 1973-76 route pages (same site), and Comodoro runner-ups / the Valle del Chubut runner-ups from the El Chubut honours list.

## Fold (RB3-ARG-REG67C, 2026-12-09)
- `incoming/RB3-ARG-REG67C/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 11 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/new_clubs.json: `tiro-y-gimnasia-centenario-ar-unresolved` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/new_clubs.json: `sportivo-urquiza-parana-ar-unresolved` differs from the top-level record (top-level kept, sources/notes merged)
- Fold note (B3 research PM, RB3-FOLD-1210): second-read CSVs fold beside the REG67/REG67B files (not merged into them), as the WS fold of REG67B did; 13 -ar-unresolved clubs into proposed/new_clubs.json.
