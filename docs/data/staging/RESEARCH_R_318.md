# R-318: South America 2023-25 (Libertadores, Club World Cup 2025, Sudamericana and Recopa finals, Copa América 2024)

Validated: `python tools/data/staging.py validate --incoming R-318` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2023 (groups, round of 16, quarter-finals in 100,000-character windows), 2024 (groups, round of 16 to semi-final), 2025 (preliminary rounds, groups A-H, round of 16, quarter-finals, first semi-final leg). en Wikipedia: 2023, 2024, 2025 Copa Libertadores (knockout tables), 2023, 2024, 2025 Copa Libertadores finals, 2025 FIFA Club World Cup (groups A-F), 2025 FIFA Club World Cup Group B and knockout stage, 2023-2025 Copa Sudamericana finals, Recopa Sudamericana 2023, 2024, 2025, 2024 Copa América (groups, results), 2024 Copa América knockout stage and final.
The fetch tool returns a model summary of each page, not raw text. Every group match list was typed into a script (`.scratch`, untracked) and the table recomputed in code: 24 of 24 Libertadores group tables (2023, 2024, 2025) and 4 of 4 Copa América 2024 group tables equal the printed ones (points = 3W+D, W+D+L = P, GF and GA).
Not tried (site avoided or time): Wikidata births, league champions, club pages.

## Counts (incoming/R-318)
- `era/events.json` 54 events: Libertadores 2023-25 (3 champion events with the preliminary rounds, all 8 groups with every match, date and city, every knockout tie as far as read, and 3 final events with both XIs, benches, officials, cards); 2025 Club World Cup (6 events, one per South American club: Palmeiras, Botafogo, Boca Juniors, Flamengo, River Plate, Fluminense, every group match and knockout match read, European opponents included as the brief allows for this tournament); Copa Sudamericana finals 2023 (LDU Quito, Maldonado), 2024 (Racing 3-1 Cruzeiro, Asunción), 2025 (Lanús, Asunción) with XIs; Recopa Sudamericana 2023, 2024, 2025 (both legs each, XIs); Copa América 2024: 24 group match events, 7 knockout match events, the final (with XIs, officials and the pre-match crowd disorder in neutral wording as printed), and one champion event with the four recomputed group tables.

## Flags (as printed, not corrected)
- Libertadores 2023 semi-final legs: dates, venues and scorers not printed in the text read (en page prints only legs and aggregates); the Internacional v River Plate penalty score is 9-8 in the es text and 8-9 (River first) in the en table, same result. 2024 Botafogo v Peñarol: first leg 5-0 (23 October) and second leg 1-3 as printed, second-leg details not read. 2025: second semi-final legs: Flamengo v Racing 1-0 and 0-0 (second leg venue and date not printed), Liga de Quito v Palmeiras 3-0 and 0-4 (details not printed). 2024 preliminary rounds: only the first stage and three second-stage ties read; the third stage not read. 2025 preliminary: the second stage printed "El Nacional v Barcelona" (both Ecuador) and "Monagas 0-4 / 1-3 Cerro Porteño" with ida and vuelta order as the text lists them; the "advanced" column was not printed.
- The summarising model made scorer attributions uncertain in a few knockout lines (2025 Racing v Peñarol scorers: four names for a 3-1 score, staged as printed; 2023 Deportivo Pereira v Independiente del Valle second leg, scorers not labelled by team).
- Club World Cup 2025: the semi-final Fluminense 0-2 Chelsea (8 July) and the final were not read for the match detail (the page states Chelsea beat Paris Saint-Germain 3-0); Group F attendance for Mamelodi Sundowns v Fluminense is printed as 14,312 (equal to another match's figure, as read). The en bracket showed some scores that contradicted the match sections (Chelsea v Benfica, PSG v Inter Miami); the match sections were used.
- Copa América 2024: all 32 matches and the final staged with printed scorers, venues, attendances and referees; the host/guest CONCACAF teams are in scope (country slugs exist in core).
- Sudamericana/Recopa lineup blocks with misplaced headings were assigned by the page reader from goals and managers (said in each note).

## Not done (time ceiling of the batch)
1. Wikidata births for the XIs of the finals (Libertadores 2023-25, Sudamericana 2023-25, Recopa 2023-25, Copa América 2024 final): no people records added; names stay in the event notes. Many Copa América 2024 final men (Messi, Martínez, Di María and others) are already staged from the 2022 World Cup (match by name + birth date).
2. League champions 2023-25 with tables (Argentina, Brasileiro, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela).
3. Clubs new to staging from club pages (no club records added; finalists Fluminense, Botafogo, Lanús, Racing, LDU Quito, Fortaleza, Cruzeiro, Independiente del Valle, Boca Juniors, Atlético Mineiro and champions need grep by name and aliases before any new id).
4. Copa Sudamericana and Recopa finals' preliminary rounds, Libertadores semi-final details.

## Next
1. R-318b: Wikidata births for the finals' XIs (grep staged people by name + birth date first) and the nationality pass (P27).
2. R-318c: league champions 2023-25 with tables checked in code (all ten countries, Paulista, Carioca, Brasileiro), clubs from club pages with en + es (+ pt) histories.
3. Gaps: Libertadores 2023-25 semi-final details, 2024 preliminary third stage, Club World Cup 2025 semi-final and final.

## Fold (R-318, 2026-12-03)
- `incoming/R-318/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
