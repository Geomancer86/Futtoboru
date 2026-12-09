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

## Fold (R-06, 2026-12-01)
- `incoming/R-06/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `places.json`: 0 new, 0 identical, 84 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - places.json: `preston` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `blackburn` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `bolton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `birmingham` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `wolverhampton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `west-bromwich` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `derby` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `nottingham` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `long-eaton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `stoke-upon-trent` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `sheffield` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `crewe` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `grimsby` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `manchester` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `aston` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `london` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `kennington` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `brighton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `slough` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `godalming` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `chatham` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `blackpool` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `south-shore` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `northwich` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `witton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `heeley` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `hendon` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `lenton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `coventry` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `smethwick` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `bilston` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `staveley` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `newcastle-upon-tyne` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `oswestry` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `chirk` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `cefn-mawr` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `belfast` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `killyleagh` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `glasgow` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `govan` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `calton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `pollokshields` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `edinburgh` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `lochee` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `newport-on-tay` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `hurlford` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `mauchline` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `paisley` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `bridge-of-weir` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `renton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `jamestown` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `forfar` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `letham` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `coupar-angus` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `burton-upon-trent` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `lincoln` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `alexandria` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `cambuslang` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `parkhead` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `springburn` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `bridgeton` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `gorgie` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `leith` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `ballynafeigh` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `ligoniel` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `milford-armagh` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `flores-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `belgrano-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `barracas-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
