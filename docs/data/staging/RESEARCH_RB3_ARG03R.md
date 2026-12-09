# RB3-ARG03R: Primera (Argentina, first level) 2003-04, 2004-05 and 2005-06 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg04.html (Primera 2003/04; Javier Roimiser; updated 28 Sep 2004), arg05.html (2004/05; updated 2 Aug 2005) and arg06.html (2005/06; updated 5 Aug 2006). RSSSF names the page by the second year, as in RB3-ARG00R.
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers in the lane worktree `.scratch/`, untracked). Page-footer contact details (emails) are not staged (checked: no `@` in any file).
Confidence: high for the numbers (every printed half table re-summed from the results), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG00R)
Season keys `2003-04`, `2004-05`, `2005-06`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`relegation_table_<season>` in the 00R shape (`pts_<season>` columns for the three seasons the page prints; `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`);
`league_table_<season>_argentina-primera-general.csv` (the printed General Table 2003-04 and Aggregate Table 2005-06, Apertura + Clausura; 2004-05 prints none) and `qualification_table_<season>_argentina-primera-<slug>.csv` (only the qualified clubs, `qualified=yes`, pos/points of the General Table, route in `note`).
Competition slugs `argentina-primera-apertura`, `-clausura`, `-promotion-relegation-playoff` (rounds `first-leg`/`second-leg`). One extra file: `relegation_table_2005-06_argentina-primera-after-apertura.csv` (the page prints a promedios table "at end of Apertura" as well as the final one).
Points: 3 for a win, 1 a draw. Printed deductions and awards are kept as printed, with notes.
Dates: the pages print `[Aug 22]` (month and day only), so no weekday check. Year rule as in 00R: Apertura = first year for Jul-Dec and second year for Jan-Jun; every Clausura date and the playoffs = second year.
Venue: printed only in 2005-06 Clausura, as a `[at X]` comment on six matches (Tiro Federal's "at Newell's", Estudiantes' "at Quilmes"; kept as printed in `venue`, also in the note). Scorers are printed for every match that has goals: 1012 of the 1,140 league matches carry `scorers as printed:` (the rest are goalless draws); 2004-05 and 2005-06 print full names and minutes (2004-05) or surnames only (2005-06), kept verbatim.

## Files (counts)
25 files incl. this note: 9 results files (1,152 result rows: 1,140 league + 12 playoff), 8 league tables (160 rows: 6 half + 2 general), 4 promedios tables (80 rows), 4 qualification tables (23 rows).

| Season | Results | Tables |
|---|---|---|
| 2003-04 | Apertura 190 + Clausura 190 + relegation playoff 4 | Apertura 20, Clausura 20, General 20, promedios 20; Sudamericana 2004 6, Libertadores 2005 5 |
| 2004-05 | Apertura 190 + Clausura 190 + promotion/relegation playoff 4 | Apertura 20, Clausura 20, promedios 20 (no General table, no qualifiers printed) |
| 2005-06 | Apertura 190 + Clausura 190 + promotion/relegation playoff 4 | Apertura 20, Clausura 20, Aggregate 20, promedios 20 (+ 20 after the Apertura); Libertadores 2007 5, Sudamericana 2006 7 |

## Results in one line
- 2003-04: **Apertura 2003 Boca Juniors** (39 pts, 11-6-2), **Clausura 2004 River Plate** (40, 12-4-3); General Table Boca 75, River 66, Banfield 64, San Lorenzo 61, Quilmes 60. Chacarita Juniors had 3 points deducted in the Apertura (printed `[*]`, no reason printed).
  Qualified (printed): Sudamericana 2004: River and Boca by invitation, Banfield, San Lorenzo, Quilmes, Arsenal; Libertadores 2005: Boca (Apertura champions), River (Clausura champions), Banfield, San Lorenzo, Quilmes (General Table position).
  Relegated directly: **Chacarita Juniors and Nueva Chicago**. Relegation playoff (third and fourth of the promedios): Huracan (Tres Arroyos) 2-1, 3-2 Atletico de Rafaela and Argentinos Juniors 2-1, 2-1 Talleres (Cba.); printed "Promoted: Argentinos Juniors and Huracan (Tres Arroyos); Relegated: Talleres (Cordoba) and Atletico de Rafaela". The page also prints, under the Clausura table, "Relegated: Chacarita Juniors and Nueva Chicago; Promoted: Instituto (Cordoba) and Almagro" (the second-level movers; not staged as rows).
- 2004-05: **Apertura 2004 Newell's Old Boys** (36, 10-6-3), **Clausura 2005 Velez Sarsfield** (39, 11-6-2). No General table or qualification list on the page.
  Relegated directly (promedios of 2002-03, 2003-04, 2004-05; the page prints Pts/Pd/Avg only): **Almagro and Huracan (Tres Arroyos)**. Playoff: Atletico Rafaela 2-1, 0-3 Argentinos Juniors; Huracan (BA) 1-2, 0-1 Instituto; printed "Argentinos Juniors and Instituto remain at 1st level".
- 2005-06: **Apertura 2005 Boca Juniors** (40, 12-4-3), **Clausura 2006 Boca Juniors** (43, 13-4-2); Aggregate Boca 83, Gimnasia (LP) 69, River 59, Banfield 59, Velez 58 (these five "Libertadores 2007 and Sudamericana 2006"), Lanus 58 and San Lorenzo 56 ("Sudamericana 2006").
  Relegated directly: **Instituto (Cordoba) and Tiro Federal**. Playoffs: Huracan (BA) 1-1, 2-2 Argentinos Juniors (Argentinos "win their tie on better season record, ie playing in a higher division" and stay up), Belgrano 2-1, 2-1 Olimpo (Bahia Blanca) ("Olimpo relegated, Belgrano promoted").

## Verification (every printed table re-summed from its results)
Rule: 3 for a win, 1 a draw, printed deductions subtracted, printed awards counted. W/D/L, gf, ga and points compared with each printed row (all 120 half-table rows, both copies of each table the page prints are identical).
- Every half has exactly 190 matches, 10 in each of its 19 rounds (continuations stored under the round of the first part).
- Half tables: 120 of 120 rows equal on every column. The only point difference is the printed deduction (2003-04 Apertura Chacarita Juniors: results re-sum to 24, printed 21, footnote "[*] 3 points deducted"; the printed General Table row, 38, also carries it).
  The 2004-05 Clausura Almagro row re-sums only with the double defeat described below (printed NB: "2 more losses than wins and overall goal difference -3 due to award of Almagro vs Boca in round 19").
- General/Aggregate tables re-summed against Apertura + Clausura: 3 of 40 rows differ, kept as printed and flagged: 2003-04 San Lorenzo points 61 (17-11-10 gives 62, halves give 62); 2005-06 River Plate printed 37 played, 16-11-10, 67-45, 59 (halves 38, 17-11-10, 70-45, 62) and Quilmes printed 37 played, 9-12-16, 35-52, 39 (halves 38, 9-12-17, 35-55, 39): the Aggregate leaves out the awarded Quilmes-River 0-3 for both clubs while the Clausura table and the final promedios (River 62) count it.
- Promedios: matches = 38 x seasons in every row (2005-06 interim: 19 per season in the Apertura). Averages re-computed (RSSSF truncates, the page prints three decimals; four in 2005-06). Per-season columns compared with the staged half tables of this batch and with RB3-ARG00R (2001-02, 2002-03): all agree except the three rows flagged in `status`:
  2003-04 San Lorenzo 2003-04 column 61 (the table typo above); Racing Club 2001-02 column 68 and Estudiantes (LP) 2001-02 column 51, which are the same page typos RB3-ARG00R already flagged (tables give 71 and 54). 2004-05 (Pts only, no columns): all 20 totals equal the sum of the staged 2002-03, 2003-04, 2004-05 table points.
- Rows that needed a decision (all in the row note):
  - **Abandoned and continued** (stored once under the date of the continuation, first part and its scorers in the note, round of the first part): 2003-04 Apertura Estudiantes (LP) 0-0 Atletico de Rafaela (0-0 at 57', first part 26 Nov 2003, continued 24 Feb 2004, "Remaining 33'"); 2004-05 Clausura Banfield 1-0 Instituto (0-0 at 78', light failure, first part 11 Feb 2005, continued 22 Mar); 2005-06 Clausura Independiente 1-2 Banfield (1-2 at 80', first part 26 Mar 2006, continued 10 May, "remaining 10+3', behind closed doors").
  - **Abandoned, printed score stands**: 2003-04 Apertura Boca Juniors 2-0 Chacarita Juniors (68', "Awarded 2-0"); 2005-06 Clausura Racing Club 0-2 Independiente (90+1', "score stood").
  - **Awarded** (printed `awd`; the award is stored, as the printed tables count it): 2005-06 Clausura Colon 0-3 Velez (abandoned at 1-3 in 90'), Velez 0-3 Boca Juniors (abandoned at 2-3 in 87'), Quilmes 0-3 River Plate (abandoned at 1-3 in 67').
  - **Double defeat**: 2004-05 Clausura round 19 Almagro v Boca Juniors, abandoned at 3-2 (pitch invasion), "awarded 2-3 loss to Boca and 0-2 loss to Almagro". A row holds one score, so it stores the score at abandonment (3-2) and the note says that the printed table counts a defeat for both: Boca Juniors 2-3, Almagro 0-2 (this makes the Almagro and Boca rows re-sum). A consumer must apply the note; do not read the row as an Almagro win.
  - **Rescheduled matches printed under their own dates**: 2003-04 Apertura round 16 River Plate 3-1 Racing Club on 3 Jun 2004 and round 19 Atletico de Rafaela 1-2 River Plate on 3 Mar 2004 (both flagged `date check`).
  - Bracket glitches kept visible: three scorer blocks lost a bracket on the page (2003-04 Apertura San Lorenzo 2-0 Olimpo, 2004-05 Apertura Huracan (TA) 0-1 Velez, Velez 1-1 Arsenal), noted in the row.

## Notes and identity decisions
- Club ids as in RB3-ARG00R and staging/core. New to this batch (not in 00R): `club-atletico-de-rafaela` (Atletico de Rafaela, Rafaela), `argentinos-juniors`, `club-almagro` (Almagro, Buenos Aires), `instituto-atletico-central-cordoba`, `gimnasia-y-esgrima-de-jujuy`, `tiro-federal-rosario` (Rosario), `club-atletico-belgrano` (Cordoba), `huracan-tres-arroyos-ar-unresolved` ("Huracan (TA)", as in 00R), and `club-atletico-huracan` for "Huracan (BA)" in the 2004-05 and 2005-06 playoffs (Huracan of Buenos Aires, down from the first level in 2002-03; the page calls them "Huracan (BA)").
  Arsenal = `arsenal-de-sarandi`; Quilmes = `quilmes-cricket-club`.
- Page name variants (all mapped by name): "Colon (Santa Fe)/Colon", "Estudiantes (LP)/(La Plata)/Estudiantes", "Gimnasia (LP)/Gimnasia y Esgrima (LP)/(La Plata)", "Gimnasia y Esgrima (J)/(Jujuy)", "Olimpo (BB)/(Bahia Blanca)/Olimpo", "Atletico Rafaela/Atl. de Rafaela", "Talleres (Cba)", "Newell's O. Boys", and page typos "Tallares (Cordoba)" (2003-04 Clausura), "TAalleres (Cordoba)" (2003-04 playoff), "Instituto ´" (2005-06 Apertura round 3), "Fouth Relegation Playoff".
- Playoff team names printed in capitals (the side that went through) are kept in the row note. The printed outcome lines ("Promoted: ...", "remain at 1st level") sit in the note of the second-leg rows.
- The promedios of 2004-05 are headed "Descenso (average over last 3 seasons)" with Pts, Pd and Avg only; the per-season `pts_` columns are blank (named 2002-03/2003-04/2004-05) and `printed_points` is the printed total.
- Region labels printed on every 2005-06 table row ("(Buenos Aires)", "(Santa Fe)", "(Jujuy)", "(Cordoba)") are in the note as `printed region`.

## Gaps
- No attendances, referees or line-ups; venues only on the six 2005-06 rows above; top-scorer lists (printed per half and not staged), home/away splits, the second-level tables and the 2003-04 "Promoted: Instituto and Almagro" line as rows are not staged. The opponents in the playoffs from the second level (Huracan (TA) 2003-04, Huracan (BA) 2004-05 and 2005-06, Belgrano 2005-06) come from Nacional B tables on separate RSSSF pages, not read.
- The page prints no reason for the Chacarita deduction; second source (es Wikipedia, El Grafico) not read, so the printed typos listed above are flagged, not corrected.
- 2004-05 has no General table and no qualification list on its page, so no such files exist for that season.

## Fold (RB3-ARG03R, 2026-12-09)
- `incoming/RB3-ARG03R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
