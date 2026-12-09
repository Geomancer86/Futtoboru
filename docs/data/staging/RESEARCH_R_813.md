# R-813 (PACK-90 prep, 1890-91)

- FA Cup 1890-91: preliminary round + 4 qualifying rounds and 22 exempt (12 League + Stoke + 9 byes) sourced from Wikipedia; written into `seasons/1890-91/season.json` directly (an incoming season.json is not folded over an existing one).
- Evidence/positions: Sunderland, Burnley, Stoke, Small Heath, Port Vale, Sheffield United squad tables; Everton prose. No 1890-91 season page or no table for the rest.
- Irish League 1890-91: competition `irish-league` (this folder), edition in season.json, `docs/data/irish_table_1890-91.csv`; grid reproduces the printed table except Ulster GA, Distillery GF, Glentoran GF (kept as printed).

## Fold (R-813, 2026-12-05)
- `incoming/R-813/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `competitions.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
