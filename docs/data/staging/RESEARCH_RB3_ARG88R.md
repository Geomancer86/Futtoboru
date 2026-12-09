# RB3-ARG88R: Primera (Argentina, first level) 1988-89, 1989-90 and 1990-91 (the first Apertura/Clausura season)

## Sources
- https://www.rsssf.org/tablesa/arg89.html (Primera 1988/89; Pablo Ciullini, from El Grafico; updated 7 Oct 2026), arg90.html (1989/90; updated 1 Oct 2025), arg91.html (1990/91).
  The pages go on with second-level text (Nacional B 1990/91 on arg91 is not staged: first level only).
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). The raw HTML was decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers outside the repo).
Every score, date and venue is what the page prints. Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (every printed table re-summed from the results, see below), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG85R)
`1988-89`, `1989-90`, `1990-91` as RSSSF titles the pages. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables
`season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`; `relegation_table_*` in the 85R shape (`pts_<season>` x3, `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`);
new: `penalty_table_1988-89_argentina-primera.csv` (`season,pos,club_id,matches_drawn,won_on_pk,lost_on_pk,source`, the page's "Penalty Kicks table").
Competition slugs: `argentina-primera` (+ `-apertura`, `-clausura`, `-liguilla-pre-libertadores`, `-liguilla-clasificacion`, `-liguilla-final`, `-championship-playoff`, `_playoff` for the relegation match).
Stages: 1988-89 and 1989-90 league `league` with the round as printed (**rounds 1-19 are the Apertura tournament**, its table is printed after round 19; the 38 rounds are the Primera); 1990-91 `apertura` and `clausura`, rounds 1-19 each.
Liguillas: 1988-89 Pre-Libertadores `quarterfinal`/`semifinal`/`final` (round `leg1`/`leg2`); Clasificacion `round-1`..`round-5` and `final` (legs plus the `playoff` of 27 Jul 1989, Boca Juniors 1-2 River Plate); the match of the two Liguilla winners `final-liguillas`
(San Lorenzo v River Plate, 27 Sep and 31 Oct 1989); 1989-90 Pre-Libertadores `semifinal`/`final`; 1990-91 Pre-Libertadores `quarterfinal`/`semifinal`/`final`, and the title decider `championship-playoff`.
Penalty shoot-outs: score after 90 minutes plus note `penalties h-a (home-away as printed)`; extra time `aet`.
Dates: the pages print `[Sep 11]` (1989-90 also with weekday, 0 weekday mismatches, one with year `[Jan 26, 1990 Fri]`). Year chosen by month: Aug-Dec = first year of the key, Jan-Jul = second year, and every Liguilla/playoff section the second year
(the 1988-89 final of the two Liguillas is Sep/Oct 1989). Clausura 1991 round 13 is printed `[May 18,19]`: stored 18 May with a note on each row.

## Files (counts)
23 files incl. this note: 12 results files (1,212 result rows), 6 league tables (120 rows), 3 relegation (promedios) tables (60 rows), 1 penalty table (20 rows).

| Season | Results | Tables |
|---|---|---|
| 1988-89 | 380 league + Liguilla Pre-Libertadores 14 + Clasificacion 33 + final of the Liguillas 2 | Apertura (7 cols) 20, full 20 (printed with home/away split), promedios 20, penalty table 20 |
| 1989-90 | 380 + relegation playoff 1 (Chaco For Ever 5-0 Racing (Cba.), 25 May 1990) + Liguilla Pre-Libertadores 6 | Apertura 20, full 20, promedios 20 |
| 1990-91 | Apertura 190 + Clausura 190 + championship playoff 2 + Liguilla Pre-Libertadores 14 | Apertura 20, Clausura 20, promedios 20 (printed as "Apertura + Clausura") |

## Results in one line
- 1988-89: **Independiente** (84 pts, title in round 37 v Deportivo Armenio 3-0 at Ferro Carril Oeste). Points: **3 for a win, 2 for a shoot-out win, 1 for a shoot-out loss** (every drawn match goes to penalties; the table "D" column holds the shoot-out matches). The Apertura table (Racing Club and Boca Juniors
  39 pts) qualified two clubs for the Libertadores 1989: **Racing Club and Boca Juniors**. Liguilla Pre-Libertadores (positions 2-7 + Platense as winner of the 1987-88 Clasificacion): **San Lorenzo** (1-1, 4-0 v Boca Juniors); Liguilla Clasificacion (positions 8-20): **River Plate**
  (final v Boca Juniors 0-0, 0-0, playoff 2-1); the winners met: **River Plate** beat San Lorenzo 1-0 and 0-0 (Libertadores 1990: Independiente and River Plate). Relegated by promedios (3 seasons): **San Martin (Tucuman) and Deportivo Armenio**.
- 1989-90: **River Plate** (53 pts, 2 for a win again). Apertura (19 rounds): Independiente 26 pts. Liguilla Pre-Libertadores (Independiente = Apertura winner, Boca Juniors, Rosario Central, Deportivo Espanol = Apertura 3rd): **Boca Juniors** (1-0, 1-0 v Independiente).
  Relegated: **Instituto (Cba.)** (worst average) and **Racing (Cba.)** (lost the relegation playoff to Chaco For Ever 0-5).
- 1990-91: **Newell's Old Boys** (Apertura 1990 winner with 28; Boca Juniors won the Clausura 1991 with 32; championship playoff 1-0 and 0-1, shoot-out 3-1 for Newell's). Liguilla Pre-Libertadores: **San Lorenzo** (v Boca Juniors 1-0, 1-0). Libertadores 1992: Newell's Old Boys and San Lorenzo.
  Relegated by promedios: **Lanus and Chaco For Ever**. Nacional B 1990/91 (on the same page, second level): Quilmes promoted, with Belgrano (Cba.) through the playoff; not staged.

## Verification (every printed table re-summed from its results)
Rule used: 1988-89 3 / 2 (shoot-out win) / 1 (shoot-out loss); 1989-90 and 1990-91 2 / 1 / 0. W/D/L and home/away W/D/L, gf, ga and points were compared with each printed row.
- **1988-89**: Apertura table 20 rows and full table 20 rows: **0 differences** after the cases below; the Penalty Kicks table (matches drawn / won / lost on PK) equals the count from the results for all 20 clubs.
- **1989-90**: full table: 18 of 20 rows equal; **Boca Juniors ga 35 printed / 36 re-summed and Newell's Old Boys gf 40 / 41** (probably Newell's 1-2 Boca of round 29, "suspended in 89'; not continued", counted 0-2: a guess, not printed).
  **The Apertura table prints gf/ga that do not re-sum**: W/D/L/P are equal for all 20 clubs but gf and ga are about 5 higher than the results give (printed 478 goals in total against 383 in rounds 1-19; the printed gf and ga columns are equal to each other). Kept as printed, each row notes results vs printed. A page error; no second source.
- **1990-91**: Clausura 20 rows equal (after the Lanus-Platense case); Apertura 17 equal, three printed rows disagree with their own results: **Union (Santa Fe)** D 5 / P 13 (results D 6 / P 14; the printed W+D+L = 18 of 19 matches and its home/away split sums to D 6), **Talleres (Cba.)** L 9 (printed 7+4+9 = 20 of 19; results L 8),
  **Independiente** away D 2 (results 1; its printed home/away columns sum to 20 matches). Kept as printed, row notes give both.
- Relegation (promedios) tables: every row's three season columns sum to the printed total and points/matches equal the printed average, except **1989-90 San Lorenzo** (126/114 = 1.1053, printed 1,106; kept, note on the row). The pages label the three seasons; the Apertura+Clausura 1990-91 column equals Apertura + Clausura points (checked: Boca 51 = 19 + 32).
  1988-89 printed "San Lorenzo de Alamgro" (typo) read as San Lorenzo.
- Rows that needed a decision (all in the row note):
  - **Suspended and continued** (one match, stored once under the date of the continuation, the first part in the note): 1989-90 Instituto (Cba.) v Mandiyu (suspended at 79', 1-0, continued 24 Oct, final 2-0) and Argentinos Juniors v Boca Juniors (0-0 at 43', continued 14 Mar 1990, final 0-0); 1990-91 Velez Sarsfield v San Lorenzo (0-0 at 40', "remaining 50'" 11 Dec 1990, 0-0).
  - **Suspended, not continued, the printed score stands in the tables**: 1988-89 San Martin (Tuc.) 0-1 Boca (81'); 1989-90 Instituto 4-2 Talleres (86'; Talleres have a printed 2-point deduction), Newell's 1-2 Boca (89'); 1990-91 Newell's 4-0 Rosario Central (86'), Lanus v Platense (see below).
  - **Both teams lost the match** (printed "both teams lost the points (0-1)"): 1988-89 Newell's 0-0 Rosario Central (round 13, suspended at 22'), 1989-90 Rosario Central 1-0 Newell's (round 38, suspended at 31'), 1990-91 Boca Juniors 0-1 San Lorenzo (round 18, suspended at half time, "hooliganism by fans, which ended in a death", the table rows marked `*`).
    Stored as printed; the tables only re-sum if **each side is charged a 0-1 defeat (L, ga+1, no goals for, no points)**, which is how the notes read.
  - **Awarded to one side**: 1988-89 Racing Club 0-0 Boca Juniors (round 19, suspended at 45'; "Racing Club lost the points (0-1)") stored as the awarded 0-1 with the played score in the note.
  - **Printed deductions** (kept as printed with a note on the row; the tables are printed with them already applied): 1988-89 Racing Club, Newell's and Rosario Central 2 points each, San Martin (Tuc.) 2; 1989-90 Talleres (Cba.), Rosario Central and Newell's 2 each. The page does not say why.
  - **Lanus 0-0 Platense (Clausura 1991, round 15, "suspended in 46'; not continued")**: the printed Clausura table only re-sums if the match counts as a 0-1 away win for Platense (the page prints no award): stored as printed 0-0 with the note.
  - **Rosario Central 1-1 Instituto (1988-89 round 12)** is the only drawn match of the season printed without a shoot-out score; the printed points and the Penalty Kicks table (Rosario Central 7 won / 9 lost on PK, 16 drawn; Instituto 1 / 8) only re-sum if Rosario Central won it: stored 1-1, note "inferred, not printed".
  - Matches in the Primera 1988-89 with two printed data on one line, e.g. `[3]0-0[1]` = shoot-out 3-1 (home-away). In the 1990-91 championship playoff the page prints `[1]1-0[3]`: shoot-out Boca 1, Newell's 3.
  - Liguilla tie-breaks (1988-89, printed): ties are decided on match points (3 a win); when level, goal difference, then position in the championship: Argentinos Juniors (2-1) River Plate, Gimnasia y Esgrima LP (4-2) Ferro Carril Oeste, Boca Juniors (2nd) over Platense (15th), Newell's Old Boys (12th) over Mandiyu (14th): notes on the second-leg rows.
    1990-91 semifinals Racing Club [2]0-0[4] Boca and San Lorenzo [4]0-0[1] River Plate went to shoot-outs.
  - Page typo `[at Ferro Carril Oeste}` (Clausura 1991 round 14 San Lorenzo v Lanus) read as a venue.

## Notes and identity decisions
- Club ids: all staged/core ids already used by RB3-ARG85R (`club-atletico-independiente`, `racing-club-avellaneda`, `racing-cordoba-1965`, `deportivo-mandiyu`, `deportivo-espanol-buenos-aires`, `club-atletico-san-martin-tucuman`, `chaco-for-ever`, `club-atletico-huracan`, `club-atletico-lanus`, `club-atletico-union-santa-fe`...)
  and the 85R `-ar-unresolved` id `deportivo-armenio-ar-unresolved` (the same club). 24 clubs in all; no new `-ar-unresolved` id. "Dep. Armenio" = Deportivo Armenio, "Mandiyu (Ctes.)" = Deportivo Mandiyu (Corrientes), "Racing (Cba.)" = Racing (Cordoba), "Instituto (Cba.)" = Instituto Atletico Central Cordoba.
- Printed notes of the tables (champion, Liguilla Pre-Libertadores, Liguilla Clasificacion, Relegated, Relegation Playoff, "1 Apertura 1989") are in the row `note`; goals scored, line-ups, referee and attendance of the deciders are not staged (no column).
- The Libertadores places printed on each page are in "Results in one line".

## Gaps
- Scorers of every match (printed on 1990-91 and the Liguillas), top-scorer lists, line-ups/referees/tickets of the deciders (1988-89 Independiente v Armenio, 1990-91 Newell's v Boca), venues where RSSSF prints none, attendances.
- 1988-89 and 1989-90 pages print no separate Clausura table (the second half is the full table minus the Apertura): not derived.
- Nacional B (second level) of 1990/91 on arg91 and the 2nd-level seasons on arg89/arg90 links: not staged.
- The relegation-average pages print the promedios only as a total; the 1990-91 column is the sum of Apertura and Clausura points.
- Second source (es Wikipedia, El Grafico, Solo Futbol) not read; the page inconsistencies listed above have no second source to settle them.

## Fold (RB3-ARG88R, 2026-12-09)
- `incoming/RB3-ARG88R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
