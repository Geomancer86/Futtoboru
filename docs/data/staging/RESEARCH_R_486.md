# R-486 (1888-93 FACTS): placeholder clubs in the last 16 of the 1888-93 cups

Branch `ws/R-R-486`. Sources: English Wikipedia articles through the fetch tool (page summaries, so facts are unverified) and the Wikipedia search API for discovery; welshicons.org (Porthmadog FC page). No site refused. A web search summary was used only to find pages, never as a source.

## Method
Script over `facup_*`, `scottishcup_*`, `irishcup_*`, `welshcup_*` 1888-89 to 1892-93: the round before the quarter-final (the `QF` round where the CSV has one, else the round before `SF`; preliminary/qualifying rounds skipped; replays included). Staged records with a placeholder note, absent from core and without an R-485 row: 27 clubs (no FA Cup club among them: all last-16 FA Cup clubs already have records or core entries). `old` copied by script from `clubs.json`; rows `applied` false.

## Found (`proposed/staging_corrections.json`, 12 rows)
- `bathgate-rovers` (Bathgate Rovers F.C.: Bathgate, 1883 as Durhamtown Rangers, Erin Rovers summer 1887, ground Boghead Park, ended 1893; names its 1891-92 R2 loss to Queen's Park) - notes, founded 1883, nameHistory (2 printed-year entries)
- `kilmarnock-athletic` (Kilmarnock Athletic F.C. (1888): Rosebank 1888, renamed Dec 1888, Holm Quarry, struck off April 1900; names the 1891-92 R2 loss to Celtic; the 1877-85 Kilmarnock Athletic article is a different club, not linked) - notes, founded 1888, nameHistory
- `5th-kirkcudbright-rv` (Dumfries, 1879, Palmerston Park, dissolved 1897; 1890-91 fifth round at Dumbarton) - notes, founded 1879. Conflict kept: the page says no 1891-92 entry; the CSV has 1891-92 preliminary ties.
- `wrexham-hibernians` (Wrexham, first mentioned 1889, gone 1891, Bradley Road; names the 1890-91 ties) - notes only
- `alyn-stars-gwersyllt` (Gwersyllt, first football mention 1883, last 1889; 1888-89 Welsh Cup its final entry) - notes only
- `moyola-park` (Castledawson, 1880; page has no 1890s mention, link by name and competition only) - notes only
- `gloddaeth-rovers` (Llandudno F.C. page: Gloddaeth Rovers from 1878 "for around a decade", replaced by Llandudno Swifts; no 1889-90 mention) - notes only

## Not found (records unchanged)
- `ivy`, `rosemount`, `omagh-wanderers`, `portmadoc` (retry): no Wikipedia article; web search gave only Irish Cup bracket rows; the Porthmadog FC page and welshicons.org print founded 1884 but never the spelling Portmadoc or any 1880s Welsh Cup entry. No Irish/Welsh local-history page found.
- `clooney-park`, `distillery-rovers`, `belfast-athletics`, `kilrea`, `montalto`, `whiteabbey`, `rock`: no article (404 or no hits).
- `cardiff`, `crewe-alexandra-hornets`, `east-lancashire-regiment`, `ellesmere-volunteers`, `overton` (no club page; the Rhosllanerchrugog F.C. (1889) page only prints the tie), `st-asaph` (St Asaph City page: no Welsh Cup 1888-91, earlier St Asaph F.C. 1885 not tied), `denbigh` (Denbigh Town page: founded 1876, never mentions the 1890s cup; plain "Denbigh" not printed), `gresford` (Gresford Athletic founded 1946, a different club), `wrexham-victoria` (era clash: the page's club formed 18 Aug 1899, though the same page lists an 1891 Welsh Amateur Cup win; not linked).

## Next
1. Irish Cup placeholders (Ivy, Rosemount, Clooney Park, Kilrea, Rock...) need Irish FA or Irish League history books; no free page found.
2. Welsh newspapers are dead sources; the Welsh clubs left need Welsh football history sites not yet tried.

## Fold (R-486, 2026-12-03)
- `incoming/R-486/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
