# R-870: Rio de Janeiro and Sao Paulo 1946-1950 (continues R-867)

Sources: RSSSF Brasil `tablesr/rj1946..rj1950.htm` and `tablessz/sp1946..sp1950.htm`, one fetch per page through the page summariser (rows asked line by line; suspect clubs re-read verbatim). Cross-check of every season against Wikipedia: pt Wikipedia for Rio 1947, 1949, 1950 and Sao Paulo 1946-1950; the pt page for Rio 1946 and 1948 answers 404, so en Wikipedia (`1946_Campeonato_Carioca`, `1948_Campeonato_Carioca`) was used there. Fetch tool only, no Wikidata, no sub-agents. Players, scorers, referees, venues not entered. Competitions as R-867: `campeonato-carioca-lfrj` (`_rio-lfrj`) and `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`); the RSSSF pages print no organiser (pt/en Wikipedia name the Federacao Metropolitana for Rio and the Federacao Paulista for Sao Paulo, not used for the ids).

| season | league | clubs | rows | table check | cross-check | exceptions |
|---|---|---|---|---|---|---|
| 1946 | Rio | 10 | 102 (90 league, 1 award without goals, 12 tie-break tournament rows marked in the notes and not in the table) | equal except Sao Cristovao, Madureira | en Wikipedia: equal, except America GA 33 (RSSSF and rows 32) | 1 |
| 1947 | Rio | 11 | 110 | every club equal | pt Wikipedia table equal | none |
| 1948 | Rio | 11 | 110 (1 award, no goals; 1 suspended match completed 3 days later, one row) | equal except America, Sao Cristovao | en Wikipedia equal in points/goals; W/L of the two clubs differ | 1 |
| 1949 | Rio | 11 | 110 (1 row printed 11 Nov in the 11 Sep round) | every club equal | pt Wikipedia table equal | none |
| 1950 | Rio | 11 | 110 (8 dated Jan 1951 on RSSSF) | every club equal | pt Wikipedia table equal; it places only the last match (28 Jan 1951) in 1951 | none |
| 1946 | Sao Paulo | 11 | 110 | Santos, Comercial, Ypiranga, Jabaquara differ | pt Wikipedia table equal to RSSSF | 2 |
| 1947 | Sao Paulo | 11 | 110 | Sao Paulo, Nacional differ | pt Wikipedia table equal; it says a Sao Paulo x Nacional 1x1 was awarded to Sao Paulo | 1 |
| 1948 | Sao Paulo | 11 | 110 | Sao Paulo, Portuguesa, Juventus, Nacional differ | pt Wikipedia table equal; it lists Comercial 2-2 Sao Paulo on 9 May 1948 | 2 |
| 1949 | Sao Paulo | 12 | 132 | Santos, Nacional differ | pt Wikipedia table equal | 1 |
| 1950 | Sao Paulo | 12 | 132 (1 without a printed home score) | Sao Paulo, Guarani, Ypiranga, Portuguesa Santista, Jabaquara differ | pt Wikipedia table equal; the 17 Dec result not listed | 2 |

Notes
- New club mappings, none merged on name alone: `olaria-rio` (Rio 1947, record says back in the first division 1947), `xv-de-novembro-piracicaba` (Sao Paulo 1949, record: promoted 1949), `guarani-campinas` (Sao Paulo 1950, record: second-division champion 1949). "Jabaquara" = `hespanha-sao-paulo`, "Palmeiras" = `palestra-italia-sao-paulo` as in R-867. "Nacional" = `sao-paulo-railway-fc-sao-paulo`: the 1947 page footnote prints "Sao Paulo Railway renamed to Nacional"; 1948-50 pages print Nacional only, same id kept (pt Wikipedia links Nacional Atletico Clube without naming Sao Paulo Railway).
- Rio 1946: four clubs level on 26 points, the 12 tie-break tournament rows (15 Nov to 22 Dec) follow the league rows with notes starting "tie-break tournament"; Fluminense won. Rio 1946 3-way pt/en text names a Fluminense-Vasco playoff (June) of the Torneio Municipal only on en Wikipedia: not staged (not on RSSSF).
- Awards (no goals, printed score in the note): Rio 1946 Sao Cristovao-Madureira, Rio 1948 America-Sao Cristovao. In both the printed table counts the match with the printed score.
- Rio 1947 and 1949 title matches are the round rows, with a note. Rio 1948 title match 12 Dec Botafogo 3-1 Vasco listed twice on the page; one row staged.
- Sao Paulo 1948: the RSSSF rows have 19 rows for Sao Paulo and 21 for Juventus (pt Wikipedia has Comercial 2-2 Sao Paulo on 9 May); kept as printed.
- Sao Paulo 1950: Port. Santista ? x 1 Jabaquara 17 Dec has no goals staged.
- Seasons `seasons/1946..1950/season.json` carry Brazil only (countries, countryCalendars, the two editions); the PM merges with the Argentina/Uruguay lane's files. Calendar weekdays are computed, unverified.
- Not staged: top scorers, second-level tables, Rio-Sao Paulo tournaments.
- Remaining: nothing of the brief; 1951 onwards.

## Fold (R-870, 2026-12-05)
- `incoming/R-870/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
