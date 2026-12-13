# RB3-ARG-REG67: regional leagues feeding the Nacional / Regional 1967-72

## Files
- `regional_champions_1967-72.csv`: 54 rows (9 leagues x 6 seasons; Liga Santiagueña carries the Torneo Anual winner). Runner-up only for the Liga Cordobesa.
- `regional_qualifiers_1967-72.csv`: 46 rows, every club that reached the Nacional (or the Promocional 1967-68) through the Regional or a league route.
- `qualification_rules.md`: quotes. `proposed/new_clubs.json`: 1 club (Sarmiento (La Banda)), not used as a champion row.
- No `regional_members_*` files: no page read prints the member list of a top division for these seasons.

## Sources (all read with the fetch tool; no Wikidata)
- es Wikipedia: Liga Cordobesa, Liga Tucumana (Federación Tucumana), Liga Mendocina, Liga Santafesina, Liga Santiagueña, Liga Salteña, Liga Sanjuanina,
  Liga del Sur, Liga Marplatense, Torneo Regional (Argentina), Campeonato de Primera División 1967.
- RSSSF argint67..argint72 (Torneo Regional; Ciullini, La Nación).
The fetch tool summarises pages with a small model: lists were read in truncated windows (100k characters), so each row is `unverified` (one read). No `sourced`
row: no second independent read. No `differs` found.

## Ids
Core/staging ids (develop gamedata, origin/research staging, RB3-ARG67F resolutions). The 1965 pack already has the league bodies and primeras
(`liga-cordobesa-de-futbol`, `federacion-tucumana-de-futbol`, `liga-mendocina-de-futbol`, `liga-del-sur`, `liga-santafesina-de-futbol`,
`liga-marplatense-de-futbol`, `liga-saltena-de-futbol`, `liga-sanjuanina-de-futbol`; competitions `*-primera`): `league_id` matches them.
Unsure: `kimberley` (ARG69R) vs `kimberley-mar-del-plata`; 1968 Cordoba champion "Club Sportivo Belgrano" taken as `sportivo-belgrano-san-francisco`;
Santa Fe "Unión II"/"Colón II" are reserve sides mapped to the senior club ids; `rosario-puerto-belgrano` vs `-punta-alta`;
`club-sportivo-desamparados` vs `sportivo-desamparados-san-juan`; `san-martin-mendoza` has two ids (`club-atletico-san-martin-mendoza` used).

## Gaps
- League names "by period name" are the 1965-pack names; the Wikipedia pages give the Tucumán chain Federación Tucumana - Liga Cultural - Liga Tucumana del Sud
  (1919-1977 infobox) and "Federación Cordobesa de Football" (amateur era) then Liga Cordobesa (profesional) with no dates. Not checked for 1967-72 for Santiago, Salta.
- Runners-up for 8 of 9 leagues; Chaco, Jujuy, Corrientes, Entre Ríos, Misiones, Rosario (Liga Rosarina), Catamarca, La Rioja, San Luis, Neuquén, Chubut,
  La Pampa, Río Negro leagues not fetched (their clubs appear in the Regional first stages only).
- Santiago del Estero: two tournaments a year, which counted as champion is not stated.
- Quota per league and the 1970 league-performance criterion are not printed.

## Next
1. Fetch the remaining provincial leagues (Chaco, Jujuy, Corrientes, Misiones, Entre Ríos, Rosario, Catamarca) and runner-up lists from club history pages / RSSSF.
2. Second read of the champion rows (es Wikipedia season pages "Campeonato Cordobés 1967" etc.) to lift rows to `sourced`.
3. Member lists of the top divisions (club histories, El Gráfico, La Gaceta for Tucumán).

## Fold (RB3-ARG-REG67, 2026-12-09)
- `incoming/RB3-ARG-REG67/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
