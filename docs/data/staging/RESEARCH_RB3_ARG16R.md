# RB3-ARG16R: Primera (Argentina, first level) 2016, 2016-17, 2017-18, 2018-19 and 2019-20 (Superliga)

## Sources
RSSSF, plain HTTP 200 (no bot check, nothing circumvented). Raw HTML decoded as windows-1252, tags stripped, parsed with a script (scratch parser in the lane worktree `.scratch/`, untracked), not summaries. No `@` in any file (page-footer contact details not staged).
- https://www.rsssf.org/tablesa/arg2016.html = "Argentina 2016" (the short 30-club season, two zones of 15, 16 matches each).
- https://www.rsssf.org/tablesa/arg2017.html = "Argentina 2016/17" (30 clubs, 30 rounds).
- https://www.rsssf.org/tablesa/arg2018.html = "Argentina 2017/18" (Superliga, 28 clubs, 27 rounds).
- https://www.rsssf.org/tablesa/arg2019.html = "Argentina 2018/19" (Superliga, 26 clubs, 25 rounds).
- https://www.rsssf.org/tablesa/arg2020.html = "Argentina 2019/20" (Superliga, 24 clubs, 23 rounds, cut short by the pandemic).
- The `a` suffix check of 12R: `arg2016a`, `arg2018a` and `arg2020a` do not exist (HTTP 404); the pages above carry the seasons and are the only pages of these names. The page-to-season shift of 12R stops here: `arg2016` = 2016, `arg2017` = 2016/17 and so on.
- Confidence: high for the numbers (every printed table re-summed from the results, 0 differences), medium as a whole: one source per season; es Wikipedia / AFA not read.

## Season keys and slugs
`2016` (calendar year, Feb-May 2016, the transitional 30-club championship), `2016-17`, `2017-18`, `2018-19`, `2019-20`. Slugs after `argentina-primera-`: `campeonato` (2016 and 2016-17, the page title "Campeonato de Primera División"), `superliga` (2017-18 to 2019-20, "Superliga"), `group-1`, `group-2` (2016 zone tables), `copa-de-superliga-round-1` (2019-20, see below).
Shapes are those of RB3-ARG12R. Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`; qualification: `season,competition,slot,club_id,basis,source,note`; relegation: one `pts_` column per printed column then `pts_total,seasons_played,average,status,source,printed_points,printed_matches,average_computed,goal_average` plus a trailing `note` column (new here: the 2018-19 TAS note and the 2019-20 pandemic note). Points 3/1/0; `attendance` always blank (not printed). Source = `SRC:<url>`.
- `stage`: `campeonato` / `superliga` for the single-table seasons. 2016 only: `group-1` and `group-2` (a match inside a zone), `intergroup` (a match between the zones, interzonal rounds), `third-position` (Estudiantes-Godoy Cruz, "match between the second of each group", round 17) and `final` (round 17).
- Dates: the pages print month, day and weekday (`[Feb 5 Fri]`, `[Aug 26, Fri]`); the year follows the month (Jul-Dec first year, Jan-Jun second), and the weekday was checked against it. Three headings in 2016-17 and one in 2016 do not agree with their weekday and are stored as printed with a note on the row: `[Oct 17, Sun]` (r6, Unión-Quilmes; Oct 17 2016 is a Monday), `[Nov 7, Tue]` (r9, Tucumán-Unión; a Monday), `[May 13, Fri]` (r24, six matches; May 13 2017 is a Saturday) and `[Mar 28 Mar]` in 2016 (r4, Argentinos-Huracán; the weekday token is a typo, Mar 28 2016 is a Monday).
- Venue: printed for every match (2016 inside brackets, later after the club names), with city and province letter as printed; one 2016-17 row has the printed continuation line "former Centenario Dr. José Luis Meiszner33" in its note.
- Scorers, referees (except the 2016 final, in its note) and line-ups of ordinary matches are not printed. The 2016 page prints the line-ups of the title final only; not staged.

## Files (counts)
25 files with this note: 6 results files (1,683 rows), 8 league tables (192 rows), 5 relegation tables (138 rows), 5 qualification files (61 rows).

| Season | Results | Tables | Relegation / qualification |
|---|---|---|---|
| 2016 | 242 (16 rounds x 15, plus the third-position match and the final) | group-1 15, group-2 15, campeonato (30-club final table, 17 rounds for the top four) 30 | promedios 30, qualification 11 |
| 2016-17 | 450 (30 x 15) | 30 | promedios 30, qualification 13 |
| 2017-18 | 378 (27 x 14) | 28 | promedios 28, qualification 11 |
| 2018-19 | 325 (25 x 13) | 26 | promedios 26, qualification 13 |
| 2019-20 | 276 (23 x 12) plus 12 (Copa de Superliga round 1) | 24 plus 24 (the printed "full and non official" Copa de Superliga table) | promedios 24, qualification 13 |

## Results in one line
- **2016**: **Lanús** champion, final **Lanús 4-0 San Lorenzo** (29 May 2016, Monumental, Belgrano; referee Darío Humberto Herrera); third place Estudiantes 1-0 Godoy Cruz (28 May, Mario Alberto Kempes). Zone winners San Lorenzo (Zone 1, 34) and Lanús (Zone 2, 38). Final table (17 matches for the top four): Lanús 41, San Lorenzo 34, Estudiantes 35, Godoy Cruz 33; the page prints the final table in the order Lanús, San Lorenzo, Estudiantes, Godoy Cruz (final first, then third position). Qualified: Lanús (champion), San Lorenzo, Estudiantes to the Libertadores 2017, Godoy Cruz conditionally (the condition, a non-qualified Argentine winner of the Sudamericana, was not met), Atlético Tucumán invited to the Libertadores, six clubs invited to the Sudamericana 2017 (as printed). Promedios (2013/4, 2014, 2015, 2016): **Argentinos Juniors relegated** (0.978); the 2016 column counts only the 16 zone matches (Lanús 38, Estudiantes 32, not 41 and 35).
- **2016-17**: **Boca Juniors** champion (63, 18-9-3). River 56 (qualified to the Libertadores as Copa Argentina champion too), Estudiantes 56. Relegated by the promedios (four last): **Aldosivi 1.078, Quilmes 1.021, Atlético de Rafaela 0.989, Sarmiento 0.986**. Qualification rows: 6 to the Libertadores 2018 (Boca, River, Estudiantes, Racing, Banfield, Independiente as Sudamericana champion), 6 to the Sudamericana (positions 7-12), plus Tucumán (Libertadores as Copa Argentina runner-up).
- **2017-18**: Superliga, **Boca Juniors** champion (58, 18-4-5). Deductions as printed: Newell's Old Boys [-1] (the page lists the 3-point sanction of 27 Nov 2017, the 2 points returned 7 Aug 2018, the revocation 26 Nov 2018 and the TAS ruling of 28 Jun 2019: one point), Arsenal [-2] and Olimpo [-1] (14 Sep 2018). Relegated by the promedios: **Temperley 1.029, Olimpo 0.980, Arsenal 0.932, Chacarita Juniors 0.666**.
- **2018-19**: Superliga, **Racing Club** champion (57, 17-6-2). San Lorenzo (6 points, 22 Mar 2019) and Huracán (6 points, 8 Apr 2019) were sanctioned and the sanctions suspended on 10 Jun 2019: no deduction in the table (printed so; the points equal the re-summed ones). Relegated by the promedios: **Tigre 1.109, San Martín (San Juan) 1.109, Belgrano 1.097, San Martín (Tucumán) 0.920**. Talleres and Argentinos Juniors: "See note below" (the two competing readings of the Sudamericana 2020 place, stored in the qualification note as printed).
- **2019-20**: Superliga, **Boca Juniors** champion (48, 14-6-3), after 23 rounds (round 23 on 6-9 Mar 2020, the last before the suspension). **The relegations were annulled** (the page: "Due to the covid 19 pandemic, AFA ended the season and annulled the relegations on April 27"); the promedios table prints no relegation mark and the file stores none, with the printed sentence in every row note. The Conmebol 2021 places followed the table of 27 Apr; the qualification file reads the printed "2021 Conmebol cups qualification table" (the table after the first round of the Copa de Superliga, 24 matches per club), where Defensa y Justicia has its Libertadores place as Copa Sudamericana champion.
- The 2019-20 promedios column `CS2020` is the points of the one Copa de Superliga round-1 match, as printed; the total P/MP include it (76 = 27 + 25 + 23 + 1 for the clubs present all three seasons).

## Verification (every printed table re-summed from its results)
- Each round has every club exactly once (2016: rounds 1-16 have 15 matches, round 17 two; 2016-17 30 x 15; 2017-18 27 x 14; 2018-19 25 x 13; 2019-20 23 x 12). Postponed matches are printed under their own date inside the round; the stored date is the printed one.
- Tables vs results: first printed table and second printed copy of the table of every season, the 2016 zone tables (matches inside the zone and the interzonal ones, 16 each) and the 2016 final table (17 rounds): **0 differences in P, W, D, L, GF, GA and points**, with the printed deductions applied (Newell's -1, Arsenal -2, Olimpo -1 in 2017-18). The first and second printed copies are identical in every column.
- Promedios: every `pts_total` equals the sum of its columns, every `printed_matches` equals the sum of the column match counts (30/16/30/27/25 and the like), the printed average equals total/matches truncated to 3 decimals (the 2017-18 and later pages print a decimal comma, stored with a point). Columns checked against the staged tables of this batch, and the 2014 and 2015 columns against the RB3-ARG12R tables of 2014 and 2015: 0 differences (the only two apparent ones, Lanús 38 and Estudiantes 32 in the 2016 column, are the zone-stage points, equal to the group tables). A blank column means the club was absent (the page prints `-` or `0 0`); `seasons_played` counts the non-blank columns (not the `CS2020` column).

## Notes and identity decisions
- Every club id exists in `docs/data/staging/clubs.json`; **no new club ids** are proposed (34 clubs). New to this batch against 12R: `talleres-cordoba` (from 2016-17), `chacarita-juniors` (2017-18), `club-atletico-san-martin-tucuman` (2018-19; printed "San Martín (SM de Tucumán)" / "San Martín Sociedad Civil"), `club-atletico-central-cordoba-santiago-del-estero` (2019-20; printed "Central Córdoba", Santiago del Estero, the Rosario club of the same name is `central-cordoba-rosario`, a different club).
- Names were resolved against the clubs of that division and season (a fixed list per season: 30, 30, 28, 26, 24), by distinctive words with exclusions (Rosario Central vs Central Córdoba; San Martín of San Juan vs of Tucumán; Atlético Tucumán vs San Martín de Tucumán); the script fails on zero or two candidates and did not fail.
- The page footers are not staged; no attendances or line-ups.
- The 2019-20 Copa de Superliga (round 1 only, 12 matches, played 13-16 Mar 2020 and the River-Tucumán match awarded and the Defensa y Justicia-Estudiantes match played on 23 Dec 2020) is staged as `results_2019-20_argentina-primera-copa-de-superliga-round-1.csv` plus its printed 24-club table: it feeds the `CS2020` column of the promedios. The River Plate-Tucumán match is printed "not played, awarded on 2021 Oct 6" in the venue field (score 0-1 as printed, note on the row). The page prints the date of the Dec 2020 match as `[Dec 23, Wed]` (year chosen by the weekday).

## Gaps
- Not printed on these pages: attendances, scorers, referees of ordinary matches, line-ups (the 2016 final only), the 2016 Libertadores/Sudamericana list beyond the table marks.
- Not staged: the 2016 mini tables (third position and final, one match each; derivable from the results), the rest of the 2019-20 Copa de Superliga (cancelled), Copa Argentina, Supercopa and Copa de la Superliga blocks of the pages, the lower divisions and who came up from Primera B Nacional.
- 2016-17 and 2017-18 qualification rows keep the printed footnote letters and their text in the row notes; the qualification of the 2018-19 pages for the Copa de la Superliga is outside the printed table.

## Next ideas
- 2020 to 2023 (Copa de la Liga Profesional, the 2021 two-zone seasons) from `arg2021.html` onward, same shapes.
- Libertadores/Sudamericana lists for these seasons from RSSSF's Copa pages and scorers from a second source (es Wikipedia).

## Fold (RB3-ARG16R, 2026-12-09)
- `incoming/RB3-ARG16R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
