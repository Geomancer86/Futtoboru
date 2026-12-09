# RB3-ARG91R: Primera (Argentina, first level) 1991-92, 1992-93 and 1993-94 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg92.html (Primera 1991/92; Pablo Ciullini, from La Nacion and El Grafico; updated 10 Apr 2014), arg93.html (1992/93; updated 11 Aug 2026), arg94.html (1993/94; updated 1 Oct 2025).
  (RSSSF names the page by the second year: arg92 = 1991/92. arg91 is 1990/91, the sister batch RB3-ARG88R.)
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers outside the repo). Every score, date and venue is what the page prints. Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (every printed table re-summed from the results), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG88R)
Season keys `1991-92`, `1992-93`, `1993-94`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`relegation_table_*` in the 88R shape (`pts_<season>` x3, `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`; a season the club did not play is blank).
Competition slugs `argentina-primera-apertura`, `-clausura`, `-championship-playoff`, `-liguilla-pre-libertadores`. Stages `apertura` and `clausura` (rounds 1-19 each); points 2 for a win, 1 a draw.
Dates: the pages print `[Sep 10]` (1992-93 and 1993-94 also with weekday, 1993-94 one with a year, `[Apr 29, 1993 Thu]`). Year: Apertura Aug-Dec = first year, Jan-Jul = second; **every Clausura date is the second year** (the 1994 Clausura runs to 28 Aug 1994 and the 1993
Clausura to 1 Aug 1993; the 117 and 96 printed weekdays all agree with the calendar on that rule, 0 mismatches). 1991-92 prints no weekdays. Liguilla/playoff 1991-92: all 1992.
Penalty shoot-out: score after 90 minutes plus note `penalties h-a (home-away as printed)`; extra time `aet`.

## Files (counts)
18 files incl. this note: 9 results files (1,151 result rows), 6 league tables (120 rows), 3 relegation (promedios) tables (60 rows).

| Season | Results | Tables |
|---|---|---|
| 1991-92 | Apertura 190 + Clausura 190 + championship playoff 3 + Liguilla Pre-Libertadores (Octogonal) 8 | Apertura 20, Clausura 20, promedios 20 |
| 1992-93 | Apertura 190 + Clausura 190 | Apertura 20, Clausura 20, promedios 20 |
| 1993-94 | Apertura 190 + Clausura 190 | Apertura 20, Clausura 20, promedios 20 |

## Results in one line
- 1991-92: **Apertura 1991 River Plate** (31 pts); **Clausura 1992 Newell's Old Boys** (29). Positions 2-5 of the Apertura and 3, 6, 7, 9 of the Clausura went to the **Octogonal** (printed: Boca, San Lorenzo, Velez, Gimnasia LP, Dep. Espanol, Platense, Racing, Huracan).
  The two champions played a **three-leg playoff** (12, 19 and 26 Jul 1992: 0-0, River 1-0, River 3-2): **River Plate** are the champions of the season. Octogonal: Velez Sarsfield (3-0 v Gimnasia LP in the final); the final between the playoff loser and the Octogonal winner
  (2 Aug 1992): Newell's Old Boys 1-0 Velez. Libertadores 1993: River Plate and Newell's Old Boys; Conmebol 1992: Boca (resigned, replaced by Dep. Espanol), Gimnasia LP, Velez. Relegated by promedios (3 seasons): **Union (Santa Fe) and Quilmes** (Quilmes: 2 points deducted in the Clausura).
- 1992-93: **Apertura 1992 Boca Juniors** (27 pts, title in round 19 v San Martin (Tuc.) 1-1; River Plate and San Martin (T) 2 points deducted); **Clausura 1993 Velez Sarsfield** (27; Rosario Central 2 points deducted). No playoff is printed: each tournament is the page's champion;
  Libertadores 1994: Boca Juniors and Velez Sarsfield; Conmebol 1993: Dep. Espanol, Huracan, San Lorenzo. Relegated by promedios: **Talleres (Cba.) and San Martin (Tucuman)**.
- 1993-94: **Apertura 1993 River Plate** (24 pts); **Clausura 1994 Independiente** (26). No playoff and no Liguilla printed; Libertadores 1995: River Plate and Independiente; Conmebol 1994: Huracan, Lanus, San Lorenzo. Relegated by promedios: **Estudiantes LP and Gimnasia y Tiro (Salta)**.
  The page notes Argentinos Juniors played at home in Mendoza that season.

## Verification (every printed table re-summed from its results)
Rule used: 2 for a win, 1 a draw, 0 a loss, printed deductions subtracted. W/D/L, home/away W/D/L, gf, ga and points compared with each printed row. The page prints each table twice (top of the tournament and after round 19): the two copies are identical (checked).
- All 6 tables: W/D/L, gf, ga and points equal for all 120 rows. **Three rows' home/away split does not re-sum** (totals do): 1992-93 Apertura Newell's Old Boys (printed home 2-5-3, results 2-3-5), 1993-94 Apertura Boca Juniors (home 7-1-1, results 7-2-1) and Gimnasia y Esgrima LP
  (printed 5-4-1 home, results 5-3-1; the Boca 1-1 Gimnasia match of round 19 is the swapped one). Kept as printed, row notes. The split is not a column of the staged table.
- Printed goal totals equal the sum of the stored results in all six tournaments (366, 371, 398, 389, 408, 421); the Liguilla "Goals: 18" equals the 18 goals of the 11 playoff/Octogonal matches.
- Relegation (promedios) tables: every row's three columns sum to the printed total, and total / matches equals the printed average (3 decimals); the latest season's column equals Apertura + Clausura points of the stored tables (checked, with deductions). 1993 and 1994 print "Lanus" as "Lanus" with a grave accent (typo, read as Lanus).
- Rows that needed a decision (all in the row note):
  - **Awarded points** (stored as the awarded score, the played score in the note; the tables only re-sum that way): 1991-92 Racing Club 0-0 River Plate (round 3, suspended at 73' for the aggression to River's goalkeeper; "River won the points (0-1)");
    1992-93 Clausura: Velez 1-1 Boca awarded 1-0 (round 4), Talleres (Cba.) 2-2 River suspended at 72', awarded River 0-2 (round 16), Newell's 0-1 Talleres awarded 1-0 (round 17), Talleres 1-0 Gimnasia LP awarded 0-1 (round 18). The page lists these in the table notes ("later ... won the points").
  - **Suspended and continued** (one match, stored once under the date of the continuation, the first part in the note): 1991-92 Quilmes v Ferro Carril Oeste (82', 0-0, continued 24 Jun), 1992-93 Newell's v Lanus (52', 2-1, continued 13 Dec, final 2-3) and Argentinos Juniors v River Plate (45', 0-1, continued 29 Apr 1993, final 1-1), 1993-94 Belgrano (Cba.) v Huracan (33', 1-0, continued 17 Oct).
  - **Suspended, not continued, printed score stands**: 1991-92 Talleres (Cba.) 1-0 Velez (88'), Newell's 1-0 Rosario Central (88'); 1992-93 San Lorenzo 1-0 Lanus (79').
  - **Printed deductions** (the tables are printed with them applied): 1991-92 Clausura Quilmes 2; 1992-93 Apertura River Plate and San Martin (Tuc.) 2 each, Clausura Rosario Central 2. The page does not say why.
  - 1991-92 Octogonal quarterfinal Boca Juniors 2-0 San Lorenzo is marked "(aet)"; the semifinal Velez v Dep. Espanol 1-1 went to penalties 4-2.

## Notes and identity decisions
- Club ids are those staged/core ids already used by RB3-ARG88R and RB3-ARG85R: `club-atletico-huracan`, `club-atletico-lanus`, `club-atletico-union-santa-fe`, `deportivo-mandiyu`, `deportivo-espanol-buenos-aires`, `club-atletico-independiente`... Newly used from staging/core: `quilmes-cricket-club` (Quilmes Atletico Club, the staged id), `banfield-athletic-club`,
  `club-de-gimnasia-y-tiro` (Salta, 1993-94), `club-atletico-belgrano` (Belgrano, Cordoba), `club-atletico-san-martin-tucuman`. No new `-ar-unresolved` id.
- Printed table notes (Champion, to Octogonal Tournament, Relegated; worst average, deductions) are in the row `note`. Page names: "Dep. Mandiyu (Ctes.)", "Belgrano (Cba.)", "Talleres (Cba.)", "Gimnasia y Esgrima (LP)", "Union (Sta Fe)", "San Martin (Tuc.)".
- The championship playoff and the Octogonal are on the 1991-92 page under "Liguilla Pre Libertadores tournament": the Champions legs are in `results_1991-92_argentina-primera-championship-playoff.csv` (stage `championship-playoff`, `leg1`..`leg3`), the Octogonal in `results_1991-92_argentina-primera-liguilla-pre-libertadores.csv`
  (`quarterfinal`, `semifinal`, `final`, and `final-champion-octogonal` for the match of 2 Aug 1992), round `single`.

## Gaps
- Scorers (printed for the 1991-92 playoffs and the title deciders), top-scorer lists, line-ups, referee and tickets of the title deciders (1992-93 Boca v San Martin (Tuc.), 1993 Velez v Estudiantes LP, 1993-94 finals), attendances, venues where RSSSF prints none.
- Home/away split of the tables is not staged (only checked).
- Second level and third level of the three seasons (separate RSSSF pages) are not staged; the 1993-94 page and the others print no Nacional B / promotion playoff on the first-level page.
- Second source (es Wikipedia, El Grafico, Solo Futbol) not read; no printed-table inconsistency beyond the three home/away splits.

## Fold (RB3-ARG91R, 2026-12-09)
- `incoming/RB3-ARG91R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
