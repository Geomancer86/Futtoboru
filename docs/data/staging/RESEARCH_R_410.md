# R-410 (PACK A, D56): pack-ready tooling for 1893-94..1897-98

Branch `ws/R-R-410`. Files: `tools/data/pack_ready.py`, `tools/data/test_pack_ready.py`, `docs/data/league_table_<s>_first/_second.csv` and `docs/data/facup_<s>.csv` for 1893-94 to 1897-98 (15 files).

## Tool
- `pack_ready.SEASONS` now 1889-90..1897-98. Divisions are read from each staged `season.json`: a `football-league-second` edition means two Leagues (`_first`/`_second` files), else one; the old `DIVISIONS` dict stays as fallback. 1889-93 output is byte-identical to before (checked by diffing the report).
- A season with no reference table yet takes its members from the staged edition's `participants` (squads and clubs are still checked).
- New check: a reference table must add up (P = W+D+L, points = 2W+D unless the note says `deduct`, goals for = goals against in total); a failure is a blocker. The report says "present and adds up (no results to reproduce it from)" until results CSVs exist.
- Tests: `tools/data/test_pack_ready.py` (19 tests; the CSVs of the five seasons are checked against the staged editions).

## Reference CSVs
Tables: Wikipedia "<y>-<y> Football League" (one page per season, both divisions, plus test-match results in the `note`); every table checked in code (P/W/D/L, points, GF = GA totals, members = staged `participants`). Wikipedia marks the Second Division tables of 1894-95 to 1897-98 "citation needed"; Steve's Football Stats Second Division pages 404 (R-405), so no second source was read. Ids follow the staged editions (`ardwick` is Manchester City from 1894, `royal-arsenal`, `walsall`).
FA Cup: Wikipedia "<y>-<y> FA Cup", first round proper to the final, replays as `R1R`.. `SFR` (second replays also `R3R`), final attendance and venue only.
- Not in the CSV: 1894-95 first round Barnsley St Peter's 2-1 Liverpool, declared void after the extra-time dispute and replayed (4-0 on 11 Feb 1895); only the replay is listed.
- Club id `fairfield` (1894-95, Sunderland 11-1) is not in staging or core clubs; add to the club staging if the cup reference is to be used.
- The 1897-98 page's text dates the Forest v Southampton semi-final replay 24 March 1898 and says "the following Wednesday" (24 March was a Thursday); the dated figure is used.
- Not read: qualifying rounds; semi-final venues.

## `--pack-ready` per season (blockers; all four seasons beyond 1893-94 share the first two)
All five: `results_<s>_first.csv` and `_second.csv` missing (R-409 writes them); clubs not in core (all staged; 14-16 per season: ardwick, burslem-port-vale, burton-swifts, darwen, lincoln-city, liverpool, newcastle-united, newton-heath, royal-arsenal, sheffield-united, sunderland and, by season, middlesbrough-ironopolis, northwich-victoria, rotherham-town, burton-wanderers, bury, leicester-fosse, loughborough, blackpool, gainsborough-trinity, luton-town).
- 1893-94: 4 blockers. Results (2 files); clubs not in core (14); no squad record: darwen, burton-swifts, rotherham-town. 20 of 31 clubs have 11+ sourced men.
- 1894-95: 4 blockers. Results; clubs not in core (15); no squad record for 12 clubs (bolton-wanderers, notts-county, leicester-fosse, grimsby-town, darwen, burton-wanderers, royal-arsenal, burton-swifts, rotherham-town, lincoln-city, walsall, crewe-alexandra). 7 of 32 clubs 11+ sourced.
- 1895-96: 4 blockers. Results; clubs not in core (16); no squad record for 21 clubs. 8 of 32 clubs 11+ sourced.
- 1896-97: 4 blockers. Results; clubs not in core (16); no squad record for 24 clubs. 7 of 32 clubs 11+ sourced.
- 1897-98: 4 blockers. Results; clubs not in core (16); no squad record for 23 clubs. 7 of 32 clubs 11+ sourced.
Notes only (not blocking): placeholders/unsourced squad men (61, 41, 30, 38, 21), open dedupe pairs (4, 2, 2, 5, 2), double-squad men (3, 0, 1, 0, 2).
Once R-409 lands the results CSVs, the table-reproduction check runs by itself and any wrong figure in either source shows up as a mismatch.

## Fold (R-410, 2026-12-03)
- `incoming/R-410/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
