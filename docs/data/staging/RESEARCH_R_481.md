# R-481 (1888-93 FACTS, D57): club records for the Scottish, Irish and Welsh Cup clubs with none

Branch `ws/R-R-481`. Sources: English Wikipedia club articles (fetch tool, each page summarised by a small model, so facts are unverified) and the cup pages already cited in the CSVs. No site refused the fetch tool; no other site was used.

## Result
- `clubs.json`: 271 new records: 268 for the slugs of `scottishcup_*` (193), `irishcup_*` (49) and `welshcup_*` (26) with no staged or core record, plus 3 dated Scottish records (`armadale-1880`, `mid-annandale-1877`, `clydebank-1888`). id = the CSV slug.
- 8 records carry a Wikipedia article read this session (founded year, notes): `clachnacuddin`, `inverness-thistle`, `stonehaven` (the 1890 club), `limavady`, `llanidloes`, and the three dated records. The other 263 are `confidence placeholder` records: name as printed, country of the cup, no town or founding year, the cup page as source. Articles for Banbridge Town (1947), Denbigh Town (1876 as "Town"), Stonehaven (1919) and Limavady United were read and judged NOT to state continuity with the 1888-93 club; Portmadoc's page does not exist under that title (404). `denbigh` and `banbridge` stay placeholders.
- Link-only identities (cup name = same club by name and town, stated as an implication): `clachnacuddin` (Inverness, 1885), `inverness-thistle` (1885-1994).
- The five scottishcup CSVs: 33 id cells changed (checked in code: same row count, every other column equal, only `home_id`/`away_id`); slugs elsewhere already equal the new ids. Irish and Welsh CSVs unchanged (every id now resolves).

## Unsure pairs, decided
Scottish table-only records (1921-26 League clubs):
- `beith`: LINK. Beith F.C. formed 1875, in abeyance 1883, re-emerged fully 1888, dissolved 1938: one club.
- `clackmannan`: LINK. Formed 1885 (folded 1904, reformed 1907), League member to 1925-26; page names no predecessor.
- `galston`: LINK. Formed 1891 (Ayrshire League); the CSV ties start 5 Sep 1891.
- `johnstone`: LINK. Formed 1878 (merged with Johnstone Rovers 1885, kept the name), dissolved 1927; the page itself prints the 20-0 over Greenock Abstainers on 5 Sep 1891. `johnstone-harp` (founded 1886 per that page, gone by the 1890s) stays a separate placeholder.
- `dykehead`: LINK. Formed 1880, dissolved 1928, Scottish Cup from 1884-85.
- `forfar-athletic`: LINK. Began as Forfar Athletic May 1885 (not Angus F.C.).
- `armadale`: SEPARATE. The 1910 club vs Armadale F.C. (1880-94, own article): new `armadale-1880`; the 1888-93 CSV rows repointed.
- `mid-annandale`: SEPARATE. The 1877-94 club vs the interwar club (folded 1936) and the 1959 club: new `mid-annandale-1877`; rows repointed.
- `clydebank`: SEPARATE. Clydebank (1888-95, Hamilton Park) vs the 1914 club: new `clydebank-1888`; rows repointed.
Welsh:
- `colwyn-bay-fc`: LINK (founded 1881, Old Colwyn; the page prints no break before Colwyn Bay United 1907).
- `holywell`, `mold`, `rhos`, `builth`: LEAVE AS IS (name-only records from the same Welsh Cup pages; no source states any break or any link to a later club; the cup rows use the records as they are).
- `buckley`, `flint`, `ironbridge`: LEAVE AS IS. They are `country england` placeholders from FA Cup pages (R-431/R-439); the Welsh Cup slugs resolve to them by name only. A correction of country to `wales` for `buckley`/`flint` and the Flint Town United link stay open (Flint Town United page never mentions the cups).
Irish:
- `st-columbs-hall-celtic`: LINK. The record's nameHistory prints "St Columb's Hall" 1890-93; the CSV rows 1890-93 are that club. The separate `st-columbs-court*` and `st-columbs-swifts` sides stay apart.
- `magherafelt`: LEAVE AS IS (name-only record; the town page names only the modern Magherafelt Sky Blues).
- `limavady` vs `limavady-united`: SEPARATE DATED RECORD. New `limavady` (Limavady FC, formed 1884 from Alexander and Limavady Wanderers; the Limavady United page presents the 1955 club as different); `limavady-united` stays the cap-source record, identity "probable, not proved" as before. `limavady-reserves` separate placeholder.

## Gaps
- Most Scottish minor clubs have no article found here (the fetch was limited to ~20 pages in the time); a next batch can read the Wikipedia "Scottish Cup entrants" club articles (e.g. Annan, Dumfries, Kirkcaldy, Camelon, Broxburn, Vale of Leven side clubs) and Welsh clubs (Ruabon, Gresford, Overton, Rhayader, Saltney).
- No `founded` or town was set on placeholders. Possible same-club pairs kept apart are named in the record notes (rock/rock-ferry, st-asaph/st-asaph-wanderers, crewe-alexandra-hornets, sentinel/londonderry-sentinel, olympic/derry-olympic, pollockshaws/pollokshaws, smithston/smithstone, united-abstainers, strathmore).

## Next
1. Wikipedia pass over the Scottish placeholders that reached the quarter-finals or later (1888-93), and the Irish/Welsh clubs of the semi-finals.
2. `staging_corrections.json`: fix `buckley`/`flint` country, add the facts read here to `beith`, `clackmannan`, `galston`, `johnstone`, `dykehead`, `forfar-athletic` (founded years above) and nameHistory only where a year is printed.

## Fold (R-481, 2026-12-03)
- `incoming/R-481/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 271 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
