# R-07 grounds deepening 1888-92

Sources: Wikipedia ground pages only (fetched 2026-12-01; infobox facts and prose). Lat/lon are in each ground's `notes`
because the grounds shape has no lat/lon fields. Corrections: `proposed/core_corrections.json` (21 rows, 16 grounds' facts),
`proposed/staging_corrections.json` (16 rows). New ground: `cathkin-park-old` (Third Lanark's ground to 1903).

## Changes worth reviewing
- core `gregory-ground` opened 1882 -> 1885 (Wikipedia: first match 26 Sep 1885).
- core `turf-moor` annualRent 200 -> 77 (1889 split from the cricket club); `ewood-park` 250 -> 60 (1890 ten-year lease);
  `muntz-street` ownedByClub true -> false, rent 0 -> 5 (first-year figure; the Gessey family owned it).
- staging `newcastle-road` opened 1886, capacity 15,000, rented from the Thompson sisters (15 pounds first year, 100 by 1896).
- staging `north-road` capacity 12,000 -> 15,000 after the 1891 stands. `peel-croft` opened 1890 (formal opening 2 Sep 1891).
- staging `hyde-road` capacity 40,000 is anachronistic (about 5,000 in 1887, Main Stand 4,000 in 1889): left unchanged, flagged
  in notes for a decision. Not proposed as a number because Wikipedia gives no 1888-92 total.
- staging `town-ground-nottingham`: ground page says Forest bought the field; the Forest page says the council was landlord.

## Gaps (not found)
- Wikipedia pages with 404 or no figures: Dudley Road, Derby Racecourse Ground, John O'Gaunt's, Clee Park, Hawthorne Road
  (not retried). No capacity for Molineux, Barley Bank, Tynecastle, Celtic Park (first), Ibrox (first) in the 1890s.
- Not reached: Scottish/Irish grounds beyond the six above (Cathkin, Boghead, Underwood, Whitefield, Grosvenor, Solitude, etc.),
  Alliance grounds (Long Eaton, Crewe, Birmingham St George's), Inglis/UD books (not online), landlords and rents for most.
- Lat/lon only for grounds whose Wikipedia page gives coordinates.

## Next
1. R-07b: Scottish and Irish grounds (club history sites, Scottish football historical society), Alliance grounds.
2. Pre-move grounds used in 1888-92 not yet staged (Wolves' Dudley Road details, Grimsby Clee Park, Ewood/Leamington carry-over).
3. Decide the grounds shape gets `lat`/`lon` (promotion lane).

## Fold (R-07, 2026-12-01)
- `incoming/R-07/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
