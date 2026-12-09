# R-921: Colombia 1976 + 1977, Ecuador national 1977

Sources: es Wikipedia `Campeonato_colombiano_1976`, `Campeonato_colombiano_1977`, `Campeonato_Ecuatoriano_de_Fútbol_1977`; RSSSF `tablese/ecua77.html` (second source and the only source of Ecuador 1977 stage matches). Read through the fetch tool's page summary. Goalscorers not staged. No Wikidata. Points 2-1-0.

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1976 | 14 | printed Reclasificacion (equals the sum of the matrices for all 14 clubs) | 182 Apertura + 147 Finalizacion = 329 (+2 tiebreak, +30 hexagonal) | Apertura 14/14; Finalizacion 13/14 (Tolima re-read, identical); hexagonal 6/6 | 2 entries (Tolima; Quindio) |
| Colombia 1977 | 14 | sum of the printed Apertura table and the two printed Finalizacion group tables (no Reclasificacion printed) | 182 Apertura only | Apertura 12/14 (Bucaramanga, Once Caldas re-read, identical); Finalizacion 7/14 -> not staged; hexagonal 3/6 -> not staged | 3 entries (2 clubs; 14 clubs; 6 clubs) |
| Ecuador 1977 | 12 | sum of the three printed stage tables | 210 | Primera etapa 10/10, Segunda etapa 10/10, Hexagonal 6/6 | 1 entry (6 clubs, bonus points) |

## Notes
- Colombia 1976: the page prints 14 x 14 Apertura and combined Finalizacion matrices (axes labelled, home = row), no dates, no fecha lists. Cells with two scores (Finalizacion) are two rows. The Apertura row of Quindio is printed PJ 24 / P 8 (misprint; matrix gives 26, 4-12-10). The printed Grupo B row of Tolima is 4-7-10 (15 pts) against the matrix 2-7-12; the printed Reclasificacion equals the matrices for all 14 clubs, so the staged table agrees with the rows. The Apertura tiebreak (18 and 20 July, both 4-1 to the home side, Junior won by televised draw) has no year on its lines: dates blank, text in the note. Hexagonal: matrix (home = row, as the page labels it) reproduces the printed table; dates not printed. The Hexagonal final table is not part of the Reclasificacion. Nacional champions (14 points), Deportivo Cali second.
- Colombia 1977: Apertura matrix staged (12 of 14 rows reproduce; Bucaramanga GA 30 vs printed 34, Once Caldas GF 32 vs printed 36; no score changed). The Finalizacion matrix reproduces 7 of 14 group rows (two reads identical) and the hexagonal fecha list (dated 13 Nov to 18 Dec 1977) reproduces 3 of 6 rows (re-read identical): per the reliability bar neither is staged, table only. The page prints no Reclasificacion, so the table is the sum of the printed Apertura and Finalizacion group tables (47 matches each club). Junior champions (15 points), Cali runners-up. No relegation printed.
- Ecuador 1977: es Wikipedia prints all fecha blocks empty; matches come from RSSSF round lists (home team first, no dates). Every stage table equals the sum of its matches for all clubs and equals the es Wikipedia tables (the RSSSF hexagonal table prints El Nacional GA 0, a typo for 4). 12 clubs: 8 play two stages, Aucas and America de Quito first stage only, Manta Sport and LDU Cuenca (promoted from Serie B) second stage only. Hexagonal PT includes bonus points (3/2/1). Relegation: Aucas and America de Quito after the first stage, Carmen Mora and LDU Cuenca after the second (both sources agree).
- New club: `liga-deportiva-universitaria-de-cuenca` (printed "LDU (Cuenca)" / "LDU de Cuenca"). Manta mapped to existing `manta-sport-club` (es page prints "Manta Sport", RSSSF "Manta"); LDU Portoviejo to the existing record.
- Season files: `seasons/1976` (adds country colombia, its calendar and the colombian-primera-division-1976 edition; peru/uruguay/chile/brazil/ecuador content kept), `seasons/1977` (adds colombia and ecuador, their calendars and both editions; chile/peru/uruguay kept).

## Not done
- Colombia 1977 Finalizacion and hexagonal matches (reliability bar); dates for the 1976 matrices; Colombia 1976 and 1977 promotion/relegation; Ecuador 1977 Serie B.

## Fold (R-921, 2026-12-06)
- `incoming/R-921/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
