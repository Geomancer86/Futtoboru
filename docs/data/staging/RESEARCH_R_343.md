# R-343: full 2025 South American squads

Model: Sonnet 5.5. Each squad is the squad section of the club's "2025 <club> season" page on en.wikipedia (api.php `action=query&prop=revisions` with `redirects=1`; titles found through the Wikipedia search API); a small model copied the name | nationality-code list from the wikitext, so everything is `unverified`. Pages longer than 100,000 characters were read only to character 100,000 (São Paulo, Palmeiras, Corinthians, Santos, Boca, River: the tail of the squad list may be missing).

## Counts (`incoming/R-343/`)
- `seasons/2025/squads.json`: 41 club rows (20 Brasileirão Série A clubs of 2025 + 21 Argentine Liga Profesional clubs), 1,359 printed names: 338 reused staged men (in-club squad rows since 2012 or a unique dated man of the same name and country, born 1982 or later), 1,019 new men. Only men not already in the club's row are listed.
- `people.json`: 1,019 new men: 2 with a Wikidata birth (Rocco Ríos Novo 2002-06-04, Julio Soler 2005-02-16; Gastón Gómez 1996-03-04 matched a staged man by name + birth and was reused; full `p:P54/ps:P54`, club in the man's list), 1,017 placeholders `<name>-<club>-1865`. Country = the nationality code printed on the squad page (for the three Wikidata men the code too, since two citizenships were returned for two of them). Mononyms kept as printed with an empty first name.
- `clubs.json`: 1 minimal club, `ceara-sporting-club` (no club record existed; no founding date read).
- `seasons/2026/squads.json`: `steaua-bucuresti` row with `joao-paulo-1998` (the only man the 2026 World Cup squads page prints at FCSB; Cape Verde shirt 8).
- Validator: `python tools/data/staging.py validate --incoming R-343` 0 errors; `squad_age_check.py` 0; own check of the incoming rows (reused dated men aged 16-41 in 2025) 0.

## Club ids used
Palmeiras `palestra-italia-sao-paulo`, Corinthians `sport-club-corinthians-paulista`, Red Bull Bragantino `clube-atletico-bragantino` (R-340 left the modern club unmapped; the staged record is its predecessor, so this row is a candidate for a split), Central Córdoba SdE `club-atletico-central-cordoba-santiago-del-estero`, Internacional `sport-club-internacional-porto-alegre`, Atlético Mineiro `atletico-mineiro`, São Paulo `sao-paulo-futebol-clube`.

## Gaps
- Partial pages (only a part of the squad printed in the tables): Mirassol 14, Bragantino 13, Defensa y Justicia 12, Banfield 11, Belgrano 5, Gimnasia LP 6, Vélez Sarsfield (9 men printed: not staged as a row). Mentioned in each row's notes where under 15.
- São Paulo's page lists youth squad men (about 40 with a single name); they are included as printed.
- Wikidata: 4 queries (Flamengo, Palmeiras, Racing, Lanús; 33 new men) returned 3 usable men; the rest have no club list holding the club or two birth dates (Lucas Evangelista), so 1,017 placeholders remain. A cheap next step is Wikipedia player-page births by club.
- Likely same-man pairs with an existing staged man under a different spelling: run `placeholder_born_dupes.py` after the fold.
- Not reached: Uruguay, Colombia, Chile, Paraguay; Argentine clubs Talleres, Godoy Cruz, Sarmiento, Atlético Tucumán, Instituto, Riestra, San Martín (SJ), Aldosivi, Vélez (no usable page found or not fetched); 2025 Série A club Vélez excluded. River (1 man, "Maximiliano Salas" appears in both Racing and River lists as printed: two different clubs, one man staged once per club by name only; check).

## Next
1. R-343B: Uruguay (Peñarol `curcc`, Nacional, Defensor, Liverpool...), Colombia, Chile, Paraguay squads via the same search + revisions route; the Argentine clubs listed above.
2. Wikipedia player-page births for the 1,017 placeholders, batches by club.
3. Second pass for the partial pages (es/pt Wikipedia squads).

## Fold (R-343, 2026-12-03)
- `incoming/R-343/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 1018 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/2025/squads.json`: 32 new, 0 identical, 9 differing, 9 squads unioned
- `seasons/2026/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `julio-soler-2005` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `clube-de-regatas-do-flamengo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `palestra-italia-sao-paulo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `botafogo-football-club` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `fluminense-football-club` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `sport-club-corinthians-paulista` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `vasco-da-gama` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `atletico-mineiro` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `racing-club-avellaneda` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `club-atletico-lanus` differs from the top-level record (top-level kept, sources/notes merged)
