# R-907: Chile 1973-1974, Rio de Janeiro and Sao Paulo state leagues 1973 (continues R-903 and R-904)

Sources: RSSSF `tablesc/chile73.html`, `chile74.html`; RSSSF Brasil `tablesr/rj1973.htm`, `tablessz/sp1973.htm`. Every page was read through the fetch tool's summary (a small model), in blocks of 8 to 9 rounds (Chile) or 33 matches (Brazil). Rows were checked by script against every printed table (each ordered pair once, each round 9 distinct pairs). Each club that differed was re-read verbatim once (Chile 1973: three requests of three clubs, 34 lines each). No row was changed to fit a table. pt Wikipedia was NOT read as a cross-check (time limit). Competitions `chilean-primera-division` (`_chile-pro`), `campeonato-carioca-lfrj` (`_rio-lfrj`), `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`); the national Campeonato Brasileiro is not staged.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Chile 1973 | 18 | 306 | 9/18 -> 9/18 | 1 entry (9 clubs) |
| Chile 1974 | 18 | 306 (+7 Liguilla) | 18/18 -> 18/18 | 0 |
| Rio 1973 | 12 | 114 | 12/12 -> 12/12 | 0 |
| SP 1973 | 12 | 132 (+1 final) | 12/12 -> 12/12 | 0 |

## Chile (no dates, round in each row note, 2-1-0, no bonus points printed)
- **1973:** 34 rounds of 9. Union Espanola champions (55), Universidad Catolica relegated, Aviacion promoted. W/D/L and points equal the table for all 18; goals differ for 9 clubs (rows 853 goals, table 856): Huachipato, O'Higgins, La Serena, Antofagasta, Universidad de Chile, Palestino, Naval, Union San Felipe, Universidad Catolica. All 9 clubs' lines were re-read once and are identical to the staged rows: exception (the table row note says "printed ... the rows give ...").
- **1974:** 34 rounds of 9, Huachipato champions (54), Union La Calera and Union San Felipe relegated, Santiago Morning and Everton promoted. The table (printed twice, identical) equals the rows for all 18. The Liguilla Pre-Libertadores (Palestino, Colo Colo, Union Espanola, Santiago Wanderers; single round robin of 6, Colo Colo and Union Espanola level on 4, play-off Union Espanola 2-1 Colo Colo) is in the playoff file (7 rows; no date or venue printed, home not printed: first-listed as home).
- New club `aviacion-santiago` ("Aviacion", Second Division champions 1973, in the 1974 First Division); record in `clubs.json`. All other clubs are the ids of the R-903 1972 file (Palestino = `palestino`). Copa Chile and the Second Division are not staged.

## Rio 1973 (page prints dates without a year: 1973)
- Stages: 1st turno (Taca Guanabara, 12 clubs, 66 matches, 10 Mar to 23 May), 2nd turno (Taca Francisco Laport, top 8, 28 matches), 3rd turno (two groups of 4, 16 matches played between clubs of the two groups), two tie-break matches (25 Jul Fluminense 1-0 Vasco for the 2nd turno, 15 Aug Fluminense 1-0 Botafogo for 3rd turno group B), final phase (19 Aug Flamengo 0-0 Vasco, Fluminense had a bye; 22 Aug final Fluminense 4-2 Flamengo, Maracana, 74,073 paying). The 1st turno, 2nd turno and 3rd turno printed stage tables equal the rows for all clubs.
- The printed final classification (PG final phase, TPG, games) counts all of these matches (checked: games and TPG equal the rows for all 12), so they are all in the results file with the stage in each note. The page prints no W/D/L/GF/GA for it: in the staged table those are the sums of the rows (said in each row note). Fluminense champions; Flamengo 2nd (won the 1st turno), Vasco 3rd (38 total points); Madureira 9th on goal difference (printed).
- 15 Aug Olaria v America was not played (printed without a score): staged without goals, "not counted in the printed table". The bye is not a match. Vasco 2-1 Botafogo (22 Apr) also counted for the Quadrangular Erasmo Martins Pedro (in the note).

## Sao Paulo 1973
- 12 clubs, 1st turno and 2nd turno each a single round robin of 66 (11 Mar to 4 Sep), 132 rows; every unordered pair once per turn. The goal columns of the turn tables are headed "GA GF" but the figures only work as GF then GA (Santos 23-5 with +18): confirmed from the totals; the rows equal both turn tables for all 12 clubs. The Preliminary Qualifying Competition (12 clubs, points only) is not staged; clubs outside the 12 (Comercial, Marilia, Portuguesa Santista, Noroeste, Paulista) are not participants.
- No combined table is printed (only the two turn tables): the staged table is the sum of the two turn tables (22 games), ordered by points then goal difference (not a printed order; Corinthians, Portuguesa, Guarani level on 28 points). The final Portuguesa (2nd turno winner) 0-0 Santos (1st turno winner), 26 Aug, is in the playoff file: shoot-out interrupted with Santos leading 2-0 (referee Armando Marques declared Santos champions, Portuguesa abandoned it); on 27 Aug the FPF declared both clubs champions. No relegation.
- Clubs: all existing ids as in R-904 (America = `america-fc-sao-jose-do-rio-preto`, Palmeiras = `palestra-italia-sao-paulo`, Botafogo = `botafogo-futebol-clube-ribeirao-preto`).

## Seasons and exceptions
- `seasons/1973/season.json` (countries brazil and chile, the Brazil calendar, the Chile placeholder calendar, three editions) and `seasons/1974/season.json` (chile, one edition) are new; neither existed besides `squads.json`.
- `clubs.json`: 1 new (`aviacion-santiago`). `table_exceptions_R-907.json`: 1 entry, kind conflict, 9 clubs.
- Left over: pt Wikipedia cross-checks (Rio 1973, SP 1973); Chile Copa Chile and Second Divisions; SP preliminary competition.

## Fold (R-907, 2026-12-06)
- `incoming/R-907/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1974/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
