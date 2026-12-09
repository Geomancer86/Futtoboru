# COPA-ARG-R: Copa Argentina 1969/1970 and the foreign-player quota

Sources: es Wikipedia Copa_Argentina_1969 and _1970 (each read twice), RSSSF argcup69 / argcup70. Reads are WebFetch summaries; the second request asked for exact rows.

## Part 1: Copa Argentina
- 1969: 12 invited interior clubs (es wiki, two reads identical): All Boys (SR, La Pampa), Altos Hornos Zapla (Jujuy), Américo Tesorieri (Catamarca label; flag La Rioja), Atlético Tucumán, Central Norte (Salta), Godoy Cruz (Mendoza), Guaraní Antonio Franco (Misiones), Lipton (Corrientes), Los Andes (SJ, San Juan), Sportivo Belgrano (SF, Córdoba), Sporting (PA, Buenos Aires), Sarmiento (Santiago del Estero; printed "LB" and "SdE"). Cities only where RSSSF names them; no league names printed by either source.
- 1970: 13 invited (verified, two reads): All Boys (SR), Atenas (ST, Santa Fe), Argentinos del Norte (Tucumán), Bartolomé Mitre (Misiones), Central Norte (Salta), Central Norte Argentino (Chaco), Colón Juniors (San Juan), Instituto (Córdoba), Juventud Unida (SL, San Luis), Mitre (SdE), Atlético Palmira (Mendoza), Quilmes (MdP), Rosario Puerto Belgrano (Buenos Aires). Primera 18 + Ferro (Primera B) + 13 = 32.
- Bracket 1969: all 5 rounds, 31 ties, es wiki rows verified by two reads (tie team2 names from the second read). Differs: RSSSF 1969 prints a regional preliminary + 8 groups format; the Huracán-Colón quarter (es wiki: Colón on penalties) is garbled in the RSSSF summary. Both kept.
- Bracket 1970: dieciseisavos (16 ties) verified by two es wiki reads; octavos to final from RSSSF raw-line read (es wiki's later bracket is a flattened diagram, not re-readable). Differs: Huracán v Rosario Central leg order; round dating (es wiki 1970 header vs RSSSF March 1971). Final 2-2 only, no champion.
- Pack ids: Primera clubs mapped (see JSON); no interior invitee exists in the 1965 pack; All Boys (SR) is not pack `all-boys`.

## Part 2: foreign-player quota
AFA "Cronicas y Estadisticas" PDFs 1961 (57 pp), 1965 (69), 1966 (84), 1972 (179) from historical-lineups.com, each fetched once, whole text searched locally (extranjer, reglament, transferen, naturaliz, nacionaliz, pases, forane, cupo, prohib). Answer: not printed in any of the four. Only prose: 1961 PDF p.2 says the fashion of bringing foreign players grew in 1961 (Boca 8 of 22, River 7), no limit stated. 1972 reglamento hits concern semifinal rules, relegation, neutral venues. 1962/1963 not read.

## Fold (COPA-ARG-R, 2026-12-09)
- `incoming/COPA-ARG-R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_quota_COPA-ARG-R.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/copa_argentina_1969_70_COPA-ARG-R.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
