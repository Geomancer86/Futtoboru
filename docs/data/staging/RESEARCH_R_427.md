# R-427 (1888-93 FACTS, D57): clubs of R-425's tables with no staged record

Branch `ws/R-R-427`. Sources: English Wikipedia club pages and RSSSF's Combination, Lancashire League and Midland League history pages (fetch tool, summarised; facts quoted only where the page printed them, "not printed" otherwise).

## New staged clubs (7, `incoming/R-427/clubs.json`)
`sheffield-fc` (1857), `buxton` (1877), `denton-fc` (1880 claimed), `dresden-united` (1884), `stoke-swifts` (no year printed; Stoke F.C.'s second team), `fairfield-droylsden` (1886), `newark-fc` (1868). Town, grounds, colours and rename lines are in each `notes` (the club shape has no ground/colour fields; no ground or place records were added). Nicknames carry `period: false`.

## Linked to existing records (no new club)
- Auckland Town = `bishop-auckland` (Wikipedia: Auckland Town 1886, "changed in 1893 to Bishop Auckland"); nameHistory added.
- Chirk AAA = `chirk` (page title Chirk AAA F.C.).
- YMCA (Irish League 1891-92) = `belfast-ymca` (record existed; page now read; notes extended).
- Sheffield (Midland 1889-90) = Sheffield F.C.: Wikipedia's season table links the row to it and the club page says it joined the Midland League in 1889 and finished bottom after one season. No record existed in staging or core, so `sheffield-fc` was created.
- Nantwich (Combination 1892-93) = `nantwich-town`: Wikipedia describes one club (1884 as Nantwich F.C., Shropshire League 1892, then the Combination); no other Nantwich club is named. An implication, not a printed statement.
- Witton Albion (Lancashire League 1891-92, RSSSF) -> `witton` (Blackburn): probable. Wikipedia's Witton F.C. says it joined the Lancashire League for 1891-92, finished bottom but one and was suspended in April 1892; the RSSSF row is 11th of 12, marked left. The Witton Albion (Northwich) page prints no Lancashire League. Doubt: RSSSF's 1890-91 notes say Witton Albion was newly admitted that year. Reversible with one correction row.

## Corrections (`proposed/staging_corrections.json`, 14 rows)
9 event rows (`notes` field, `[no staged club]` replaced by the id, `old` = the current notes, copied by script from `era/events.json`) and 5 club rows (bishop-auckland nameHistory + notes; chirk, belfast-ymca, nantwich-town notes). Everton Liverpool II stays without an id (reserve side).

## Gaps
- Stoke Swifts: no founding year, ground or colours in any page read. It is a reserve side like Everton Liverpool II; staged as an id because it printed a separate name.
- Sheffield F.C. colours and the Midland League ground not printed; only the first 100,000 characters of its 138,000-character page were read.
- Fairfield: Wikipedia's Lancashire League member list links "Fairfield" to Fairfield Athletic F.C. (a different title); the Droylsden club is chosen by its own 1892-93 season text.
- Buxton, Chirk, Denton: Wikipedia and RSSSF differ on the year they joined the Combination (1890-91 vs 1891 vs founder 1890 for Denton); both stated.

## Next
1. Grounds records for the new clubs (Silverlands, Chapel House, Cocknage Road, Gransmoor Road, Muskham Road, Ecclesall Road).
2. Stoke Swifts / Everton Liverpool II reserve-side policy (one rule for the Combination).

## Fold (R-427, 2026-12-03)
- `incoming/R-427/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
