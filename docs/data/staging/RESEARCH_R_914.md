# R-914: Guayaquil 1966-1967 and Bolivia national championship 1966-1975 (fills gaps of R-893 / R-900)

Sources: es Wikipedia "Campeonato de Futbol del Guayas 1966/1967"; "Campeonato Boliviano de Futbol" (section "Primera Division COPA SIMON BOLIVAR (1960 - 1976)", read to character 100000 of 346090; the three-column champion/runner-up table covers 1960-1976); "Competiciones oficiales del futbol paceno" (read to 100000 of 132508); "Copa Simon Bolivar (Bolivia)". No Wikidata.

## Guayaquil professional championship (files `_ecuador`)
- 1966: 7 clubs, one stage, 14 fechas, 42 rows. Emelec champions (15 pts), Barcelona 14. Table equals rows for six clubs; Patria printed GF 11 GA 19 DG +2 (internally inconsistent), rows 9/11 (exception).
- 1967: 7 clubs (Ferroviarios new to the 1966 set, existing id `ferroviarios-guayaquil`), 14 fechas, 41 rows: Patria 3-1 9 de Octubre printed in fecha 2 and again fecha 9 (same home side), the repeat not staged. Barcelona champions (18), Emelec 17; the page calls it the last edition. Table differs from rows for Patria, 9 de Octubre (repeat), Espanol (printed 4-3-7 does not sum to 12) and Ferroviarios (GA 17 v 18): exceptions.
- 1968-1970: es Wikipedia page for 1968 is 404; the 1967 page describes itself as the last champion of the tournament, so nothing staged for 1968-1970. No dates printed (date blank).

## Bolivia
- National championship (Copa Simon Bolivar), new competition `bolivian-national-championship`, editions 1966-1975, champion/runner-up only (no tables, no results printed): 1966 Bolivar/31 de Octubre, 1967 Wilstermann/Always Ready, 1968 Bolivar/Litoral Cochabamba, 1969 Universitario La Paz/Bolivar, 1970 Chaco Petrolero/The Strongest, 1971 Oriente Petrolero/Chaco Petrolero, 1972 Wilstermann/Oriente Petrolero, 1973 Wilstermann/Municipal, 1974 The Strongest/Wilstermann, 1975 Guabira/Bolivar. New club `litoral-cochabamba` (not merged with `litoral-la-paz`). The 1966 runner-up equals the La Paz runner-up as printed; kept as printed.
- La Paz championship 1971-1975 added (champion/runner-up): 1971 The Strongest/Municipal, 1972 Litoral/Municipal, 1973 Municipal/31 de Octubre, 1974 The Strongest/Bolivar, 1975 31 de Octubre/Always Ready. 1966-1970 were already staged and the page agrees.
- Seasons 1971-1975 gain country bolivia and a calendar (copied from 1970, placeholder).

Files: 2 results CSVs, 2 league tables, competitions.json (1), clubs.json (1), seasons 1966-1975 (all existing content kept), table_exceptions_R-914.json (4 records).
Not done: Bolivian national tables/results (none printed on es Wikipedia; RSSSF bolcuphist not fetched, outside the page set); the last 246000 characters of the Campeonato Boliviano page.

## Fold (R-914, 2026-12-06)
- `incoming/R-914/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
