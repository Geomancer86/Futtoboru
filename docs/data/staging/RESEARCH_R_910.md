# R-910: Rio de Janeiro and Sao Paulo state leagues 1974, Chile 1975 (continues R-907)

Sources: RSSSF Brasil `tablesr/rj1974.htm`, `tablessz/sp1974.htm`, pt Wikipedia `Campeonato_Paulista_de_Futebol_de_1974` (cross-check, tables and city names); RSSSF `tablesc/chile75.html`. Pages were read through the fetch tool's summary (a small model) in blocks of 28 to 58 matches (Brazil) or 6 rounds (Chile); rows were checked by script against every printed table. Each club that differed was re-read verbatim once. No row was changed to fit a table. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj`), `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`), `chilean-primera-division` (`_chile-pro`); the national Campeonato Brasileiro is not staged. pt Wikipedia was NOT read for Rio 1974 or Chile 1975.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Rio 1974 | 12 | 125 | 12/12 -> 12/12 | 0 |
| SP 1974 | 14 | 182 (+2 finals) | 7/14 -> 7/14 | 1 entry (7 clubs) |
| Chile 1975 | 18 | 306 (+7 play-offs) | 18/18 -> 18/18 | 0 |

## Rio 1974 (page prints dates without a year: 1974)
- Stages: 1st turno (Taca Guanabara, 12 clubs, 66 matches, 3 Aug to 25 Sep), 2nd turno (Taca Oscar Wright da Silva, top 8, 28), 3rd turno (Taca Pedro Magalhaes Correa, top 8, 28) and the final phase (Flamengo 2-1 America 15 Dec, America 2-2 Vasco 18 Dec, Flamengo 0-0 Vasco 22 Dec, Maracana, 165.358 paying printed). The four printed stage tables equal the rows for all clubs.
- The printed final classification (PG final phase, TPG, games) counts all of these (games and TPG equal the rows for all 12), so all 125 matches are in the results file with the stage in each note. The page prints no W/D/L/GF/GA for it: in the staged table those are the sums of the rows and the points are the printed TPG. Flamengo champions (39), Vasco 2nd (38), America 3rd (39); Madureira and Campo Grande level on 17 (printed order, tie-break goal difference).
- The page prints "Americas" in the lists of 2nd/3rd turno in the fetch summary only; the club is America (`america-football-club-rio`). No match was printed without a score.

## Sao Paulo 1974
- 14 clubs (Corinthians, Palmeiras, Santos, Sao Paulo, Portuguesa, Guarani, Juventus, Ponte Preta, Noroeste, Botafogo (Ribeirao Preto), America (Sao Jose do Rio Preto), Sao Bento, Comercial (Ribeirao Preto, named so on pt Wikipedia), Saad); 1st and 2nd turno each a single round robin of 91 (3 Aug to 15 Dec), 182 rows. The goal columns of the printed turn tables are headed "GA GF" but work only as GF then GA (Corinthians 18-7 with +11): confirmed from the totals. One 1st turno line prints the date 28/sep between 28/aug and 30/aug (Sao Paulo 1-0 Sao Bento); staged as printed, re-read once, noted. The page prints a typo "Comerclal", read as Comercial.
- Seven clubs differ from a printed turn-table line (Corinthians, Guarani, Botafogo, Palmeiras, Santos, Juventus, Sao Bento): one exception entry, details in it. Their lines were re-read verbatim once and equal the staged rows. pt Wikipedia prints the same turn tables except Guarani 1st turno 13 points (equal to the rows). Seven clubs equal both tables.
- No combined table on RSSSF: the staged table is the sum of the two turn tables (26 games, finals excluded), in the order of the pt Wikipedia final classification (printed order; it also counts the two finals for Palmeiras and Corinthians, not staged). The 2 finals (Corinthians 1-1 Palmeiras 18 Dec, Palmeiras 1-0 Corinthians 22 Dec) are in the playoff file with the RSSSF first-listed club as home; pt Wikipedia prints the reverse home order (Palmeiras 1-1 Corinthians at Pacaembu, Corinthians 0-1 Palmeiras at Morumbi), noted, not used. Palmeiras champions. The 14-club Preliminary Qualifying Competition (points only) is not staged.
- New club `saad-sao-paulo-lpf` (no city printed anywhere read). Comercial = `comercial-futebol-clube-ribeirao-preto` (pt Wikipedia link title names Ribeirao Preto); Noroeste = `esporte-clube-noroeste`; other ids as in R-907.

## Chile 1975 (no dates, round in each row note, 2-1-0, no bonus points printed)
- 34 rounds of 9, 306 rows; each ordered pair once, each round 18 distinct clubs. Union Espanola champions (50). The printed table (printed twice, identical) equals the rows for all 18 (W/D/L, goals, points). Magallanes and Aviacion level on 26: relegation play-off Aviacion 1-0 Magallanes (playoff file; Magallanes and O'Higgins relegated; Universidad Catolica and Ovalle promoted). The Liguilla Pre-Libertadores (Palestino, Concepcion, Huachipato, Green Cross; round robin of 6; Palestino winners on 4) is in the playoff file (no date or venue printed, first-listed as home).
- All club ids exist (`santiago-morning`, `everton-vina-del-mar`, `aviacion-santiago`, ...). Copa Chile and the Second Division are not staged.

## Files and exceptions
- `seasons/1974/season.json` (brazil added with a Brazil calendar, 2 new editions, existing Chile content kept) and new `seasons/1975/season.json` (chile, one edition, Chile placeholder calendar).
- `clubs.json`: 1 new (`saad-sao-paulo-lpf`). `table_exceptions_R-910.json`: 1 entry, kind conflict, 7 clubs.
- Left over: pt Wikipedia cross-checks (Rio 1974, Chile 1975); Chile Copa Chile and Second Division; SP preliminary competition.

## Fold (R-910, 2026-12-06)
- `incoming/R-910/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1975/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
