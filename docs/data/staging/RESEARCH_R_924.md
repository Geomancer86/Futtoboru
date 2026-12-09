# R-924: Colombia 1978, Ecuador national 1978, Mexico 1978-79 (continues R-921, R-920)

Sources: es Wikipedia `Campeonato_colombiano_1978` and `Campeonato_Ecuatoriano_de_Fútbol_1978`; RSSSF `tablese/ecua78.html` (Ecuador round lists, the only source of the stage matches); RSSSF `tablesm/mex79.html` (Liga 1978-79 only; Nuevos Valores, Segunda, Tercera not read). Pages read through the fetch tool's summary (a small model), Mexico in blocks of 5 to 7 rounds, every round checked by script. Colombia and Ecuador first-hand pages had no RSSSF Colombia 1978 page (tablesc/colom78.html and colo78.html were 404). Goalscorers not staged. No Wikidata. Points 2-1-0.

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1978 | 14 | sum of the printed Apertura table and the two printed Finalizacion group tables (no Reclasificacion printed; 47 matches) | 147 Finalizacion only (+36: 24 semifinal-group, 12 final-group) | Apertura 6/14 -> 6/14 (not staged); Finalizacion 10/14 -> 10/14; semifinal groups 8/8, final group 4/4 | 2 entries (8 clubs; 4 clubs) |
| Ecuador 1978 | 12 | sum of the three printed stage tables (Primera etapa, Segunda etapa, Liguilla final) | 192 (+2 third-place definition) | Primera etapa 10/10, Segunda etapa 10/10, Liguilla 4/4 (first read) | 2 entries (4 clubs, bonus; 5 clubs, es vs RSSSF) |
| Mexico 1978-79 | 20 | the four printed group tables as one table (order ours) | 380 (+26: 24 semifinal-round, 2 final) | 20/20 (first read); semifinal round 7/8 -> 7/8 (U. de N.L. re-read) | 2 entries (2 clubs, award; 1 club, semifinal row) |

## Colombia 1978
- es Wikipedia prints 14 x 14 Apertura and Finalizacion matrices and dated fecha lists for the cuadrangulares. The matrices carry NO home/away label on the page (checked twice). Rows are taken as home, as in the 1976 and 1977 seasons: this is a convention, not a printed fact; if it must not be assumed, drop `results_1978_colombia.csv`. The cuadrangular lists are labelled Local/Visitante and dated (1978, printed with the year).
- Apertura matrix (182 matches, read twice, identical) reproduces only 6 of 14 printed rows -> not staged (reliability bar), table only. Finalizacion matrix (147 matches incl. cells with two scores, read twice, identical) reproduces 10 of 14 -> staged; the two-score cells are two rows (the clasico pairs). Both are exceptions (see json).
- Table: the page prints no Reclasificacion; sum of printed Apertura and Finalizacion group rows. Positions 1-4 are the Cuadrangular final order (Millonarios champions 9 points, Deportivo Cali 7, Atletico Nacional 5, Santa Fe 3), 5-14 by points, goal difference, goals for (ours). Millonarios and Cali to the Copa Libertadores 1979. No relegation printed.
- Page prints 'Millonaros' for Millonarios in one final-group line (fecha 5, semifinal Group B); staged as Millonarios, noted.

## Ecuador 1978
- RSSSF round lists (home first, no dates): Primera etapa 18 rounds x 5 = 90, Segunda etapa 90, Liguilla final 6 rounds x 2 = 12, third-place definition 2 legs (Tecnico Universitario 4-1 Emelec, Emelec 0-2 Tecnico Universitario; no table printed for it, so in the playoff file). Every stage table equals the sum of its matches for all clubs. RSSSF Primera etapa Pts are 2W+D; the Liguilla Pts include bonus points carried from the stages (printed in brackets 6/3/1/2): exception.
- es Wikipedia prints all fecha blocks empty; its tables (through the summary) attach several rows to the wrong club; RSSSF staged (exception).
- 12 clubs: 8 play both stages; LDU Quito and Manta Sport first stage only (relegated), Bonita Banana (Machala) and UD Valdez (Milagro) second stage only (promoted from Serie B). LDU Portoviejo and UD Valdez relegated after the second stage. El Nacional champions, Tecnico Universitario second (Copa Libertadores).
- New clubs: `bonita-banana-ecuador`, `ud-valdez-ecuador` (not merged with `valdez-sporting-club`, founded 1991). Manta -> `manta-sport-club`, Tecnico Univ. -> `cd-tecnico-universitario`, Dep. Quito -> `deportivo-quito`, LDU de Quito -> `ldu-quito`.

## Mexico 1978-79
- Page holds four competitions; only Liga 1978-79 staged. 38 rounds of 10 (380 rows). Bracketed day (no year) carried down within each round into the row note, date blank. Round 3 Tampico v Deportivo Neza awarded 0-1 (row without goals, printed 4-1 on the field in the note). Round 1 U.N.A.M. at Potosino (86') and round 12 America at Potosino (87') suspended by pitch invasions, results stood. Round 37 staged once as the 'rescheduled' round (24-27 May; the 17-19 May round was suspended for a referees' strike). Round 2, 6 and 17 'U.A.de G.' read as U.A.G. (the club missing that round).
- Table: four printed group tables as one, ordered by points, goal difference, goals for (ours), group and group position in each note. Veracruz relegated, Atlas promoted (no play-off listed). Semifinal round (two groups of four, 6 rounds) and the two-leg final (Cruz Azul champions, 0-0 and 2-0 v U.N.A.M.) in the playoff file, with venues; no semifinal tables staged.
- Ids: A. Espanol -> `necaxa-mexico-city` (R-920 precedent), U. de G. -> `leones-negros-udeg`, U.A.G. -> `tecos-uag`, U.A.N.L./U. de N.L. -> `tigres-uanl`, Monterrey -> `monterrey-mexico-1956`, Tampico -> `tampico-mexico-1977`, Zacatepec -> `club-atletico-zacatepec`. New: `cd-jalisco-guadalajara` (not merged with cd-oro-guadalajara), `deportivo-neza-mexico` (not toros-neza).

## Season files
`seasons/1978` (adds colombia, ecuador, their calendars and both editions; chile/peru/uruguay content kept), `seasons/1978-79` (new, minimal, mexico edition).

## Not done
Colombia 1978 Apertura matches (reliability bar); dates for the matrices and Mexico/Ecuador; Nuevos Valores, Segunda, Tercera Mexico 1978-79; Ecuador Serie B; Colombia promotion/relegation.

## Fold (R-924, 2026-12-06)
- `incoming/R-924/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1978-79/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
