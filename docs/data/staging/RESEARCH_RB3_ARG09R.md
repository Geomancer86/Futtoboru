# RB3-ARG09R: Primera (Argentina, first level) 2009-10, 2010-11 and 2011-12 (Apertura and Clausura)

## Sources
- https://www.rsssf.org/tablesa/arg2010.html (Primera 2009/10; Juan Pablo Andres; updated 14 Sep 2010), arg2011.html (2010/11) and arg2012.html (2011/12; Primera plus Copa Argentina, Supercopa and the lower divisions). From 2010 RSSSF names these pages by the full year of the second half (`arg2010`), not `arg10` (that one is the 1910 season, so it was not used); `arg2009.html` is a 404.
- All three answered HTTP 200 to a plain GET (no bot check, nothing circumvented). Raw HTML decoded (windows-1252), tags stripped and parsed with a script, not summaries (scratch parser in the lane worktree `.scratch/`, untracked). Page-footer contact details (emails) are not staged (no `@` in any file).
- Confidence: high for the numbers (every printed half table re-summed from its results, zero differences, both printed copies identical), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Shapes (those of RB3-ARG06R)
Season keys `2009-10`, `2010-11`, `2011-12`. Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`; `relegation_table_<season>` with `pts_<season>` for the three seasons the page prints, plus `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed`.
Slugs: `argentina-primera-apertura`, `-clausura`, `-promotion-relegation-playoff` (rounds `first-leg`/`second-leg`) and, new, `-relegation-playoff-19th-place` (2010-11 only, round `playoff`). Names are as printed (Apertura 2009, Clausura 2010... the Inicial/Final names start with 2012-13, outside this batch).
Points 3/1/0. Dates: `[Aug 21]` (month, day; `[Feb 4, 2012]` and `[Feb 10, 2012]` once with a year). Year rule as in 06R: Apertura = first year for Jul-Dec and second year for Jan-Jun; Clausura and the relegation playoffs = second year; explicit years as printed. Weekday check (Fri-Mon mostly, a few Tue-Thu) plausible for every file; no result needed a year fix.
Venue: printed `[at X]` / `[in San Luis]` kept in `venue` as printed and in the note (`printed venue note: [...]`).

## Files (counts)
19 CSV files plus this note: 10 results files (1,153 rows incl. 12 promotion/relegation playoff rows and 1 19th-place playoff row), 6 half tables (120 rows), 3 promedios tables (60 rows).

| Season | Results | Tables |
|---|---|---|
| 2009-10 | Apertura 190 + Clausura 190 + playoff 4 | Apertura 20, Clausura 20, promedios 20 |
| 2010-11 | Apertura 190 + Clausura 190 + 19th-place playoff 1 + playoff 4 | Apertura 20, Clausura 20, promedios 20 |
| 2011-12 | Apertura 190 + Clausura 190 + playoff 4 | Apertura 20, Clausura 20, promedios 20 |

## Results in one line
- 2009-10: **Apertura 2009 Banfield** (41, 12-5-2, "Champions"), **Clausura 2010 Argentinos Juniors** (41, 12-5-2). No title playoff (both outright). Relegated directly by the promedios: **Atlético Tucumán and Chacarita Juniors** (35 and 32 points, newly promoted). Playoff: All Boys 1-1, 3-0 Rosario Central; Atlético de Rafaela 1-0, 1-3 Gimnasia y Esgrima (LP); printed "All Boys promoted, Rosario Central relegated" (Gimnasia stayed up).
- 2010-11: **Apertura 2010 Estudiantes (LP)** (45, 14-3-2), **Clausura 2011 Vélez Sarsfield** (39, 12-3-4). No title playoff. Directly relegated: **Quilmes** (promedios 20th, 1.026). **River Plate's relegation (2011)**: 17th on the promedios (1.237) it played Belgrano (Córdoba): Belgrano 2-0 River Plate in the first leg (22 Jun, at Belgrano) and River Plate-Belgrano in the second leg (26 Jun, played 1-1, printed "awd", see below); the page prints "awarded 0-1 on Aug 12; originally 1-1", so Belgrano won 3-0 (aggregate with the award). Huracán and Gimnasia y Esgrima (LP) were level on 1.096 (18th and 19th): extra match Huracán 0-2 Gimnasia (22 Jun at Boca Juniors), printed "Huracán relegated; Gimnasia y Esgrima to Relegation Playoff"; Gimnasia 0-1, 1-1 San Martín (San Juan). Printed "Belgrano and San Martín (SJ) promoted; River Plate and Gimnasia Esgrima (LP) relegated". Note the first-leg row of the River playoff: `Belgrano 2-0 River Plate` (home Belgrano).
- 2011-12: **Apertura 2011 Boca Juniors** (43, 12-7-0, unbeaten), **Clausura 2012 Arsenal** (38, 11-5-3). No title playoff (the page only prints, under the Copa Argentina, that Boca (Apertura and Copa Argentina champion) played Arsenal (Clausura champion) in the Supercopa Argentina; not staged). Directly relegated: **Banfield and Olimpo**. Playoff: Rosario Central 0-0, 0-0 San Martín (San Juan); Instituto (Córdoba) 0-2, 1-1 San Lorenzo; printed "San Martín (San Juan) and San Lorenzo remain at first division".

## Verification (every printed table re-summed from its results)
- Every half has exactly 190 matches and 10 in each of its 19 rounds (continuations stored under the round of the first part). Both printed copies of every half table are identical.
- Half tables: 120 of 120 rows equal on every column (P, W, D, L, GF, GA, points). No half table carries a deduction.
- Promedios: per-season columns compared with the staged half tables of this batch (Apertura + Clausura) and, for 2008-09, with RB3-ARG06R: 0 differences in every row of the three tables; every `pts_total` equals the sum of its columns; printed averages equal total/matches to 3 decimals (2009-10 prints Boca's `1,561` and the 2011-12 page prints all averages with a comma; stored with a point, the printed form noted in `status`). Printed 0 = club not in the Primera that season (newly promoted): stored blank. Row order of the printed page kept (2011-12 prints Belgrano 7th at 1.447, level with Arsenal).
- Rows that needed a decision (all in the row note):
  - **Abandoned and continued** (stored once under the date of the continuation, first part in the note, round of the first part, as in 06R): 2009-10 Clausura Banfield 3-0 Argentinos Juniors (abd 0-0 in 7', rain, remaining 83'), Argentinos Juniors 1-1 Newell's Old Boys (abd 0-0 in 66', rain, remaining 24'), Boca Juniors 2-0 River Plate (abd 0-0 in 10', rain, remaining 80'), Atlético Tucumán 0-1 Racing Club (abd 0-0 in 22', rain, remaining 68'); 2010-11 Clausura Vélez Sarsfield 2-0 San Lorenzo (abd 0-0 in 10', remaining 80', at Boca Juniors), Huracán 0-3 Estudiantes (abd 0-2 in 32', remaining 58'). The abandonment notes that the page breaks across two lines were rejoined (rain text printed on the next line).
  - **Awarded** (printed `awd`): 2010-11 playoff second leg River Plate 0-1 Belgrano, stored as the award; the page says "awarded 0-1 on Aug 12; originally 1-1" (no reason printed).
  - Postponed matches are printed under their own dates inside their round (2009-10 Apertura round 18 `[Nov 11]` and round 19 `[Nov 25]`, 2010-11 `[Sep 29]` for round 4, 2011-12 Apertura round 1 `[Sep 7]` and round 15 `[Feb 4, 2012]`); the stored date is the printed one.
  - 2010-11 Clausura notes: two Godoy Cruz home matches printed `[in San Luis]` (venue San Luis) and All Boys 0-0 Argentinos Juniors `[closed doors to Argentinos Jrs. supporters]` (note only).

## Notes and identity decisions
- Club ids: those of RB3-ARG06R and staging: `banfield-athletic-club`, `club-atletico-independiente`, `club-atletico-lanus`, `colon-santa-fe`, `velez-sarsfield`, `argentinos-juniors`, `estudiantes-la-plata`, `club-atletico-tucuman` (Atlético Tucumán), `chacarita-juniors`, `all-boys`, `quilmes-cricket-club`, `club-atletico-olimpo`, `club-atletico-union-santa-fe` (Unión (Santa Fe)), `club-atletico-de-rafaela` (printed "Atlético Rafaela"), `instituto-atletico-central-cordoba` (Instituto (Córdoba)), `club-atletico-belgrano` (printed "Belgrano" in the 2010-11 playoff and "Belgrano (Córdoba)" in 2011-12), `club-atletico-san-martin-san-juan`. All exist in `docs/data/staging/clubs.json`; no new club needed.
- Unqualified names resolved by the clubs of that division that season (plus the named playoff opponents), never by name alone: "Gimnasia y Esgrima", "Estudiantes", "Racing", "Huracán", "Quilmes", "Belgrano", "San Martín (SJ)", "Godoy Cruz AT" (printed in 2011-12; the club is Godoy Cruz Antonio Tomba). The script fails on any name with zero or two candidates in the season set.
- Page name variants mapped: "Estudiantes LP/(La Plata)", "Gimnasia y Esgrima LP/(La Plata)/Gimnasia Esgrima (LP)", "Atl. Tucumán", "Argentinos Jrs.", "Vélez Sársfield" (accent typo in the 2011-12 table), "Olimpo (Bahía Blanca)/Bahia Blanca".
- The printed outcome lines ("NB: ...") are in the note of the second-leg rows (and of the 19th-place playoff row).

## Gaps
- **Not printed on these pages**, so not staged: scorers, attendances, referees and line-ups (the sister batch's 2006-09 pages printed scorers; these do not); the Copa Libertadores/Sudamericana qualification lists (no `qualification_table_*` files), and no Aggregate/General table. The top-scorer lists (printed per half) are not staged.
- The promotion side of the playoffs (All Boys, Belgrano, San Martín (SJ) coming up from Nacional B; the Nacional B and lower tables printed on arg2011/arg2012) was not staged; the Copa Argentina 2011/12 and Supercopa Argentina 2012 blocks on arg2012 were not staged.
- No reason printed for the River Plate-Belgrano award.

## Next ideas
- Qualification lists for these seasons from RSSSF's Copa Libertadores / Copa Sudamericana pages (and the 2009-10 to 2011-12 Argentine representatives), plus scorers from a second source (es Wikipedia) for 2009-12.
- 2012-13 (Inicial and Final, as printed; `arg2013.html`), then 2013-14 onwards.

## Fold (RB3-ARG09R, 2026-12-09)
- `incoming/RB3-ARG09R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
