# R-848: Uruguayan Primera Division 1931-1935 (professional from 1932; continues R-840)

Sources read: RSSSF tablesu/uruhist.html (tables 1931-1935), RSSSF uru32..uru35.html (round lists; uru31 is a 404), es Wikipedia 'Campeonato Uruguayo de Primera División 1931' (table only, no grid), 1891.uy `campeonatos/1/1931/partidos` (two pages, Peñarol). The match lists were read through the fetch tool's page summariser (no raw HTML), so rows were checked against the printed tables; every disagreement is filed as an exception, and some may be extraction slips rather than source errors. All five seasons staged under `uruguayan-primera-division`: the sources name the 1932 league the professional championship but print no separate competition name, and no two top leagues ran in one season (no competitions.json).

## Per season
- **1931:** 12 clubs, 22 rounds, Wanderers champions, Misiones relegated. Table = RSSSF = es Wikipedia. No full results (no grid): `results_1931_uruguay_curcc.csv` has the 22 Peñarol rows (1891.uy), 20 scored + 2 walkovers (27 Dec v Wanderers: printed "Peñarol perdió por Ausente"; 3 Jan 1932 v Bella Vista, printed WO "por los intensos calores", absent side not named, no goals entered). With the two walkovers counted as losses the rows give 9-8-5, 29-15 = print. No exception. Printed: Olimpia v Sud América suspended, both lost the points (note on both rows).
- **1932:** first professional league (AUF 29 Apr 1932); Capurro + Olimpia merged into CA River Plate (11 May); 10 clubs, 27 rounds. All 135 matches printed (RSSSF uru32): `results_1932_uruguay.csv`, only round 1 dated (22 May). Exceptions: Rampla Juniors and Sud América (W/D/L), Defensor GF / Bella Vista GA; 396 goals in the rows vs 397 printed.
- **1933:** 10 clubs, 27 rounds, Nacional and Peñarol level on 46: Nacional won the playoff (`results_1933_uruguay_playoff.csv`, 0-0, 0-0, 3-2, dated 27 May, 2 Sep, 18 Nov 1934; the first match was suspended and its last 20 minutes ordered replayed on 25 Aug: continuation note). Full results, undated. Exception: Defensor, River Plate.
- **1934:** 10 clubs, 27 rounds, Nacional champions. 134 of 135 matches staged, undated: round 19 prints "Defensor 4-1 Defensor"; the away club is not printed and not decided (adding Sud América reproduces Defensor and Sud América exactly). So the file is 134 rows, not a full-season file by the rule; kept under the standard name with the gap explained here and in the exceptions. Exceptions: Rampla Juniors, Wanderers; Defensor, Sud América (missing row).
- **1935:** 10 clubs, 18 rounds, Peñarol champions. All 90 matches (RSSSF uru35, "Racing" in the lists = Racing Club Montevideo), undated; reproduces the printed table exactly. No exception.

## Records
`clubs.json`: 1 new, `ca-river-plate-montevideo` (River Plate of 1932-35; no merge with `river-plate-fc-montevideo`, the 1898 club of the 1908-16 tables, on the name alone; sources, no founding data). All other ids exist (Peñarol = `curcc`, Racing = `racing-club-montevideo`). `seasons/1931..1935/season.json` are new (only squads.json existed). Calendars: 1931 from Peñarol's printed first and last dates (unverified); 1932 opens 22 May (round 1 printed), close placeholder; 1933-35 placeholders (no dates printed). No ids assigned.

## Not found / next
Dates for 1932 rounds 2-27 and 1933-35 (club pages, es Wikipedia season pages for 1932-35 if they have grids); a 1931 grid; the missing 1934 round 19 away club; Misiones, Olimpia, Capurro 1931 rows; why the 1932-34 tables differ from the rows.

## Fold (R-848, 2026-12-05)
- `incoming/R-848/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
