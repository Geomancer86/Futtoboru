# R-888: Colombia 1956-1960, Bolivia (La Paz) and Venezuela 1956-1960 (continues R-881/R-884); Ecuador not reached

Sources: es Wikipedia "Campeonato colombiano 1956..1960"; "Competiciones oficiales del futbol paceno" (table "Campeonato Profesional Paceno (1950-1976)"); "Anexo: Historial de la Primera Division de Venezuela". Pages read through the fetch tool's page summary; fecha lists were copied into scratch text and parsed by script (club names mapped to ids, unknown name = stop), every table compared with the rows by script. For each club that differed, that club's lines were re-read verbatim once; no row was changed (the re-read matched the staged row every time); no row was changed to fit a table. No Wikidata. Dates: as printed (Colombia prints every fecha date); points 2-1-0 in every season. No page printed the same club on both sides of a match or repeated a whole round.

| Country, season | Clubs | Table | Rows | Clean before / after re-read | Gaps |
|---|---|---|---|---|---|
| Colombia 1956 | 13 | full | 156 (incl. 8 dated adjustment matches for the late entry of Nacional) | 11/13 -> 11/13 | fechas 12, 13, 25, 26 print only 4 matches each |
| Colombia 1957 | 12 | first stage (22 fechas) | 132 + 81 in `_playoff.csv` | 12/12 -> 12/12 | Octogonal cancelled (8 printed matches only); hexagonal group tables not staged |
| Colombia 1958 | 10 | full | 180 | 8/10 -> 8/10 | none |
| Colombia 1959 | 12 | full | 262 (1 award, no goals) | 8/12 -> 8/12 | 2 matches never played, not staged |
| Colombia 1960 | 12 | full | 264 | 10/12 -> 10/12 | none |
| Bolivia (La Paz) 1956-1960 | 2 named each | none | none | - | champion and runner-up in notes, no CSV |
| Venezuela 1956-1960 | 2 named each | none | none | - | champion and runner-up in notes, no CSV |
| Ecuador (Guayaquil) 1956-1960 | - | - | - | - | not reached (time limit); still to do |

## Colombia
- **1956:** Deportes Quindio champions, Millonarios runners-up; Libertad de Barranquilla debuts (new club `libertad-barranquilla`); Deportivo Cali disaffiliated. Libertad (gf 44 vs 43) and Atletico Nacional (ga 57 vs 56) differ: exception.
- **1957:** table of the 22-fecha first stage equals the rows for all 12 clubs. After it: Octogonal (cancelled), Hexagonales A and B (10 fechas each), a tie-break (Tolima, Pereira, Medellin), a hexagonal final and the title final, all in `results_1957_colombia_playoff.csv` with the stage in the note; Independiente Medellin champions (8-3 on aggregate over Cucuta), Tolima runners-up (4-3 over Cucuta). The printed group tables are not staged; they do not agree with their own matches (Group A: Quindio, Pereira; Group B: five clubs differ), no exception filed because no table of them is staged. Fecha 11 Medellin 9-5 Santa Fe (the page intro says 9-2).
- **1958:** Santa Fe champions, Millonarios runners-up. Cucuta (gf 63 vs 62) and America (ga 99 vs 98) differ: exception. Atletico Manizales = existing `atletico-manizales`.
- **1959:** Millonarios champions, Medellin runners-up. Fecha 17 Quindio v Tolima awarded 1-0 W.O. (row no goals; the printed table counts it); fecha 40 Santa Fe v Nacional and fecha 44 Santa Fe v Pereira never played. Differences: Quindio, Tolima (the awarded match) and Santa Fe, Bucaramanga (fits one line, Bucaramanga 2-0 Santa Fe, counted as a Santa Fe win): exceptions.
- **1960:** Santa Fe champions, America de Cali runners-up. Quindio and Union Magdalena differ: exception.
- Existing ids only apart from `libertad-barranquilla`; Deportivo Cali = `deportivo-cali`; "Caldas" is only a department label in the page's club table (footnotes on Quindio and Risaralda), no Caldas club involved.

## Bolivia and Venezuela (champion and runner-up only, notes)
- Bolivia (La Paz): 1956 Bolivar/Municipal, 1957 Always Ready/Municipal, 1958 Municipal/The Strongest, 1959 Always Ready/Bolivar, 1960 Municipal/Bolivar. New club `municipal-la-paz`.
- Venezuela: 1956 Banco Obrero/La Salle, 1957 Universidad Central/La Salle (third Banco Obrero), 1958 Deportivo Portugues/Deportivo Espanol (third Estudiantes), 1959 Deportivo Espanol/Deportivo Portugues (third Danubio), 1960 Deportivo Portugues/Deportivo Espanol (third Deportivo Italia). New clubs `banco-obrero-caracas` (city not printed; the id does not source Caracas) and `deportivo-portugues-venezuela`. The Venezuela page was read only to character 100000 of 227855 (enough for the table).
- Seasons 1956-1960 gain countries colombia, bolivia, venezuela (Colombia calendars from the printed first and last fecha dates, others placeholder); every existing edition, country and calendar kept.

## Left
Ecuador (Guayaquil professional championship and any national Campeonato Ecuatoriano) 1956-1960: not started.

## Fold (R-888, 2026-12-06)
- `incoming/R-888/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
