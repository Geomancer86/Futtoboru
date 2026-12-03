# R-370: full 2026 South American squads (Brasileirão Série A 2026, Argentine Liga Profesional 2026)

Model: Sonnet 5.5. Each squad is the squad table of the club's "2026 <club> season" page on en.wikipedia (`action=raw` wikitext through the fetch tool; titles found with the prefixsearch API; a small model copied the name | nationality | printed birth rows, so everything is `unverified`). Pages longer than 100,000 characters were read to character 100,000 only (Santos, Corinthians, Flamengo, Palmeiras, Boca: the squad table sits before that point in each case).

## Staged (`incoming/R-370/`)
- `seasons/2026/squads.json`: 17 club rows, lists only men not already in the club's 2026 row (existing rows: R-330 World Cup men, R-367 finalists). Flamengo (champion), Palmeiras, Cruzeiro, Bahia, Santos, Vasco da Gama, Atlético Mineiro, São Paulo, Corinthians, Vitória, Mirassol, Grêmio, Botafogo, Internacional, Remo; Boca Juniors, Lanús.
- `people.json`: 240 new men. Reuse rule: exact name (diacritics ignored) in the club's 2025 or 2026 row, and no printed-birth year clash; everything else new. Country = nationality code printed on the page. Where the page prints a full birth date (Flamengo, Santos, Mirassol, Grêmio, Remo, Boca, a few link titles) the man is dated (`<name>-<year>`), source = the season page, not checked against Wikidata; otherwise `<name>-<club>-1865` placeholder.
- Squad tables include what the page prints: youth, loaned-out and (Vasco, Remo) mid-season leavers; Vasco "players left" rows included as printed.
- Validator `python tools/data/staging.py validate --incoming R-370` and own age check of the incoming rows (16-41 in 2026) 0 implausible.

## Gaps
- No squad table on the en 2026 page (transfers only): Fluminense, Athletico Paranaense, Red Bull Bragantino, Coritiba, Chapecoense; Argentine Estudiantes (LP), San Lorenzo, Independiente Rivadavia, Rosario Central, Barracas Central. Not staged (no transfer lists as squads).
- No 2026 season page (only 2025): Argentine Vélez, Talleres, Independiente, Unión, Instituto, Defensa y Justicia, Platense, Central Córdoba SdE, Newell's, Riestra, River, Argentinos, Belgrano, Gimnasia LP, Huracán, Racing, Tigre, Sarmiento, Banfield, Atlético Tucumán, Aldosivi; Gimnasia Mendoza and Estudiantes (RC) not searched past the first query. es/pt Wikipedia have no 2026 club season pages except pt Flamengo.
- Uruguay (Peñarol, Nacional), Colombia (Atlético Nacional, Millonarios), Chile (Colo-Colo, Universidad), Paraguay (Olimpia, Cerro Porteño): prefixsearch finds 2025 pages at best, no 2026 page.
- Wikidata births not queried (≈230 men would need per-man queries); `born` comes only from the squad-table text where printed. Same-name pairs across clubs (e.g. Matheus Pereira Cruzeiro 1996 / Corinthians 1998) are separate men by link title.
- Flamengo's 2026 page Roster prints `Saúl Ñíguez`; staged as printed.

## Next
1. R-370B: the 2026 pages again after the Argentine Clausura (Dec) when clubs get squad tables; Wikidata births for the 1865 placeholders by club.
2. Fluminense, Athletico Paranaense, Bragantino, Coritiba, Chapecoense squads from ge.globo/club sites if fetchable.

## Fold (R-370, 2026-12-03)
- `incoming/R-370/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 240 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2026/squads.json`: 5 new, 0 identical, 12 differing, 12 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2026/squads.json: `clube-de-regatas-do-flamengo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `palestra-italia-sao-paulo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `santos-futebol-clube` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `vasco-da-gama` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `atletico-mineiro` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `sao-paulo-futebol-clube` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `sport-club-corinthians-paulista` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `gremio-porto-alegre` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `botafogo-football-club` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `sport-club-internacional-porto-alegre` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `boca-juniors` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `club-atletico-lanus` differs from the top-level record (top-level kept, sources/notes merged)
