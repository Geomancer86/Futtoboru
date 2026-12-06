# R-891: Ecuador 1956-1960 (Guayaquil professional championship and the national championship; the part R-888 did not reach)

Sources: es Wikipedia "Campeonato de Futbol del Guayas 1956..1960" and "Campeonato Ecuatoriano de Futbol 1957..1960". Pages read through the fetch tool's page summary; fecha lists were copied into scratch text and parsed by script (club names mapped to ids, unknown name = stop), every table compared with the rows by script. For each season whose table differed, the page was fetched a second time asking for the lines verbatim (differing clubs' lines, or all lines); no row was changed (the re-read matched the staged row every time); no row was changed to fit a table. No Wikidata. Points 2-1-0 in every season. Guayas pages print no match dates; the national pages print fecha dates (1957, 1960).

| Competition, season | Clubs | Table | Rows (+ playoff csv) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Guayaquil 1956 | 7 | first stage (12 played each) | 42 (+6 cuadrangular) | 1/7 -> 1/7 | 6 |
| Guayaquil 1957 | 7 | first stage | 42 (+6) | 0/7 -> 0/7 | 7 |
| Guayaquil 1958 | 7 | first stage | 42 (+6) | 4/7 -> 4/7 | 3 |
| Guayaquil 1959 | 7 | first stage | 42 (+6) | 6/7 -> 6/7 | 1 |
| Guayaquil 1960 | 8 | first stage | 55 (+6) | 4/8 -> 4/8 | 4 |
| National 1957 | 4 | full | 8 | 4/4 | 0 |
| National 1958 | 4 qualifiers | none | none (edition cancelled, "Desierto") | - | - |
| National 1959 | 4 qualifiers | none | none (cancelled, second time) | - | - |
| National 1960 | 8 | full | 31 | 4/8 -> 4/8 | 4 |

## Guayaquil (guayaquil-professional-championship, files suffix `_ecuador`)
- **1956:** Emelec champions (first title), Barcelona runners-up, Norte America last and relegated. 14 fechas of 3 matches (each club plays 12). Table lists 6 of 7 clubs off the rows (Emelec 20-14 v 24-16, Barcelona 11-13 v 21-15, Patria, Valdez, 9 de Octubre, Norte America); the printed cuadrangular table is cumulative and not staged (its Patria goal difference +8 does not equal 28-15 either).
- **1957:** Emelec champions (second title), Barcelona runners-up, both to the first national championship; Espanol last, relegated. All 7 first-stage rows differ from the table (page itself sums GF 148 v GC 146 and prints Barcelona 21 points for 9 W 2 D).
- **1958:** Patria champions (first professional title), Emelec runners-up; LDU debuts. Fecha 2 prints Barcelona 0-10 9 de Octubre (re-read: printed 0-10), kept as printed; it accounts for Barcelona (ga 11 v 20) and 9 de Octubre (gf 5 v 14). The page says Barcelona relegated in the intro but no relegation rule in the format section; noted in the table row.
- **1959:** Patria champions (second title, level on 23 points with Everest), Everest runners-up, no relegation. Panama Sporting and LDU play. Only Emelec differs.
- **1960:** Everest champions (first professional title) over Emelec on the accumulated table (24 points each; no final was played), Barcelona third, Patria fourth, Aduana last and relegated. Fecha 1 prints "Autoridad Portiaria 0-1 Everest" (not one of the 8 clubs; Aduana is the only side missing from that fecha, but the page does not say it is Aduana). Not staged, no side credited; Everest and Aduana then show 13 rows. Fecha 11 prints "Eeverest" (typo, read as Everest).
- Cuadrangular matches are in `results_<year>_ecuador_playoff.csv` with the stage in the note; the printed cumulative cuadrangular tables are not staged.

## National championship (new competition ecuadorian-national-championship, files suffix `_ecuador-national`)
- es Wikipedia: "I Campeonato de Futbol de Primera Division de Ecuador 1957", linked to Serie A (Ecuador), run by the Federacion Deportiva Nacional del Ecuador; the page does not say "top level" in so many words. Four to eight clubs qualified through the Guayas (Copa de Guayaquil) and Pichincha (AFNA) championships.
- **1957** (10 Nov to 1 Dec): Emelec champions, Barcelona runners-up, Deportivo Quito, Aucas. Table equals the 8 rows.
- **1958, 1959:** cancelled, only qualifiers listed (1958: Patria, Emelec, LDU Quito, Espana; 1959: Aucas, Espana, Everest, Patria); edition records only.
- **1960** (16 Oct to 27 Nov): Barcelona champions (first title, Copa de Campeones 1961), Emelec runners-up. Fecha 5 prints Macara on two lines (Macara 1-2 Patria and Dep.Quito 1-2 Macara) and no Emelec match; the second is not staged (Macara then equals its table row), no side credited. 31 rows.

## Clubs
Existing ids: barcelona-sc, emelec, patria-guayaquil, valdez-sporting-club, everest-guayaquil, 9-de-octubre-guayaquil, norteamerica-guayaquil, espanol-guayaquil, panama-sporting-guayaquil, aucas, deportivo-quito, ldu-quito, macara. New (clubs.json): `liga-deportiva-estudiantil-guayaquil` ("LDU", not merged with the 1923 amateur `ldu-guayaquil`), `aduana-guayaquil`, `espana-quito`.

## Gate note
`tools/data/pack_ready.py` maps competitions to file suffixes (`guayaquil-professional-championship` to `_ecuador`); the new `ecuadorian-national-championship` (suffix `_ecuador-national`) needs the same mapping there (outside this lane's write scope).

## Left
Nothing for 1956-1960 Ecuador. Not staged by choice: the cumulative cuadrangular tables, the Fecha 1 1960 Autoridad Portiaria line, the Fecha 5 1960 Dep.Quito 1-2 Macara line (national). Seasons 1956-1960 gain country ecuador (calendar bounds from the printed dates where given, else placeholder); every existing edition, country and calendar kept.

## Fold (R-891, 2026-12-06)
- `incoming/R-891/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
