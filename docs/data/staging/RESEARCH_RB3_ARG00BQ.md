# RB3-ARG00BQ: quality audit of RB3-ARG00B (Argentine B Nacional, B Metro, C, D 2000-01 to 2002-03)

Audit only: RB3-ARG00B's files are untouched. Files here: `audit_RB3-ARG00B.csv` (one row per flagged table row), `corrections_results_RB3-ARG00B.csv` (file, action + the result columns).

## Method
1. Re-summed all 553 table rows from the staged results (stage filter per table; Apertura/Clausura/groups/aggregate; D 2002-03 groups include their inter-group games), with the batch's conventions (replayed abandoned matches not counted twice, printed awards applied, `[*]` deductions applied). The 105 rows with a "re-sum differs" note are the audited set.
2. Re-fetched the 12 raw RSSSF pages (`arg2-01`..`arg5-03`, plain GET, 200, Latin-1) and parsed every result line. For each page the sequence of printed scores equals the staged sequence (page games = staged rows: 460/487/390, 393/482/428, 320/326/326, 244/276/260, played abandoned rows included), and the home/away names map to one club id each. So no result is missing, doubled or mis-scored in the staged CSVs. One thing the score check cannot see is a wrong club id: a check of ids in results versus the season's tables found exactly one (below).
3. Remaining rows were classified from the page: award or deduction conventions, versus the printed table disagreeing with the printed results.

## Counts (105 audited rows)
| Class | Rows | What |
|---|---|---|
| (a) parser miss | 2 | one result with the wrong club id: `arg2-03` Clausura round 17 prints "San Martín 0-1 Gimnasia (J)" (no qualifier), staged for `san-martin-de-burzaco-ar-unresolved`; it is San Martín (San Juan). Affects the Clausura and general rows of San Martín (SJ) (played 19 printed, 18 re-summed; with the fix the row is reproduced exactly) |
| (b) printed fault | 96 | the page's table disagrees with the page's own results |
| (c) award or deduction | 7 | Luján and Sacachispas (C 2000-01 Apertura; Luján also general: "awarded 0-1 to both teams", stored 0-0), Deportivo Paraguayo (D 2002-03: "awarded 0-1 to both teams", original 2-2, no score staged), Sacachispas C 2000-01 general (3 points deducted), Almirante Brown B Metro 2001-02 (6 points deducted, `[-]`), Quilmes Cricket Clausura group A (the page deducts the 3 points in the General Table only; the staged note wrongly applied them here, the printed 20 points are correct) |

Corrections: 1 row (a `replace` in `results_2002-03_argentina-bnacional.csv`). RB3-ARG00B's own RESEARCH.md guessed an abandoned match for San Martín (SJ); it was this id slip. The two other "off by one" clubs it names (Ferrocarril Urquiza, Deportivo Paraguayo in D 2002-03) are explained: Paraguayo = awarded to both teams (class c); Urquiza's row is a plain goals fault (b).
Convention note (not an error): where the page prints "awarded X-Y, originally A-B" (C 2002 Excursionistas-Riestra, D 2001 Muñiz-Urquiza, Juventud Unida-Defensores Unidos) the staged row stores the original score and the award is in the note; the printed tables use the award. Anyone building tables from the results must apply those awards (they already match after that, and these clubs are not in the 105).

## Are the 96 (b) rows believable?
Yes. Reasons:
- The staged results equal the page's results on all 12 pages, so these are differences inside the source page.
- 20 of the 29 tables that hold an audited row are printed unbalanced: total GF != total GA (e.g. B Nacional 2001-02 general 1237/1257, D 2000-01 clausura 409/404, D 2002-03 northern 349/354) or total W != total L (B Nacional 2001-02 general 334/343, D 2002-03 northern 92/94). A table with the wrong totals cannot agree with a complete results list, so these are table-side faults.
- The typical row is small: 81 of 96 differ by goals only (mostly 1-2 goals in one column), 11 move a W/D/L or the played count, 4 are points only; 14 rows form 7 mirror pairs (one match tabulated differently for both sides, i.e. a typo in the result line or the table).
- Six rows are internally inconsistent on their own (printed points not 3W+D, W+D+L not P): Excursionistas C 2000-01 general (printed 53, 3W+D = 63), Victoriano Arenas D 2001-02 Apertura (24 vs 25), Deportivo Italiano B Metro 2002-03 Apertura (25 vs 27), Morón same (23 vs 21), Defensores de Cambaceres 2002-03 Clausura group B (17 vs 15), Almirante Brown (Arrecifes) B Nacional 2000-01 interior (W+D+L = 33 on 32 played).
- Kept as printed in RB3-ARG00B; no action needed beyond the one correction. The audit CSV gives, per row, printed minus re-sum.

Side note: my naive re-sum without the batch conventions flags 149 rows (44 more); they are deduction rows or replays and agree with RB3-ARG00B's own notes, so they are not listed.

## Fold (RB3-ARG00BQ, 2026-12-09)
- `incoming/RB3-ARG00BQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
