# RB3-ARG73B: Primera B (second level) 1973 to 1976

## Sources
- https://www.rsssf.org/tablesa/arg2-73.html, arg2-74.html, arg2-75.html, arg2-76.html (Argentina Second Level, Pablo Ciullini / RSSSF; sources printed: La Nacion
  for 1973 and 1976 (updated 2006 / 2007), "Los Andes and Mendoza" newspapers for 1974-75 (updated 2005)). All answered HTTP 200 to a plain GET; no bot check.
  Raw HTML parsed with a script (tags stripped, entities decoded, windows-1252/latin-1 decoded; scratch in `.scratch/`, untracked). Every score, date and
  venue is what the page prints.
- https://www.rsssf.org/tablesa/argall.html ("divisional movements") for who entered and left Primera B each year.
- https://www.rsssf.org/tablesa/arg76.html (first level 1976, with a compact "1976 - PRIMERA B" section) as a second source for the 1976 tables only.
- Method and CSV shapes copied from RB3-ARG66B (read with `git show 85b918764:...`). Confidence: high for the numbers (every table re-summed from its
  results, below), medium as a whole (one primary source per year; es Wikipedia not read).

## Files (this folder)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (venue = printed `[at X]`; attendance empty, none printed).
Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source` (note = the page's bracket status plus the page's footnote text).
2 points a win. Every match row carries a date (page prints a date header per round day).

| Year | Files (rows) |
|---|---|
| 1973 | `league_table_1973_argentina-b` 19 / `results_1973_argentina-b` 342 (19 clubs, 36 rounds, one bye per round; single table, Banfield champion, promoted) |
| 1974 | Two tournaments of two 10-club zones each (Torneo Preparacion, Copa Campeonato): `-preparacion-norte|-sur`, `-copa-norte|-sur` tables 10 each / results 90 each; Final Groups `-preparacion-final`, `-copa-final` tables 4 / results 6; `-championship` table 4 / results 6; `results_1974_argentina-b_playoff.csv` 1 (Union SF 1-0 Estudiantes, 14 Dec) |
| 1975 | `league_table_1975_argentina-b` 20 / `results_1975_argentina-b` 380; `-second-promotion` table 6 / results 15 (Tournament for the second promotion place, 6 clubs, venues printed) |
| 1976 | First Championship `-first-championship` table 20 / results 190; `-first-playoff` (3-club playoff) table 3 / results 2; `-first-promotion-tournament` table 6 / results 14; Second Championship `-second-championship` table 19 / results 171 (rounds 20-38 only); `-second-promotion-tournament` table 6 / results 15; `-second-relegation-group` table 6 / results 15; `results_1976_argentina-b_playoff.csv` 1 (El Porvenir 2-0 Dock Sud, 30 Nov, at Los Andes) |
| all | `movements_1973_1976_argentina-b.csv` 22 (clubs promoted out of B, promoted into B, relegated, with source page) |

Totals: 157 table rows (24 table files), 1524 match rows (22 result files), 22 movement rows.

## Verification
Every table was re-summed from its result rows (P W D L GF GA Pts, 2 pts a win). Exact equality for all tables except these (kept as printed):
- 1973: Los Andes printed 7 pts = 23 - 16 (page note: 16 points deducted). Platense printed 13-13-10 39 pts and Arsenal printed 12-11-13 35 GF 44; results give
  Platense 14-13-9 41 and Arsenal 11-11-14 33 GF 42. Not located (the page prints no reason).
- 1974 Copa Final Group: Estudiantes (Bs.As.) 3 pts and Almirante Brown 2 pts printed vs 4 and 3 from the results: page note, both teams lost one point for
  doping after their 1-1 (26 Oct).
- 1975: Tigre printed 37 = 43 - 6 and Dock Sud 23 = 25 - 2 (page notes: 6 and 2 points deducted). Two awarded matches, round 24 (14 Aug), print only
  `wp-lp` with no score: Central Cordoba (Ros.) over Dock Sud, San Telmo over Sarmiento (Junin); stored with empty goals and note. Printed GF/GA of San Telmo
  (+3/+1) and Central Cordoba (+2/+1) exceed their results by exactly what a credited 3-1 and 2-1 would add, but Sarmiento's and Dock Sud's printed GF/GA do
  not follow (Dock Sud printed GF 35 vs 37 from results): unlocated table fault. Quilmes (printed 24-10-4 58 vs results 24-11-3 59) and Arsenal (+1 win):
  the page notes on the Arsenal v Quilmes row (1 Nov, "Suspended in 80'; Quilmes lost points"), and Nueva Chicago 2-0 Flandria (19 Apr, "Later Flandria won
  points") explain the W/D/L of Quilmes/Arsenal and Nueva Chicago/Flandria: the table is after the awards, the score rows are the matches as played.
- 1976 First Championship: Platense printed GA 21 (results 20), Central Cordoba (Ros.) GA 15 (results 16); the same one-goal swap shows in the Second
  Championship table (Central Cordoba GA 31, results 32). Not located (one result likely misprinted).
- 1976 Second Championship table = the First Championship totals (all 19 games incl. the one against Platense) plus the 18 Second Championship games
  (rounds 20-38 on the page), "teams kept the points"; verified exactly for 18 of 19 clubs. First-championship results of all 20 clubs are in their own file.
- 1976 Promotion Tournament (second): Tigre printed 0 pts (2 deducted after the awarded 1-0 to Central Cordoba), Villa Dalmine printed 0 pts and Central
  Cordoba 0 (the `lp-lp` row: both lost, "awarded 0-1 to both teams and 2 points deducted"; stored with empty goals; the printed GF/GA add 0 for and 1 against to
  each). Nothing else differs.
- arg76.html (second source) differs from arg2-76.html on three 1976 Second Championship rows: Lanus GF 57 (arg2-76 and the results: 67), Almirante Brown GA 42
  (45), El Porvenir pts 35 (33). The results re-sum agrees with arg2-76, so the arg76 numbers are typos. Everything else in the 1976 tables is identical.

## Results and moves as printed
- 1973: Banfield champion and promoted (36 rounds; championship line-ups and referee printed: Banfield v Defensores de Belgrano, last round). Relegation:
  none (argall); Central Cordoba (Ros.) and Dock Sud promoted in from Primera C for 1974.
- 1974: Preparacion and Copa zone winners/runners-up to a Final Group per tournament (top two of each to the Championship Group: Union SF and Temperley from
  Preparacion, Estudiantes (Bs.As.) and Lanus from Copa). Temperley won the Championship Group and was promoted; Union (SF), Estudiantes tied second, Union won the
  tie-break playoff 1-0 (14 Dec) and was promoted. Final Group and Championship Group matches carry printed venues (neutral grounds). Relegation: none.
- 1975: Quilmes champion and promoted; the 2nd to 7th (San Telmo, Sarmiento (Junin), Lanus, Almirante Brown, Central Cordoba (Ros.), Platense) played the second
  promotion tournament, won by San Telmo (9 pts). Relegation: none; Villa Dalmine and El Porvenir promoted in.
- 1976: First Championship (19 rounds): top four to the Promotion Tournament (Platense, Tigre, Villa Dalmine, Lanus), 5th to 7th (Almagro, Los Andes, Central
  Cordoba) played a playoff for the last two places (Los Andes 2-0 Central Cordoba 22 Jun, Almagro 2-0 Los Andes 24 Jun; Central Cordoba v Almagro not played;
  Almagro and Los Andes qualified). Platense won the Promotion Tournament (8 pts) and was promoted (line-ups and goal, 57' Pilla, printed). Second Championship
  (rounds 20-38): top six to the second Promotion Tournament (Lanus, Almirante Brown, Tigre, Villa Dalmine, Central Cordoba, Los Andes), 13th and 14th (El Porvenir,
  Dock Sud) played a playoff (El Porvenir 2-0, 30 Nov, "Dock Sud to relegation group"), 15th to 19th to the Relegation Group with Dock Sud; Lanus won the
  Promotion Tournament (10 pts) and was promoted (line-ups printed; Epifanio pen 2', Clausi 75'). Relegated: Sarmiento (Junin) and Sportivo Dock Sud.

## Notes and special cases
- Suspended matches: where the page prints the continuation, the continued row is the match and the first row is dropped, cited in the note (1973 r5 Flandria v
  Platense 0-2 at 52' continued 4 Apr as 0-3; 1975 r33 Moron v Tigre; 1976 r33 Arsenal v Los Andes 3-2 at 77' continued as 3-4). "Not continued" rows (1976
  Second Championship r38 Comunicaciones 2-3 Estudiantes, Tigre 0-0 Arsenal; Promotion Tournament r5 Lanus 2-0 Almirante Brown) keep the score at suspension,
  noted, and the printed tables count them.
- Not played (not in the CSVs): 1976 first-playoff Central Cordoba (Ros.) v Almagro (25 Jun, `n/p`), 1976 first Promotion Tournament round 5 Los Andes v Tigre
  (13 Jul, `n/p`); the printed tables have 4 games for Los Andes/Tigre accordingly.
- Awards stored with the printed code in the note (`wp-lp`, `lp-wp`, `lp-lp`): 1975 r24 (two, no score), 1976 First Championship r8 Los Andes lp-wp Talleres (RE)
  (awarded 0-1), 1976 second Promotion Tournament r4 (awarded 1-0, Tigre -2) and r5 (`lp-lp`).
- Printed `{n}` running points beside every 1974/75/76 row were stripped; the 1973 page prints none. Venues are printed only for the 1974 Final/Championship
  Groups, 1975 second promotion tournament, 1976 playoffs and promotion tournaments; league match venues are not printed.
- Club ids reused from RB3-ARG66B / RB3-ARG73R and staged clubs.json (develop + research): `banfield-athletic-club`, `quilmes-cricket-club`,
  `arsenal-de-sarandi` (as in 66B for "Arsenal"), `flandria-1965`, `comunicaciones-buenos-aires-1965`, `estudiantes-buenos-aires`, and the rest of the 25 clubs;
  all 25 are staged, no `-ar-unresolved` in the tables. One unresolved id in the movements file: `deportivo-armenio-ar-unresolved` (Primera C champion 1976, no
  staged club). A same-club check of the `-1965` ids against 1973-76 appearances (is it the same Arsenal, Flandria, Comunicaciones) is a PM job, as in 66B.

## Gaps
- Scorers, line-ups, referees only for the 1973 last round, the 1976 Platense and Lanus title rounds (none staged: see next idea 1); top-scorer lists per
  year (1973, 1975, 1976) are not staged.
- No attendances; league venues not printed.
- 1974 preliminary tournaments' source quality is lower (regional newspapers); only RSSSF read, es Wikipedia season pages not.
- The unlocated faults above (1973 Platense/Arsenal, 1975 GF/GA, 1976 Central Cordoba GA one goal) and the two 1975 awards without a printed score.

## Next ideas
1. Line-ups, goals, referees of the 1973, 1976 (x2) deciders and the per-year top scorers (printed on the same pages).
2. es Wikipedia `Campeonato de Primera B 19xx` pages as a second source for the 1973-76 faults and the 1975 award scores.
3. Primera C 1973-76 (RSSSF arg3-nn) to complete the promotion/relegation ledger (Deportivo Armenio, Argentino de Quilmes, Villa Dalmine, El Porvenir...).

## Fold (RB3-ARG73B, 2026-12-09)
- `incoming/RB3-ARG73B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
