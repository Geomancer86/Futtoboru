# R-569 research (PACK D): Irish League and Irish Cup 1919-25; League of Ireland and FAI Cup 1921-25

Branch `ws/R-R-569`, 2026-12-04. Source: Wikipedia season pages (grids and cup rounds undated except finals; FAI Cup ties carry their own printed dates, checked on the raw wikitext of 1924-25). Method of R-548.

## Files (docs/data)
- `irish_results_<s>.csv` 1919-20..1924-25: 56, 20, 30, 30, 90, 132 rows. `irishcup_<s>.csv`: 11, 14, 9, 11, 16, 19.
- `fai_results_<s>.csv` 1921-22..1924-25: 56, 132, 90, 90 rows (four awarded rows with empty goals). `faicup_<s>.csv`: 13, 19, 13, 12.
- Incoming: `clubs.json` (8), `competitions.json` (`league-of-ireland`, `fai-cup`), `era/events.json` (2). Tests `test_r569_*` (24 cases) at the end of `tools/data/test_pack_ready.py`.

## Table checks
- All 10 league grids rebuild the printed tables (W D L GF GA) for every club, bar two breaks pinned in the tests, both re-read on the raw wikitext:
  1. Irish League 1920-21: grid Linfield v Distillery 1-1 (`match_LIN_DIS=1-1`); the page table (Linfield 3-3-2 8-6 9, Distillery 1-0-7 7-19 2) implies 1-0. Grid kept (Linfield 8 pts, Distillery 3); table kept in the new event `press-1921-irish-league-1920-21-table`.
  2. League of Ireland 1921-22: grid Dublin United 2-0 St James's Gate (`match_DBU_STG=2-0`); the table (Gate 11-1-2 31-8, Dublin United 5-0-9 25-39) implies 0-2. Grid kept; table kept in the staged champions event.
- 1923-24 Irish League: Queen's Island 28 points on the grid, 26 printed (2 deducted, reason not on the page).
- Awarded results with no goals: 1922-23 Olympia v Athlone Town (scoreless draw), Rathmines Athletic v Dublin United (scoreless win to Dublin United); 1924-25 Athlone Town v Bohemians and Bohemians v Athlone Town (scoreless wins to Bohemians). With the awards the tables match, including Dublin United 4-3-15 and Rathmines 2-1-19.

## Cup checks (progression in code)
- Irish Cup 1919-20: no final; the semi-final replay Belfast Celtic v Glentoran (0-0, printed with a footnote marker) was stopped by crowd trouble at Solitude, both expelled, Shelbourne declared winners (staged event). Dates not printed (event is month level).
- 1920-21: the first-round replay row bolds Bohemians (Shelbourne 0-1 Bohemians) but the quarter-finals list Shelbourne, not Bohemians (raw wikitext re-read, same): kept as printed, pinned in the test. The semi-final replay Glenavon v Shelbourne (ordered for 17 Mar 1921) was refused by Shelbourne: row with date and empty goals. Final 26 Mar 1921, Windsor Park, no crowd printed.
- 1922-23: Dunmurry 3-2 Distillery printed with a footnote, Distillery awarded the tie after a protest (row kept with the goals, test names Distillery). Glentoran v Brantwood took three replays.
- 1923-24 and 1924-25: second and third replays kept as `QFr2`, `R1r3` and so on. 1924-25 page infobox says 20 matches, the rounds list 19: not explained, kept.
- FAI Cup: 1922-23 first-round Alton United 4-0 Midland Athletic abandoned (round `R1a`), refixed 5-0; Fordsons v Rathmines Athletic walkover (empty goals); Dublin United v Sligo Celtic needed two replays. 1923-24 Clifton v Shelbourne United dated 3 Feb 1924 as printed (after the round-two ties). Finals: crowds from the staged final events (1921-22 replay 10,000; 1922-23 14,000; 1923-24 18,000; 1924-25 23,000; first 1922 final blank). Scorer names are in the source cell only where the page prints them.

## Club ids
- Reused: `queens-island`, `crusaders-fc` (the R-326 page; 1923-25 entries as an intermediate side), `linfield-rangers`, `belfast-united`, `willowfield`, `portadown`, `ards`, `barn`, `larne`, `newry-town`, `alton-united`, `fordsons`, `jacobs`, `brooklyn`, `pioneers`, `drumcondra`, `bray-unknowns` and the Dublin/Belfast sides. `ymca-dublin` for the Dublin YMCA.
- New in `incoming/R-569/clubs.json`: `brantwood` (page ties Belfast, 1901, Intermediate League champions 1920-21; unverified) and placeholders with the name as printed: `forth-river` (page 404), `dunmurry-recreation`, `dunmurry` (not merged: no page says they are one club), `west-ham-belfast`, `sligo-celtic`, `clifton-fai` (not linked to the Bristol `clifton-association`), `cork-bohemians`.
- No `season.json` written.

## Events (not duplicated)
The 1921 split (`press-1921-leinster-fa-leaves-ifa`, 8 June 1921; `press-1921-fai-founded`, 2 Sep 1921), the first League of Ireland season, all FAI Cup finals, the 1919-25 Irish Cup finals and every league table but 1920-21 were already staged (R-117, R-125, R-273). New: `press-1921-irish-league-1920-21-table`, `press-1922-fai-cup-first-ties` (14 Jan 1922).

## Next
1. A second source for the two grid/table breaks (Irish League Archive, RSSSF) and the 1920-21 Cup replay.
2. Dates of Irish League and Irish Cup ties (club season pages); the 1919-20 Cup riot day.
3. Free State clubs' records (Frankfort, Olympia, Dublin United, Midland Athletic, Pioneers, Rathmines Athletic, Shelbourne United) are placeholders from R-117; Brooklyn and Fordsons history pages.

## Fold (R-569, 2026-12-04)
- `incoming/R-569/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `competitions.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
