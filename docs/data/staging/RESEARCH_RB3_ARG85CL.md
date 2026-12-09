# RB3-ARG85CL: the 174 open `-ar-unresolved` club ids of RB3-ARG85R, 85B, 85CD, 88R and 88B

## Result
- The five batches use 242 distinct `-ar-unresolved` ids; 68 were already resolved by RB3-ARG73CL / 77CL / 81CL; **174 are resolved here** (`proposed/club_resolutions_RB3-ARG85CL.json`, shape of RB3-ARG81CL), plus one extra row for `puerto-nuevo-campana-ar-unresolved` (an 81CD id, the fold target of Puerto Italiano). 175 rows.
- **34 folds**: 28 to an existing id (27 `probable`, 1 same-id `unverified`: `concepcion-futbol-club-tucuman`) and 6 inside the batch (`puerto-italiano` to `puerto-nuevo-campana`, `universitario-tandil` to `grupo-universitario-tandil`, `talleres-de-perico-jujuy` to `talleres-perico`, `deportivo-argentino-pehuajo` to `argentino-pehuajo`, `argentino-del-sur-trelew` to `argentinos-del-sud-trelew`, `atletico-mercedes-mercedes` to `atletico-mercedes`). Existing targets include `arsenal-de-sarandi`, `douglas-haig-pergamino`, `club-atletico-patronato`, `godoy-cruz-antonio-tomba`, `sarmiento-catamarca`, `bancruz-rio-gallegos` (the 88B new ids that already had a staged record).
- **47 new records with an es Wikipedia club article** (`unverified`, one article each; founding date from the lead where printed: 38 of 47) and **94 stubs** (`placeholder`: printed name and town, no article found). `clubs.json` holds 141 records (47 + 94, the Puerto Nuevo record is one of the 47 articles and not a todo id).
- **Known pairs settled.** Lugano = `general-belgrano-tapiales`: filled from es Wikipedia "Club Atlético Lugano" (founded 18 Nov 1915, ground José María Moraños in Tapiales, Primera D champion 1987/88), kept `unverified` and listed as an unsure pair because the article does not print the name General Belgrano. `puerto-italiano` = `puerto-nuevo-campana` (new record "Club Atlético Puerto Nuevo", Campana, founded 12 Oct 1939; the 81CD footnote gives the 1984 rename). RB3-ARG88B's 9 new ids: `sarmiento-catamarca`, `bancruz` fold to staged records; `fernandez-oro`, `deportivo-galaxia-puerto-iguazu`, `petroquimica-comodoro-rivadavia`, `prospero-palazzo-comodoro-rivadavia` are stubs (the Petroquímica and Palazzo hits are a company and a barrio, rejected); `sp-gral-san-martin-formosa` folds to `sportivo-general-san-martin-formosa` (es Wikipedia "Club Sportivo General San Martín"); `gutierrez-sport-club-mendoza` is a new article record (General Gutiérrez, Maipú); `gaiman-fc-trelew` was already resolved by 81CL.
- Notable article finds: Muñiz (Club Social Cultural y Deportivo Muñiz, 9 Jul 1932), Villa San Carlos (Berisso, 25 Apr 1925), Deportivo Armenio (2 Nov 1962), Deportivo Laferrere (9 Jul 1956), Deportivo Merlo (8 Oct 1954), Argentino de Merlo (30 Aug 1906), Central Ballester (26 Oct 1974), Claypole (1 Oct 1923), Yupanqui, Berazategui, Cañuelas, Regional (Resistencia, 12 Oct 1933), Ferroviario (Corrientes).

## Sources
- es Wikipedia through the public MediaWiki API (plain GET, descriptive User-Agent, serial, one request every ~2.2 s, every 429 waited out by its Retry-After; nothing circumvented). About 175 searches plus ~290 batches of 20 title guesses (Club Atlético / Club / Club Deportivo / Club Sportivo / Club Social y Deportivo ... + name, + "(town)", + "de town") and one targeted batch of 60 titles; a missing title costs nothing. An article is taken only when its lead names the same town or league as the printed form.
- Printed forms and use counts: `club_names_1984-1988_argentina-interior.csv` of RB3-ARG85R and the CSVs of the five batches (uses = rows with the id; seasons = season labels of the files). Sources per id are the RSSSF/es Wikipedia URLs printed in its rows.
- Existing ids checked against top-level staging, core, the 1965 packs and the ARG67F/73CL/77CL/81CL records by id, name and, for articles, by the article URL already cited by a record (that check caught `all-boys-santa-rosa`, `germinal-rawson`, `jorge-newbery-aguilares`, `club-atletico-patronato`, `deportivo-tabacal-el-bermejo`...).
- Rejected as namesakes or non-clubs: `Club Libertad` (Asunción), `Club Atlético Mitre (Santiago del Estero)` for Mitre of Salta, `Club Atlético Unión (Santiago de Chile)` and its staged id `club-atletico-union-santiago`, `Club Atlético Peñarol` (Montevideo), `Club Atlético Independiente (La Rioja)` taken only for the La Rioja entry, `Club Deportivo UAI Urquiza` (not Ferrocarril Urquiza), the localities Tres Algarrobos, Mechita, María Grande, Fernández Oro, Villa Unión.

## Unsure pairs (file `proposed/unsure_pairs_RB3-ARG85CL.json`, 21)
Lugano/General Belgrano; Puerto Italiano/Puerto Nuevo; Almirante Brown (Tucumán) vs the Lules article; the bare Zonal Sureste Almirante Brown; Central Argentino vs La Banda; the two Pehuajó Argentinos; Argentino del Sur/Argentinos del Sud; the Mercedes clubs; Colegiales (San Luis); Universitario/Grupo Universitario (Tandil); the Chabás Huracán; Huahuel Niyeo (Bariloche vs Jacobacci); El Linqueño (Lincoln vs 81CL Junín); Atlético Ceres vs Unión Ceres; Germinal (Trelew/Rawson); Jorge Newbery (Tucumán/Aguilares); Concepción FC vs Atlético Concepción (answered: two clubs); El Porvenir (Gerli); Peñarol (MdP) basketball article; bare Douglas Haig; Tabacal.

## For the PM
- ARG81CL `independiente-el-bermejo` province fix (Salta, not Mendoza) is still pending from the 81CL note.
- The Muñiz article says the club was disaffiliated for a year in 2026 (outside the data horizon, not staged).

## Gaps
- 94 stubs: no es Wikipedia article found (search plus title guesses, not exhaustive). Next: provincial league pages (Liga Santiagueña, Liga Salteña, Liga Chaqueña, Liga Sanjuanina, Liga Mendocina, Liga Misionera, Liga Tandilense, Liga Pehuajense) and club history sites; the Primera B/C metropolitan clubs (Ferrocarril Urquiza, Villa Ballester area) may have articles under other titles.
- Grounds, places and colours are not staged (only founding dates printed in leads, in the notes).
- Stub `province` is the province of the printed town; ambiguous towns (Mercedes, Colón, San José, Dolores, Pilar, Laguna Blanca) have `province: null`.

## Fold (RB3-ARG85CL, 2026-12-09)
- `incoming/RB3-ARG85CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 141 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG85CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG85CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
