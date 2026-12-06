# R-915: Ecuador national championship 1973-1975, Colombia 1974-1975 (partial)

Sources: es Wikipedia season pages `Campeonato_Ecuatoriano_de_Fútbol_1973/1974/1975` and `Campeonato_colombiano_1974/1975`, read through the fetch tool's page summary (grids and fecha lists requested as tables); RSSSF `tablese/ecua73.html` as a second source for the 1973 first stage only. Goalscorers not staged. No Wikidata. Points 2-1-0.

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Ecuador 1973 | 12 | sum of printed first-stage + Octagonal/Cuadrangular tables (printed Tabla general = 8 clubs, equal) | 212 grid matches (+5) | first stage 7/12, Octagonal 5/8, Cuadrangular 2/4 -> same | 3 entries (10 club-stage rows, 8 distinct clubs) |
| Ecuador 1974 | 10 | sum of the two printed stage tables | 112 (+4) | 8/8 and 8/8 -> same | 0 |
| Ecuador 1975 | 12 | sum of the three printed stage tables (Pentagonal Pts include bonus points) | 0 (+0) | not computable (grids printed empty) | 0 |
| Colombia 1974 | 14 | printed Reclasificacion (Apertura + Finalizacion) | 182 Apertura (+32: desempate 2, hexagonal 30) | Apertura 9/14 -> 11/14 (two matrix scores adopted); hexagonal 6/6 | 1 entry (3 clubs) |
| Colombia 1975 | 14 | printed Reclasificacion | 0 (+30 hexagonal) | hexagonal 6/6 | 0 |

## Notes
- Ecuador 1973: first stage is a 12x12 home/away grid (Local/Visita), second stage an Octagonal grid (8 clubs, 56) and a 4-club Cuadrangular del No Descenso grid (24; two blocks of four columns, read as home = row). The page prints no dates or fechas. The first-stage grid was read twice from es Wikipedia; one cell differed between reads (LDU Portoviejo v Univ. Catolica 0-0 vs 3-0; the second read, 3-0, is staged). RSSSF prints a slightly different first-stage table for America (9-4-9, 30-24, 22) and Atletico Riobamba (3-8-11, 20-44, 14); the staged table is the es Wikipedia table. Semi-final (3 matches, 6/13/20 Jan 1974) and final (2 legs, 27 Jan and 3 Feb 1974) are in the playoff file; El Nacional champions. New clubs: `atletico-riobamba-ecuador`, `guayaquil-sport-ecuador` (not merged with the 1920s `guayaquil-sc-guayaquil`). Club ids otherwise existing (9 de Octubre = `9-de-octubre-guayaquil` as in earlier Ecuador files).
- Ecuador 1974: both stage grids equal their printed tables for all clubs. Semi-final and final dates are printed without a year in the extract, so dates are blank and the day/month is in the note. LDU Quito (`ldu-quito`) champions, El Nacional runners-up. LDU(P) second-stage GF 7 is as printed (matches its goal difference).
- Ecuador 1975: the page prints every Resultados block (three stages) as empty dashes, so only the tables are staged. New club `carmen-mora-ecuador`. Pentagonal final Pts (14/11/10/9/8) include bonus points; the staged points are the sum of printed Pts.
- Colombia 1974: Apertura dated fecha lists (26 x 7) staged. The Apertura table differed for Millonarios, America (and Medellin, Caldas, Pereira). The page's results matrix prints Caldas v Millonarios 1-2 and America v Caldas 2-1 where the fecha lists print 0-1 and 2-0; the matrix scores agree with the printed table for Millonarios and America and are staged (fecha-list score in each row's note). Medellin, Caldas and Pereira (printed GF 14 GA 21 does not fit its W/D/L) still differ: exception filed. The Finalizacion (two groups of 7; matrix only, no dated lists) is not staged. Table = printed Reclasificacion, so Colombia results do not cover the table (Apertura + hexagonal only). Apertura desempate Nacional v Cali (3-2, 2-1; 11 and 14 July, year not printed in the extract, dates blank) and the hexagonal (dated) are in the playoff file; Deportivo Cali champions.
- Colombia 1975: only the hexagonal (30 dated matches) is staged; Apertura (dated fecha lists, 13 + 13) and Finalizacion (Grupo A, Grupo B, Intergrupos fechas, dated) fecha lists exist on the page and are NOT staged (time limit). Independiente Santa Fe champions (16), Millonarios second (13).

## Not done
- Colombia 1974 Finalizacion matrix; Colombia 1975 Apertura and Finalizacion fecha lists (page prints them dated); Ecuador 1973/1974 promotion games and Serie B.
- Season files: `seasons/1973` (adds country ecuador + edition), `seasons/1974` and `seasons/1975` (add ecuador and colombia with countryCalendars and editions; all existing content kept). `clubs.json` (3 new clubs), `table_exceptions_R-915.json` (4 entries, kind conflict).

## Fold (R-915, 2026-12-06)
- `incoming/R-915/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
