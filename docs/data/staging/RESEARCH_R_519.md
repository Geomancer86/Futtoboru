# R-519 (PACK B): club records for the Irish and Welsh cup/league clubs 1898-1905 still on slugs

Sources: Wikipedia articles read through the fetch tool (page summaries by a small model, unverified): Rhyl F.C., Derry Celtic F.C., Welshpool Town F.C., Aberystwyth Town F.C., Colwyn Bay F.C., Brecon Corinthians, Machynlleth F.C.; staged records of the candidates. CSV rows as R-516.

## Result
- `clubs.json`: 40 new placeholder records (id = the CSV slug, so those CSV rows need no change); regiment sides follow the R-431/R-494 precedent (`england`, Irish regiments `ireland`), town only where the name states it.
- 4 slugs LINKED to existing records and replaced in the 17 CSVs (home_id/away_id columns only, 109 cells):
  - `derry-celtic` -> `st-columbs-hall-celtic` (record's nameHistory: Derry Celtic 1893-96, "still usually called Derry Celtic"; the Derry Celtic F.C. article is the same club, in the Irish League 1900-01 to 1912-13).
  - `royal-welsh-warehouse` -> `royal-welsh-warehouse-newtown` (printed name plus Newtown; same Wikipedia article).
  - `colwyn-bay` -> `colwyn-bay-fc` (article: first match 1881, joined the North Wales Coast League 1898, Colwyn Bay United only from 1907).
  - `llandrindod-wells` -> `llandrindod-wells-fc` (name and town; the record's page lists SWFA Intermediate Cup 1897-98).
- Unsure pairs of R-516 decided: `welshpool` LEAVE (no printed link to `welshpool-town`/`-united`); `rhyl-united`, `rhyl-1900`, `rhyl-athletic` LEAVE (the Rhyl article names Rhyl Athletic 1892, "Rhyl or Rhyl Town" by 1894-95, Rhyl Amateur merging with Rhyl Town in May 1898, Rhyl United only after 1911: no printed identity); `aberystwyth-united` LEAVE (Aberystwyth Town article names no United); `liverpool-regiment` / `kings-liverpool-regiment` LEAVE; `trinity` / `dublin-university` LEAVE; `porth` / `porth-athletic` (1920) LEAVE; Barry sides, `towyn`/`towyn-rovers`, `mold-town`/`mold`, `buckley-victoria`/`buckley` LEAVE (notes name the pair); `wellington-town` / `wellington-town-1892` unchanged (no new source).
- `machynlleth` and `brecon` articles read: no link to the 1890s-1900s sides.

## Gaps / next
- No club articles for the regiment sides, `richmond-rovers`, `bellevue`, `hafod`, `broughton-united`, `blaina-town`, `rhos-eagle-wanderers`; Welsh/Irish newspaper sources dead.

## Fold (R-519, 2026-12-04)
- `incoming/R-519/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
