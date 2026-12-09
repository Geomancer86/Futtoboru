# RB3-ARG94R: Primera (Argentina, first level) 1994-95, 1995-96 and 1996-97 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg95.html (Primera 1994/95; Pablo Ciullini, from La Nacion and El Grafico; updated 17 Apr 2014), arg96.html (1995/96), arg97.html (1996/97; Ian King and Pablo Ciullini; updated 21 Mar 2024).
  (RSSSF names the page by the second year: arg95 = 1994/95; arg94 is 1993/94, the sister batch RB3-ARG91R.)
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers in the lane worktree, untracked). Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (every printed table re-summed from the results), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG91R)
Season keys `1994-95`, `1995-96`, `1996-97`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`relegation_table_1994-95` in the 91R shape (`pts_1992-93`, `pts_1993-94`, `pts_1994-95`, `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`; a season the club did not play is blank).
Competition slugs `argentina-primera-apertura`, `-clausura`, `-libertadores-playoff`. Stages `apertura` and `clausura` (rounds 1-19), `libertadores-playoff` (round `single`).
**Points: 2 for a win in 1994-95; 3 for a win from 1995-96 (Apertura 1995 onwards), 1 a draw** (kept as printed; the tables re-sum on those rules). The 1995-96 page says the promedios still count 2 points per win "for compatibility with earlier seasons".
Dates: 1994-95 prints `[Sep 2]` (no year, no weekday), 1995-96 prints `[Aug 4, 1995]` (year), 1996-97 prints `[Aug 23, Fri]` (weekday). Year rule as in 91R: Apertura = first year, every Clausura date = second year. 135 printed weekdays on the 1996-97 page all agree with the calendar, 0 mismatches.
Page typo: 1994-95 Clausura round 8 prints the date `[Abr 18]` (read as Apr 18).
Venue: what the page prints in `[at X]` / `[played at X]`, otherwise blank. Scorers (printed for 1995-96 and for 44 matches of the 1996-97 Apertura; none for 1994-95 and the 1996-97 Clausura) are kept in the row note as `scorers as printed: ...`.

## Files (counts)
17 files incl. this note: 8 results files (1,142 result rows), 6 league tables (120 rows), 2 promedios tables (26 rows).

| Season | Results | Tables |
|---|---|---|
| 1994-95 | Apertura 190 + Clausura 190 | Apertura 20, Clausura 20, promedios 20 |
| 1995-96 | Apertura 190 + Clausura 190 + Libertadores playoff 1 | Apertura 20, Clausura 20, promedios (last 6 teams only) 6 |
| 1996-97 | Apertura 190 + Clausura 190 + Libertadores playoff 1 | Apertura 20, Clausura 20, promedios not printed |

## Results in one line
- 1994-95: **Apertura 1994 River Plate** (31 pts, 12-7-0; title decided in round 19 v Velez 1-1, line-ups, referee and attendance printed on the page); **Clausura 1995 San Lorenzo** (30; won the title in round 19, 1-0 v Rosario Central, suspended in 89' and not continued, printed score stands).
  Libertadores 1996: River Plate and San Lorenzo; Conmebol 1995: Gimnasia LP and Rosario Central. Relegated by promedios (3 seasons): **Talleres (Cba.) and Deportivo Mandiyu**. Talleres (Cba.) had 2 points deducted in the Apertura (printed note).
- 1995-96: **Apertura 1995 Velez Sarsfield** (41 pts), **Clausura 1996 Velez Sarsfield** (40): the page prints "Cumulative table 1995/96" (Velez 81 pts). With Velez winning both, a playoff for the vacant second Libertadores place between the runners-up: Racing Club 1-0 Gimnasia y Esgrima LP after extra time
  (22 Aug 1996, at River Plate, goal 95' Delgado; 0-0 in regular time). Libertadores 1997: Velez and Racing; Conmebol 1996: Lanus and Rosario Central. Relegated by promedios: **Belgrano (Cba.) and Argentinos Juniors**; promoted Huracan (Corrientes) and Union (Santa Fe).
- 1996-97: **Apertura 1996 River Plate** (46 pts, 15-1-3), **Clausura 1997 River Plate** (41). Playoff for the second Libertadores 1998 place: Colon 1-0 Independiente (3 Dec 1997, at Lanus, goal Marcelo Saralegui); Colon join River Plate. Relegated: **Banfield and Huracan (Corrientes)**; promoted Argentinos Juniors and Gimnasia y Tiro (Salta) (printed).
  The page prints no promedios table for 1996-97 and no Libertadores/Conmebol list beyond the playoff.

## Verification (every printed table re-summed from its results)
Rule: 2 (1994-95) or 3 (1995-96, 1996-97) for a win, 1 a draw, printed deductions subtracted. W/D/L, gf, ga and points compared with each printed row (all 120 rows); home/away W/D/L compared on the two 1994-95 tables, which print them.
- All 6 tables: W/D/L, gf and ga equal for all 120 rows, and points equal for all rows except **1994-95 Apertura Talleres (Cba.)** (printed 9, results give 11: the printed 2-point deduction; row note).
- 1994-95 home/away splits all re-sum (0 exceptions). Printed goal totals equal the stored results: 443 and 446 (1994-95), 456 and 517 (1995-96); the 1996-97 page prints no goal total (stored 545 and 515).
- Each page prints a table at the top and after round 19: identical in 1994-95, 1995-96 and the 1996-97 Apertura. **The 1996-97 Clausura top table is stale** (River Plate 36-20, Velez 24-16, Ferro 23-21 against the final 37-20, 25-18, 24-22; the final-round results change exactly these); the staged table is the one printed after round 19, which re-sums.
- 1994-95 promedios: each row's three seasons sum to the printed total, matches = 38 x seasons, and the 1994-95 column equals Apertura + Clausura points of the stored tables (with the Talleres deduction), 0 differences. One printed average differs from points/matches at the third decimal (Independiente 1.106 printed, 1.1053 computed; kept as printed, `average_computed` shows the value). Page typo: "Lanus" with a grave accent.
- 1995-96 table positions are printed with ties (2, 2, 2, 5, 5...), stored as printed.
- Rows that needed a decision (all in the row note):
  - **Suspended and continued** (stored once, under the date of the continuation, first part in the note): 1995-96 Clausura Platense 3-0 Argentinos Juniors (suspended at 81', continued 18 Apr 1996; listed under 14 Apr), 1996-97 Apertura Huracan (Corrientes) v River Plate (suspended at 1-1 in 26', continued 20 Dec 1996, final 1-2; the page lists both the first part and the continuation, only the continuation counts in the printed table).
  - **Suspended or abandoned, not continued, printed score stands** (the tables re-sum with it): 1994-95 Rosario Central 0-1 San Lorenzo (89'); 1995-96 Argentinos Juniors 0-3 Huracan (89'); 1995-96 Newell's 2-0 Rosario Central (64', penalty awarded to Newell's, crowd trouble);
    1996-97 Newell's 2-0 Banfield (abandoned in 81', Banfield 6 players left), Gimnasia LP 0-2 River Plate (87'), Colon 0-6 Independiente (86'), Lanus 3-1 Velez (80').

## Notes and identity decisions
- Club ids are those used by RB3-ARG91R and the earlier batches: `club-atletico-huracan` (Huracan, Buenos Aires), `club-atletico-lanus`, `banfield-athletic-club`, `club-atletico-belgrano` (Cordoba), `deportivo-mandiyu`, `talleres-cordoba`, `club-atletico-union-santa-fe`, `estudiantes-la-plata`...
  Newly used from staging: `colon-santa-fe`, `gimnasia-y-esgrima-de-jujuy` (both staged clubs) and `huracan-corrientes` (the id RB3-ARG67F stages, Club Atletico Huracan, Corrientes, a different club from `club-atletico-huracan`). No new `-ar-unresolved` id.
- Page names: "Belgrano (Cba.)/(Córdoba)/(C)", "Gimnasia y Esgrima (Jujuy)/(J)/Jujuy", "Huracán (BA)", "Huracán (Corrientes)/Ctes", "Platense (VL)", "Independiente (A)", "Dep.Mandiyú (Ctes.)". Printed table notes (Champion, Relegated; worst average) are in the row `note`.
- 1995-96 promedios: the page prints only the last six teams (G, P, average): `relegation_table_1995-96` carries those six (pos = order printed; per-season points not printed so those columns are not in the file; printed average kept).
- Matches printed as moved ("[at ...]") keep the printed venue (e.g. Argentinos Juniors at Atlanta, Velez-host matches at other grounds).

## Gaps
- 1996-97: no promedios table, no printed goal totals, no scorers in the Clausura; 1994-95 prints no scorers. Top-scorer lists, the title-decider line-ups (printed for the six deciders), referees and tickets, attendances are not staged.
- Home/away split is checked but not a staged column; the 1995-96 and 1996-97 tables print none.
- The 1995-96 page also prints the Nacional B (second level) tables of that season; not staged (separate batch if wanted).
- Second source (es Wikipedia, El Grafico) not read.

## Fold (RB3-ARG94R, 2026-12-09)
- `incoming/RB3-ARG94R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
