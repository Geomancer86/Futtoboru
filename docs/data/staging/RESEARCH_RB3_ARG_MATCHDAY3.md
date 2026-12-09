# RB3-ARG-MATCHDAY3: match facts of every Argentine Primera match, 1981 to 1988-89

Same method, columns and rules as `incoming/RB3-ARG-MATCHDAY2` (1973-80, on origin/research); this batch continues it over the eight AFA yearbooks 1981, 1982, 1983, 1984, 1985-86, 1986-87, 1987-88, 1988-89.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas - 1a Division - <season>" PDFs, `https://www.historical-lineups.com/wp-content/uploads/2019/11/<season>.pdf` (plain GET; the file names come from the RB3-ARG81SQ..88SQ notes). `pdftotext -raw -enc UTF-8`; `#page=N` = PDF page index of the page where the match's first team line sits (a row note says when the text runs onto the next page). Scratch parser (not committed), same approach as MATCHDAY2: a match = the two team lines (`NAME n`, home first, with comma-in-parentheses names such as "HURACAN (San Rafael, Mendoza)" kept whole) before an `ARBITRO:` line; header state from `CAMPEONATO ...`, `N FECHA (date)`, `ZONA`, `INTERZONALES`, `RONDA DE GANADORES/PERDEDORES` + `N FASE`, `N RONDA`, `OCTAVOS/CUARTOS/SEMIFINALES/FINAL(ES)`, `DESEMPATE`, `LIGUILLA`, `TORNEO` lines; `(Se jugo el D de mes)` applies to the match that follows. Two additions to the MATCHDAY2 parser: team names with lowercase tokens ("GIMNASIA y ESG."), and a match whose team lines print no goals (1988-89 Newell's - Rosario Central, fecha 13: score left empty, noted).

## Files
- `match_facts_1981-89.csv`: 3,898 rows, one per match, `confidence: unverified` (one read). Columns exactly as MATCHDAY/MATCHDAY2 (`receiptsPesos` always empty: no RECAUDACION or "publico" is printed in any of the eight books; the crowd label is `ENTRADAS`, stored as `attendance`).
- `people.json`: 157 referee Persons `<name>-referee-<season>`, born the 1865 placeholder, `confidence: placeholder`.

`season` is the PDF's label. The 1985 Nacional (Feb-Jul 1985) is printed inside the 1985-86 book, so its rows carry season `1985-86`, tournament `nacional` (dates are 1985); referee persons of the Nacional and of the 1985-86 Primera are therefore one person per name. `tournament` = metropolitano | nacional | primera | liguilla | liguilla-pre-libertadores | liguilla-clasificacion | torneo-octogonal | torneo-clasificacion (slug of the header). The 1983 and 1984 Metropolitanos are headed "Campeonato de Primera Division" in the book: tournament `metropolitano` (as the staged results name them), with a note on those rows. `stage` = fecha, interzonal, octavos/cuartos/semifinal/final-ida|vuelta, ronda-1..N-ida|vuelta, ronda-de-ganadores|perdedores-Na-fase-ida|vuelta|partido-unico, final-partido-unico, final-ganadores-perdedores, final-desempate, desempate-descenso; `zona` = A-H for Nacional zone matches; the header text as printed is in `notes`.

## What is printed, by year
| Season | Matches | By tournament | ENTRADAS (crowd) | CANCHA (ground) | "Se jugo" date | No date | Suspended+resumed (1 row each) | Referee persons |
|---|---|---|---|---|---|---|---|---|
| 1981 | 516 | Metro 306, Nacional 210 | 513 | 133 | 37 | 0 | 1 | 22 |
| 1982 | 613 | Nacional 270, Metro 343 | 610 | 178 | 63 | 0 | 2 | 20 |
| 1983 | 540 | Nacional 198, Metro 342 | 510 | 189 | 43 | 0 | 1 | 20 |
| 1984 | 468 | Nacional 126, Metro 342 | 458 | 157 | 44 | 0 | 2 | 21 |
| 1985-86 | 524 | Nacional 160, Primera 342, Liguilla 22 | 495 | 132 | 32 | 0 | 0 | 20 |
| 1986-87 | 395 | Primera 381, Liguilla pre-Libertadores 14 | 380 | 90 | 47 | 20 | 2 | 18 |
| 1987-88 | 413 | Primera 380, Liguilla pre-Lib. 14, Liguilla clasificacion 19 | 406 | 105 | 38 | 0 | 1 | 18 |
| 1988-89 | 429 | Primera 380, Torneo octogonal 14, Torneo clasificacion 35 | 391 | 124 | 44 | 0 | 0 | 18 |
- Every match prints a referee (3,898 of 3,898). Receipts: 0 in every season. Crowd and ground counts are rows with a figure / a `CANCHA:` line.
- Ground: only the `CANCHA:` line is printed, and only when the match was not at the home club's own ground; empty otherwise (not inferred). Printed spellings kept ("Estadio Cordoba", "Atlanta", ...).
- Dates: the fecha/phase header date, replaced by the `(Se jugo el D de mes)` note when printed (`dateSource=played-on note`). Year-less dates take the year by the order of the tournament (first dated header anchors it; 1982 Metropolitano and the 1985-86 / 1986-87 / 1987-88 / 1988-89 seasons cross into the next year; notes pick the year nearest the header date). 20 matches of 1986-87 (fechas 27 and 28) print no date: `date` empty.
- Suspended matches: when a match was suspended and resumed the book prints two blocks. They are ONE row (9 rows: 1981 1, 1982 2, 1983 1, 1984 2, 1986-87 2, 1987-88 1): final score = the resumed block, ENTRADAS/ground/referee of the first block, both blocks' details in `notes`.
- 18 rows (of 3,898) have the same clubs in the staged RSSSF results but with another score or a date more than 4 days apart (or home and away reversed); the printed book value is kept and the row note says so. The 1985-86 Octogonal (15 matches in the staged results) is not printed in the 1985-86 book, so it is not here.

## Referees (identity rule)
Each printed name is a NEW Person per season (157 records, no matching across seasons or to players or earlier batches; no Wikidata). Spelling variants merged within a season: **0 merges**. Checked by listing every name per season: no two names of one season share a surname and given name (for example 1981 "Carlos Gonzalez" and 1985-86 on "Carlos Matias Gonzalez" are in different seasons, so they stay separate persons). Printed spelling is stored per row in `refereeAsPrinted`.

## Club ids
By printed name + season, voted against the staged results (same score within 4 days; a unique candidate counts fully, ambiguous ones are settled by a confident other side), then every row cross-checked against the staged results: 3,880 of 3,898 rows equal a staged row (same ids and score, date within 4 days); the other 18 are the differences above. 70 ids. Where the squad lanes (RB3-ARG81SQ..88SQ) resolved a club that the results file left `-ar-unresolved`, the squad id is used (20 ids: huracan-san-rafael, loma-negra-olavarria, union-san-vicente-cordoba, estudiantes-santiago-del-estero, mariano-moreno-junin, atletico-concepcion-tucuman, renato-cesarini-rosario, atletico-santa-rosa-la-pampa, ferro-carril-oeste-general-pico, union-general-pinedo, atletico-ledesma-libertador-general-san-martin, ramon-santamarina-tandil, circulo-deportivo-mar-del-plata, huracan-las-heras-mendoza, atletico-de-la-juventud-alianza-san-juan, argentino-firmat, concepcion-futbol-club-tucuman, alianza-cutral-co, deportivo-armenio, andino-la-rioja). Altos Hornos Zapla: the staged results use `altos-hornos-zapla-jujuy-ar-unresolved` in 1983-84 (squad id `altos-hornos-zapla-palpala`, used here) and `altos-hornos-zapla` in 1985 (kept as staged): two ids exist for one club in the staging, not judged here. Still `-ar-unresolved` (no squad id): `deportivo-roca-rio-negro` (16 rows). Ids taken from the results with no squad: `racing-cordoba-1965`, `club-atletico-tigre`, etc., as in MATCHDAY2.

## Spot check
40 rows drawn at random (python `random.seed(1981)`) and compared with the page text re-extracted separately (`pdftotext -raw -f N -l N`, pages N and N+1): both team lines with goals (`NAME n`), `ARBITRO: <name>`, `ENTRADAS: <n>`, the `CANCHA:` line and the date string of the applied header or note (searched in the 6 pages up to the match) all appear literally for 40 of 40 rows. Counts cross-check: the number of `ARBITRO:` lines per book equals the parsed blocks (517, 615, 541, 470, 524, 397, 414, 429) and, after collapsing the 9 suspended/resumed pairs, the staged RSSSF match counts (516, 613, 540, 468, 524 [+15 Octogonal], 395, 413, 429).
Faults found and fixed before the final build: team names with lowercase "y" ("GIMNASIA y ESG."), fechas printed out of date order in 1983 (year choice), "N FASE" headers of the 1985 Nacional (dates and rounds), notes under a dateless phase header (1986-87 and 1987-88 desempates, semifinal returns), an empty `ENTRADAS:` line followed by a goal line read as a crowd.
Not checked: every inherited interzonal/final date; the zona letter of each row beyond the header text.
Not run: validate_staging.py (as instructed); both files load with python `json.load` / `csv` in UTF-8.

## Gaps and next
- No receipts anywhere; ground of home matches is not printed; 20 matches of 1986-87 have no printed date; 1988-89 Newell's - Rosario Central prints no score.
- Dates are the header date unless a "Se jugo" note is printed (may differ by a day or two); a second read (RSSSF, es.wikipedia fecha tables) would lift `unverified`.
- Next: the 1989-90 and 1990-91 yearbooks (same site) follow the same layout; Primera B/C/D matches are not in these PDFs.

## Fold (RB3-ARG-MATCHDAY3, 2026-12-09)
- `incoming/RB3-ARG-MATCHDAY3/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 157 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): new kind with no staging target: match facts stay a CSV (match_facts_*_RB3-ARG-MATCHDAY3.csv); the referee persons fold into people.json (0 id clashes).
