<!-- develop-side run of R-494 by the D60 PM session, 2026-12-04, folded directly into develop; kept for reference at the research reconcile. Not the research R-494. -->
# R-494 Welsh Cup final dates 1894-98 and club records for the R-491 no-record slugs

## (a) Welsh Cup final dates
`proposed/staging_corrections.json` (18 rows). Source: RSSSF `tablesw/wal1894..wal1898.html`, each page fetched this session. Printed: 1894 Mar 26 (Easter Monday) Wynnstay Park, Ruabon, Chirk 2-0 Westminster Rovers; 1895 Apr 15 (Easter Monday) Welshpool, Wrexham 2-3 Newtown; 1896 Apr 6 (Easter Monday) Llandudno, Bangor 3-1 Wrexham; 1897 Apr 19 (Easter Monday) Oswestry, Wrexham 2-0 Newtown; 1898 Apr 10 Oswestry Wrexham 1-1 Druids, replay Apr 30 Oswestry Wrexham 1-2 Druids.
- 1894-97 events: `announced` and `effective` set to the printed day (equal, so announced <= effective), `dateCertainty` season -> day, a note. `old` was copied from staging by script.
- 1898 event: dates kept at 30 Apr (the replay that decided it); only `dateCertainty` -> day and a note naming the 10 Apr first game.
- The fetch tool returns a model-made conversion of the page, not the bytes (as in R-491); the dates agree with the five dates the PM brief gave.

## (b) Club records (36)
All 36 slugs in RESEARCH_R_491.md's "No club record" list still had none in staging/core (checked in code). `clubs.json` holds one record per slug, id = the CSV slug, so no CSV change is needed. Notes list the cup seasons and rounds each slug appears in. Sources: Wikipedia club or regiment pages read this session, plus the cup page of each season used.
- Sourced (founded year set): `knighton` (1887; the page lists the 1896-97 Welsh Cup semi-finalists), `carnarvon-ironopolis` (1891, De Wintens Iron Works, dissolved 1903; the page prints the 1894-98 cup ties).
- Sourced notes, no link made, no year: `welshpool-united` (Welshpool FC 1877, one season "Welshpool United" before Powysland in Sep 1889; a later United after WWI; page does not say which side played 1896-98), `wem` (1883 Wem Town, nothing on the 1890s), `barry-district` (Barry and Cadoxton District 1892; Barry AFC 1912), `dundalk` (G.N.R. 1903, rugby from 1883-84; first Dundalk AFC 1904), `swansea` / `swansea-association` (Swansea Town 1912; no earlier club named), `newport` (Newport County 1912; which Newport is not stated), `rhyl-town` (page: Rhyl FC called "Rhyl or Rhyl Town" by 1894-95 - probably `rhyl`, kept apart as printed), `rhyl-amateurs` (joined Rhyl Town May 1898).
- Army sides: `sherwood-foresters` (2nd Bn in India 1882-98; the page does not say which battalion played), `yorkshire-regiment` (Green Howards page: 1st Bn Jersey 1895, Ireland 1898; battalion not stated), `royal-west-kent-regiment`, `scots-guards-2nd-battalion`: sourced regiment notes, no football link, no founded year.
- Placeholders (name as printed, no town or year): the other 21 (13th-hussars, belview, britannia, buckley-town, caergwrle-wanderers, derry-hibernians, derry-north-end, gpo, hibernians-dublin, kings-liverpool-regiment, lifford, market-drayton [Wikipedia page for Market Drayton Town gives 1969, no 1890s link: not used], mold-alyn-stars, mold-red-stars, montpelier, mountain-ash, new-tredegar, north-end, rogerstone-1895, st-helens, towyn-rovers).
- Country is the cup's country, except `wem` and `market-drayton` (England, Shropshire towns on the Welsh Cup pages).

## Gaps
- No page found: Mountain Ash Town (404), Britannia, Montpelier, Belview, Lifford, GPO, Hibernians (Dublin), North End and the Derry clubs, the Mold Red/Alyn Stars, Caergwrle, Towyn, Buckley Town, New Tredegar, St Helens.
- Army sides' station and battalion in the cup years are not printed on the regiment pages read.

## Next
1. Wikipedia pass over the Welsh clubs with pages (Mold Alexandra, Buckley, Holywell, Caergwrle Town, Newport (Salop) etc.) and the Irish Cup "North End" / Derry clubs through Derry City histories.
2. Decide `rhyl-town` = `rhyl` and `swansea` = `swansea-association` by a dedupe row once a source states it.

## Fold (R-494, 2026-12-04)
- `incoming/R-494/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 36 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
