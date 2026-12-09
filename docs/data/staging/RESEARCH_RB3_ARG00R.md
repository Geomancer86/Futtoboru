# RB3-ARG00R: Primera (Argentina, first level) 2000-01, 2001-02 and 2002-03 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg01.html (Primera 2000/01; Javier Roimiser; page updated 30 Jul 2001), arg02.html (2001/02; updated 11 Aug 2002) and arg03.html (2002/03; updated 17 Mar 2004).
  (RSSSF names the page by the second year, as in RB3-ARG94R and RB3-ARG97R: arg01 = 2000/01.)
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers in the lane worktree `.scratch/`, untracked). Page-footer contact details (emails) are not staged (checked: no `@` in any file).
Confidence: high for the numbers (every printed half table re-summed from the results), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG97R)
Season keys `2000-01`, `2001-02`, `2002-03`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`relegation_table_<season>` in the 97R shape (`pts_<season>` columns for the three seasons the page prints, blank when the club did not play; `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`).
Competition slugs `argentina-primera-apertura`, `-clausura`, `-promotion-relegation-playoff` (stage `promotion-relegation-playoff`, rounds `first-leg`/`second-leg`), and new here `league_table_<season>_argentina-primera-general.csv`
(the printed General/Aggregate Table, Apertura + Clausura, same columns as a half table) plus `qualification_table_<season>_argentina-primera-<slug>.csv` in the 97R shape (`season,pos,club_id,points,goal_difference_tiebreak,qualified,note,source`).
Because these pages print one General Table with qualification markers (not a separate qualifying table), the qualification files list only the qualified clubs (`qualified=yes`), with `pos` and `points` of the General Table and the printed route in `note`; `goal_difference_tiebreak` is blank.
Points: 3 for a win, 1 a draw, throughout; the pages print no points system and every half table re-sums on 3-1-0. Printed deductions are subtracted and flagged.
Dates: the pages print `[Aug 22]` (month and day only; no year, no weekday), so no weekday check exists. Year rule as in 94R/97R: Apertura = first year (Jul-Dec; Jan-Jun = second year, the matches played after New Year), every Clausura date and the playoffs = second year.
Venue: none of the three pages prints a venue (`[at X]`); the column is blank. Scorers are printed for nearly every match of all six halves and kept in the row note as `scorers as printed: ...` (1,036 of the 1,140 league matches carry them; the rest are goalless draws or unprinted).

## Files (counts)
27 files incl. this note: 9 results files (1,152 result rows), 9 league tables (180 rows), 3 promedios tables (60 rows), 5 qualification tables (27 rows).

| Season | Results | Tables |
|---|---|---|
| 2000-01 | Apertura 190 + Clausura 190 + third/fourth playoff 4 | Apertura 20, Clausura 20, General 20, promedios 20; Mercosur 2000 (as printed) 6, Libertadores 2001 5 |
| 2001-02 | Apertura 190 + Clausura 190 + third/fourth playoff 4 | Apertura 20, Clausura 20, Aggregate 20, promedios 20; Libertadores 2003 4 |
| 2002-03 | Apertura 190 + Clausura 190 + relegation playoff 4 | Apertura 20, Clausura 20, General 20, promedios 20; Sudamericana 2003 7, Libertadores 2004 5 |
Total result rows 1,152 (1,140 league + 12 playoff), table rows 240 (180 half/general + 60 promedios), qualification rows 27.

## Results in one line
- 2000-01: **Apertura 2000 Boca Juniors** (41 pts, 12-5-2), **Clausura 2001 San Lorenzo** (47, 15-2-2); General Table San Lorenzo 81, River Plate 78, Boca Juniors 71. Los Andes had 3 points deducted in the Clausura (printed `[*]`, no reason printed).
  Printed footnotes: `[1]` "Qualified to Copa Mercosur 2000" (San Lorenzo, River Plate, Boca Juniors, Talleres (Cba.), Velez Sarsfield and, 15th, Independiente) and `[2]` "Qualified to Copa Libertadores 2001" (the first five); "Boca Juniors qualified as holders". The years in these two labels look off by one (page typo?); kept as printed.
  Relegated directly (promedios 98/99-00/01): **Almagro and Los Andes**. Third/fourth promotion-relegation playoff: Belgrano (Cba.) 0-1, 1-0 Quilmes (agg 1-1, "Belgrano qualified as First Level team"), Instituto (Cba.) 0-0, 1-1 Argentinos Juniors ("Argentinos Juniors qualified as First Level team"); "No teams promoted or relegated" by the playoffs.
- 2001-02: **Apertura 2001 Racing Club** (42, 12-6-1), **Clausura 2002 River Plate** (43, 13-4-2); Aggregate River 84, Racing 71, Boca 68, Gimnasia LP 64 (these four `[*]` qualified to Libertadores 2003). The Apertura ended in Feb 2002 (rounds 19 on 1 and 5 Feb), the Clausura began in Feb.
  Relegated directly: **Argentinos Juniors and Belgrano (Cba.)**. Playoff: Huracan (Tres Arroyos) 1-2, 1-1 Lanus (Lanus through), Gimnasia (Entre Rios, Concepcion del Uruguay) 3-1, 0-3 Union (SF) (agg 4-3, Union through); "No teams promoted or relegated".
- 2002-03: **Apertura 2002 Independiente** (43, 13-4-2), **Clausura 2003 River Plate** (43, 13-4-2). General Table: River Plate 79 and Boca Juniors 79 (printed in that order; no tiebreak printed).
  Printed qualifiers: Copa Sudamericana 2003 (San Lorenzo as holders, River Plate and Boca Juniors by invitation, Velez, Rosario Central, Independiente, Colon (SF)); Libertadores 2004 (Boca as holders, Independiente as Apertura champions, River as Clausura champions, Velez and Rosario Central by General Table position).
  Relegated directly: **Union (SF) and Huracan**. Relegation playoff: Argentinos Juniors 0-1, 0-2 Nueva Chicago (Nueva Chicago through), San Martin (Mendoza) 0-1, 0-1 Talleres (Cba.) (Talleres through); "No teams promoted or relegated".

## Verification (every printed table re-summed from its results)
Rule: 3 for a win, 1 a draw, printed deductions subtracted. W/D/L, gf, ga and points compared with each printed row (all 120 half-table rows).
- Every half has exactly 190 matches, 10 in each of its 19 rounds. Each page prints the table at the top and after round 19: identical in all six halves.
- Half tables: 118 of 120 rows equal on every column; points equal except the one printed deduction (2000-01 Clausura Los Andes: results re-sum to 21, printed 18, footnote "[*] 3 points deducted"). The two other exceptions are goals only, both **2001-02 Apertura**:
  Chacarita Juniors printed 24-22, the results give 28-24; Banfield printed goals against 25, results 24 (the printed column totals are 524 for and 527 against; the stored results balance at 528-528 and every other row agrees, so these are printed-row typos, kept as printed and flagged in the rows).
- Stored goals: 2000-01 506 and 529; 2001-02 528 and 462; 2002-03 514 and 469.
- General/Aggregate tables re-summed against Apertura + Clausura: 7 of 60 rows differ, all page typos kept as printed and flagged in the row note: 2000-01 Colon (SF) gf 51 (halves 50), Newell's Old Boys ga 50 (51), Lanus gf 53 (52);
  2001-02 Racing Club ga 35 (34), Rosario Central gf 28 (halves give 38); 2002-03 Nueva Chicago 48-61 (halves 49-62), Union (SF) lost 17 (halves give 18, 10-10-18).
- Promedios: matches = 38 x seasons in all rows; RSSSF truncates the printed average at the third decimal (e.g. 2.0526 printed 2.052), so a difference below 0.001 is not flagged. Row exceptions (all kept as printed, in the `status` column):
  - 2000-01: River Plate 1998-99 column 58, but the staged 1998-99 Apertura + Clausura tables (RB3-ARG97R) give 59.
  - 2001-02: Boca Juniors columns 74+71+68 = 213, printed total 214; Racing Club 45+40+68 = 153, printed 156 (the 2001-02 column 68 vs 71 in the table); Estudiantes (LP) 146 vs 149 (column 51, table 54); Union (SF) 134 vs 135 (column 38, table 39); Belgrano (Cba.) 117 vs 120 (column 41, table 44). The totals and averages follow the table points; the columns carry the typos.
  - 2002-03: the same three 2001-02 columns (Racing 68, Estudiantes (LP) 51, Union (SF) 38) are repeated; all other columns match the staged tables.
- Rows that needed a decision (all in the row note):
  - **Abandoned and continued** (stored once, under the date of the continuation, first part and its scorers in the note): 2000-01 Apertura Racing-Argentinos Jrs (0-0 at 47', continued 6 Oct), Estudiantes LP-Newell's (0-0 at 41', continued 14 Nov; the continuation line prints no "remaining" comment), Lanus-Racing, River-Newell's, Huracan-Belgrano (three rain abandonments of 11 Nov, continued 6 Dec);
    2001-02 Apertura Colon (SF)-Nueva Chicago (1-0 at 11', continued 12 Sep), Clausura San Lorenzo-Argentinos Jrs (0-1 at 48', continued 24 Apr); 2002-03 Apertura Banfield-Lanus (0-0 at 8', continued 2 Oct), Nueva Chicago-Estudiantes LP (1-0 at 48', continued 26 Nov), Clausura Huracan-Olimpo (BB) (0-0 at 75', continued, see below).
  - **Abandoned, printed score stands** ("score allowed to stand"; tables re-sum with it): 2000-01 Apertura Racing 0-2 Independiente (81', printed as an `abd` line with the score in the comment), Clausura San Lorenzo 2-1 Union (86') and Los Andes 3-2 Gimnasia LP (90');
    2001-02 Clausura Independiente 0-4 Huracan (61'), Gimnasia LP 0-1 River (89'), Newell's 0-2 Union (SF) (90'), Nueva Chicago 2-1 Belgrano (Cba.) (90'); 2002-03 Apertura Banfield 5-0 River (66'), Huracan 0-4 San Lorenzo (81'), Clausura Union (SF) 1-3 Nueva Chicago (87', page typo "Socre Allowed to stand").
  - **Awarded** (the printed line has `awd`; the award is stored, as the printed tables count it): 2000-01 Clausura Huracan v Los Andes (abandoned 2-1 at 76', awarded 2-0, 4 Mar 2001); 2001-02 Clausura Racing Club v Boca Juniors (abandoned 2-1 at 89', awarded 2-0, 20 Apr 2002).
  - **Postponed**: 2000-01 Apertura round 14 prints `Independiente ppd Boca Juniors` ("Postponed because of rain", 11 Nov); the match is printed with its score in the same round, so the `ppd` line is not a row.
  - **Date check**: 2002-03 Clausura round 19 Huracan 0-1 Olimpo (BB) is printed under `[Nov 11]`, 128 days after the abandoned first part (6 Jul 2003) and after the printed table; stored as printed (2003-11-11 by the Clausura year rule), flagged in the row (possibly a typo for another month).
  - Printed `?????` in a scorer line (2002-03 Clausura round 1, Newell's 2-2 River Plate) kept as printed.
- Page layout glitches handled: a date heading broken over two lines (`[Feb 16` / `]Newell's...`), scorers and the next date heading on one line (`[Domínguez - Rosales][Aug 25]`), scorer comments and "Awarded 2-0]" split over two lines.

## Notes and identity decisions
- Club ids are those of RB3-ARG94R/97R and earlier batches: `club-atletico-huracan`, `club-atletico-lanus`, `banfield-athletic-club`, `club-atletico-belgrano` (Cordoba), `talleres-cordoba`, `club-atletico-union-santa-fe`, `colon-santa-fe`, `estudiantes-la-plata`, `gimnasia-y-esgrima-la-plata`, `quilmes-cricket-club`, `instituto-atletico-central-cordoba`, `club-almagro`, `chacarita-juniors`.
  From staging/core without precedent in the sister batches: `club-atletico-los-andes` (Los Andes, Lomas de Zamora), `nueva-chicago`, `arsenal-de-sarandi` ("Arsenal"; not the `arsenal-ar-unresolved` of the 1987 interior batch, a different club), `club-atletico-olimpo` (Olimpo, Bahia Blanca), `club-atletico-san-martin-mendoza` ("San Martin (Mza)").
  New ids following the `-ar-unresolved` convention: `huracan-tres-arroyos-ar-unresolved` ("Huracan (TA)", the 2001-02 playoff side; no club record staged); `gimnasia-y-esgrima-concepcion-del-uruguay-ar-unresolved` ("Gimnasia (ER)") already exists from RB3-ARG85R.
- Page names: "Belgrano Cba/(Cba)/(Cordoba)", "Colon SF/(SF)/(Santa Fe)", "Gimnasia LP/(LP)/(La Plata)", "Newell's O.B./O. B./Old Boys", "Argentinos Jrs", "Chacarita Jrs", "Olimpo (BB)/(Bahia Blanca)", "Huracan" (Buenos Aires; "Huracan (TA)" = Tres Arroyos), a typo "Indpendiente" (2002-03 table). All mapped by name; no ambiguity inside a page.
- Playoff team names printed in capitals are the side that went through; kept in the row note. The "NB" lines of 2000-01 (Belgrano v Quilmes, Argentinos v Instituto) are consistent with the playoff rows.
- The 2000-01 promedios heading reads "Relegation Table (Apertura + Clausura) (Remaining 1 Round)" although all rows show 114 matches; the heading is copied into the `status` column of those rows.

## Gaps
- No attendances, referees, venues or line-ups; top-scorer lists (printed per half and not staged), home/away splits and the second-level tables are not staged. The relegation playoffs' opponents come from Nacional B (second level), whose tables sit on separate RSSSF pages (arg01 2nd level etc., not read): Quilmes, Instituto (Cba.), Huracan (TA), Gimnasia (ER) and San Martin (Mza) are staged by name only.
- The page prints no reason for the Los Andes deduction, nor the two goal-total discrepancies' source; second source (es Wikipedia, El Grafico) not read, so the printed typos listed above are flagged, not corrected.
- Not staged: no reading of "Copa Mercosur 2000" label (2000-01) against the real tournament year.

## Fold (RB3-ARG00R, 2026-12-09)
- `incoming/RB3-ARG00R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
