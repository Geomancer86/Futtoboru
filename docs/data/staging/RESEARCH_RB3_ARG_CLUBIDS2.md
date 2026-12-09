# RB3-ARG-CLUBIDS2: rulings on the 193 name-subset pairs and Americo Tesorieri

Nothing is folded; no core or staging file touched. `pair_rulings.json` holds, per pair: ids, row counts, ruling, confidence, evidence per side (printed names, batches, record names, level/year span), source quotes, the reason, recommended canonical and alias rows. Pairs are sorted most-used first (row sum).

## Counts (193 pairs)
| Ruling | Pairs | Rows |
|---|---|---|
| same | 65 | 18570 |
| different | 107 | 128863 |
| unsure | 21 | 10071 |

Confidence: the ruling `different` on the large metropolitan pairs (Almagro, Rosario Central, Belgrano, Boca, Velez, Ferro, Tucuman) is high: names differ, or both ids sit in one printed table. `same` is high where one record adds only the town or province, or where 91CL/09CL (staged RESEARCH) folded the pair on a read page. Pairs marked medium rest on names plus town, no clash in any table; low = unsure.

## Method
1. Row counts from CLUBIDS; sorted descending.
2. Every id was searched in all folded RB3-ARG* files on origin/research. Hard evidence for `different`: both ids as participants of one league table, or in one stage/round of a results file (e.g. Atletico Salta and Central Norte, Union Santiago and Villa Union, Sportivo Barracas and Barracas Central, Almagro and San Lorenzo de Almagro). Support for `same`: no co-presence, non-overlapping spans in one division (Atlas, Centro Espanol, Puerto Nuevo) or an earlier lane's page read (91CL, 09CL RESEARCH, 81CL resolutions).
3. Only one page fetched: RSSSF argcup69 (Tesorieri). No Wikidata; no URL retried.

## Americo Tesorieri: two clubs
- RSSSF Copa Argentina 1969, preliminary region A: "Club Deportivo Américo Tesorieri 1-1 Club Atlético Central Norte (Catamarca)" and "Club Atlético Central Norte 3-0 Club Deportivo Américo Tesorieri (Salta)". Region C: "Club Sportivo Estudiantes 1-0 Club Atlético Américo Tesorieri (San Luis)" and "Club Atlético Américo Tesorieri 3-1 Club Sportivo Estudiantes (La Rioja)". Only the region C club (Club Atlético, La Rioja) can have reached the Group B ties v San Lorenzo, staged at Estadio Liga Riojana and Estadio de Vargas, La Rioja. The Catamarca club (Club Deportivo, founded 1933) was out after region A.
- 1967 Regional: RSSSF prints "Tesorieri (La Rioja)"; Liga Riojana champion 1967 and 1969 (es Liga Riojana). La Rioja club. Same for the 1970 and 1976 rows.
- RB3-ARG81R (1981, group 5, 13 rows): RSSSF prints "Américo Tesorieri (Catamarca)" (81CL), es Club Deportivo Américo Tesorieri (Catamarca) 1933; the es 1981 table links the La Rioja article, so medium: Catamarca club.
- Ruling: two clubs. Core `americo-tesorieri-catamarca` has the right town for the 1933 club, but the core/pack roles (Copa Argentina 1969 Group B) are the La Rioja club's. Recommendation for WS: new core club `americo-tesorieri-la-rioja`, move the Copa 1969 invite, club_setup ARG67-19 and the 1967 entrant to it; keep the Catamarca id for the 1933 club. Aliases in the JSON; this reverses the CLUBIDS K04 alias (it would merge two clubs).

## Unsure (21) and why
Bare ids with no town (9 de Julio, Andino, Rivadavia, La Plata, Ferrocarril-style rows of third-level lists), Belgrano/Defensores de Belgrano of San Nicolas, Argentino/Argentino Oeste of San Nicolas, C.A. Azul / Azul Athletic, Mercedes del Progreso, Cultural/Deportes Serrano, Racing Tandil / de Gardey, Tiro Federal, Union Ceres, Union / Union Deportiva of Roque Saenz Pena, General Belgrano. Next: es Wikipedia club articles for these towns.

## Side findings
- Resolved by 09CL and used here: bare Ferrocarril = Concordia, bare General San Martin = Formosa, Parana (bare) = Entre Rios.
- `puerto-nuevo-campana-ar-unresolved` is Puerto Nuevo, renamed Puerto Italiano in 1984 (81CD footnote), so it also belongs with `puerto-italiano-ar-unresolved`; B136 and B173 each rule on one edge.

## Fold (RB3-ARG-CLUBIDS2, 2026-12-09)
- `incoming/RB3-ARG-CLUBIDS2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/club_pair_rulings_RB3-ARG-CLUBIDS2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): rulings folded as proposed/club_pair_rulings_RB3-ARG-CLUBIDS2.json; no alias or canonical applied; the americo-tesorieri-la-rioja recommendation is a PM/core decision.
