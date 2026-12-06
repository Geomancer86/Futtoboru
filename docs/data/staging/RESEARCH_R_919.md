# R-919: Rio de Janeiro and Sao Paulo state leagues 1977, Peru and Uruguay 1978 (continues R-917)

Sources: RSSSF Brasil `tablesr/rj1977.htm`, `tablessz/sp1977.htm` (pt Wikipedia cross-check of Sao Paulo 1977 was NOT read: time); es Wikipedia "Campeonato Descentralizado 1978" (first 100000 characters read) and "Campeonato Uruguayo de Primera Division 1978". Pages were read through the fetch tool's summary (a small model) in blocks of 45 to 55 matches; every staged row was checked by script against every printed table. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj`), `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`), `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). The national Campeonato Brasileiro is not staged. No Wikidata. No new club ids (all existing: americano-lfrj, xv-de-novembro-jau, atletico-torino, centro-atletico-fenix, ...), so no clubs.json.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Rio 1977 | 15 | 211 (+1) | 15/15 -> 15/15 | 0 |
| SP 1977 | 19 | 369 (+9) | 14/19 -> 14/19 (5 differ in the printed page itself) | 2 entries (5 clubs; 15 clubs) |
| Peru 1978 | 16 | 124 grid rows (Interzonal + Liguilla) | grids reproduce all 20 group/Liguilla rows; Descentralizado 649 = 649 goals | 0 |
| Uruguay 1978 | 12 | table only | every row and total consistent (382 = 382) | 0 |

## Rio 1977 (dates print without a year: 1977)
- 15 clubs, two stages (Taca Guanabara 105 matches 26 Mar to 29 May; Taca Manoel do Nascimento Vargas Netto 15 clubs, 105 matches 17 Jul to 25 Sep) and a tie-break match Flamengo 0-0 Vasco 28 Sep (both 26 points; penalties printed [pen 4-5], Vasco won). Vasco da Gama champions (won both stages).
- The printed combined table (both stages, 28 games each) equals the sum of the rows for all 15 clubs; the tie-break is not in it (playoff file, with the penalties in the note). Both printed stage tables equal the rows for every club; order is the printed one.
- The 14 Aug Bangu 0-0 Vasco match was suspended in the second half for lack of visibility at Moca Bonita; the TJD annulled it and ordered a replay on 21 Sep at the same venue. The annulled row has no goals, "not counted in the printed table" and the printed score in its note; the 21 Sep Bangu 0-2 Vasco row says "replay". 17 Jul Fluminense 3-1 Volta Redonda is also printed as valid for the Copa Vale do Paraiba / Taca Flavio Marques (in the row note).

## Sao Paulo 1977
- 19 clubs. 1st and 2nd stage first phases: four groups (5-5-5-4), every club plays every other once (171 matches each, 18 per club). The semifinals and finals of both stages (Botafogo won the 1st stage on its better first-phase record, Corinthians the 2nd stage) and the Final Corinthians v Ponte Preta (1-0, 1-2, 1-0; Corinthians champions) are in the playoff file (not in any printed table). 3rd stage: eight clubs, single round robin, 27 played, Palmeiras v Botafogo is printed "n/p" (not staged). No relegation.
- RSSSF prints "Wins by 3 or more goal difference were worth 3 points" in the 1st and 2nd stage tables (the first column pair "x/y" is wins by 3+ goals / other wins; points = 2W + D + x for every printed row, checked). Staged points keep the printed bonus; exception entry (conflict) for the 15 clubs with such wins.
- No combined table of all stages: the page's Combined Table counts the two first phases only (36 games). The staged table is the sum of the printed stage tables (both first phases and the 3rd stage for eight clubs); order is ours (points, goal difference, goals for). Goal columns work as GF then GA (Palmeiras 33-13 with 31 points; the totals balance).
- Method result: all stage-3 rows and 14 of 19 clubs equal the printed stage tables. Five clubs differ from the page's own match lists (page re-read verbatim for them, same scores printed; rows keep the printed scores): Botafogo (GF rows 63, printed 61), Ponte Preta (printed 1 extra draw instead of a loss, GF +2, GA -2, 1 more bonus win: the match list has 1-0 for Ponte Preta v Ferroviaria of 22 Jun, the table implies 3-0), Ferroviaria (GA rows 37, printed 39), Comercial (GF rows 37, printed 38), Marilia (GF 29/30, GA 61/62). One match was first mislabelled in my own read (Portuguesa/San 0-2 Ponte Preta 3 Aug) and fixed against a verbatim re-read. Exception entry (conflict, 5 clubs).
- Palmeiras = `palestra-italia-sao-paulo`; XV de Novembro (Jau) = `xv-de-novembro-jau`; others as in R-917.

## Peru 1978
- 16 clubs, 2-1-0 points. Torneo Interzonal (Grupo Norte and Grupo Sur, 8 clubs each, 14 matches per club), Torneo Descentralizado (30 rounds), Liguilla Final (Huaral, Coronel Bolognesi, Juan Aurich, Alianza Lima, 6 each). Alianza Lima champions (17th title; 44 points in the Descentralizado), Universitario second, Defensor Lima last and relegated to Copa Peru 1979. Atletico Torino (the body text says it won Copa Peru 1977; the infobox says Juventud La Palma) is in the 16.
- The group and Liguilla results grids (home = row; each cell pairs clearly) reproduce every printed group and Liguilla table row, so 124 rows are staged (no date or round; the note says so). The Descentralizado match list (Resultados by Fecha, 240 matches) was NOT read: only its final table is staged (goals 649 = 649). The page prints no table of all stages: the staged table is the sum of the printed stage tables, order = the printed Descentralizado table (the printed order; not an order of the summed table).
- Left over: the Descentralizado match list; the rest of the page after character 100000 (top scorers and statistics).

## Uruguay 1978 (table only)
- 12 clubs, 22 rounds, 2-1-0 points inferred from every row (the page does not state them); no match list. Penarol champions (33rd AUF title printed, 70-22), Nacional second. Liguilla Pre-Libertadores (6 clubs, 5 matches each): Penarol 10, Nacional 8, Wanderers 4, Defensor 3, Fenix 3, Huracan Buceo 2 (notes only). Wanderers and Danubio level on 20 (printed order). The page names no relegated club.

## Files
- `seasons/1977/season.json` (existing chile, peru, uruguay content kept; brazil added with a calendar and 2 editions) and `seasons/1978/season.json` (new: peru, uruguay with calendars and editions; R-920 may create the same file in parallel).
- `table_exceptions_R-919.json`: 2 entries, kind conflict (5 clubs; 15 clubs).

## Fold (R-919, 2026-12-06)
- `incoming/R-919/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
