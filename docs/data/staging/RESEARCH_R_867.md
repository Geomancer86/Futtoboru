# R-867: Rio de Janeiro and Sao Paulo 1941-1945 (continues R-855)

Sources: RSSSF Brasil `tablesr/rj1941..rj1945.htm` and `tablessz/sp1941..sp1945.htm`, one fetch per page through the page summariser (rows asked line by line; suspect clubs re-read verbatim). pt Wikipedia read for Rio 1941 (organiser, full table: equal to the rows) and Rio 1945 (table identical to RSSSF); not read for the other seasons. Fetch tool only, no Wikidata, no sub-agents. Players, scorers, referees, venues not entered. Competitions as R-855: `campeonato-carioca-lfrj` (`_rio-lfrj`) and `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`); the RSSSF pages print no organiser, so the LFRJ/LPF assumption of R-855 stands. pt Wikipedia names the Federacao Metropolitana de Futebol for Rio 1941 and 1945 (not used for the id).

| season | league | clubs | rows | table check | exceptions |
|---|---|---|---|---|---|
| 1941 | Rio | 10 | 120 (4 turnos; 3rd turno also the Taca Oscar Cox, in the notes) | RSSSF prints P and points only (equal); W D L GF GA from pt Wikipedia, equal | none |
| 1942 | Rio | 10 | 135 | every club equal | none (title match 11 Oct Fluminense 1-1 Flamengo staged as played, the table counts it; the page says Flamengo was later awarded the match 8-0, in the note) |
| 1943 | Rio | 10 | 90 | every club equal | none |
| 1944 | Rio | 10 | 90 | every club equal | none |
| 1945 | Rio | 10 | 90 (1 award, no goals) | equal except Sao Cristovao, Madureira | 1 (the award is counted as a draw in goals, as a win in points) |
| 1941 | Sao Paulo | 11 | 110 | equal except Hespanha, Comercial | 1 |
| 1942 | Sao Paulo | 11 | 110 (1 row without goals: Corinthians 3 x blank Palmeiras) | Palmeiras, Corinthians, Portuguesa, Port. Santista, Sao Paulo differ | 2 |
| 1943 | Sao Paulo | 11 | 110 | every club equal | none |
| 1944 | Sao Paulo | 11 | 110 | Santos, Juventus, Comercial differ | 1 |
| 1945 | Sao Paulo | 11 | 110 | six clubs differ | 1 |

Notes
- No new clubs: Canto do Rio = `canto-do-rio-niteroi` (entered the Carioca in 1941 per its record); "Espanha" and, from 1943, "Jabaquara" = `hespanha-sao-paulo` (the 1943 page states Hespanha was renamed Jabaquara; not the Santos club `jabaquara-atletico-clube-santos`); Palestra Italia = Palestra de Sao Paulo (27 Mar 1942) = Palmeiras (printed, the page says first match under that name 20 Sep 1942, renamed 19 Oct 1942) = `palestra-italia-sao-paulo`. Rows keep the one id; the rename is in the notes.
- Rio 1941: 10 clubs, the 6 best played a 3rd and 4th turno (28 games); `seasons/1941..1945/season.json` keep the R-864 Argentina/Uruguay editions and add Brazil's calendar (weekdays computed, unverified) and the two editions.
- Rio 1943: 13 Jun Fluminense 3-0 Vasco, Vasco did not play the 2nd half and the 1st-half result stood (in the note). Rio 1945: the 20 Nov extra matches (Guanabara-Campo Grande, Vasco-Selecao) not staged.
- Sao Paulo 1942: Corinthians 3 x Palmeiras (4 Oct) has no printed Palmeiras score; no goals staged, a 3-1 would fit the table but is not credited.
- Not staged: top scorers, second-level tables, the Rio-Sao Paulo Tournament.
- Remaining: pt Wikipedia cross-check of Rio 1942-44 and all Sao Paulo seasons; 1946 onwards.

## Fold (R-867, 2026-12-05)
- `incoming/R-867/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
