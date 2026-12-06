# R-868: Chile 1941-1945, Peru 1941-1945, Paraguay 1941-1945, Mexico 1940-41..1944-45

Sources: RSSSF `tablesc/chile41..45.html`, `tablesm/mex41..45.html`, `tablesp/parahist.html`; es Wikipedia "Campeonato Peruano de Futbol de 1941..1945". All read through the fetch tool's page summary (no raw text); the Chile 1943 round 17 and Chile 1944 round 13 were re-read once (the page prints a club twice), the Mexico 1940-41 round 15 and Peru 1941 round list once. Names staged without accents. Mexico editions are in the English-style season files `seasons/<YYYY-YY>/season.json` (minimal records created, `mexico` in `countries`); calendar-year files 1941..1945 get chile/peru/paraguay in `countries` and `countryCalendars` (bounds from printed dates where printed, else placeholder); every existing edition kept.

| Country, season | Clubs | Table | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|---|
| Chile 1941 | 10 | full | 88 (88) | 10/10 | 2 round-18 matches never played (no result awarded); no dates |
| Chile 1942 | 10 | full | 90 (89) | 8/10 (exception: Colo Colo, Santiago National) | 1 award (Santiago National v Colo Colo, 0-1, originally 2-1) without goals |
| Chile 1943 | 10 | full | 89 (89) | 8/10 (exception: Audax Italiano, Badminton) | round 17 prints Santiago Morning twice, Badminton not at all: 1 row not staged |
| Chile 1944 | 12 | full | 131 (130) | 9/12 (exception: Universidad Catolica, Santiago National, Everton) | 1 award (Everton v Santiago National) without goals; round 13 prints Santiago Morning twice: 1 row not staged |
| Chile 1945 | 12 | full | 132 (132) | 12/12 | none |
| Peru 1941 | 8 | full (3-2-1 points as printed) | 56 (56) | 2/8 (exception: 6 clubs, goals only) | page's list sums 164 goals against 166 in its table; round 11 and 13 dates are ranges (no date per row); liguilla (annulled) not staged |
| Peru 1942 | 10 | full | 45 (45) | 10/10 | no dates printed |
| Peru 1943 | 8 | full | 56 (56) | 8/8 | grid only, no rounds or dates |
| Peru 1944 | 8 | full (points as printed, fit 3-1-0) | 56 (56) | 8/8 | grid only, no dates |
| Peru 1945 | 8 | full | 56 (56) | 8/8 | grid only; promotion-round sections conflict (not staged) |
| Paraguay 1941 | 11 | points only | none | none | no W/D/L/goals, no champion label |
| Paraguay 1942 | 10 | full for 7 clubs, points for 3 | none | none | page flags its bottom four lines as absurd; alternatives in notes |
| Paraguay 1943 | 10 | points (Libertad W/D/L) | none | none | other columns not printed |
| Paraguay 1944 | 9 of 10 | points | none | none | tenth entry "Atletico" (7 points) unresolved, not staged; Guarani 2-point protest |
| Paraguay 1945 | 10 | full | none | none | no champion label |
| Mexico 1940-41 | 8 | official table | 56 (53) | 3/8 (exception: Asturias, Seleccion Jalisco, Atlante, America, Moctezuma) | 3 awards without goals; Asturias lost 4 points |
| Mexico 1941-42 | 8 | full | 57 (57) incl. title playoff | 8/8 | none |
| Mexico 1942-43 | 8 | full | 56 (56) | 8/8 | second-match dates of a round read through the summary |
| Mexico 1943-44 | 10 | full | 91 (91) incl. title playoff | 10/10 | none |
| Mexico 1944-45 | 13 | full | 156 (156) | 13/13 | Marte v Asturias (postponed) no printed result |

NOT DONE (time limit): Bolivia, Ecuador (Guayaquil), Venezuela 1941-1945 (nothing fetched or staged).

Notes: Peru points are 3-2-1 in 1941-42, 2-1-0 in 1943 and 1945 and fit 3-1-0 in 1944; kept as printed. New clubs: seleccion-jalisco-guadalajara, moctezuma-orizaba, ado-orizaba, santiago-barranco-lima. Existing ids reused for same-named Mexican clubs whose pages cite them (cd-guadalajara, atlas-guadalajara, cd-oro-guadalajara, puebla-fc, club-leon, cd-veracruz) and santiago-national (1942-44, not the merged santiago-national-juventus). Cups, Apertura tournaments, Campeon de Campeones, Peruvian liguillas and scorers not staged.

## Fold (R-868, 2026-12-05)
- `incoming/R-868/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940-41/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941-42/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942-43/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943-44/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944-45/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
