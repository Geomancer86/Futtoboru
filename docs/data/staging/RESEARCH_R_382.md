# R-382: Scottish, Welsh, Irish and NI clubs in Europe 2018-19 to 2024-25 (lane, 2026-12-03, partial)

Sonnet lane, fetch tool only (English Wikipedia club-season pages, `20xx-yy in Scottish football`, UEFA qualifying and knockout-phase pages; no bot check or refusal met). Every page was summarised by a small model and most pages are longer than the 100000 characters one read covers, so every figure is `unverified`. Events only (`era/events.json`): 39 `press` news events, one per club-season, 84 two-leg or single-leg ties and 6 group-stage blocks (Rangers 2023-24 Europa League Group C, 2024-25 league phase; Kilmarnock 2024-25 as printed; Hearts 2022-23 Conference group matchdays 1-4 and 2024-25 league phase; Motherwell 2022-23 totals). Scope = the club's own game country (Northern Irish clubs use `ireland` as in core). Ties already staged (Celtic and Rangers group stages 2018-22, 2022-23 Group A/F, 2023-24 Group E, Celtic 2024-25 league phase, the 2022 Europa League final, TNS/Linfield/Dundalk/Shamrock/Connah's Quay first-round events of R-3xx) were skipped, and so were the 2018-19 Champions League first-round ties of Celtic v Alashkert, TNS, Crusaders and Cork City and Celtic v KR 2020-21 (already staged by R-309 at score level). Exception: Celtic v Sarajevo 2019-20 is staged again because R-309's reading is garbled (it records Celtic 2-5 on aggregate yet advancing; the club page prints Sarajevo 1-3 Celtic and Celtic 2-1 Sarajevo, 5-2 on aggregate).

## Code checks (scratch `.scratch/gen.py`, untracked)
- 84 ties: printed aggregate equals the sum of the legs (compared as a pair): 0 mismatches. Advancing club derived from the aggregate only; level or incomplete ties say so.
- Scorer minutes per leg against the score: every difference is explained in the text (own goals listed under a side, a minute cut off, a card icon read as a scorer, a missing scorer).
- Rangers 2023-24 Group C grid: 11 points, GF 8, GA 6 agree with the six scores.

## Defects as printed (nothing repaired)
- Rangers 2021-22 round of 16: Scottish-football page prints aggregate "2-4"; the knockout-phase page prints 4-2 Rangers.
- Celtic 2019-20 UCL 3Q: text "5-4 aggregate defeat" against scoreboard "4-5". AIK leg 2: goal at 34' credited to Johnston (club page) or Linnér own goal (national page). Rangers 2019-20 R32 leg 2 date read as 26 Feb (not checked against the 27 Feb of Celtic's tie).
- Kilmarnock 2024-25: the read is internally inconsistent (table "Kilmarnock first" but home/away labels follow the venue; Tromsø 1-0 Kilmarnock conflicts with a play-off round). Orientation unresolved.
- Coleraine v Spartak Subotica 2018-19: summary table prints leg 2 "2-0" against a 1-3 aggregate (home order, not tie order).
- Rangers 2023-24 round of 16 v Benfica not staged (the two pages disagree).

## Not reached (club-seasons and ties)
- Celtic: 2022-23, 2023-24 (only groups, staged); Rangers: 2021-22 quarter-final leg 2 and semi-final v RB Leipzig; 2023-24 Group C dates for MD5/MD6 and the Benfica tie; 2024-25 round of 16 leg 2 and quarter-final v Athletic Club; 2025-26 out of scope.
- Hibernian 2023-24 play-off leg 2 (agg 8-0 as printed in prose); Aberdeen 2023-24 play-off leg 2 and the Conference group; Hearts 2022-23 matchdays 5-6; Motherwell 2020-21 (Europa League, page part with the section not reachable) and 2022-23 match detail (v Sligo Rovers); Kilmarnock 2024-25 orientation; Livingston, Dundee United 2021-22 none, St Johnstone none further.
- Welsh, Irish and NI clubs 2019-20 to 2024-25: all unread (Shamrock Rovers, Dundalk, Bohemians, St Patrick's, Derry City, Shelbourne, Sligo Rovers, Cork City, TNS, Connah's Quay, Bala, Barry, Cardiff Met, Newtown, Caernarfon, Haverfordwest, Penybont, Linfield, Larne, Coleraine, Crusaders, Glentoran, Cliftonville). The competition qualifying pages truncate at 100000 characters per read and mostly print summary tables without dates, venues or scorers, so 2018-19 events from them are summary-only for Dundalk, Shamrock Rovers, Connah's Quay, Derry City, Cliftonville, Coleraine, Bala Town and the Europa League rounds of TNS, Crusaders and Cork City. Missing for 2018-19: Bohemians, St Patrick's, Linfield, Larne, Glentoran, Sligo, Shelbourne (not in Europe or not read).
- Rangers' 2022 final and Celtic/Rangers group stages 2018-22 were already staged.

## Clubs
No clubs, people or squads staged. Opposition clubs are named in text only (no ids added); staged ids not looked up one by one (`remaining_clubs.py --check`).

## Next
1. Club-season pages read at the offsets after 100000 characters for the Welsh, Irish and Northern Irish clubs (or the `... qualifying (first and second round matches)` transclusion pages) for 2019-20 to 2024-25.
2. The remaining Scottish gaps above (leg 2s, semi-final, Benfica, Athletic Club, Motherwell 2020-21).
3. Opposition-club records for the Gibraltar, Faroe and Andorra sides named here.

## Fold (R-382, 2026-12-03)
- `incoming/R-382/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
