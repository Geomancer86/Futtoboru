# RB3-ARG20B: Argentine lower levels 2020 (Transición), 2021, 2022 and 2023

Primera Nacional, Primera B Metropolitana, Primera C and Primera D: league tables, every printed result (date, score, venue), playoffs and finals, and movements.
83 CSV files, 5,058 data rows: results 16 files (4,066 rows), playoff results 13 files (167), league tables 53 files (802), movements 1 file (23).
Names, keys and CSV shapes copied from RB3-ARG12B (`league_table_`, `results_`, `results_..._playoff`, `movements_`). Season keys as the top-flight sister batch RB3-ARG20R: `2020`, `2021`, `2022`, `2023` (calendar years). Level slugs as 12B: `bnacional`, `bmetro`, `c`, `d`.

## Sources
RSSSF, plain GET, HTTP 200, no bot check, nothing circumvented; raw HTML read as windows-1252, tags stripped, parsed by script (scratch scripts in the lane worktree `.scratch/`, untracked). No `@` in any file. Every level sits on the same page as the top flight of 20R:
- `arg2020.html` ("Argentina 2019/20"): the **Campeonato Transición 2020** of each level (Primera Nacional, Primera B, C, D; played Nov 2020 to Feb 2021, no relegation). The 2019/20 seasons of the same levels sit on the same page (the page also prints the Federal A and Regional tournaments); they are the season of the earlier lower-level batch and are **not** staged here.
- `arg2021.html`, `arg2022.html`, `arg2023.html`: Primera Nacional, Primera B, C, D 2021, 2022, 2023 (the pages also print Torneo Federal A, Regional Federal Amateur and the national teams: not part of the batch).
- `arg2020a`...`arg2023a` do not exist (404), as in 20R. es Wikipedia was not needed: every level of every season is on RSSSF.
- Confidence: tables and results medium-high (one source per season; every table re-summed from the printed results), movements medium (only what the page prints), whole batch single-source.

## Files
Results: `results_<season>_argentina-<level>.csv` holds every round-numbered match (round-robin phases, Apertura/Clausura, zones); `..._playoff.csv` holds the matches with no round number (Reducido, finals, promotion and third-promotion playoffs). Columns `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (attendance blank: not printed). Tables: `league_table_<season>_argentina-<level>-<variant>.csv` (`season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`); `note` carries the status text printed beside the row, `headquarters printed: ...` on the full tables, the printed NB, and any re-sum difference. Movements: `movements_2020_2023_argentina-b.csv` (`season,movement,club_id,club_printed,from_level,to_level,note,source`; level codes `BN,BM,C,D,A` as 12B; a row of year Y = moves played from Y+1).

| Level | 2020 Transición | 2021 | 2022 | 2023 |
|---|---|---|---|---|
| Primera Nacional | 112 + 19 playoff, 4 group tables (2 zones x 2 phases) | 578 (Zona A 272, Zona B 306) + 12, full, 2 zone tables, final table | 666 + 14, full + championship table | 648 + 22, full, Zona A and B tables |
| Primera B | 45 + 7, 3 tables | 281 + 14 (Apertura 136, Clausura 136, Complemento groups 9), 7 tables | 272 + 10, 4 tables | 272 + 15, 4 tables |
| Primera C | 51 + 8, 3 tables | 117 (one tournament, no playoffs printed), 2 tables | 342 + 10, 4 tables | 342 + 15, 2 tables |
| Primera D | 42 + 7, 2 tables | 23 (one interrupted tournament), 2 tables | 110 + 14, 4 tables | 165, 3 tables |

`stage` is built from the page headings: `group-a`, `group-b`, `opening-tournament`, `closing-tournament`, `first-tournament`, `second-tournament`, `season`, `championship`, `complement-tournament-group-a/b/c`; 2020: `first-promotion-classification[-group-a/b]`, `second-promotion-classification[-group-a/b]`; playoffs `reducido[-second|third|fourth-promotion]-first-phase|second-phase|quarter-finals|semi-finals|final|first-leg|second-leg`, `second-promotion-first-phase` ... `second-promotion-final`, `final-stage` (C/D 2020 final of the first promotion), `final` (the Primera Nacional 2020 final of the first promotion, 2021 championship final, 2023 first-promotion finals), `third-promotion` (2020 Primera B third promotion match, shared with Federal A), `closing-tournament-championship-playoff`. Table `-variant`: `full-table` (the page's non-official all-phase table, printed before the matches), the stage name, `final-table` / `general-table` (the page's final or general table).
Penalty shoot-outs: the page prints `[8] 0- 0 [7]` (home first); the score columns hold the played score and the row note has `decided on penalties 8-7 (home-away)`; printed tables count them as draws (verified). Dates: month, day and weekday are printed; the year was chosen so the weekday matches (0 mismatches in 4,233 matches, no match without a date). Venue is printed for every match with city and province letter; descriptors printed in the venue cell (`abandoned at ...`, `pso`, `awarded ...`) are moved to `note` as `printed note: ...`.

## Verification
- Every table was re-summed from its printed results (W/D/L, GF/GA, points = 3W+D), against the matches of its own stage (or all league / all matches for the full tables). **0 differences** in all but these, which are printed point deductions (kept as printed, difference in `note`):
  - Primera Nacional 2022: CD Maipú 45 printed, 48 re-summed ("3 points deducted"), in the championship and the full table.
  - Primera C 2022: CDyM Leandro N. Alem 3 points deducted (printed 39 / closing 11, re-summed 42 / 14), in the closing, general and full tables; the page also prints Club Luján's 3-point deduction as revoked, and the table matches the results for Luján.
  - Primera Nacional 2023: CSyA Guillermo Brown 3 points deducted (Zona A and full table).
- Round-robin completeness: Nacional 2021 272 + 306 (17 and 18 clubs), 2023 342 + 306, 2022 666 (37 clubs); B Metro 2 x 136 (17 clubs, 2021-23), C 2022 2 x 171 and 2023 342 (19 clubs), D 2022 2 x 55, D 2023 55 + 110 (11 clubs); no club twice in a round.
- Page typo: Primera Nacional 2022 prints the header `Round 24` twice and no Round 25; the second block is numbered 25 and every such row says so in `note`.
- Primera Nacional 2023 (Quilmes v Gimnasia y Esgrima de Mendoza): the page prints the abandoned part with no score ("abandoned at 0-0 in 45m HT, remaining time on 3 Nov") and, on 4 Nov, the remaining time as 1-0 ("remaining time of Oct 28"). The first row has blank goals and is not counted in the tables; the 4 Nov row is.
- Primera D 2021 (12 clubs): the page prints one Apertura with 23 matches and no further phase; one line prints a fixture with no score and no text (CSyD Muñiz v CSyD Yupanqui), not staged.
- No promedios are printed for these levels (only the top flight has them), so there is no `relegation_table_` file. The Primera Nacional 2021 final table prints a P/MP column (stored in `note`).

## Movements
23 rows, only what the page prints (table status text and lines such as "won the championship and got the promotion"): 2020 (Sarmiento BN to A, Almirante Brown BM to BN, Claypole and Atlas D to C, Cañuelas FC champion of Primera C with no promotion line), 2022 (Belgrano promoted; Santamarina and Sacachispas relegated from BN; Urquiza BM to C; Defensores Unidos BM to BN; El Porvenir relegated; Argentino de Merlo C to BM; Yupanqui D to C), 2023 (Flandria and Villa Dálmine relegated from BN; Ituzaingó from BM; Laferrere, Midland, Liniers, Italiano C to BM; Arenas and Yupanqui relegated from C; Español champion of D). `to_level` is blank where the page prints no destination.

## Gaps
- 2021: the pages print no promotion or relegation text at all for these levels (only `Championship final` / `Reducido` statuses); the finals and Reducido are in the playoff results but no movement row is written (nothing is stated). The same for the Primera Nacional 2020 second promotion, Primera B 2020 third promotion, 2022 Primera B Reducido, Primera C 2020 second promotion, and the 2023 Primera Nacional first/second promotions and Primera B and C championship playoffs: results are staged, who went up is not printed.
- No attendances, line-ups, scorers or referees (RSSSF prints none); no promedios for the lower levels.
- Reducido and Complemento mini-tables printed by the pages are not staged (they equal the playoff results); the first full-name table of each page (the `full-table`) carries only the non-official aggregate.
- The 2019/20 seasons of the four levels are on `arg2020.html` and are left to the earlier lower-level batch (not on origin/research when this lane ran).
- Torneo Federal A, Regional Federal Amateur and interior promotions into Primera B (Douglas Haig, a Federal A club, appears only in the 2020 and 2023 third-promotion matches, id `douglas-haig-pergamino`).

## Club ids
Ids are reused from staging `clubs.json` and the 12B/06B/09B tables (`-ar-unresolved`, `-1965`). **New ids** not found anywhere: `real-pilar-ar-unresolved` (Real Pilar FC, Primera C), `mercedes-buenos-aires-ar-unresolved` (Club Mercedes, Primera D, venue Liga Mercedina de Fútbol, Mercedes, B).
Unsure pairs for the PM: `juventud-unida-san-miguel-1965` is the 12B id for "Juventud Unida" in Primera C 2015 and is reused for "CDyS Juventud Unida" (Primera D 2020-23, a club whose matches are at Ramón Roque Martín, El Libertador, B); `centro-espanol-ar-unresolved` (12B Primera D 2015 "Centro Español") reused for "CSyR Español / Centro Social y Recreativo Español"; `deportivo-espanol-buenos-aires` for Primera C "Club Deportivo Español"; `santamarina-ar-unresolved` is used for both "CSyD Santamarina" (Tandil, Primera Nacional 2020-21) and "CyB Ramón Santamarina" (Primera Nacional 2022): the page lists them in separate seasons, both Tandil; `racing-cordoba-1965` for "CA Racing" (Racing de Córdoba, Primera Nacional 2022); `jj-urquiza-1965` for "ASyD Justo J. de Urquiza" (12B id); `central-cordoba-rosario` for Primera C "CA Central Córdoba" (page HQ Rosario, S) and `instituto-atletico-central-cordoba` for "Instituto ACC".

## Next ideas
1. es Wikipedia season articles for Primera Nacional/B/C/D 2021-23 for attendances, scorers, referees and who went up where the RSSSF page prints no line (2021 and the Reducido winners).
2. The 2019/20 lower levels from `arg2020.html` if the earlier lower-level batch does not cover them.
3. Federal A / Regional Federal Amateur 2020-23 (same pages) for the interior promotions into Primera B.

## Fold (RB3-ARG20B, 2026-12-09)
- `incoming/RB3-ARG20B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
