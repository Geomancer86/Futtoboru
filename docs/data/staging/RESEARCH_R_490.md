# R-490 (1888-93 FACTS): Irish and Welsh cup placeholder clubs

Branch `ws/R-R-490`. Sources: English Wikipedia articles through the fetch tool (page summaries, unverified), Wikipedia search API for discovery. A web search summary was used only to find pages. 4 rows in `proposed/staging_corrections.json` (`old` copied by script, `applied` false).

## Found
- `carnarvon-athletic`: Carnarvon Athletic F.C. article names Caernarfon, formed 1876, the 1890-91 Welsh Cup first-round loss to Rhyl, disestablished 1893 - notes + founded 1876.
- `royal-welsh-warehouse-newtown`: Royal Welsh Warehouse F.C. article names Newtown, formed 1880, first Welsh Cup entry 1888-89 (lost 1-0 to Oswestry), dissolved 1914 - notes + founded 1880.
No nameHistory rows: neither page prints a name change.

## Not found (records unchanged)
- Pages fetched that do not link: `corwen` (Corwen F.C. formed 1877, Corwen, but the page names no 1888-91 entry); `st-asaph` (St Asaph City page: St Asaph FC before 1885, St Asaph Athletic 1885, no Welsh Cup 1888-91; not linked); `ruabon` (Ruabon F.C. dissolved 1879, a different club); `saltney` (page's earliest Saltney club 1908); `strabane` (club founded 1961), `banbridge` (Banbridge Town 1947), `queens-college` (QUB AFC 1910): different clubs; `limavady-reserves` (Limavady F.C. 1884 page has no reserve side).
- Wikipedia 404 for `overton`, `gresford`, `denbigh`, `llangollen-rovers`, `bangor-athletic`, `rhayader`, `aberdare-1889`, `cardiff`, `sion-mills`, `newry-wanderers`, `portrush`. welshsoccerarchive.co.uk (home, Combination index) lists only 1906-10 Combination membership for Denbigh and Wrexham Victoria, nothing for 1888-93.
- No page found at all: `ivy`, `rosemount`, `omagh-wanderers`, `clooney-park`, `clooney-park-rovers`, `distillery-rovers`, `belfast-athletics`, `kilrea`, `montalto`, `whiteabbey`, `portmadoc` (Porthmadog F.C. prints 1872/1884 founding but not the spelling or an 1880s Welsh Cup entry), `gresford`, `overton`, `denbigh`, `wrexham-victoria`, and the remaining Irish placeholders.
- Lead not staged: St Columb's Court F.C. (Derry, formed 1886, Irish Cup semi-finalist three times, no years printed). The Reserves/Swifts/Wanderers records are other sides, not linked.
Sites tried: en.wikipedia.org (about 25 titles plus the search API), welshsoccerarchive.co.uk, wfda.co.uk (a blog, not the archive). No dead site was used.

## Next
Irish placeholders need the Irish FA or Irish League histories in print; no free page found. Welsh clubs: a free Welsh Cup club-history page, if one exists.

## Fold (R-490, 2026-12-04)
- `incoming/R-490/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
