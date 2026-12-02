# R-238: South America league tables 1996-98 and Brazilian clubs of the Brasileiro tables

Validated: `python tools/data/staging.py validate --incoming R-238` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia season pages: Primera División de Chile 1996 and 1998; Campeonato colombiano 1997 and 1998; Campeonato Ecuatoriano de Fútbol 1996, 1997, 1998; Campeonato Paraguayo de Fútbol 1996, 1997, 1998; Campeonato Descentralizado 1996, 1997, 1998 (Peru); Primera División de Bolivia 1996, 1997, 1998; Primera División de Venezuela 1996-97 and 1997-98. en Wikipedia (rsssf-based): 1996, 1997, 1998 Uruguayan Primera División. pt Wikipedia: Campeonato Carioca de Futebol de 1996, 1997, 1998; Campeonato Paulista de Futebol de 1996, 1997, 1998; club pages Coritiba Foot Ball Club, Goiás Esporte Clube, Paraná Clube, Esporte Clube Juventude, Club Athletico Paranaense, Esporte Clube Vitória, América Futebol Clube (Minas Gerais), América Futebol Clube (Rio Grande do Norte), Paysandu Sport Club, União São João Esporte Clube. The fetch tool returns a model summary of each page, not raw text; every table was typed into a script (`.scratch`, untracked) that recomputes W+D+L = P, points, and sum GF = sum GA; flags are written in each note exactly as the check printed them and nothing is silently fixed. Ecuador and Paraguay tables use the penalty-shootout scoring the pages print (3 a win, 2 a shootout win, 1 a shootout loss).
Dead (404): es Primera División de Chile 1997 and a Campeonato Nacional (Chile) 1997 title; es Campeonato colombiano 1996 and Categoría Primera A de Colombia 1996; es Primera División de Venezuela 1995-96. Not read (bot-free but already a dead end for R-235): Peru 1995 Octogonal Final, Venezuela 1994-95.

## Counts (incoming/R-238)
- (1) 27 new champion events in `era/events.json` (none of these champion lines existed; no `staging_corrections` note rows were needed): Chile 1996, 1998; Colombia 1997, 1998; Ecuador 1996, 1997, 1998; Paraguay 1996, 1997, 1998; Peru 1996, 1997, 1998; Bolivia 1996, 1997, 1998; Venezuela 1996-97, 1997-98; Uruguay 1996, 1997, 1998; Carioca 1996, 1997, 1998; Paulista 1996, 1997, 1998. About 100 tables in all.
- (2) 10 clubs (coritiba-foot-ball-club, goias-esporte-clube, parana-clube, esporte-clube-juventude, club-athletico-paranaense, esporte-clube-vitoria, america-futebol-clube-minas-gerais, america-futebol-clube-rio-grande-do-norte, paysandu-sport-club, uniao-sao-joao-esporte-clube), 10 grounds, en + es + pt histories for each. Bahia, Sport Recife, Guarani, Portuguesa, Criciúma and the other Brasileiro clubs were already staged.

## Flags (as printed, not corrected)
Colombia 1997 Unión Magdalena (11-7-15 = 33 matches against 32), Reclasificación bonus decimals (America 99 v 97, Junior 65.25), Adecuación GF 127 v GC 124; Colombia 1998 Reclasificación GF 1090 v GC 1088; Chile 1998 Deportes Temuco 13 points (the page prints a 15-point deduction); Ecuador 1998 No Descenso printed Pts exclude the printed penalty points, Técnico Universitario 11 v 12 in Sextangular B; Paraguay 1997 and 1998 sum GF 16 v 15 and 185 v 184; Peru 1996-98 sums (638 v 636, 513 v 502, 364 v 343) and Cienciano 1998 29 and 54 (one point deducted, footnote); Bolivia 1996-98 group sums (several); Venezuela 1996-97 Clausura Mineros 24 v 25, Zulia 23 v 24, Chacao 21 v 23, 1997-98 Carabobo 45 results in 44 matches; Uruguay 1996 Cerro 20 points (footnote "5 points deducted?") and Sud América Clausura 0-0-11 with 0 goals for; Carioca 1998 sums (71 v 75, 188 v 209); Paulista 1996 and 1997 sums (734 v 768; 303 v 316, 287 v 274). Most of these are page or summary slips, not rules; none was changed.

## Conflicts and unsure
- Date of each champion event is the day the page prints for the deciding match (or the infobox end date); where only days without a year are printed (Colombia 1997, 1998), where a play-off has no dates (Uruguay 1996, 1997), or nothing (Paraguay 1996, Uruguay 1998) the date is a year-end placeholder with `dateCertainty: year`.
- Several pages are internally inconsistent about relegation (Bolivia 1996, Ecuador 1997 text v table, Paraguay 1997 and 1998, Colombia 1997 and 1998); the notes say so and name each candidate.
- Venezuela 1996-97: the page does not label which team each goal of the Clausura final belongs to; the notes keep the printed list.
- Peru 1998 final: the goal list is not attributed to sides; kept as printed.
- Athletico Paranaense and Paysandu pages: nothing for 1995-98 in the part read; Paysandu colours are not named in words; Paraná colours likewise.
- Coritiba founding: the page prints 12 October 1909, 30 January 1910 and 27 October 1909 without reconciling them; `founded` carries 1909 (infobox).
- Every club page was read only to the first 100,000 characters (the notes say so); ground coordinates were not read for any ground.

## Gaps (not reached)
- Chile 1997 and Colombia 1996 (pages not found under the titles tried), Venezuela and Peru 1995 (R-235's dead ends), the Chile 1996 and 1998 Liguilla Pre-Libertadores (bracket figures unlabelled), the Colombia 1997 Apertura/Finalización stage tables beyond the ones staged, Ecuador 1997's final hexagonal (beyond the 100,000 characters read) and Ecuador 1998's fourth and fifth stages, Bolivia's descent tables for 1996 and 1997 and its 1996 Apertura final phase (bracket without legs).
- Brazilian clubs of the Brasileiro tables still unstaged: none of the R-232 list; Atlético-PR is staged as club-athletico-paranaense and América de Natal as america-futebol-clube-rio-grande-do-norte.

## Next (ideas)
1. Chile 1997 and Colombia 1996 from another page title or the en pages; Libertadores qualifiers' play-off legs.
2. Wikidata births for the staged placeholders that R-235 left (Danrlei, Roger, Goiano...) now that the Brazilian clubs exist (club check by pt label).
3. League tables 1999 for the same ten leagues.

## Fold (R-238, 2026-12-02)
- `incoming/R-238/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 1 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - grounds.json: `estadio-independencia-belo-horizonte` differs from the top-level record (top-level kept, sources/notes merged)
