# R-922: Peru 1978 Descentralizado matches, Peru and Uruguay 1979 (continues R-919)

Sources: es Wikipedia "Campeonato Descentralizado 1978" (second half, characters 100000 to 163926, now read), "Campeonato Descentralizado 1979", "Campeonato Uruguayo de Primera Division 1979". RSSSF `tablesp/peru79.html` returned 404. Pages were read through the fetch tool's summary (a small model) in blocks of 8 fechas / one grid; every staged row was checked by script against every printed table. Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). No Wikidata.

| League, season | Clubs | Rows | Clean before / after | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1978 | 16 | 364 (124 grid + 240 Descentralizado) | Descentralizado rows reproduce 14/16 clubs on first read; the 2 others (Universitario, CNI) differ only by the walkover goals; 16/16 once the walkover has no goals | 0 (PM: the 1978 structural exception can be removed) |
| Peru 1979 | 16 | 115 (112 Liguilla grid + 3 play-off) | both Liguilla grids reproduce 16/16 printed rows; table = sum of stages | 3 entries (16 clubs; 3 clubs; 2 clubs) |
| Uruguay 1979 | 13 | table only | every row and the 367 goals consistent | 0 |

## Peru 1978: Descentralizado matches
- The page prints the 240 matches as one table per fecha (Local, Resultado, Visitante, Estadio, Fecha), fechas 1-30, 8 per fecha, every pairing once at home (home = Local). No date is staged: the fetch read shows a date for only some rows, so none is inferred; the round is in each row note. Results are the second half of the page (characters 100000 on).
- Check: Descentralizado per club = printed staged sum minus the Interzonal and Liguilla grid rows. 14 of 16 clubs equal it exactly. Universitario (GF +2) and CNI (GA +2) differ by exactly the fecha 28 match Colegio Nacional Iquitos v Universitario, printed "Walkover" 0-2 with footnote "Colegio Nacional Iquitos no se presento a jugar su partido ante Universitario, por esto se le dio la victoria a los visitantes por 0-2". Re-read once; same text. Staged with no goals (printed score in the note), so the rows then equal the printed table for all 16 clubs (wins, draws, losses, goals).
- Points: 2-1-0 for every row (Alianza Lima 28 W 11 D = 67 = 56 + 11, etc.).
- **PM: the Descentralizado now reproduces, the structural exception for 1978 Peru in `docs/data/table_exceptions.json` (R-919) can be removed.**
- Page notes: three matches were postponed (fecha 2 Sporting Cristal 5-0 Junin, Atletico Torino 1-0 Alianza Lima: Copa Libertadores; Estadio Mariano Melgar weather); they are played, counted, and have no replay.
- `results_1978_peru.csv` is the full file: the 124 R-919 rows unchanged + 240 new.

## Peru 1979
- 16 clubs. First stage (30 rounds, table only: the page prints no match list; RSSSF page 404), Liguilla final (top 8, double round robin) and Liguilla de descenso (bottom 8), both with a grid; play-off por la permanencia for the last place (Leon de Huanuco, CNI, Juventud La Palma; 3 matches printed with dates 3, 6, 9 Feb 1980). Sporting Cristal champions (23 points in the Liguilla final, sixth title as printed), Atletico Chalaco second; both to the Copa Libertadores 1980. Leon de Huanuco relegated to Copa Peru 1980.
- Points system: 2-1-0 (every first-stage row, Liguilla rows without bonus/penalty and the play-off fit 2W + D).
- The page prints bonus +3/+2/+1 (Universitario, Juan Aurich, Sporting Cristal) in the Liguilla final points and penalty 1/2/3 (Atletico Torino, Juventud La Palma, Melgar) in the Liguilla de descenso points. Both are included in the staged points (sum of the printed stage tables); the penalties are "deducted" in the row notes; the bonus is the exception entry 2.
- Grids (home = row; the page does not label home; the 8 column headers in the same order as the rows) reproduce all 16 printed Liguilla rows (W, D, L, GF, GA). Staged: 56 + 56 grid rows (no date or round), 3 play-off rows (dates left out of the date column because the season file is the calendar year 1979; the full printed date is in the note).
- The play-off walkover (Leon de Huanuco 0-2 CNI, 6 Feb 1980) has no goals; the printed play-off table counts them (CNI 4-1, Leon 0-4): exception entry 3.
- The first-stage match list is not staged: exception entry 1 (all 16 clubs).
- Staged table = sum of the printed first stage + Liguilla + play-off; order = final standing (1-8 Liguilla final, 9-13 Liguilla de descenso, 14-16 play-off). Points are the sum of printed points, so the Liguilla bonus/penalty sit once in the total.
- Page contradiction: a "Ascendidos / Descendidos" list shows Juventud La Palma promoted and Defensor Lima relegated; the text and infobox say ADT (Tarma) promoted and Leon de Huanuco relegated. The text and the table are used.
- New club: `juventud-la-palma` (Peru; printed name, no other fact; not merged with Atletico Torino, both play in 1979). The 1978 page's infobox names Juventud La Palma as the Copa Peru winner where its text names Atletico Torino; not used.

## Uruguay 1979 (table only)
- 13 clubs, 24 rounds, 156 matches and 367 goals printed (equal to the sum of the rows); 2-1-0 points inferred from every row. No match list. Penarol champions (34th AUF title as printed), Nacional second. Liguilla Pre-Libertadores (6 clubs, 5 matches each): Defensor 7, Nacional 7, Penarol 6, River Plate 5, Danubio 3, Fenix 2 (notes only); tie-breaks printed: Defensor 1-0 Nacional (title), Nacional 2-0 Penarol (second place), no date, not staged (no home side or date). The legend marks one place "Desciende a Segunda Division" but the page names no club.
- River Plate = `ca-river-plate-montevideo` (the page links "Club Atletico River Plate (Uruguay)"). Others as in R-919 (`curcc` = Penarol).

## Files
- `seasons/1978/season.json` (existing content kept; only the Peru edition notes and the Peru calendar open note updated) and `seasons/1979/season.json` (new: peru, uruguay with calendars and editions; R-923 may create the same file in parallel, the PM merges).
- `table_exceptions_R-922.json`: 3 entries (all conflict), all Peru 1979.
- `clubs.json`: 1 new club.

## Fold (R-922, 2026-12-06)
- `incoming/R-922/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1979/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
