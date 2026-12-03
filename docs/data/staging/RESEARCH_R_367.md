# R-367: South America 2026 knockouts follow-up (after R-365)

Model: Sonnet 5.5. Pages read through the fetch tool (a small model summarised each page), so everything is `unverified`.

## Staged
- 13 press events (`era/events.json`), one per tie, both legs with date, kick-off, venue, scorers, referee, attendance where printed:
  Libertadores QF Fluminense v Platense, SF Estudiantes v Flamengo, SF Fluminense v Palmeiras; Sudamericana R16 Santa Fe v River Plate,
  Tigre v Montevideo City Torque, Santos v Macará, Bolívar v São Paulo; QFs (4) and SFs (2).
- Source: `en.wikipedia.org/wiki/2026_Copa_Libertadores_final_stages` (offset 100000 for QF/SF) and `2026_Copa_Sudamericana_final_stages`
  (offset 100000). Both pages print no half-time scores or VAR; the Sudamericana page prints no side for goals (staged as printed).
  The Libertadores QF/SF scorers' sides are not labelled by the page either (the events say so).
- `proposed/staging_corrections.json`: 3 event `notes` rows (R-365 Sudamericana R16: attendances 3,879 / 30,026 / 22,408 / 18,985,
  Matheus Martins 49' not 48', Olimpia v Vasco da Gama scorers now complete: Adson 70', Spinelli 84', referee Ostojich; pointers to the new events;
  R-365 Libertadores QF and Sudamericana final: pointers). Each row's `new` is the whole new notes text.
- 16 new men and `seasons/2026/squads.json` rows for the four finalists (XI + used or unused substitutes of both finals: Palmeiras 22,
  Estudiantes 23, Atlético Mineiro 23, Boca 23; managers not staged as squad men). 82 of 98 men are reused staged ids.
  New men: 3 Boca youngsters with the birth printed in the Boca 2026 season page's squad table (unverified); 13 placeholders
  (Wikidata full-statement query found no exact-name footballer holding the club; nationality as printed on the squad pages).

## Gaps and unsure pairs
- Erick Belé (Palmeiras sub, 45) not staged: no page read prints his nationality, and a man needs a country.
- Fred (Atlético Mineiro, 7): `fred-1983` and `fred-1993` both have the club in Wikidata; new `fred-atletico-mineiro-1865`, PM to decide.
- Victor Hugo (Atlético, 30): `victor-hugo-santos-futebol-clube-1865` (2004-05-11) maybe the same man; not reused.
- Fabricio Pérez (Estudiantes): Wikidata "Fabricio Pérez Escudero" b. 2005-12-07 Q130600471 holds the club; the label differs from the printed name; placeholder kept.
- Duplicates already in staging, both reused-one side: `murilo-palmeiras-1865` = `murilo-cerqueira-1997` (same birth 1997-03-27); `jhon-arias-1997` = `jhon-arias-1997-fluminense`;
  `dudu-1992` = `dudu-cruz-atletico-mineiro-1865`; `mauricio-2001` merged already. Suggest `staging.py dedupe` for the first three.
- Birth mismatches vs the Boca 2026 season page (staged value kept): Lautaro Blanco staged 1999-02-19, page 19 September 1999; Ayrton Costa 1999-07-12 vs 12 June 1999; Carlos Palacios 2000-07-20 vs 19 July 2000.
- Men reused whose staged club list is another club (Barboza, Marlon Freitas, Mancuso, Tomás Palacios, Monsalve, Correa, Lodi, Castaño, Montero, Lozano, Ascacíbar, Bareiro) were reused by exact name + plausible birth (era check), not re-verified; Wikidata gave only partial club lists in the three test queries.
- Palmeiras and Estudiantes: no 2026 season page with births; the Palmeiras season page (2026_SE_Palmeiras_season, squad as of 31 August 2026) and the Estudiantes article squad table print nationality only.
- Libertadores semi-final goal sides and Sudamericana goal sides stay unlabelled (not inferred beyond one-sided scores).
- Dead: en `2026_Copa_Libertadores_knockout_stage`, `2026_Boca_Juniors_season`, `2026_Sociedade_Esportiva_Palmeiras_season` (404); Wikidata CSV by club regex timed out.

## Next
1. Copa do Brasil 2026 final (6 December) and the semi-finals; Argentina Clausura / Peru Liga 1 after 12-13 December.
2. Final-stage XIs of the 2026 semi-finals and quarter-finals (match pages) if wanted.
3. `staging.py dedupe` for the three duplicate pairs above.

## Fold (R-367, 2026-12-03)
- `incoming/R-367/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 15 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2026/squads.json`: 1 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `fabricio-perez-estudiantes-la-plata-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `palestra-italia-sao-paulo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `atletico-mineiro` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `boca-juniors` differs from the top-level record (top-level kept, sources/notes merged)
