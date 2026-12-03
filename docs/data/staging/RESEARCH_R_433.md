# R-433 (PACK A): club records for R-430's clubs with none

Branch `ws/R-R-433`. Sources: English Wikipedia club pages, RSSSF Midland League history, Wikipedia Northern League / Lancashire League / Midland League (1889) pages (fetch tool, summarised; "not printed" where the page did not say). Names tried with no page (404): Oldham County, Rock Ferry, Liverpool South End, Saltburn Swifts, Howden-le-Wear, Hurst Ramblers; Northern League clubs Brotton, Britannia Rovers, Darlington Rise Carr Rangers, Leadgate Exiles, North Skelton Rovers, Howden Rangers are not printed on the Northern League page.

## Created (31, `clubs.json`)
With a page: ashton-north-end, bacup-borough, chorley, crook-town, halliwell-rovers, hanley-town (original 19th-century club), ilkeston-town-1882, mexborough, middleton-fc, rochdale-afc-1896, rushden-town, worksop-town.
Name as printed only (confidence placeholder, in notes): britannia-rovers, brotton, darlington-rise-carr-rangers, garston-copper-works, horwich, howden-rangers, howden-le-wear, hurst-ramblers, leadgate-exiles, liverpool-south-end, mansfield-greenhalghs, north-skelton-rovers, oldham-county, rock-ferry, saltburn-swifts, shildon-united, stalybridge-rovers, white-star-wanderers, mansfield-town-1890s.

## Decisions from sources
- **Mansfield**: RSSSF note (b): Mansfield Town FC and Mansfield Greenhaigh's merged to form Mansfield Town FC from 1894-95. Wikipedia: staged `mansfield-town` formed 1897 as Mansfield Wesleyans, no earlier Mansfield Town club printed. Two new records, no link.
- **Stalybridge Rovers**: new record; Celtic page prints 1909 (possibly 1905) and no Rovers. No link.
- **Rushden Town**: new `rushden-town` (founded 1889 as Rushden F.C., dissolved 1992 merging into Rushden & Diamonds, which stays its own record).
- **Rochdale 1897-98**: Wikipedia "Rochdale A.F.C. (1896)", folded 1901, "no connection" with the 1907 club. New record.
- **Halliwell Rovers**: Wikipedia says the junior Halliwell Rovers stepped up after Halliwell F.C. (core `halliwell`, 1877) ended. New record, no link.
- **Bacup** = Irwell Springs (1879) renamed Bacup 1892, Bacup Borough 1920 (one page): `bacup-borough` with nameHistory.
- Worksop Town (1861 disputed) and Crook Town: same-name later clubs exist; no continuity claimed.

## Linked (20 correction rows, `proposed/staging_corrections.json`)
Event notes only, `old` copied by script: buxton (5), dresden-united (5), fairfield-droylsden (5), stoke-swifts (3), newark-fc (3), nantwich-town (1), plus every new id above.

## Skipped
- R-428 list (R-431 creates): barnton-rovers, clitheroe, leadgate-park, loftus, tow-law. Their `[no staged club]` marks remain.
- Reserve sides (R-427 policy): Derby County II, Everton Liverpool II.
- For R-431: slug `irwell-springs` = `bacup-borough`; slug `rushden` = `rushden-town`; slug `hurst` is not shown to be Hurst Ramblers; `mexborough`/`worksop-town`/`middleton-fc`/`ilkeston-town-1882` ids exist here if R-428 slugs `middleton`-like appear.

## Next
1. Northern League and Combination minor clubs (placeholders) from club-history sites when a free page opens.
2. After R-431 folds, correction rows for the five skipped clubs.

## Fold (R-433, 2026-12-03)
- `incoming/R-433/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
