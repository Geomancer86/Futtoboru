# R-456 research: club colours 1888-89 to 1892-93 (D57)

Branch `ws/R-R-456`, 2026-12-03. Colours have no field in core or staging (DATA_MODEL: `kit` "not done", shape to be agreed with H-03; core and staged clubs.json hold colours only as prose in `notes`). So the rows in `proposed/core_corrections.json` (12 core clubs) and `proposed/staging_corrections.json` (11 staged clubs) are `{kind:"club", id, field:"notes", old, new}` with `old` copied by script and the colour text appended to the existing note. Each row says the date range the page printed. Core held no colour text for any of these clubs; staging held colour text only for east-stirlingshire (black and white hoops from 1882), falkirk, kilmarnock (black and white stripes 1887-90), queens-park (black and white hoops from 1873), belfast-ymca, st-columbs-court, wellington-park (all untouched).

## Sources
- historicalkits.co.uk: HTTP 403 on the home page, so a dead source; nothing read from it.
- Wikipedia club articles via the plain-text extract API (`en.wikipedia.org/w/api.php?action=query&prop=extracts&explaintext=1`), one fetch per club. The tool summarises the page, so wording is the tool's quote of the page; undated statements were not used for any season.

## Per club
Found with a range covering at least one season 1888-93 (a row proposed): accrington (red jerseys, serge blue knickers 1888-92), aston-villa (CONFLICT, below), burnley (1890-91 all blue then all white), everton (1892-93 salmon pink and dark blue stripes), notts-county (chocolate-and-blue halves 1880-90, black-and-white stripes from 1890), stoke (red-white stripes to 1891, then various, mostly plain maroon), west-bromwich-albion (blue-white stripes from 1885-86), nottingham-forest (Garibaldi red since 1865), long-eaton-rangers (white, red trimmings from 1887), grimsby-town (1884-1910 pale blue and chocolate brown, white shorts), crewe-alexandra (white shirts, blue shorts 1886-96), sunderland-albion (1889-90 white/dark blue, all blue 1890-91), sunderland (red-white stripes from 1887-88), sheffield-united (red stripes 1890-91, white 1891-92, stripes 1892-93), newton-heath (see conflicts), ardwick (blue 1892 or earlier), celtic, st-mirren (black-white stripes since 1884), abercorn (white, navy shorts 1882-1908), cambuslang (dark blue; white knickers 1893-), cowlairs, clyde (white and blue 1877-98), hibernian (green-white hoops from 1876).

Conflicts / changes inside the period:
- aston-villa: minute book 8 Nov 1886 orders chocolate and sky blue shirts (chocolate "later became claret", undated); a footnote says claret and blue were adopted in 1888. Which applies to 1888-89 is not settled.
- newton-heath: only a 1892 photograph "believed to show" red-and-white quartered jerseys and navy knickerbockers; the page gives green and gold for 1894-96 and as the 1880 railway colours. 1888-91 not stated.
- cowlairs: white (1888-92), red (1892, 1893-95): changes in 1892-93.
- celtic: first kit 1888 white shirt/green collar; vertical green-white stripes 1889 (the page's wording; not checked against another source).
- stoke: the 1891 League rule that one club may use one strip style per season ended the red-and-white from 1891.
- burnley: all blue before 1890-91 then all white mid-season.

Not found (no dated colours for any season of 1888-93, so no row): preston-north-end (page prints none), blackburn-rovers (blue/white halves 1878 photograph only), bolton-wanderers (only 1884 white with red spots), wolverhampton-wanderers (red and white at 1877 formation, undated later), derby-county (amber, chocolate and blue originally; black and white "by the 1890s"/1895, undated), darwen, sheffield-wednesday (blue-white hoops 1871, quartered blue and white 1887 only), small-heath (blue, undated), lincoln-city, walsall, burton-swifts, northwich-victoria, bootle (blue and white, undated), birmingham-st-georges, rotherham-town, loughborough-town, burton-wanderers, heart-of-midlothian (white with maroon trimmings, undated), dumbarton, leith-athletic, st-bernards (empty extract), third-lanark (scarlet guernsey 1872-73 only), renton (1886 dark blue jerseys, dark blue knickers with red stripes; 1888-93 not stated), vale-of-leven (1875-76 dark blue, red stockings), rangers (lighter blue and white hoops 1879-83, black socks 1883 for five seasons then none for eight years; home shirt colour for 1888-93 undated), linfield, glentoran, cliftonville, clarence (nothing), distillery (white, undated), ulster (black and red, undated), queens-park (black and white hoops, year not printed in the fetch; staging already holds hoops from 1873).

## Gaps and next
1. Club-history sites that print season-by-season kits (Wikipedia is silent for ~35 clubs): a "historical kits" source that is not bot-blocked; no colours were taken from kit images.
2. A shared `kit` shape (H-03 / HISTORY_DATA_PROPOSAL) so these notes can become structured rows per season.
3. Wikipedia "History of <club>" articles for Preston, Blackburn, Bolton, Wolves, Derby (the main articles say little for 1888-93).

## Fold (R-456, 2026-12-03)
- `incoming/R-456/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_corrections.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
