# RB3-ARG-TREG2: Torneo Regional 1967-72, second reads and league links

Builds on RB3-ARG-TREG, REG67/B/C and RB3-ARG69R. No Wikidata. Pages read with the fetch tool (small-model summaries). validate_staging not run (brief).

## Files
- `torneo_regional_entrants_1967-72.csv`: 152 rows (year, club_id, club_name, zone, league, route_quote, league_title_link, source, confidence, note).
- `corrections.json`: the two open points, with evidence and the fix for TREG's CSV and JSON.

## Confidence
143 sourced, 8 unverified (Guillermo Brown 1968, the 1970 plazas fijas x4, three 1971 preliminary clubs), 1 differs. Second reads:
- 1967, 1968 (21 clubs each): three reads, RSSSF + Ascenso del Interior (AdI) + es Wikipedia "Torneo Regional 1967/1968".
- 1969 (23 clubs): AdI + es Wikipedia 1969 + RSSSF ties (staged by 69R). Sportivo Belgrano (San Francisco) is missing from the es Wikipedia list but is in the other two.
- 1970 (22 clubs): AdI + the RSSSF ties staged by 69R, 22 of 22 match. No es Wikipedia page for the 1970 Regional turned up in search.
- 1971 (23 regional clubs): AdI + es Wikipedia 1971 + RSSSF. es Wikipedia says "Petrolero Argentino" for Plaza Huincul. The three Chubut/Rio Negro preliminary clubs (Racing Trelew, San Martin Esquel, Sportsman) are AdI only: unverified.
- 1972 (25 regional clubs): AdI + the RSSSF ties; all 24 group clubs and Gimnasia y Esgrima (Mendoza) match. The four direct entries do not play Regional ties (RSSSF has none for them).
- Lifted from one read to two or more: 93 regional entrants of 1969-72 (23+22+23+25) plus 8 direct entries of 1971-72. 1970's four plazas fijas are one read (the Anexo): unverified.
- Differs: Godoy Cruz AT (1969, RSSSF third-stage Mendoza play-off v San Martin; absent from AdI and es Wikipedia).

## League link: what is printed and what is derived
Printed (quotes are in `route_quote`):
- 1967: es Wikipedia, "Veintiun (21) equipos ganadores de las plazas de sus ligas respectivas". No page names the league title of any club.
- 1968-69: only "El torneo consagro 4 ganadores" and a participants table with the league; no champion statement.
- 1970-72 direct places: Anexo "Plazas fijas": "generalmente los respectivos campeones de las ligas o ganadores de torneos desarrollados a tal efecto"; es Wikipedia 1971: "se otorgaron 4 plazas directas" with the league named (Belgrano, Liga Cordobesa; Gimnasia y Esgrima, Liga Mendocina; Kimberley, Liga Marplatense; San Martin, Liga Tucumana). 1972 table: San Lorenzo (MdP), San Martin (Mendoza), San Martin (Tucuman), Belgrano.
- No page prints "campeon de la Liga X" for any 1967-69 or Regional-group club. AdI and RSSSF print none.

Derived (`league_title_link`, comparing the club with the REG67/B/C champion tables, same year, else previous year): 90 of 152 rows match a champion (37 of the same year, 53 of the previous season), 38 clubs are not that league's champion, 24 have no champion staged (Formosa, Neuquen, Alto Valle, Santa Cruz, Buenos Aires interior, Entre Rios, Rio Negro lower leagues).
Patterns worth a human look:
- 1970 fixed places = the 1969 league champions (Kimberley, San Martin Tuc., Talleres, Gimnasia Mza), 1971 = 1970 champions (Belgrano, Kimberley, San Martin Tuc.), 1972 = 1971 champions (San Lorenzo, San Martin Tuc., Belgrano; San Martin Mendoza via a 1971 play-off v Andes Talleres, REG67B). Exceptions: 1971 Gimnasia y Esgrima (Mendoza) (Mendoza 1970 champion is Independiente Rivadavia) and 1970 San Martin Tuc. (1969 champion too).
- 1967 was explicitly league-place winners, but only 8 of 21 are that year's champions in the REG67 tables (the other 13 are not the champion in the REG67 tables; the pages do not say whether they were runners-up): the "plaza" is not always the title.
- Chubut sends one club by a provincial play-off (REG67C): Comferpet 1968, Huracan CR 1971, Independiente Trelew 1972.

## Open points (details in corrections.json)
1. 1968 zone A Sarmiento v San Martin (Tucuman): 0-3 (28 Jul, Catamarca) and 0-0 (4 Aug, Tucuman). RSSSF and es Wikipedia agree, AdI's 0-0 / 0-0 is wrong (its own readers correct it). San Martin wins 3-0 on aggregate, no tie-break. Sourced.
2. 1967 zone B Policial v Tesorieri: 3-3 and 0-0, coin toss. RSSSF and AdI print the toss for Policial, but both second-round tables have Tesorieri v Alianza (0-2, 0-3) and es Wikipedia says "Americo Tesorieri gano el lanzamiento de moneda". Tesorieri went through; the Policial sentence is a slip. `differs`.

## Ids and unsure pairs
Existing ids where staged. Americo Tesorieri: used the staged `americo-tesorieri-catamarca` in the CSV (TREG used `tesorieri-la-rioja`; RSSSF/Liga Riojana say La Rioja): same man-club, PM to pick. `pacifico-neuquen-ar-unresolved` (no staged Pacifico of Neuquen; the REG67C route CSV used `pacifico-neuquen`). `comunicaciones-paso-de-los-libres`, `deportivo-mandiyu`, `rosario-puerto-belgrano` as REG67C. New ids all `-ar-unresolved` as TREG/REG67C proposed. League ids for Formosa, Neuquen, Alto Valle, Santa Cruz, Buenos Aires interior, Entre Rios, Paso de los Libres and San Francisco are minted here and not staged (no champions).

## Not reached
AdI "reader comments" and es Wikipedia were small-model summaries. 1970 has no es Wikipedia Regional page found; 1972 es page not found (only the Nacional 1972 page and the Torneo Regional overview). AFA "Cronicas y Estadisticas" PDFs (historical-lineups.com) not read. Next: runners-up leagues (second plazas) from provincial league pages; the 1967 plaza rules of each league.

## Fold (RB3-ARG-TREG2, 2026-12-09)
- `incoming/RB3-ARG-TREG2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/torneo_regional_corrections_RB3-ARG-TREG2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): corrections.json applied by hand to results_torneo_regional_1967-72_RB3-ARG-TREG.csv: 1968 Sarmiento v San Martin (Tucuman) 0-3 / 0-0 lifted to sourced (two printed reads); 1967 Policial v Tesorieri stays differs with both readings in the note (no value chosen). The file itself stays as proposed/torneo_regional_corrections_RB3-ARG-TREG2.json; the TREG JSON flags were not edited.
