# R-322: South America 2023-25 remainder (league champions with tables, the 45 unsure pairs)

Validated: `python tools/data/staging.py validate --incoming R-322` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en Wikipedia: 2023, 2024, 2025 Campeonato Paulista; Campeonato Carioca; Uruguayan Primera División season 2024, 2025; Chilean Primera División; Categoría Primera A season (second window for the 2023-25 Finalización finals); Ecuadorian Serie A; Liga 1 (Peru); Bolivian Primera División 2023, 2024 (both windows), 2025 (`..._season`); Argentine Primera División 2025 (windows 2 and 3 hold the Apertura and Clausura zone tables). es Wikipedia: Torneo Apertura/Clausura 2023-25 (Paraguay), Primera División de Venezuela 2023-25, Universidad Central de Venezuela Fútbol Club. Wikidata SPARQL (query.wikidata.org, 5 URLs, 3 to 9 birth dates each, full statements `p:P54/ps:P54` with start and end, filtered by club name to the finals clubs).
Dead (404): es "Liga FUTVE 2024" and "Liga FUTVE 2025" (the es "Primera División de Venezuela 2024/2025" pages work), en "2025 Bolivian Primera División" (the `_season` title works). No bot check met. The fetch tool returns a model summary, not raw text; every table was typed into a script (`.scratch`, untracked) and recomputed in code.

## Counts
- `era/events.json` 35 champion events with tables (grep of `era/events.json` by date and country found no domestic champion event for these competitions before; the Argentine 2025 events existed and get notes instead): Paulista 3, Carioca 3, Uruguay 2 (2024, 2025), Chile 3, Colombia 6 (Apertura and Finalización 2023-25), Ecuador 3, Paraguay 6, Peru 3, Bolivia 3, Venezuela 3.
- `proposed/staging_corrections.json` 2 rows: the notes of `press-20250601-platense-champions-torneo-apertura-2025-argentina` and `press-20251213-estudiantes-lp-champions-torneo-clausura-2025-argentina` get the Zone A and Zone B tables (15 clubs each, both balance when summed over the two zones) and the AFA "Campeón de Liga" remark (Rosario Central, a title created and awarded retroactively).
- `clubs.json` 1 new champion with no id: `universidad-central-de-venezuela-fc` (es page; en + es histories). Every other champion already had an id (Peñarol = `curcc`, Palmeiras = `palestra-italia-sao-paulo`). Non-champion clubs named by the tables with no staged id were not added (about 70 names by a crude name match; many exist under other names, e.g. Corinthians, Palmeiras, Barcelona, Olimpia, Universitario; the real gaps are minor clubs such as Água Santa, Novorizontino, Maricá, Noroeste, Velo Clube, Palmaflor, Real Oruro, Vinotinto Ecuador, Manta, Imbabura, Cumbayá, Juan Pablo II College, Los Chankas).
- `proposed/dedupe.json` 7 rows: 4 certain, 3 probable.

## Flags (as printed, not corrected)
- Paulista: group tables balance only summed over the four groups (clubs play the other groups only); 2024 groups together and the 2024 overall table are one goal off (GF 211 v GA 210; 230 v 229) as read; the overall tables are in printed order (qualified clubs first), not points order.
- Uruguay: 2025 Clausura prints Cerro (24) below Defensor Sporting (23); Nacional -3 and Cerro -1 deductions recorded as adjustments; the title day of 2024 is not printed (year placeholder 31 December).
- Colombia: first-stage tables only (the knockout phase is not staged); the 2023 Apertura final opponent is not named in the text read; Finalización 2023 first leg score from the page's goal list (3-2), second leg 13 December 2023.
- Ecuador 2025: hexagonal and relegation-group tables are not summed (they carry first-stage points and results against clubs outside the group); El Nacional 9-point deduction recorded.
- Peru 2025: Binacional disqualified (Clausura row all zeros, aggregate 18 matches, listed last as printed).
- Bolivia: 2023 aggregate table includes the league cup (40 or 42 matches) and is not in points order; 2025 Aurora's 33-point deduction is not in the table; 2024 Apertura first stage was read in four groups (the Apertura final standing and its quarter-finals are not tabulated).
- Venezuela 2024: Clausura sums 213 v 214 as read; semi-final group tables of 2024 and 2025 are staged as printed (two clubs on 5 matches in the 2025 Clausura group A) and not summed.
- Paraguay: title days not printed for Apertura 2024, Clausura 2024 and Clausura 2025 (end-of-tournament dates as printed).
- The Argentine 2024 aggregate table, Copa de la Liga 2025 and the Uruguay Intermedio tables beyond the series were not reached.

## The 45 unsure pairs (task b)
The list holds 45 placeholders and 56 placeholder/dated-id pairs. Dated men born before 1960 or a "1865" id with no real birth (17 pairs: e.g. ignacio-rodriguez-1956, juninho-1958, lele-1918, newton-1917, paulinho-1932, pedro-rocha-1942, rubens-1928, william-1933, john-kennedy-1873, lima-1942 era mismatch) are other men or no evidence: no row. The 39 dated men born 1960 or later were queried by exact birth date (Wikidata, footballers, full P54 statements, filtered to the finals clubs). Rule: certain when his list holds the placeholder's finals club (or national side) with dates covering the squad season; probable when the club fits but no dates are printed; no row when the club or the season does not fit or no row came back.
- Certain (4): Alexánder Domínguez (LDU Quito from 2022-07-01), Marcelo (Fluminense 2023-02-01 to 2025-01-01), Julián Álvarez (Argentina national team from 2021), Saúl (Flamengo from 2025-07-01).
- Probable (3): Dávinson Sánchez (Colombia, no years), Everton Ribeiro (Flamengo, no years), Pedro 1997 (Flamengo, no years).
- No row (finals club absent from the dated man's list or season outside it): Agustín Rossi (Boca only, no Flamengo), Cristian Pellerano (Racing 2007 only), Cássio (Cruzeiro from 2025 only, squad is 2024), Diego González (Lanús, Racing), João Ricardo (the 1970 man has only a Colombia Olympic row), Dudu (Palmeiras, Cruzeiro, no Atlético Mineiro), Emiliano Martínez (Argentina side, placeholder is at Palmeiras), Gabriel Menino and Gabriel Verón (Palmeiras only), Juninho 1982 (Botafogo 2005-09, placeholder at Flamengo), Luis Advíncula (Rayo Vallecano only), Santiago Solari (Argentina national team 1999-2004, placeholder at Racing), Eduardo 1982/1983, Alisson, Bruno Fuchs, Ganso, Facundo Torres, Guilherme Arana, Kaio Jorge, Khellven, John Kennedy, Matheus Henrique, Matías Fernández, Otávio, Paulinho 1988/2000, Pedro 1987, Renato Ibarra, Walace, William 1995 (no row with a finals club), Carlos Miguel (no row). Wikidata is often incomplete for current club statements (Advíncula at Boca, Ganso at Fluminense), so a missing club is not proof of a different man.

## Next
1. The Argentine 2024 aggregate and Copa de la Liga 2025 tables; Uruguay Intermedio finals; Colombia knock-out phases.
2. Minor clubs named by the new tables with no id (list above), from their club pages.
3. Wikidata births for the 228 R-320 placeholders by club squad pages.

## Fold (R-322, 2026-12-03)
- `incoming/R-322/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 35 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
