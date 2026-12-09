# RB3-ARG06B: Argentine lower levels 2006-07 to 2008-09

Primera B Nacional, Primera B Metropolitana, Primera C and Primera D (57 CSV files, 5,367 data rows): league tables, every result, playoffs, promedios, and divisional movements.
Names, keys and CSV shapes copied from RB3-ARG03B (`league_table_`, `results_`, `results_..._playoff`, `relegation_table_`, `movements_`).

## Sources
- RSSSF, plain GET, HTTP 200, read as Latin-1 (accents kept, files written UTF-8): https://www.rsssf.org/tablesa/ `arg2-07/08/09` (B Nacional), `arg3-07/08/09` (B Metropolitana), `arg4-07/08/09` (C), `arg5-07/08/09` (D). Page file names carry the season end year (`arg2-07` = 2006-07). No other site used; no bot check met. Page-footer author emails and copyright text were not staged.
- `argall.html` was fetched but is titled "Clubs and List of Divisional Movements 1931-2006": its last row is 2005-06 (already staged by RB3-ARG03B). It has no rows for 2006-07 to 2008-09, so there is no argall movement data for this batch (source ceiling).
- Confidence: tables/results medium-high (one RSSSF page each, every table re-summed from its printed results); promedios medium; movements medium-low (see below).

## Files
| Level | 2006-07 | 2007-08 | 2008-09 |
|---|---|---|---|
| B Nacional | Apertura, Clausura, aggregate; 382 results; 17 playoff rows; promedios 20 | one table; 381 results; 8 playoff rows; promedios 20 | one table; 380 results; 8 playoff rows; promedios 20 |
| B Metropolitana | Apertura, Clausura, aggregate; 465 results; 13 playoff rows; promedios 22 | one table (21 clubs, byes); 421 results; 14 playoff rows; promedios 21 | one table; 421 results; 15 playoff rows; promedios 21 |
| C | Apertura, Clausura, aggregate; 383 results; 12 playoff rows; promedios 20 | one table; 381 results; 14 playoff rows; promedios 20 | one table; 380 results; 14 playoff rows; promedios 20 |
| D | Apertura, Clausura, aggregate; 307 results; 18 playoff rows; promedios 18 | one table; 306 results; 12 playoff rows; promedios 18 | one table; 306 results; 12 playoff rows; promedios 18 |

Result counts include one extra row for every abandoned match that was replayed (the `abd` row, blank goals, plus the replay "remaining N'"): 2006-07 B Nacional 2, B Metro 3 (+ one more in the playoff file), C 3, D 1; 2007-08 B Nacional 1, B Metro 1, C 1; 2008-09 B Metro 1. Only the replay counts in the table re-sum.
Every table has the full round-robin count of matches (e.g. 380 for 20 clubs, 306 for 18 clubs, 420 for 21 clubs).

Results columns follow the precedent (`date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`). Scorers printed on the page are kept in `note` ("as printed: ..."); `[at X]` goes to `venue`; other bracket text (abandoned, remaining N', closed doors, pens) to `note`. Attendance is never printed. Stages: `apertura`, `clausura`, `season` (single-tournament seasons); playoff stages are slugs of the printed headings (`reducido-promotion-playoff-qualifying`, `promotion-relegation-playoff...`, `second-promotion-playoff`, `championship-playoff`/`championship-final`...), `round` = `first-round-leg1`, `quarterfinals`, `semifinals-leg2`, `final-leg1`, `leg1`, `leg2`.
Relegation (promedios) tables: columns `pts_<y-2>`, `pts_<y-1>`, `pts_<y>` as printed in the page header; `-`/`0` as printed (`-` becomes blank, B Nacional `0` kept as 0); the `(M)`/`(I)` marker the page prints is in `note` ("page marks Metropolitana (M)"/"Interior (I)").

## Verification and printed faults
- Every league table was re-summed from its printed results (W/D/L, GF/GA, points = 3W+D); where the page disagrees with itself the printed row is kept and `note` says so. Differences found:
  - Printed deductions (the re-sum minus the printed points equals the NB deduction exactly): B Nacional 2006-07 Talleres -2; 2007-08 Nueva Chicago -18, Almirante Brown -18, Almagro -3; B Metro 2006-07 Morón -6, Talleres (RE) -5, Almirante Brown -3, Los Andes -2; D 2006-07 Leandro N. Alem -3, Midland -9. Noted per row ("minus N points deducted (page NB)"); the printed `[-2]` on Talleres 2006-07 is in the row note too.
  - Printed table faults (page disagrees with its own results, kept as printed): B Nacional 2006-07 aggregate Almagro and Ferro Carril Oeste (37 played printed, 38 results), B Metro 2008-09 Sportivo Italiano (draws printed 19; W+D+L = 42 on 40 played; points 74 match 19 W 17 D), C 2006-07 Apertura and aggregate GF totals differ from GA totals (431/433, 894/896).
  - Awards: C 2006-07 Excursionistas v Colegiales abandoned 1-1 in the 45' and "awarded 0-1 against both" (the NB prints "one match awarded 0-1 loss to both clubs"; stored with blank goals, counted as a 0-1 defeat for both in the re-sum, which then matches the printed tables); B Nacional 2008-09 Talleres v Atlético Tucumán awarded 0-4 (abandoned at 1-4 in 76'); B Metro 2006-07 Estudiantes (BA) v San Telmo awarded 3-0 (abandoned at 3-1); D 2006-07 Liniers v Berazategui awarded 0-1 ("Liniers dns"). `awd` rows keep the awarded score; the originally played score is in the note.
- Layout repairs on the raw text (data unchanged): wrapped `[...]` notes continued on the next line or on the tail of the following result line (arg2-09, arg4-07, arg5-07) were rejoined; two scores printed with a control character (U+0096, an en dash in cp1252) instead of a hyphen (Instituto 1-0 Tigre, arg2-07 Clausura round 19; All Boys 2-1 Belgrano, arg2-09 round 38) read as 1-0 and 2-1; a lowercase date `[sep 13]` (arg2-09 round 6) read as Sep 13.
- Dates: RSSSF prints day and month only. Seasons begin in the last days of July (first rounds `[Jul 26]`..`[Jul 30]`): July in the regular season is the first year, July in playoffs the second year; August to December first year, January to June second year. Postponed matches carry their own printed date, so a round can span months. Every regular-season row has a date; a round heading with no date line resets the date (none occurred).
- B Metro 2008-09: the page prints the quarterfinals with no "Reducido" heading; the stage is named `reducido-promotion-playoff-qualifying` by inference (flagged here, not in the rows).
- `Promotion/Relegation Playoff` is one printed heading used for two different ties on the same page in several seasons (e.g. B Nacional 2006-07: 1st/2nd level Huracán v Godoy Cruz and Tigre v Nueva Chicago, then 2nd/3rd level Estudiantes (BA) v Ferro and Guillermo Brown v Ben Hur); both share a stage name, the clubs tell them apart.
- Two-leg playoffs without a printed date per leg use the leg heading date; no leg dates were guessed. Penalties and "away fans banned" are in `note`.
- Promedios: each row checked total = sum of season columns and average = total / MP. Faults kept and listed in `note`: C 2006-07 San Miguel (printed total 111, columns 113; average 1,0865 vs 1.0673), Ituzaingó (printed average 1,0526 vs 1.1579); B Metro 2007-08 Sportivo Italiano (average 1,257 vs 1.2672); B Nacional 2008-09 Platense (total 140, columns 134); D 2008-09 Deportivo Paraguayo (138 v 137), Centro Español (33 v 32). Averages written with a dot, with the page's own decimals (3 or 4). The 2008-09 B Nacional table lists rows in the printed order (12, 13, 11 ...).
- The first printed copy of each "Final Table" (before the rounds) equals the last copy except C 2008-09, where Luján's old-style `3` column garbage is absent from the later copy; the later copy is staged.

## Movements
`movements_2006-07_2008-09_argentina-b.csv` (61 rows) is NOT from argall (it ends at 2005-06). It is read from the season pages' own printed statements (table status "Promoted"/"Relegated"/"Champions", `NB:` lines, playoff outcome lines), each row quoting the line in `note`; row of year Y = moves played from Y+1, as in RB3-ARG03B. Movements: `promoted`, `relegated`, `stayed_after_playoff` (the club won or lost a promotion/relegation tie and stayed), `champions_no_move_printed` (Olimpo 2006-07: page prints only "Champions"). `from_level`/`to_level` use A, BN, BM, C, D; blank where the club leaves for or arrives from a level not staged (interior third level, the first-level list, unaffiliated). Clubs promoted into B Nacional from the interior (2007-08, 2008-09, other than those printed) and promoted into Primera other than via the lines above are not on these pages and are not staged.

## Gaps
- No per-match attendances, line-ups; venues only where the page prints `[at X]` (B Metro/D heavy, B Nacional light).
- argall has no 2006-07..2008-09 rows (above); no first-level list for these seasons; Torneo Argentino A/B and interior levels not part of the batch.
- The `-ar-unresolved` ids and the page's short names (Dep./Dvo./Sp./Alte./J.J.) are mapped by table names of the same page, by clubs in that division, and by the RB3-ARG03B ids; no name was resolved by guess.

## Club ids
Reused: staged and existing ids and the `-ar-unresolved` ids of RB3-ARG03B and earlier batches (names mapped by matching each printed table row of arg2-04..arg5-06 to the staged RB3-ARG03B table rows; `quilmes-cricket-club` is the id RB3-ARG06R uses for Quilmes (first level 2006-07), `club-atletico-tucuman` for Atlético Tucumán).
**New id:** `centro-espanol-ar-unresolved` (Primera D 2006-07 to 2008-09; the page prints no town). Unsure pair for the PM: staged `centro-espanol-villa-sarmiento-1965` (Primera D 1965-66, town Villa Sarmiento) may be the same club; not merged because no page read here says so.
Other unsure pairs: `villa-mitre-ar-unresolved`, `sportivo-ben-hur-ar-unresolved`, `guillermo-brown-ar-unresolved` already existed; `huracan-tres-arroyos-ar-unresolved` is the Huracán (TA) of B Nacional 2006-07.

## Next ideas
1. es Wikipedia season articles for B Metropolitana, C and D 2006-07 to 2008-09 (attendance, round dates, line-ups) to confirm the venue-less fixtures.
2. Torneo Argentino A and B 2006-09 (interior clubs promoted into B Nacional: Boca Unidos, Patronato, Guillermo Brown ...) and the argall-style level list for those clubs.
3. Resolve `centro-espanol-ar-unresolved`, `sportivo-ben-hur-ar-unresolved` and the Huracán (TA) / Villa Mitre ids with club pages.

## Fold (RB3-ARG06B, 2026-12-09)
- `incoming/RB3-ARG06B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
