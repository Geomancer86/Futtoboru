# R-485 (1888-93 FACTS): placeholder clubs in quarter-finals or later, cups 1888-89 to 1892-93

Branch `ws/R-R-485`. Sources: English Wikipedia club articles and cup pages read through the fetch tool (page summaries, so facts are unverified). No other site was used; no site refused.

## Method
Script over `facup_*`, `scottishcup_*`, `irishcup_*`, `welshcup_*` (1888-89 to 1892-93): the quarter-final is the `QF` round where the CSV has one, else the round before `SF` (FA Cup R3, Irish/Welsh unlabelled rounds); semi-final and final rows included, replays included. Staged records whose notes say placeholder and absent from core: 12 clubs. All FA Cup quarter-finalists already have records or core entries.

## Result (`proposed/staging_corrections.json`, 18 rows, `old` copied by script, `applied` false)
Found (Wikipedia club article that states the cup run or the club is named by the cup):
- `annbank` (Annbank F.C.: Annbank, Ayrshire, 1879, Pebble Park, colours, dissolved 1920; names the 1891-92 quarter-final v Rangers) - notes + founded 1879
- `campsie` (Lennoxtown, 1883, dissolved 1894) - notes + founded 1883
- `dundee-east-end` (1877, grounds, dissolved 1893 into the Dundee F.C. merger) - notes + founded 1877
- `dublin-association` (formed Oct 1883, folded 1890) - notes + founded 1883
- `hilden` (Lisburn, 1884, dissolved 1923) - notes + founded 1884
- `llandudno-swifts` ("first mentioned in 1889", dissolved 1901; no founded set) - notes only
- `leinster-nomads` (founded 1891 by Dublin Association members, dissolved 1895) - notes + founded 1891
- `ironbridge` (Madeley, Shropshire, 1882-1903; page prints its FA Cup entries from 1892-93 and Welsh Cup 1893-94) - notes + founded 1882; country england confirmed
- `flint`: country england -> wales (Flint Town United page: Flint F.C. 1886, Flint, Flintshire, Wales; the link to this record is by name and town, the page names no cup tie) - notes + country
- `buckley`: country already wales; notes only (Buckley Town formed 1887, Flintshire; not linked by any page to the cup ties)
No `nameHistory` rows: no page prints a name change for these clubs.

Not found (no page, or a page that does not state the link; records unchanged):
- `ivy` (Irish Cup 1892-93 QF), `rosemount` (1891-92 QF), `omagh-wanderers` (1890-91 QF): Wikipedia pages 404; the Irish Cup pages give no town or founding year.
- `portmadoc` (Welsh Cup 1889-90 QF): the Porthmadog F.C. article prints founded October 1872 but never mentions the Welsh Cup 1889-90 or the spelling Portmadoc; link not stated, nothing staged.
- `crewe-alexandra-hornets` (Welsh Cup 1891-92 QF): no page.

## Next
1. Local-history sources for Ivy, Rosemount, Omagh Wanderers (Irish FA/Irish Cup histories) and Portmadoc (Welsh newspapers are dead sources; try Porthmadog club history pages).
2. Semi-final and quarter-final placeholders are done; the next tier is placeholders that reached the last 16 (Scottish R5, Irish R3-R4).

## Fold (R-485, 2026-12-03)
- `incoming/R-485/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
