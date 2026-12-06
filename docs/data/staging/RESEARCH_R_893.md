# R-893: Ecuador 1961-1965 and Paraguay 1961-1962 (continues R-891 and R-886)

Sources: es Wikipedia "Campeonato Ecuatoriano de Futbol 1961..1965" and "Campeonato de Futbol del Guayas 1961..1965"; RSSSF `tablesp/para61.html`, `para62.html`; RSSSF `tablese/ecua65.html` (national championship 1965 rows only). Pages read through the fetch tool's page summary; fecha/round lists were copied into scratch text and parsed by script (club names mapped to ids, unknown name = stop), every table compared with the rows by script. For each season whose table differed, the page was fetched a second time asking for the differing clubs' lines verbatim; no row was changed (the re-read matched the staged row every time); no row was changed to fit a table. No Wikidata. Points 2-1-0 throughout. Ecuador pages print no match dates except the finals noted below; Paraguay RSSSF dates are bracketed lists per round, not assigned to single matches (year not printed).

| Competition, season | Clubs | Table | Rows (+ playoff csv) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Guayaquil 1961 | 8 | first stage (14 each) | 56 (+6 cuadrangular) | 2/8 -> 2/8 | 6 |
| Guayaquil 1962 | 8 | first stage | 56 (+6) | 3/8 -> 3/8 | 5 |
| Guayaquil 1963 | 6 | first stage (10 each) | 30 (+10 pentagonal) | 4/6 -> 4/6 | 2 |
| Guayaquil 1964 | 6 | first stage | 30 (+6 cuadrangular, +2 final legs, dated) | 0/6 -> 0/6 | 6 |
| Guayaquil 1965 | 6 | single stage | 30 | 5/6 -> 5/6 | 1 |
| National 1961 | 8 | full | 32 | 7/8 -> 7/8 | 1 |
| National 1962 | 8 | full | 32 (+1 title playoff, 13 Jan 1963) | 8/8 | 0 |
| National 1963 | 11 | two groups | 25 (+12 final quadrangular) | 11/11 | 0 |
| National 1964 | 8 | full | 28 (+3 final triangular, dated 14/17/20 Jan 1965) | 8/8 | 0 |
| National 1965 | 8 | full | 28 + 4 awards (+1 extra match) | 4/8 -> 4/8 | 4 (the awards) |
| Paraguay 1961 | 11 | full | 110 (+8 playoffs) | 10/11 -> 10/11 | 1 |
| Paraguay 1962 | 11 | full | 110 | 11/11 | 0 |

## Notes
- **Guayaquil 1961-1965** (guayaquil-professional-championship, suffix `_ecuador`): champions Barcelona 1961, Emelec 1962, Barcelona 1963, Emelec 1964 (final v Barcelona), Barcelona 1965. Printed cumulative cuadrangular/pentagonal tables are not staged. 1961 LDU(G) footnote: the point of the 2-2 with Patria withdrawn (LDU did not arrive on time); the 2-2 is kept, the printed 9 points differ from the rows (exception). Fecha 11 1961 prints "Eveerest" (typo, read as Everest).
- **National** (ecuadorian-national-championship, suffix `_ecuador-national`): 1961 Emelec, 1962 Everest (playoff with Barcelona), 1963 Barcelona (groups of 5 and 6 then a quadrangular; group positions run on in one table, group in the note), 1964 Dep.Quito (Guayas clubs absent), 1965 Emelec. 1961-1964 results come from the es Wikipedia home/away grids (no dates). 1965: the es Wikipedia fecha tables are empty, so the 32 matches come from RSSSF; four Aucas matches (rounds 2, 3, 4, 7) were awarded as losses for an ineligible player: staged without goals (printed scores in the note); the es Wikipedia table counts them with goals unaltered, which is the whole exception.
- **Paraguay** (paraguayan-primera-division, suffix `_paraguay`): 1961 Cerro Porteno (championship playoff of three clubs, 6 matches, in the playoff csv, with the Presidente Hayes v Tembetary relegation playoff in two legs); 1962 Olimpia. Not staged on purpose: the 1961 Tembetary v Rubio Nu promotion/relegation playoff and the 1962 Sol de America v General Caballero playoff (clubs outside the season's participants), the Torneo Preparacion 1962 (not the league table), the Copa Asuncion qualifier. 1961 Nacional printed 18 points against 20 from its rows (exception; no deduction printed).
- Teams not staged / pages without a table: none skipped in Ecuador.

## Clubs
Existing ids used: barcelona-sc, emelec, patria-guayaquil, everest-guayaquil, 9-de-octubre-guayaquil, norteamerica-guayaquil, liga-deportiva-estudiantil-guayaquil, panama-sporting-guayaquil, aduana-guayaquil, espanol-guayaquil, deportivo-quito, ldu-quito, macara, espana-quito, aucas, america-de-quito, el-nacional-quito, cd-universidad-catolica-ecuador (printed "Univ. Catolica", Quito, 1965 debut; matched to the existing record by the printed name and association), presidente-hayes-asuncion, olimpia-asuncion, cerro-porteno, sportivo-luqueno, guarani-asuncion, libertad-asuncion, nacional-asuncion, river-plate-asuncion, sol-de-america-asuncion, atletico-tembetary-paraguay. New (clubs.json, 7): politecnico-ecuador, estibadores-navales-ecuador, river-plate-m-ecuador, america-de-manta-ecuador, america-de-ambato-ecuador, juventud-italiana-ecuador, san-lorenzo-paraguay.

## Left
- **Paraguay 1963, 1964, 1965** (RSSSF para63..para65 / es Wikipedia): not reached in the time limit.
- Seasons 1961-1962 gain countries ecuador (and paraguay for 1961-1962) with placeholder calendar bounds; every existing edition, country and calendar kept. Seasons 1963-1965 gain country ecuador.
- Gate note: no new competition ids in this batch (all three exist from R-886 and R-891).

## Fold (R-893, 2026-12-06)
- `incoming/R-893/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
