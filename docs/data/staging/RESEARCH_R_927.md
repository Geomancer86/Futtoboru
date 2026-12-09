# R-927: Peru and Uruguay 1980 (continues R-922)

Sources: es Wikipedia "Campeonato Descentralizado 1980" and "Campeonato Uruguayo de Primera Division 1980", read through the fetch tool's summary (a small model), so facts are unverified. RSSSF not tried (the pages gave everything). Competitions `peruvian-primera-division` (`_peru`), `uruguayan-primera-division` (`_uruguay`). No Wikidata.

| League, season | Clubs | Rows | Clean before / after | Exceptions (clubs) |
|---|---|---|---|---|
| Peru 1980 | 16 | 264 (240 first-stage grid + 24 Liguilla) + 2 play-off | 16/16 first-stage rows reproduced on first read; 8/8 Liguilla rows reproduced (W, D, L, GF, GA; points too except La Palma, below) | 0 |
| Uruguay 1980 | 14 | table only | every row, 449 goals and 182 matches consistent | 0 |

## Peru 1980
- 16 clubs. Primera etapa: 30 rounds, one grid (Local \ Visitante, home = row; column order ADT, UGA, ALI, CHA, TOR, CNI, BOL, JUN, MUN, AUR, PAL, MEL, SBA, CRI, HUA, UNI). The 240 cells were checked by script against the printed first-stage table: W, D, L, GF, GA and points reproduce for all 16 clubs. No date or round per match.
- Second stage: Liguilla por el titulo (top 4) and Liguilla por la permanencia (bottom 4), each double round robin (12 matches, fechas 31-36, printed per fecha). Both Liguilla tables are cumulative (36 played, first-stage points carried over). First stage + the 12 matches reproduce W, D, L, GF, GA for all 8 clubs and the points for 7. Because the printed tables count the Liguilla matches, they are in the results file (note carries fecha; day and month are printed for most but no year, so the date column is blank and the date is in the note).
- Staged table = each club's last printed table: 1-4 Liguilla por el titulo, 5-12 first-stage rows, 13-16 Liguilla por la permanencia (final standing). Played is therefore 36 or 30, which equals the staged matches per club.
- Points system: 2-1-0 (2W+D fits every printed row except Juventud La Palma).
- Penalty: Juventud La Palma prints 21 in the Liguilla por la permanencia; its rows give 23 (first stage 21, Liguilla 2 draws); the row note says "2 points deducted". The page notes under the first-stage table: "Liguilla por la permanencia, inicia con 2 puntos menos", but arithmetic shows the deduction only for La Palma (Melgar 34, Sport Boys 33, Coronel Bolognesi 29 fit with no deduction). Printed value kept.
- Repechaje (the 3rd of the Liguilla por la permanencia, Coronel Bolognesi, v Union Gonzales Prada): ida 0-2 (1 Feb 1981), vuelta 3-0 (8 Feb 1981), global 5-0 as printed; not counted in the tables, so in `results_1980_peru_playoff.csv`, dates outside the calendar year left blank. New club `union-gonzales-prada` (name only).
- Results: Sporting Cristal champions (49 points), Atletico Torino second (both Copa Libertadores 1981), Juventud La Palma last (Copa Peru 1981).
- Club ids: ADT = `asociacion-deportiva-tarma`; others as in R-922 and the existing staging file.

## Uruguay 1980 (table only)
- 14 clubs, 26 rounds, 182 matches and 449 goals printed (equal to the sums of the rows); 2-1-0 points fit every row. Nacional champions (33rd title as printed), Rentistas relegated to Primera B. Liguilla Pre-Libertadores (6 clubs, 5 matches): Penarol 8, Bella Vista 7, Wanderers 6, Defensor 4, Cerro 4, Sud America 1 (notes only); Penarol and Bella Vista to the Copa Libertadores 1981; Nacional also qualified as 1980 Copa Libertadores champion (as printed). The page prints no match list.
- Ids: as R-919/R-922 (`curcc` = Penarol, `ca-river-plate-montevideo`); Miramar Misiones = `club-sportivo-miramar-misiones` (the merged club, name as printed); Progreso = `progreso-montevideo`.

## Files
- `seasons/1980/season.json` (new: peru, uruguay with calendars and both editions; R-926 may create the same file in parallel, the PM merges). `clubs.json`: 1 new club. `table_exceptions_R-927.json`: empty list (no exceptions).
- `league_table_1980_peru.csv`, `results_1980_peru.csv`, `results_1980_peru_playoff.csv`, `league_table_1980_uruguay.csv`.

## Fold (R-927, 2026-12-06)
- `incoming/R-927/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
