# R-900: Colombia 1966, Ecuador 1966, Bolivia (La Paz) and Venezuela 1966-1970 (continues R-892 and R-893)

Sources: es Wikipedia "Campeonato colombiano 1966", "Campeonato Ecuatoriano de Futbol 1966", "Competiciones oficiales del futbol paceno" (table "Campeonato Profesional Paceno (1950-1976)"), "Anexo: Historial de la Primera Division de Venezuela" ("Era profesional"). Pages read through the fetch tool's page summary in blocks of fechas; fecha text was copied into scratch files and parsed by script (club names mapped to ids, unknown name = stop); every table compared with the rows by script. No Wikidata. Points 2-1-0.

| Country, season | Clubs | Table | Rows | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1966 | 14 | full | 350 of 364 (2 awards, no goals) | 0/14 -> 0/14 | 14 |
| Ecuador national 1966 | 16 | octagonal final | 56 (+48 zonal rows in the playoff csv) | 8/8 | 0 |
| Bolivia (La Paz) 1966-1970 | 2 named each | none | none | - | champion and runner-up in notes, no CSV |
| Venezuela 1966-1970 | 2 named each (third place and club count in notes) | none | none | - | champion and runner-up in notes, no CSV |

## Colombia 1966
- Santa Fe (4th title) champions, Independiente Medellin runners-up; Junior back (14 clubs). The page prints only 350 of 364 matches in the fecha lists (fecha 11: 4 of 7, fecha 15: 4, fecha 22: 2, fecha 46: 4); the score grid has no round labels, so the 14 matches are not staged. The re-read of the club lines found no different score; every club's shortfall in matches played equals its unprinted fecha matches. Exception for all 14 clubs; no row changed to fit the table.
- Two awards (no goals, printed 1-0 in the note): fecha 16 Santa Fe v Bucaramanga (abandoned at minute 51 when Bucaramanga's players stood in their goal; awarded to Santa Fe) and fecha 18 Medellin v Quindio (originally 2-2; awarded to Medellin after a protest over Camilo Rendon).
- Existing ids only (`junior-barranquilla` for Junior).

## Ecuador 1966
- National championship (ecuadorian-national-championship, suffix `_ecuador-national`): 16 clubs, four zonal groups, octagonal final of eight (double round-robin, results grid; fixture lists empty, no dates). Barcelona champions (3rd title), Emelec runners-up. Octagonal table equals rows for all 8 clubs. Zonal group results (48) are in `results_1966_ecuador-national_playoff.csv`; no zonal table printed (not staged).
- Existing ids: america-de-ambato-ecuador, america-de-manta-ecuador, river-plate-m-ecuador, politecnico-ecuador, macara, america-de-quito, norteamerica-guayaquil, espanol-guayaquil.

## Bolivia and Venezuela (champion and runner-up only, notes)
- Bolivia (La Paz): 1966 Bolivar/31 de Octubre, 1967 Bolivar/Always Ready, 1968 Always Ready/Bolivar, 1969 Bolivar/Municipal, 1970 The Strongest/Chaco Petrolero. New club `31-de-octubre-la-paz`. The page was read to character 100000 of 132508; no Copa Simon Bolivar table seen, so no new competition record.
- Venezuela: 1966 Deportivo Italia/Deportivo Portugues (third Deportivo Galicia, 9 clubs); 1967 Deportivo Portugues/Deportivo Galicia (Lara F.C., 9); 1968 U.D. Canarias/Deportivo Italia (Deportivo Portugues, 10); 1969 Deportivo Galicia/Valencia F.C. (Deportivo Italia, 9); 1970 Deportivo Galicia/Deportivo Italia (Valencia F.C., 8). New club `valencia-fc-venezuela`; existing `union-deportiva-canarias`, `deportivo-portugues-venezuela`.
- Seasons 1966-1970 gain countries bolivia and venezuela (calendars copied from 1965 as placeholders); seasons 1966 also colombia and ecuador; every existing edition, country and calendar kept.

## Left
- Colombia 1967 (table read: Deportivo Cali champions 73 pts, Millonarios runners-up; fechas not staged), 1968, 1969, 1970 (Apertura/Finalizacion).
- Ecuador national 1967-1970; Guayaquil league 1966 onward (if still a separate top competition).
- Bolivia national Copa Simon Bolivar: not checked past character 100000 of the La Paz page.

## Fold (R-900, 2026-12-06)
- `incoming/R-900/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
