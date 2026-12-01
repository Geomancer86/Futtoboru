# R-06: census populations, coordinates, countries for staged places

Staged places: 89 (not ~120). Output: `places.json` (84 updated records, same ids) and `proposed/staging_corrections.json`
(213 {kind,id,field,old,new,sources,notes} rows; the fold keeps top-level values, so the PM applies these).

## Sources
- Coordinates: Wikipedia infobox/header coordinates via the MediaWiki API (`prop=coordinates`), rounded to 4 decimals.
  Places already carrying lat/lon (Lomas de Zamora, Quilmes, Rosario, Lobos) left alone.
- 1891 populations: Vision of Britain through the indexed mirror test.visionofbritain.org.uk (`/unit/<id>/cube/TOT_POP`,
  GB Historical GIS data from the census reports). Boundary named per record in notes: Urban Sanitary District (England/Wales),
  Burgh (Scotland), Belfast Corporate Town, or parish where no burgh/USD unit exists (Staveley, Oswestry, Cambuslang, Coupar Angus).
- Larger English towns: 1911 Census General Report Table 9 (`EW1911GEN_M9`), 1891 column (borough or urban district as then tabulated).
- Buenos Aires 1895: Wikipedia historical-population table (cites INDEC), boundary not stated.
- Year choice: 1891 for every new figure (1881 values are in the notes where the page showed them). Existing staged populations
  (mostly rounded 1881 figures from the Wikipedia historical-population list) were not changed; the Table 9 1891 figures for them
  (e.g. Preston 107,573, Blackburn 121,318, Sheffield 339,170) could replace them if a single census year is wanted.
- `country` added where only an area was present (derived from the core area id: england, scotland, ireland, wales).
- No place lacked an `area` among the English/Welsh/Scottish/Irish places; Argentine places have country only (core has no Argentine areas).

## Gaps (no sourced figure, left without population)
Districts inside larger towns with no census unit: newton-heath, small-heath, kennington, south-shore, witton, halliwell, heeley,
hendon, lenton, calton, pollokshields, parkhead, springburn, bridgeton, gorgie, ballynafeigh, ligoniel, flores/belgrano/barracas
(Buenos Aires barrios). Villages whose parish/burgh unit was not located: chirk, cefn-mawr, killyleagh, milford-armagh, lochee,
newport-on-tay, hurlford, mauchline, bridge-of-weir, renton, jamestown, letham, alexandria. Argentina 1895 for Rosario,
Lomas, Quilmes, Lobos: not found on a citable page (Rosario keeps its 1887 figure).
No coordinates: aston (no Wikipedia coordinates), halliwell, ballynafeigh (redirects to an electoral area).
Plain Wikipedia town pages almost never have 1881/1891 figures; Vision of Britain www host refused connections, the test mirror worked.

## Next ideas
1. Population for the village/parish gaps via Vision of Britain parish units (Ruabon for Cefn Mawr, Chirk, Bonhill for Alexandria/Jamestown, Cardross for Renton, Forgan for Newport-on-Tay).
2. 1881 figures for the same places (the cube pages list both years for burghs/parishes) to give a two-census growth rate.
3. 1895 Argentine census by city/partido from the published Segundo Censo (Tomo II).
