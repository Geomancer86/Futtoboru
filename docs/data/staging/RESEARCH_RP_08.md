# RP-08: Argentina Primera 1966 (tables and results)

Sources: RSSSF `tablesa/arg66.html` (rounds, results, dates, printed table; fetched through the summarising fetch tool, one round block at a time, so every row was verified by the table check below, not copied). Cross-check: es Wikipedia "Campeonato de Primera División 1966 (Argentina)" (table and prose only, no results). Files: `results_1966_argentina.csv`, `league_table_1966_argentina.csv`, `seasons/1966/season.json` (full existing 1966 file kept; adds argentina to countries, an argentina countryCalendars entry, the edition `argentine-primera-division-1966`, and the RSSSF source), `table_exceptions_RP-08.json`.

No new clubs: all 20 ids exist (Quilmes = quilmes-cricket-club, Estudiantes = estudiantes-la-plata, Gimnasia = gimnasia-y-esgrima-la-plata, Colon = colon-santa-fe, Atlanta = club-atletico-atlanta, Huracan = club-atletico-huracan, Lanus = club-atletico-lanus, Independiente = club-atletico-independiente), so no clubs.json. Central Cordoba is not in the 1966 league.

## Result
- 20 clubs, 38 rounds, 380 rows (6 Mar to 8 Dec 1966), none without goals; every ordered pair of clubs appears exactly once. Racing Club champions (61 points, 24 W 13 D 1 L, 70-24), River Plate second (both to the 1967 Libertadores). No club relegated: the page says the averages relegation was annulled after round 37, when Colon was last.
- Dates: printed as "Mar 6, Sun" with no year; 1966 comes from the page title. Non-Sunday dates printed (round 7 Colon v Rosario Central 20 Apr; round 12 River v Quilmes 17 Aug; round 25 Boca v Estudiantes 19 Oct; round 32, 33, 34, 35, 36, 37, 38 mid-week/Fri/Sat dates) are staged as printed.
- Round 30 Chacarita v Quilmes: abandoned at 0-0 after 21 minutes on 2 Oct, the remaining 69 minutes played 5 Oct, final score 4-2 kept (row dated 2 Oct, note starts "continuation").
- Venues printed as "at ..." (Argentinos at Atlanta, Estudiantes at Gimnasia) are in the row notes.
- Round 30 Ferro Carril Oeste v Racing: the page prints "0 6" without a hyphen; read as 0-6, and the table check confirms it.

## Table check (rows vs printed table, every club, played/W/D/L/GF/GA and points = 2W+D)
- Before and after: all 20 clubs equal their rows on the first pass; no row was changed and no club was re-read.
- es Wikipedia table: same numbers for all 20 clubs. Order differs only inside the 27-point group: RSSSF Platense 16, Ferro 17, Colon 18; Wikipedia Colon 16, Platense 17, Ferro 18. Staged with the RSSSF order; filed as a conflict in `table_exceptions_RP-08.json` (Platense, Ferro Carril Oeste, Colon).
- Wikipedia gives 6 Dec as the season end; RSSSF prints Argentinos Juniors v Estudiantes on Thu 8 Dec. The calendar closes at the printed 08 Dec. No exception row (no points or goals differ).
- Tiebreak rule printed on the RSSSF page: points between the tied clubs, then points against the top three (art. 133.c), then goal average (art. 135). Not applied by us; the table order is as printed.

## Left
Squads and Primera B are RP-09 / RP-10. The 1966 Argentine club calendar has no printed no-match day.

## Fold (RP-08, 2026-12-06)
- `incoming/RP-08/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
