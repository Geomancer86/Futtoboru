# R-925: Colombia 1979, Ecuador 1979, Mexico 1979-80 (continues R-924)

Sources: es Wikipedia `Campeonato_colombiano_1979`; RSSSF `tablese/ecua79.html` (Ecuador round lists; es Wikipedia Ecuador 1979 not read); RSSSF `tablesm/mex80.html` (Primera Division 1979-80 only; Segunda and Tercera not read). Pages read through the fetch tool's summary (a small model): Ecuador in 9-round blocks, Mexico in 6-11-round blocks, every round checked by script. Goalscorers not staged. No Wikidata. Points 2-1-0. No new clubs (no clubs.json).

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1979 | 14 | the printed Reclasificacion (Apertura + Finalizacion, 47 matches) | 329 (+26: 2 Apertura tie-break, 12 semifinal Grupo A, 12 final) | Apertura matrix 14/14; Finalizacion matrix 14/14; semifinal Grupo A 4/4, final 4/4; semifinal Grupo B 2/4 -> 2/4 (not staged); Reclasificacion from staged rows 14/14 | 2 entries (2 clubs, award; 2 clubs, Grupo B) |
| Ecuador 1979 | 12 | sum of the three printed stage tables (Primera etapa, Segunda etapa, Liguilla final) | 210 | Primera etapa 10/10, Segunda etapa 10/10, Liguilla 6/6 (first read) | 1 entry (6 clubs, bonus) |
| Mexico 1979-80 | 20 | the four printed group tables as one table (order ours) | 380 (+28: 24 semifinal, 2 final, 2 relegation play-off) | 20/20 (first read); semifinal groups 4/4 and 4/4 | none |

## Colombia 1979
- The page prints 14 x 14 Apertura and Finalizacion matrices with no home/away label, and dated Local/Visitante fecha lists for every stage. Rows of the matrices are taken as home (convention as in 1972-78), now backed by the lists: the Apertura fecha list read agrees with the matrix for 170 of 182 ordered pairs (the other 12 and 4 repeated pairs are mis-reads of the list, the matrix reproduces all 14 printed rows). The Finalizacion list was not read (the matrix reproduces 14/14).
- Apertura: scores from the matrix (182 rows); each row note carries the fecha and printed day ("febrero 17", year not printed) only where the list read agrees with the matrix for that pair (166 rows), else "fecha and date not confirmed". Date column blank.
- Finalizacion: 147 rows from the matrix; seven cells print two scores (AME-BUC, CUC-CAL, MIL-SFE, NAL-DIM, ONC-PER, QUI-MAG, TOL-JUN): two rows each, in cell order, row club as home for both (the order and home side of the second meeting are not printed). No date printed.
- Junior v Bucaramanga (fecha 24, 14 June) awarded 1-0 (field result 1-3, footnote 1): row without goals; exception.
- Table = the printed Reclasificacion in the printed order; the staged rows reproduce all 14 rows (award counted as 1-0). Playoff: Desempate Apertura (two 0-0 draws America de Cali / Deportivo Cali, "28 de junio" and "1 de julio", year not printed: blank date; Cali declared winner on goals scored), Cuadrangulares semifinales Grupo A and the Cuadrangular final with the printed dates (year printed) and Local/Visitante. Grupo B not staged (2/4 clubs reproduce after one re-read; exception). America de Cali champions (8 points), Santa Fe runners-up (8), both to the Copa Libertadores 1980 (the Desarrollo text says 1979, the infobox and final section 1980).
- Ids: all existing (as 1978): junior-barranquilla, deportes-quindio, santa-fe, etc.

## Ecuador 1979
- RSSSF round lists (home first, no dates): Primera etapa 18 x 5 = 90, Segunda etapa 90, Liguilla final 10 x 3 = 30. Every stage table equals the sum of its matches for all clubs; Liguilla Pts include the bracketed bonus (3/1/1/2/2/3): exception.
- 12 clubs: 8 play both stages; El Nacional and Bonita Banana first stage only (printed "Relegated"), Aucas and Manta second stage only (promoted from Serie B). Aucas and Deportivo Quito relegated after the Segunda etapa. Emelec champions, Universidad Catolica Copa Libertadores. The page prints no play-off.
- Ids: existing (el-nacional-quito, bonita-banana-ecuador, manta-sport-club, aucas, america-de-quito, ldu-quito, deportivo-quito, deportivo-cuenca, cd-universidad-catolica-ecuador, cd-tecnico-universitario, barcelona-sc, emelec).

## Mexico 1979-80
- 38 rounds of 10 (380 rows), checked: every round has 20 distinct clubs. The printed day (no year) stands only on the first match of each date group: each row note carries the printed day or "listed under [day]"; date column blank. Round 12 Tampico v America suspended at 88 minutes, result stood (as printed). No award or walkover. The Round 27 footnote is about a goalscorer, not staged.
- Table: four printed group tables as one, ordered by points, goal difference, goals for (ours); group and group position in each note. Jalisco relegated (lost the play-off to Union de Curtidores 2-1, 1-3), no promoted club named in the Primera Division text read.
- Playoff file: semifinal round (two groups of four, 6 rounds, venues printed, both printed group tables reproduce), two-leg final (Cruz Azul champions: 0-1 and 3-3 at Estadio Universitario / Estadio Azteca v U.A.N.L.), relegation play-off.
- Ids as R-924: A. Espanol -> necaxa-mexico-city, U. de G. -> leones-negros-udeg, U.A.G. -> tecos-uag, U.A.N.L. -> tigres-uanl, Jalisco -> cd-jalisco-guadalajara, Neza -> deportivo-neza-mexico, Atlas -> atlas-guadalajara.

## Season files
`seasons/1979` (existing peru, uruguay, chile content kept; adds colombia, ecuador, their calendars and both editions), `seasons/1979-80` (new, minimal, mexico edition).

## Not done
Colombia Apertura dates beyond the confirmed fecha list; Colombia Cuadrangular semifinal Grupo B (reliability bar); Finalizacion fecha dates; Ecuador es Wikipedia cross-check and Serie B; Mexico Segunda and Tercera, goalscorers; Colombia promotion/relegation (not printed).

## Fold (R-925, 2026-12-06)
- `incoming/R-925/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1979-80/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
