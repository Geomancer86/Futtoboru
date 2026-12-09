# R-827: Chile 1899-1915 (Valparaíso FAC league, Santiago AFS league)

Sources: es Wikipedia (Challenge Cup 1899, Campeonato FAC 1900/1901, Football Association of Chile, Asociación de Football de Santiago and its 1903/04/05/10/11/13/14 season pages), RSSSF Liga de Valparaíso 1898-1935 (champions only). Free, one request at a time.

- 1899: results (22 of 30 fixtures) + printed table, exception conflict (8 awarded fixtures not listed with dates/sides; table disagrees with rows).
- 1900, 1902-1915 Valparaíso: champion only (1901: champion + final in `results_1901_chile_playoff.csv`).
- Santiago AFS (`santiago-football-association-league`): 1905 printed table (exception conflict, GF 46 / GA 48); 1903, 1904, 1907-1915 champion (1904/10/11/13/14 printed points in notes, no P/W/D/L); 1906 unfinished.
- 4 new clubs (thunder, coquimbo, deutscher-turnverein, tucapel, all Santiago). Many clubs named in notes have no record yet (Cordillera, Yungai, Scotland, Gimnástico, English, Arco Iris...); participants hold only clubs with records.
- Calendar: Chile entry added to every 1899-1915 season file; 1899 and 1903 printed, others placeholder.
- Gaps: awarded 1899 fixtures; all matches of Santiago 1904-1915 and Valparaíso 1900-1915; RSSSF Santiago 1903-1926 page not read (no URL found). Next: memoriachilena/The Chilian Times scans, RSSSF Santiago page.

## Fold (R-827, 2026-12-05)
- `incoming/R-827/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
