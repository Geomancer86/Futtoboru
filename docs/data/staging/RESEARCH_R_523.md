# R-523 (PACK B): club records for the 116 FA Cup qualifying slugs of R-522 (1900-01 to 1902-03)

Branch `ws/R-R-523`. Sources: English Wikipedia club pages read through the fetch tool (page summaries, unverified; "not printed" items left out) and the Wikipedia 1900-01..1902-03 FA Cup qualifying pages already cited by the CSVs. Pages read: Chippenham Town, Cray Wanderers, Halesowen Town, King's Lynn Town, Lowestoft Town, Great Yarmouth Town, Worthing, Redhill, Nuneaton Borough, Shoreham, Chelmsford City, Godalming Town, Glastonbury, Street, Prudhoe Youth Club, Boston Town, Raunds Town, Royston Town, Wombwell Town, Hemsworth Miners Welfare, Padiham, Great Harwood Town, Bridgwater Town, Aylesbury United, Basingstoke Town, Bury Town, Denaby United, London Welsh, Whitwick White Cross, Hucknall Town, Thornaby, Wolverton A.F.C. 404: Keswick A.F.C., Desborough and Rothwell, Hove F.C.

## Result
- 115 new records (id = slug): 21 with a page that states the same-name club in or near 1900-03 (13 with a printed founding year), 11 with a page read that is a different, later club (placeholder, page named), the rest placeholders (name as printed, town only where the name states it, qualifying pages as source).
- 1 link: `wolverton-town` -> `wolverton-lnwr` (1 id cell, facup_1902-03.csv; the Wolverton page prints Wolverton London & North Western Railway until 1902, then Wolverton Town 1902-1948; the tie is 4 Oct 1902). Only home_id/away_id changed, 1 line.
- No `nameHistory` entries; name histories with printed years are in the notes.
- Dated cases: `chelmsford` (Chelmsford FC 1878, closed and reformed as Chelmsford City 1938: a later club, no record staged), `nuneaton-town` (1889 Nuneaton St Nicholas, Nuneaton Town Association 1894, Borough 1937), `bury-st-edmunds`, `worthing`, `lowestoft-town`, `denaby-united` (names with printed years in notes).

## Left open (placeholders, no link)
Near staged records not used, identity not shown: birkenhead-lnwr, west-hampstead/crescent-hampstead, tunbridge-wells-rangers, hastings-and-st-leonards, west-ham-united (West Ham Garfield), rochdale/rochdale-afc-1896, rossendale, mexborough, stockton, west-hartlepool-ner/-rovers, south-shields, maidenhead, eastbourne, rothwell, montrose, wath-upon-dearne, wigan-*, grantham-*, bedford-regiment, richmond-rovers. `avalon-rovers` may be Glastonbury Avalon Rovers (page prints that name 1890, "Glastonbury" by 1902-03) but no page links the cup ties. `kirkley` may be the original Kirkley merged into Lowestoft 1887. `kings-lynn`: the Wikipedia page is the 2010 phoenix; predecessor King's Lynn F.C. formed 1881 (not used as founded).
Founding years not set where the page gives two or a "traditional" one: Chippenham (1873 claim / 1884), Cray Wanderers (1860 traditional), Halesowen (1873 / 1877), Glastonbury, Bridgwater, London Welsh, King's Lynn.

## Next
1. Second sources (FCHD, local histories) for the placeholders, multi-tie clubs first (Sunderland Royal Rovers, Thornaby, Hudsons, Luton Amateur, St Helens Recreation).
2. wolverton-lnwr nameHistory (Wolverton Town from 1902) via a correction row.

## Fold (R-523, 2026-12-04)
- `incoming/R-523/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 115 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
