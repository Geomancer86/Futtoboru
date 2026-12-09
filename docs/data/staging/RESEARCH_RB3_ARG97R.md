# RB3-ARG97R: Primera (Argentina, first level) 1997-98, 1998-99 and 1999-2000 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg98.html (Primera 1997/98; Mariano Dicapua and Pablo Ciullini; updated 21 Mar 2024), arg99.html (1998/99) and arg00.html (1999/2000; Javier Roimiser and Pablo Ciullini; updated 26 Mar 2024).
  (RSSSF names the page by the second year, as in the sister batch RB3-ARG94R: arg98 = 1997/98.)
All three pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with scripts, not summaries (scratch parsers in the lane worktree, untracked). Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (every printed table re-summed from the results), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys and shapes (those of RB3-ARG94R)
Season keys `1997-98`, `1998-99`, `1999-2000`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`relegation_table_<season>` in the 94R shape (`pts_<season>` columns for the three seasons the page prints, `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`; a season the club did not play is blank).
Competition slugs `argentina-primera-apertura`, `-clausura`, `-libertadores-playoff`, plus `argentina-primera-promotion-relegation-playoff` (1999-2000), `argentina-nacional-b-promotion-playoff` (1997-98) and, new here, `qualification_table_<season>_argentina-primera-<slug>.csv`
(`season,pos,club_id,points,goal_difference_tiebreak,qualified,note,source`) for the two printed qualifying tables of 1999-2000.
Points: 3 for a win, 1 a draw, throughout; printed deductions subtracted. The pages print no points system; the tables re-sum on 3-1-0.
Dates: every date heading prints `[Aug 22, Fri]` (month, day, weekday). Year rule as in 94R: Apertura = first year (Jul-Dec; Jan-Jun = second year for the few matches played after New Year), every Clausura date = second year.
All 439 printed weekdays agree with the calendar except one page typo (below). Venue: what the page prints in `[at X]`, otherwise blank (a match printed with a venue is one moved from the home ground).
Scorers: printed for the whole of 1999-2000 (both halves, nearly every match); not printed for 1997-98 and 1998-99. They are kept in the row note as `scorers as printed: ...`.

## Files (counts)
20 files incl. this note: 9 results files (1,159 result rows), 6 league tables (120 rows), 2 promedios tables (40 rows), 2 qualification tables (8 rows).

| Season | Results | Tables |
|---|---|---|
| 1997-98 | Apertura 190 + Clausura 190 + Nacional B promotion playoffs 14 | Apertura 20, Clausura 20; no promedios printed |
| 1998-99 | Apertura 190 + Clausura 190 + Libertadores playoff 1 | Apertura 20, Clausura 20, promedios 20 |
| 1999-2000 | Apertura 190 + Clausura 190 + third/fourth promotion-relegation playoff 4 | Apertura 20, Clausura 20, promedios 20, Mercosur 2000 qualifying 3, Libertadores 2001 qualifying 5 |

## Results in one line
- 1997-98: **Apertura 1997 River Plate** (45 pts, 14-3-2), **Clausura 1998 Velez Sarsfield** (46, 14-4-1). Relegated (printed): **Deportivo Espanol and Gimnasia y Tiro (Salta)** (the page prints no promedios table for this season).
  The Clausura was suspended on 13 May 1998 by a judge after escalating violence (printed note, round 17). Promotion playoffs from Nacional B (second level), printed on the same page: Championship playoff Talleres (Cba.) 1-0, 1-2 Belgrano (Cba.), Talleres won 4-3 on penalties and were promoted;
  second place: Almagro, Quilmes, Aldosivi, All Boys, Chacarita Juniors, Banfield, then Belgrano (Cba.) in the semifinals; final Aldosivi 1-1, 1-3 Belgrano: Belgrano promoted. The Nacional B tables themselves are not staged.
- 1998-99: **Apertura 1998 Boca Juniors** (45, 13-6-0), **Clausura 1999 Boca Juniors** (44). Colon (SF) 3 points deducted in the Clausura (printed `[*]`). Libertadores qualifying match (24 Jun 1999, at Velez Sarsfield): Gimnasia LP 2-3 River Plate, "River Plate qualified for Libertadores Cup 2000" (no scorers, extra time or penalties printed).
  Relegated by promedios (3 seasons 96/97-98/99): **Platense and Huracan**; Talleres (Cba.) and Belgrano (Cba.) appear in the promedios with one season (38 matches).
- 1999-2000: **Apertura 1999 River Plate** (44, 13-5-1), **Clausura 2000 River Plate** (42): River Plate were champions of both halves ("River Plate qualified as Apertura and Clausura Champions"). Printed: Boca Juniors qualified for Libertadores 2001 as host.
  Deductions (3 points each, printed): Apertura San Lorenzo (round 19), Velez Sarsfield (round 15), Instituto (round 11), Belgrano (round 19); Clausura Lanus (round 5) and Boca Juniors (round 13).
  Relegation (promedios 97/98-99/00): **Gimnasia (Jujuy) and Ferro Carril Oeste** relegated directly; Instituto (Cba.) (17th) and Belgrano (Cba.) (18th) play the third and fourth promotion-relegation playoff: Belgrano v Quilmes 1-3, 3-1 (Belgrano through "on better record"), Almagro v Instituto 1-0, 1-1: **Almagro promoted, Instituto (Cordoba) relegated** (printed).
  Copa Mercosur 2000 qualifying table (Apertura + Clausura): Rosario Central 66 and Velez Sarsfield 61 qualified; River Plate, Boca Juniors, San Lorenzo and Independiente qualified directly (printed). Libertadores 2001 qualifying table: San Lorenzo 69, Rosario Central 66, Velez Sarsfield 61 (+21 goal difference) qualified; Independiente 61 (+17) and Talleres 57 not.

## Verification (every printed table re-summed from its results)
Rule: 3 for a win, 1 a draw, printed deductions subtracted. W/D/L, gf, ga and points compared with each printed row (all 120 rows).
- Every half has exactly 190 matches, 10 in each of its 19 rounds; each page prints the table at the top and after round 19: identical in all six halves (no stale top table, unlike 1996-97).
- 120 rows: W/D/L, gf and ga equal for 118 rows and points equal for 112; the 8 point exceptions and 2 goal exceptions (all in the row `note`):
  - **Deductions printed and applied** (results re-sum minus 3 = printed points): 1998-99 Clausura Colon; 1999-2000 Apertura San Lorenzo, Velez Sarsfield, Instituto, Belgrano; 1999-2000 Clausura Lanus, Boca Juniors (7 rows).
  - **1997-98 Clausura Independiente**: printed 23 points, results re-sum to 26 (7-5-7, 26-28), and the page prints no marker or note. The promedios tables of arg99 and arg00 print 56 for Independiente in 1997/98 = 30 + 26, so 23 looks like a page typo; kept as printed, flagged in the row.
  - **1998-99 Apertura Boca Juniors and Newell's Old Boys**: printed goals 45-18 and 22-21; the results give 45-17 and 21-21: the printed Boca 2-0 Newell's Old Boys (round 8) is one Newell's goal short of the printed totals (an unprinted 2-1 would fit both rows). Results kept as printed, not corrected; points and W/D/L agree.
  - 1998-99 Apertura has no other exception; the 1997-98 Apertura re-sums exactly.
- Printed goal totals are not on these pages. Stored goals: 1997-98 574 and 541, 1998-99 569 and 488, 1999-2000 545 and 547.
- Promedios 1998-99 and 1999-2000: the 1997-98 column matches the staged 1997-98 Apertura + Clausura points for 32 of 34 club-rows (the 2 differences are the Independiente typo above, once on each page); each page's current-season column matches the staged tables (with deductions) except two typos on arg00; row exceptions, all kept as printed and flagged in the `status` column:
  - 1998-99: Rosario Central columns 49+57+57 = 163, printed total 161 (average 1,412 follows 161); Platense columns 47+49+30 = 126, printed total 130 but printed average 1,105 = 126/114 (so the total 130 is the typo; with 126 it would sit 19th below Ferro Carril Oeste 130).
  - 1999-2000: Rosario Central printed average 1,593 but 180/114 = 1,579 (typo; printed order also puts Velez 185, 5th, before Rosario 4th: the printed positions run 3, 5, 4, 6, kept as printed); Gimnasia (Jujuy) columns 52+47+18 = 117, printed total 118 and its 1999-2000 column (18) disagrees with the staged tables (9+10 = 19); Ferro Carril Oeste 49+35+16 = 100, printed total 101, column 16 vs tables 9+8 = 17 (the totals and averages follow the table points; the 16/18 columns are the typos).
- Rows that needed a decision (all in the row note):
  - **Abandoned and continued** (stored once, under the date of the continuation, with the first part and its scorers in the note; the page prints the first part as its own line with `abd` in place of a score): 1998-99 Apertura Independiente-Racing (0-2 at 38', continued 26 Aug, final 1-3; "Remaining 52'"); 1999-2000 Apertura Instituto-Rosario Central (continued 8 Dec, 1-2), Chacarita-Velez (1-1 at 22', continued 24 Feb 2000, final 2-2); Clausura Lanus-Velez (continued 19 Apr), Newell's-Boca (continued 3 Jun, 1-0), Chacarita-Gimnasia (J) (1-0 at 42', continued 5 Jul, 1-0), Racing-River Plate (0-0 at 13', continued 5 Jul, 0-2).
  - **Abandoned, printed score stands**: 1999-2000 Apertura Belgrano 2-3 Independiente (81', round 19; the page prints "score allowed to stand").
  - **Awarded**: 1998-99 Clausura Colon (SF) v Union (SF), round 7, 11 Apr 1999, abandoned at 0-0 in 62'; the page prints "Awarded 0-0 to Union SF and 0-1 to Colon SF" and its table counts Union a draw (0-0) and Colon a loss (0-1). No single score exists, so 0-0 is stored with a note stating the two awards (the re-sum applies them as printed).
  - **Suspended, not continued, printed score stands** (tables re-sum with it): 1997-98 Apertura Rosario Central 0-3 Boca Juniors (66'), Rosario Central 4-0 Newell's (68'), Estudiantes LP 0-2 River Plate (70'), Colon 0-4 Gimnasia (J) (82'); **San Lorenzo v Huracan (21 Dec 1997, 0-0, suspended at 22' for crowd trouble, "awarded 0-0 loss against both"**: both clubs count a played, lost, 0 points, 0 goals, as the printed tables do).
  - Page typo: 1999-2000 Apertura round 11 prints the heading `[Oct 17, Mon]`; 17 Oct 1999 was a Sunday (Newell's 4-2 Gimnasia (J) is stored under the printed day 1999-10-17, noted in the row).

## Notes and identity decisions
- Club ids are those used by RB3-ARG94R and the earlier batches: `club-atletico-huracan` (Huracan, Buenos Aires), `club-atletico-lanus`, `banfield-athletic-club`, `club-atletico-belgrano` (Cordoba), `talleres-cordoba`, `club-atletico-union-santa-fe`, `estudiantes-la-plata`, `gimnasia-y-esgrima-de-jujuy`, `colon-santa-fe`, `quilmes-cricket-club` (the staged id for Quilmes Atletico Club, as RB3-ARG91R uses it).
  From staging/core without precedent in the sister batches: `club-de-gimnasia-y-tiro` (Salta; staged club, founded 1902), `instituto-atletico-central-cordoba`, `chacarita-juniors`, `club-almagro`, `aldosivi`, `all-boys`. No new `-ar-unresolved` id. "Belgrano" in the Nacional B playoffs and in the 1999-2000 playoff is Belgrano (Cordoba) (`club-atletico-belgrano`).
- Page names: "Gimnasia S" = Gimnasia y Tiro (Salta), "Gimnasia J" = Gimnasia y Esgrima (Jujuy), "Gimnasia LP", "Estudiantes" = Estudiantes LP, "Unión (SF)", "Colón (Santa Fe)", "Huracán (BA)", "Rosario C", "Arg Juniors/Js/Jrs", "Chacarita Js/Jrs" and similar (abbreviations differ by page; all mapped by name, no ambiguity inside a page).
- Matches printed as moved ("[at ...]") keep the printed venue (Argentinos Juniors at Ferro Carril Oeste, Talleres at Estadio Cordoba, Velez-host matches at other grounds).
- Page quirks kept: printed scorer lines with a missing opening bracket (1999-2000 Clausura round 3, noted in the row), a stray `{at ...]` bracket in the 1997-98 Clausura, scorers of the first part of the abandoned Chacarita-Velez match, printed points deductions marked `[*]` / `[-]`.

## Gaps
- 1997-98 prints no promedios table (the relegation is printed as a sentence only); the 1996-97 column of the 1998-99 promedios is in the file but 1996-97 itself is not in this batch.
- No attendances or referees; scorers only for 1999-2000. Top-scorer lists (1999-2000 prints seven names for the Clausura), line-ups, cards, home/away splits are not staged.
- The pages also print the Nacional B (second level) and lower tables; only the promotion playoffs (1997-98) and the third/fourth promotion-relegation playoff (1999-2000) are staged. The 1999-2000 second-level finals (First and Second Promotion finals, whose losers Quilmes and Belgrano played) are on a separate RSSSF page not read.
- Second source (es Wikipedia, El Grafico) not read; the printed typos listed above are therefore flagged, not corrected.
- Not staged: the 1999 Copa Libertadores 2000 slot rule behind the Gimnasia LP v River Plate match (the page prints no rule).

## Fold (RB3-ARG97R, 2026-12-09)
- `incoming/RB3-ARG97R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
