# R-871: Bolivia, Ecuador, Venezuela 1941-1945 (continues R-858; the part R-868 did not reach)

Sources: RSSSF `tablesb/bol41.html`, `tablesb/bol42.html`, `tablesb/boldeptchamp.html` (bol43 and venhist-style pages return 404); es Wikipedia "Competiciones oficiales del futbol paceno", "Campeonato Amateur de Guayaquil" and its season pages 1941, 1942, 1943, 1945 (1944 is a red link), "Campeonato de Primera Division 1941..1943 (Venezuela)" (1944 and 1945 season pages return 404; the champions come from the prose of "Primera Division de Venezuela"). All pages read through the fetch tool's page summary (no raw text); the Guayaquil 1941 table and the 1943 rows and table were each re-read once because the table disagreed with the rows (same result both times, exceptions filed). Names staged without accents. Files follow R-858: `league_table_<Y>_<country>.csv`, `results_<Y>_<country>.csv`, `results_1941_bolivia_playoff.csv`, `seasons/1941..1945/season.json` (every existing edition, country and calendar kept; bolivia/venezuela/ecuador added to `countries` and `countryCalendars`, placeholder bounds copied from 1940), `table_exceptions_R-871.json`, `clubs.json` (7 new).

| Country, season | Clubs | Table | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|---|
| Bolivia (La Paz) 1941 | 8 (two series of 4) | both series, 8 rows | 1 playoff (1) | no goals printed | Serie A has no goals; San Jose and Atletico La Paz print only played and points; the other 12 series matches are not printed |
| Bolivia 1942 | 8 | full (7 each) | none | n/a | no matches; the page notes goal difference -7 (table GF 133, GA 140) |
| Bolivia 1943, 1944, 1945 | 2 named | champion/runner-up in notes, no CSV | none | none | RSSSF year pages and es Wikipedia pages not available |
| Venezuela 1941 | 6 | none | none | none | champion Litoral OSP, runner-up Dos Caminos; no table or match printed |
| Venezuela 1942 | 6 | none | none | none | champion Dos Caminos, runner-up Loyola |
| Venezuela 1943 | 2 named | none | none | none | champion Loyola, runner-up Litoral; participants not printed |
| Venezuela 1944, 1945 | 1 named | none | none | none | champions only (Dos Caminos, Deportivo Venezuela), prose of es Wikipedia; runner-up not printed |
| Ecuador (Guayaquil) 1941 | 6 | full | 15 (15) | 3/6 (exception: Panama, Guayaquil Sport, Norte America) | no dates (round only); infobox "Promoted: Barcelona" is not among the 6 |
| Ecuador 1942 | 7 | full | 21 (21) | 6/7 (exception: Norte America) | no dates; infobox 89 goals v 97 in the scores |
| Ecuador 1943 | 7 | full | 22 (22) | 3/7 (exception: Patria, Panama, Emelec, 9 de Octubre) | 21 undated + the dated subtitle playoff Panama 4-1 Patria (18 Jun 1944, in the results file, not in the table check) |
| Ecuador 1944 | 1 named | champion only (Patria), no CSV | none | none | 10 participants per the champions list; no season page |
| Ecuador 1945 | 12 | full | 66 (66) | 11/12 (exception: Espanol) | no dates |

Notes: "Guayaquil Sport" (1941-43 pages) is staged as the existing guayaquil-sc-guayaquil because the page family's champions list prints the same 1943 champion as "Guayaquil SC"; "LDU(G)" in the 1945 rows is ldu-guayaquil. Norte America, Panama, Barcelona, Espanol, Italia, 9 de Octubre, Patria reuse the Guayaquil ids from R-845/R-858 (same printed name, same league); Emelec is the existing club. 7 new clubs: estrella-guayaquil, california-guayaquil, huancavilca-guayaquil, atletico-ilimani-la-paz, san-carlos-la-paz, san-jose-la-paz (not the Oruro club), liceo-la-paz. No page printed the same club on both sides of a match. Cups, Serie B and lower categories, and scorers are not staged.

## Fold (R-871, 2026-12-06)
- `incoming/R-871/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
