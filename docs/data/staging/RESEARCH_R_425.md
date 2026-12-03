# R-425 (1888-93 FACTS, D57): final tables of the other leagues 1888-89 .. 1892-93

Branch `ws/R-R-425`. Sources (fetch tool, free): English Wikipedia season pages (Scottish League 1890-93, Irish League 1890-93, Northern League 1889-93, Midland League 1889-90), RSSSF "England - Midland League", "- Lancashire League" and "- The Combination" history pages (Dinant Abbink), Wikipedia "The Combination" and "Lancashire League (football)". Pages were read through the summarising fetch tool, so every row was checked in code (below) and no figure was filled in.

## Staged: 21 press table events (`incoming/R-425/era/events.json`)
Id shape `press-<end year>-<league>-table(s)-<season>`, `newsOnly`, `confidence` unverified, notes carry every row as `pos club [staged id] P W D L GF-GA pts`, champions, points adjustments as printed and the checks.
- Scottish League 1890-91, 1891-92, 1892-93 (3)
- Irish League 1890-91, 1891-92, 1892-93 (3)
- Northern League 1889-90 .. 1892-93 (4)
- Midland League 1889-90 .. 1892-93 (4)
- Lancashire League 1889-90 .. 1892-93 (4)
- The Combination (second league) 1890-91, 1891-92, 1892-93 (3)
Dates: Scottish 1890-91 = the play-off day 21 May 1891, 1891-92 = 7 May 1892 (the page's title-clinching day), Irish = the season's last day printed (30 Apr 1891, 4 May 1892, 3 Apr 1893); the others carry 30 April of the end year with `dateCertainty` season (no end date printed).

## Checks (P = W+D+L, Pts = 2W+D, wins = losses, GF = GA per table; all 21 tables run in code)
Every printed row passes except the printed adjustments and one source error:
- Scottish 1890-91: Celtic, 3rd LRV and Cowlairs 4 points below 2W+D (the page: 4 points each deducted for ineligible players).
- Irish 1891-92: Distillery 12 v 14 (2 points deducted, printed). Lancashire Fusiliers' awarded 2+1 points (printed in the note) cause no mismatch: the row (24 = 2*11+2) is consistent, so the page does not show how the award sits in W/D/L; left as printed.
- Combination 1890-91: Wrexham printed "(-2)", row 10 pts v 12 (RSSSF).
- Lancashire League 1891-92: RSSSF's own footer prints "692(691)" goals: goals for 692, against 691 (wins = losses = 110 pass). Location of the one-goal error not given.
- All other tables: wins = losses and GF = GA exact. Wins/losses totals are printed in notes.

## Not staged, and why
- **The Combination 1888-89** (and a 1889-90 season): no table exists. Wikipedia "The Combination" prints no table for 1888-89 and says no champion was declared (no satisfactory way to build a table; Newton Heath best record, 10 wins in 14; wound up 5 April 1889); it does not mention 1889-90 and says the second Combination was founded in 1890. RSSSF's Combination page starts at 1890-91 and has nothing on 1888-89 or 1889-90. The champions/wound-up events are already staged (`press-1888-combination-formed`, `press-1889-combination-wound-up`).
- Football Alliance 1889-92: already in `docs/data/alliance_*.csv` (skipped by instruction).
- Existing champion events (Midland, Irish, Scottish, Combination wind-up, Alliance) were grepped first; the new events add the full tables only, none repeats a champion event id.

## Clubs with no staged club record (not created)
Auckland Town (Northern 1889-90), Buxton, Chirk AAA, Denton, Dresden United, Stoke Swifts (Combination 1891-93, Denton also 1890-91), Everton Liverpool II (the reserve side: `everton` is the first team, so no id), Fairfield (Lancashire 1892-93), Newark (Midland 1892-93), Sheffield (Midland 1889-90; maybe Sheffield FC, unsure), YMCA (Irish 1891-92, a Belfast side; `ymca-dublin` is a different 1921 Dublin club).
Unsure pairs, left without an id: Nantwich (Combination 1892-93; `nantwich-town`'s staged note says it does not know whether the 1884 club is the same entity); Witton Albion (Lancashire League 1891-92 per RSSSF; staged `witton` is Witton of Blackburn, and the Albion of Northwich is a different club).
Ids used by judgement: `3rd LRV` = `third-lanark` (the staged note says it was listed 3rd LRV); `Macclesfield` = `macclesfield-town` (founded 1874 as Macclesfield F.C.; the Combination page ties the founder member to the 1997 League club); `Burslem Port Vale` = `burslem-port-vale`.

## Gaps and next
1. 1888-89 Combination: a period newspaper (Birmingham Mail 8 April 1889 and similar are cited by Wikipedia; no free full text found) could give Newton Heath's record; not a table.
2. Northern League 1889-93 from a second source (RSSSF has no such page at the URL tried: 404); Lancashire League 1889-93 from Wikipedia (no season pages exist).
3. Staging records for the ~10 table-only clubs above, if the pack needs them.

## Fold (R-425, 2026-12-03)
- `incoming/R-425/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
