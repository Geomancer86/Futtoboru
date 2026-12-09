# RB3-ARG20R: Primera (Argentina, first level) 2020 to 2023: Copa de la Liga Profesional and Liga Profesional

## Sources
RSSSF, plain HTTP 200 (no bot check, nothing circumvented). Raw HTML decoded as windows-1252, tags stripped, parsed with a script (scratch parser in the lane worktree `.scratch/`, untracked), not summaries. No `@` in any file.
- https://www.rsssf.org/tablesa/arg2020.html = "Argentina 2019/20": carries the **2020 Copa de la Liga Profesional ("Diego Armando Maradona", Nov 2020 to Mar 2021)**, the Trofeo de Campeones 2020 (played 2023) and, before them, the 2019/20 Superliga (already staged by RB3-ARG16R, not repeated).
- https://www.rsssf.org/tablesa/arg2021.html = "Argentina 2020/21": **Copa LPF 2021** and **Torneo Socios.com 2021** (the league), Trofeo de Campeones 2021.
- https://www.rsssf.org/tablesa/arg2022.html = "Argentina 2021/22": **Copa Binance 2022** and **Torneo Binance 2022**, general table, promedios, Trofeo de Campeones 2022, Supercopa Internacional 2022 (played Jan 2023).
- https://www.rsssf.org/tablesa/arg2023.html = "Argentina 2022/23": **Torneo LPF 2023** (first on the page), **Copa LPF 2023** (second), general table, relegation playoff, triennial averages, Trofeo de Campeones 2023, Supercopa Internacional 2023 (played Mar 2025).
- `arg2020a`, `arg2021a`, `arg2022a`, `arg2023a` do not exist (HTTP 404). The page-to-season shift of RB3-ARG16R continues: the page `argYYYY` is the season ending in that year, and it holds the cup and league of calendar year YYYY.
- Confidence: high for the numbers (every printed table re-summed from the results, 0 differences, see below), medium as a whole: one source per season; es Wikipedia / AFA not read.

## Season keys and slugs
Season key = calendar year (`2020`, `2021`, `2022`, `2023`), as `2016` in RB3-ARG16R. Slugs after `argentina-primera-`:
- `copa-de-la-liga-profesional` (the cup: group phase plus knockout; the printed "Full and non official table (All groups and phases)"), with `-group-a` / `-group-b` tables (2021-23) or `-zone-1` to `-zone-6`, `-championship-group-a/b`, `-complementation-group-a/b` (2020).
- `liga-profesional` (the league: 2021 "Torneo Socios.com", 2022 "Torneo Binance", 2023 "Torneo de la Liga Profesional"), single round-robin, 26 clubs / 25 rounds (2021), 28 clubs / 27 rounds (2022, 2023).
- `general-table` (2021-23: league plus the group phase of the cup, 38 / 41 / 41 matches; printed with the Conmebol marks), `trofeo-de-campeones`, `supercopa-internacional`, `relegation-playoff` (2023).
- 2020 has **no league**: the 2019/20 Superliga ended in March 2020 (RB3-ARG16R) and the next league was the 2021 Torneo; the 2020 season is the Copa only. No promedios or relegation in 2020 and 2021 (the page prints none; relegations were suspended).
Shapes are those of RB3-ARG16R: results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`; qualification `season,competition,slot,club_id,basis,source,note`. Points 3/1/0; `attendance` always blank (not printed). Source = `SRC:<url>`. The 2022 relegation file keeps the RB3-ARG16R shape (`pts_2019-20, pts_2021, pts_2022`, `pts_total`, `seasons_played`, `average`, `status`, `printed_points`, `printed_matches`, `average_computed`, `goal_average`, `note`); the 2023 file has a different shape because the page prints a single triennial line (see below).
- `stage` values: 2020 `zone-1`..`zone-6`, `championship-group-a/b`, `championship-final`, `complementation-group-a/b`, `complementation-final`, `sudamericana-2022-playoff`; 2021-23 `group-a`, `group-b` (both clubs in the same group), `intergroup` (the one interzonal match per club, the page prints the zones as interleaved rounds), `quarter-final`, `semi-final`, `final`; league `liga-profesional`. The group of a match is derived from the printed group tables (the page does not label it); every club has the same group in all its group matches.
- Penalties: the page prints the shoot-out score in square brackets around the score (`[5] 1- 1 [3]`, home first). The score columns hold the printed score after extra time, the shoot-out is in the row `note` ("decided on penalties 5-3 (home-away)"), plus the page marks `aet`/`pso` (stripped from the venue, kept in the note). Printed tables count a shoot-out as a draw (verified: Boca 2020, Colón 2021 etc.).
- Dates: the pages print month, day and weekday (`[Feb 12, Fri]`); the year follows the chronology and the weekday was checked against it: **0 headings disagree with their weekday** in these four seasons. Postponed matches are printed under their own date inside the round; the stored date is the printed one.
- Venue: printed for every match with city and province letter as printed (one 2023 row prints `Córdoba X` without comma, kept). Scorers, referees, attendances and line-ups are not printed.

## Files (counts)
46 files with this note: 14 results files (1,806 rows), 26 league tables (399 rows), 2 relegation tables (56 rows), 4 qualification files (36 rows).

| Season | Results | Tables | Relegation / qualification |
|---|---|---|---|
| 2020 | Copa 135 (6 zones x 12, 2 championship groups x 15, 2 complementation groups x 15, 2 finals, 1 Sudamericana playoff) + Trofeo semifinal 1 | Copa full 24, zones 6 x 4, championship A 6 / B 5, complementation A 6 / B 6 | none printed; qualification 1 |
| 2021 | Copa 176 (2 x 78 group, 13 intergroup, 4 QF, 2 SF, 1 F) + Liga 325 (25 x 13) + Trofeo 1 | Copa full 26, groups 13 + 13, Liga 26, general 26 | none printed; qualification 13 |
| 2022 | Copa 203 (2 x 91, 14 intergroup, 4, 2, 1) + Liga 378 (27 x 14) + Trofeo 2 + Supercopa Internacional 1 | Copa full 28, groups 14 + 14, Liga 28, general 28 | promedios 28; qualification 12 |
| 2023 | Copa 203 + Liga 378 + relegation playoff 1 + Trofeo 1 + Supercopa Internacional 1 | Copa full 28, groups 14 + 14, Liga 28, general 28 | triennial averages 28; qualification 10 |

## Results in one line
- **2020 Copa (Diego Armando Maradona)**: 24 clubs, 6 zones of 4; the top two of each zone to the championship phase, the rest to the complementation phase. Champion **Boca Juniors**: Banfield 1-1 Boca, 5-3 on penalties for Boca (17 Jan 2021, San Juan del Bicentenario, Sánchez de Loria, J); the page prints the penalty numbers `[3]`/`[5]` with Banfield (home) first. Complementation Final: Vélez 3-1 Rosario Central (16 Jan 2021). Playoff for the 2022 Sudamericana place: Banfield 3-2 Vélez (31 Mar 2021); the 2021 page tells that Banfield has the 2022 Sudamericana place "due to 2020 League Cup". Printed final table (13 matches for Banfield and Vélez): Banfield 27, Vélez 24, River 23. Trofeo de Campeones 2020 was played in 2023: semifinal Banfield 2-3 River (22 Feb 2023, Mario Alberto Kempes, Córdoba); the final line (Boca v River) prints `TBD` and no score, not staged.
- **2021 Copa LPF**: 26 clubs in 2 groups of 13 (12 in-group matches plus one interzonal). **Colón** champion: Colón 3-0 Racing (4 Jun 2021, San Juan); Colón won the quarter-final on penalties (5-3 v Talleres), Racing the semi-final on penalties (4-2 v Boca). Colón qualified to the Libertadores 2022 (printed).
- **2021 Liga (Torneo Socios.com)**: **River Plate** champion (54, 16-6-3), Defensa y Justicia 47, Talleres 46. Printed general table (league + cup group phase): River 75, Vélez 70, Talleres 66. Relegation: none printed. Trofeo de Campeones 2021: River 4-0 Colón (18 Dec 2021, Santiago del Estero).
- **2022 Copa Binance**: **Boca Juniors** champion, Boca 3-0 Tigre (22 May 2022, Mario Alberto Kempes, Córdoba). Quarter-final and semi-final shoot-outs as printed (Estudiantes 1-1 Argentinos, 3-4; Boca 0-0 Racing, 6-5; Tigre 1-1 Argentinos, 3-1).
- **2022 Liga (Torneo Binance)**: **Boca Juniors** champion (52, 16-4-7), Racing 50, River 47 and Huracán 47. Relegated by the promedios (2019-20, 2021, 2022; 103 matches): **Patronato 1.067 and Aldosivi 0.990**, marked `(Relegated)` on the page. Qualification from the general table: Libertadores 2023 Racing, Boca (as League Cup and Professional League champion), River, Argentinos, Huracán, plus Patronato as Copa Argentina champion; Sudamericana 6-11. Trofeo de Campeones 2022: Racing 3-2 Tigre (semifinal, aet), Racing 2-1 Boca (final, aet, 6 Nov 2022). Supercopa Internacional 2022: Racing 2-1 Boca (20 Jan 2023, Al Ain, UAE).
- **2023 Liga (Torneo LPF)**: **River Plate** champion (61, 19-4-4), Talleres 50, San Lorenzo 46. Tie-break columns (GD, GF, FP1, FP2) printed in the table note.
- **2023 Copa LPF**: **Rosario Central** champion, Central 1-0 Platense (16 Dec 2023, Santiago del Estero); quarter and semi-finals on penalties as printed (Huracán-Platense 2-4, Godoy Cruz-Banfield 5-3, Racing-Central 6-7, River-Central 0-2, Godoy Cruz-Platense 5-6). Trofeo de Campeones 2023: Central 0-2 River (22 Dec 2023). Supercopa Internacional 2023 (played in 2025 in Paraguay, 5 Mar 2025): River 0-0 Talleres, 2-3 on penalties for Talleres (as printed).
- **2023 relegation**: printed Triennial General Table of Averages (2021 to 2023; 120 matches for clubs present throughout): **Arsenal 0.958 "(First Relegation)"** (status `Relegation` in the file). Colón (1.283) and Gimnasia (1.341) tied on 45 points in the 2023 general table and played the "Second relegation playoff": Gimnasia 1-0 Colón (1 Dec 2023, Rosario); the page does not print that Colón was relegated, the file stores no status for the two clubs (note only).

## Verification (every printed table re-summed from its results)
- 2020: full Copa table (24 clubs, all 135 matches, shoot-outs as draws), the 6 zone tables, the 2 championship-group tables and the 2 complementation-group tables: **0 differences in P, W, D, L, GF, GA and points**.
- 2021-23 Copa: full tables (28 matches count: group phase plus knockouts, 26 / 28 / 28 clubs), group A and B tables (the group's 12 or 13 in-group matches plus the club's interzonal match): **0 differences**. 2023 group tables carry extra tie-break columns, stored in the notes.
- Liga 2021 (26 x 25), 2022 and 2023 (28 x 27): every round has every club exactly once; the first printed table equals the results; the second printed copy of the table is identical in every column (checked in the script).
- General tables 2021 (38), 2022 (41), 2023 (41) equal the sum of the league and the cup group phase results: **0 differences**.
- Promedios 2022: every printed `pts_total` equals the sum of its columns and the printed average equals total/matches (truncated to 3 decimals), except **three printed 2022-column typos**: Vélez 43 (the 2022 general table says 46, the printed total 155 = 39+70+46), Talleres 43 (46; total 149 = 37+66+46) and Lanús 35 (36; total 128 = 36+56+36). The columns are stored as printed and the row notes say so. The 2021 and 2022 columns of every other club equal the staged 2021 and 2022 general tables, and the 2019-2020 column equals the RB3-ARG16R `pts_2019-20 + pts_cs2020` (the page's 2019-2020 column counts the one Copa de Superliga match; 103 matches = 24 + 38 + 41).
- Triennial 2023: all 28 printed lines (P, W, D, L, GF, GA, Pts) equal the sum of the staged 2021, 2022 and 2023 general tables (clubs not present in all three seasons add only the seasons played: Belgrano and Instituto 41, Tigre and Barracas 82); the printed average equals Pts/P within rounding (printed with a decimal comma, stored with a point).

## Notes and identity decisions
- Every club id exists in `docs/data/staging/clubs.json`; **no new club ids** are proposed (30 clubs). New to this batch against RB3-ARG16R: `platense` (2021, printed "Platense", Vicente López / Florida), `barracas-central` (2022), `instituto-atletico-central-cordoba` (2023, printed "Instituto ACC"; Córdoba; it was not in the 2016-20 Primera), and `club-atletico-belgrano` (Córdoba, back in 2023). `club-atletico-central-cordoba-santiago-del-estero` is "Central Córdoba" (SdE) and Instituto is resolved first (its full name contains "Central Córdoba"); `club-atletico-tucuman` is Atlético Tucumán (San Martín de Tucumán is not in these seasons).
- Names were resolved against the clubs of that competition and season (the full table of the Copa or Liga: 24, 26, 28 clubs), by distinctive words; the script fails on zero or two candidates and did not fail.
- The Trofeo de Campeones, Supercopa Internacional and the 2023 relegation playoff are staged as small results files (season = the page's season key); the 2020 Trofeo final and the page's Copa Argentina / Supercopa Argentina / lower divisions are not staged.
- Qualification files read the printed marks of the general tables (`general table pos N`, basis = the printed text, the 2021 typo "Libertardores" kept with a note). 2020 has one row (Banfield, Sudamericana 2022). 2021 also has Colón's Libertadores place as Copa champion (printed under the final). Libertadores/Sudamericana places not marked on these pages are not staged.

## Gaps
- Not printed on these pages: attendances, scorers, referees, line-ups, deductions (none were printed in these seasons), fair-play details beyond the 2023 tie-break columns.
- Not staged: the 2020 Trofeo final (TBD), Copa Argentina, Supercopa Argentina, the lower divisions, who came up from Primera Nacional, the 2024 page (arg2024) which holds Copa and Liga 2024.
- The 2023 second relegation outcome (Colón) is inferred by readers, not printed; no status stored.

## Next ideas
- 2024 and 2025 (`arg2024.html` onward, Copa LPF + Liga + Trofeo), same shapes.
- Libertadores/Sudamericana lists for these seasons from RSSSF's Copa pages and scorers/referees from a second source (es Wikipedia).
- The relegations/promotions of Primera Nacional 2020-23 from the same pages.

## Fold (RB3-ARG20R, 2026-12-09)
- `incoming/RB3-ARG20R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
