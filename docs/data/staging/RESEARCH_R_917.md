# R-917: Rio de Janeiro and Sao Paulo state leagues 1976, Peru and Uruguay 1977 (continues R-913, R-912)

Sources: RSSSF Brasil `tablesr/rj1976.htm`, `tablessz/sp1976.htm`; pt Wikipedia `Campeonato_Paulista_de_Futebol_de_1976` (cross-check of the SP tables only; Rio 1976 pt Wikipedia was NOT read); es Wikipedia "Campeonato Descentralizado 1977" and "Campeonato Uruguayo de Primera Division 1977" (RSSSF `tablesp/peru77.html` is 404; Uruguay RSSSF not tried). Pages were read through the fetch tool's summary (a small model) in blocks of 28 to 65 matches; every staged row was checked by script against every printed table. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj`), `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`), `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). The national Campeonato Brasileiro is not staged. No Wikidata.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Rio 1976 | 15 | 211 | 15/15 -> 15/15 | 0 |
| SP 1976 | 18 | 219 | 18/18 -> 18/18 | 0 |
| Peru 1977 | 16 | table only (+4 playoff-file rows) | no rows to check; row arithmetic consistent, goal totals not | 1 entry (16 clubs) |
| Uruguay 1977 | 12 | table only (+1 playoff) | no rows to check; every row and total consistent | 0 |

## Rio 1976 (dates print without a year: 1976)
- 15 clubs. Stages: 1st turno (Taca Guanabara, single round robin, 105, 13 Mar to 16 May); tie-break match Vasco 1-1 Flamengo 13 Jun (Vasco won 5-4 on penalty shoots, champions of the 1st turno); 2nd turno winners' group (8 clubs, 28, Taca Jose Wander Rodrigues Mendes) and losers' group (7, 21, Taca Josadibe Jappour); 3rd turno winners' group (8, 28, Taca Amadeu Rodrigues Sequeira) and losers' group (7, 21, Taca Jayme de Carvalho); Final Phase (Fluminense, Vasco, America, Botafogo, 6 matches 21 to 29 Aug) and its tie-break match Fluminense 1-0 Vasco 3 Oct (0-0 after 90 minutes, Doval 119, Maracana, 127.052 printed): Fluminense champions.
- The printed final classification (PG Final Phase, TPG, games) counts every stage, the 1st turno tie-break (as a draw) and the Final Phase tie-break (games and TPG equal the rows for all 15), so all 211 rows are in the results file with the stage in each note and none in a playoff file. The page prints no W/D/L/GF/GA for it: those are sums of the rows; points are the printed TPG. Order is the printed one (Botafogo ahead of Flamengo by the printed (*) note; Olaria/Bonsucesso level on 23 and Campo Grande/Bangu on 14, printed order).
- All six printed stage tables (1st turno, the four turno groups, the Final Phase table) equal the rows for every club. One footnote: 18 Jul Fluminense 1-1 Flamengo (2nd turno winners' group) is footnoted "the match was not finished; the STJD of the CBD granted two points to Flamengo" (the page prints the English and a Portuguese text); the printed group table (Flamengo 4-2-1, 11-5, 10 points; Fluminense 5-1-1, 16-8, 11) and the final classification still count it as a 1-1 draw, so the printed score 1-1 is staged with the footnote in the row note, and no award is applied.
- New club: `americano-lfrj` (the page prints "Americano" only; not merged with `sport-club-americano-rio` of 1912-13). Other ids existing; Goytacaz = `goytacaz-futebol-clube`, Volta Redonda = `volta-redonda-futebol-clube`.

## Sao Paulo 1976
- 18 clubs. 1st turno: three groups of six, but every club plays every other club once (153 matches, 17 each, 22 Feb to 4 Jul); top four of each group to the 2nd turno (12 clubs, single round robin, 66, 11 Jul to 28 Aug). Guarani won the 1st turno and had 1 bonus point in the 2nd turno (printed 13 = 12 earned + 1). Palmeiras champions (2nd turno 19 points; the pt Wikipedia page says 18 Aug 1976 Palmeiras 1-0 XV de Piracicaba at Parque Antartica settled it). No final, no relegation (pt Wikipedia: Saad left the Divisao Especial for the Primeira Divisao under protest).
- All four printed stage tables equal the rows for every club (goal columns work as GF then GA). RSSSF prints no combined table: the staged table is the sum of the three group tables and the 2nd turno table (the rows), including the Guarani bonus point; order is ours (points, goal difference, goals for). pt Wikipedia prints the same tables except Juventus GF 21 GA 21 in group B (goal difference 0): its own total does not balance, RSSSF and the rows have 12-23.
- All 18 ids existing (R-913 ids; Paulista (JUN) = `paulista-futebol-clube`, Comercial (RP) = `comercial-futebol-clube-ribeirao-preto`, Botafogo and America as in R-913). No row was changed to fit a table.

## Peru 1977 (table only)
- 16 clubs, 2-1-0 points. Format: Torneo Interzonal (two groups of 8, winners to the Liguilla), Torneo Descentralizado (16 clubs, 30 rounds; top 4 to the Liguilla), Liguilla Final (6 clubs, 10 matches each), relegation play-off between the bottom two. Alianza Lima champions (16th title), Sporting Cristal second; Cienciano relegated to Copa Peru 1978 after losing the play-off to Deportivo Municipal (11, 16, 18 Dec 1977; playoff file). 13 Feb 1977 to 22 Jan 1978.
- The page prints no combined table of all stages (its Tabla Acumulada is Descentralizado plus Liguilla for six clubs): the staged table is the sum of the printed stage tables (Interzonal + Descentralizado + Liguilla), played = 56 for the Liguilla clubs; order = the printed Tabla Acumulada for the first six, the rest ours (points, goal difference). The page prints no results grid; the only match results are the three play-off matches and the Liguilla round 10 match Alianza Lima 4-3 Universitario (22 Jan 1978, 35,000), staged in the playoff file with a note that it is counted in the Liguilla table.
- Exception (conflict, 16 clubs): the printed goal totals do not balance in Interzonal group A (205 against 204), the Descentralizado (644 against 654) and the Liguilla (91 against 81); all rows are otherwise consistent and the page was read twice with the same digits. The Interzonal tables print PJ 16 for groups of 8.
- Coronel Bolognesi = existing `cd-coronel-bolognesi` (Tacna; the page says promoted from Copa Peru 1976, which that club won). Other ids as in R-909/R-912.

## Uruguay 1977 (table only)
- 12 clubs, 22 rounds, 2-1-0 points, the page prints no round list or grid; 335 goals for and against, every row consistent. Nacional champions (32nd title). Liguilla Pre-Libertadores (table only, 5 matches each): Penarol 9 (4-1-0, 9-1), Danubio 7, Wanderers 6, Nacional 4, Liverpool 2, Defensor 2; Penarol won it; desempate for the second Copa Libertadores place Danubio 1-0 Nacional (no date printed; playoff file). Bella Vista and Wanderers level on 20 (printed order). The page prints a relegation legend but names no relegated club.
- Ids existing (Penarol = `curcc`, Defensor = `defensor-montevideo`, others as in R-912, Bella Vista = `bella-vista-montevideo`, Liverpool = `liverpool-montevideo`).

## Files and exceptions
- `seasons/1976/season.json` (existing Peru, Uruguay, Chile content kept; brazil added with a calendar, 2 editions) and new `seasons/1977/season.json` (peru and uruguay, calendars and editions; R-916 may create the same file in parallel).
- `clubs.json`: 1 new. `table_exceptions_R-917.json`: 1 entry, kind conflict (16 clubs).
- Left over: pt Wikipedia cross-check of Rio 1976, Uruguay 1977 and Peru 1977 match results (not printed on es Wikipedia), RSSSF for Uruguay 1977.

## Fold (R-917, 2026-12-06)
- `incoming/R-917/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
