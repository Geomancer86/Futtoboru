# PROMO-01 report: dry-run promotion of 1889-90 .. 1893-94

Command: `python tools/data/promote_season.py --season 1889-90,1890-91,1891-92,1892-93,1893-94 --dry-run --out <tmp>`
(chained on one copy; the real `gamedata/core` is never written). Result: **0 blockers, 0 validator errors in every season.**

Changes that made 1892-93 and 1893-94 pass:
- The dry-run copy now applies staged era events that carry effects (`era/events.json`, `era/promotion_events.json`) and
  are not in core, effective by the end of the promoted season. `league-1892-first-division-sixteen` (16 clubs from
  1892-09-01) is applied for 1892-93; the 1893-94 First Division stays 16.
- New staged, sourced events `league-1892-second-division-twelve` and `league-1893-second-division-fifteen`
  (`docs/data/staging/era/promotion_events.json`) set `league.secondDivisionClubs` (12, then 15). The copy's baseline
  gets `league.secondDivisionClubs: 0` (core lacks it; see `proposed/league_1892_reference.json`). The Second Division
  size check of season_rules now runs for 1892-93 (12) and 1893-94 (15) and passes.
- 1893-94 is a start season (D61 Q-6 B): the copy lists it in `pack.json` `startSeasons`, so the "every League member has
  an XI" rule is checked on it (passes).
- Person ids: a staged `-1865` / `-1865-N` man promoted into the copy gets `stem-u`, `stem-u2`... (or `stem-YYYY` when
  his staged `born` year is a real one other than 1865). Staging ids are untouched. The map old -> new is written to
  `<out>/person_id_map.json` (kept across chained seasons); squads, moves and the person history text of the copy use the new ids.

| Season | clubs | grounds | people | competitions | ids renamed | era events applied |
|---|---|---|---|---|---|---|
| 1889-90 | 53 | 22 | 346 | 0 | 224 | none |
| 1890-91 | 26 | 18 | 284 | 0 | 214 | none |
| 1891-92 | 13 | 5 | 220 | 0 | 161 | none |
| 1892-93 | 9 | 2 | 290 | 1 | 254 | league-1892-first-division-sixteen, league-1892-second-division-twelve |
| 1893-94 | 5 | 2 | 330 | 0 | 266 | league-1893-second-division-fifteen |

Warnings are cumulative on the chained copy (counts after each season: 641, 1370, 2086, 2876, 3681). Top 5 kinds, after 1893-94:
1. no position (3378)
2. only N players (an XI needs N) (169)
3. in N squads (90)
4. N people are placeholders (6)
5. in N squads with no sourced entry, a club outside the pack's editions (3, queens-park/st-bernards; smaller notes follow)

Per season the order is the same: "no position" (554, 1198, 1852, 2588, 3378), thin squads (50, 108, 147, 165, 169), men in several squads (23, 41, 57, 80, 90).
