# RP-01: England Third and Fourth Division results 1965-66

Source: English Wikipedia "1965-66 Football League Third Division" and "... Fourth Division", Results grids (home = row, away = column), fetched with the fetch tool (one request at a time). RSSSF and StatsCrew were not needed. Files: `results_1965-66_third.csv`, `results_1965-66_fourth.csv` (same columns as `results_1965-66_first.csv`).

- Third Division: 552 rows (24 clubs x 23 home games). Club ids are those of `league_table_1965-66_third.csv` (Gillingham is `new-brompton`, as there).
- Fourth Division: 552 rows. Ids from `league_table_1965-66_fourth.csv`.
- Dates: the grids print none, so every date is blank. Attendance blank. All scores are as printed in the grids; no awarded or void matches, no same-club-both-sides lines, no repeated pairing.
- No new clubs; season.json is unchanged.

## Reliability check (rows against the printed tables, W/D/L/GF/GA per club)
- Third: first read 22 of 24 clubs reproduced. Gillingham GA (53 v 54) and Grimsby GF (67 v 68) differed; one re-read of the Gillingham v Grimsby pair gave Gillingham 3-2 Grimsby (first read said 3-1). After the fix 24 of 24 reproduce, no exceptions.
- Fourth: 24 of 24 reproduced at the first read, no exceptions.
- No `table_exceptions_RP-01.json` is filed (nothing differs).

## Fold (RP-01, 2026-12-06)
- `incoming/RP-01/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
