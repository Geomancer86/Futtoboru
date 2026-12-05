# R-491 Irish League results 1893-94 to 1897-98; Irish Cup and Welsh Cup 1893-94 to 1897-98

Files: `docs/data/irish_results_1893-94..1897-98.csv` (30, 12, 12, 30, 30 rows), `irishcup_<season>.csv` (23, 28, 22, 16, 25 rows), `welshcup_<season>.csv` (24, 35, 35, 32, 33 rows). Columns as R-473/R-479.

## Sources and limits
- Irish League and Irish Cup: Wikipedia season pages `18xx-yy Irish League` / `Irish Cup` (`action=raw` requested; the fetch tool returns a model-made conversion of the page, not the bytes, so the checks below stand in for proofreading). Rows are UNDATED (no match dates printed); Irish Cup dates, venue and crowd only for finals.
- Welsh Cup: RSSSF `tablesw/wal1894.html` .. `wal1898.html` (dates and venues; 1897-98 has no dates except the final and replay). Final crowds from the staged events (List of Welsh Cup finals). Years read as in R-479.
- Irish League grids have no unplayed/awarded cells in these five seasons.

## Checks in code
- Irish League: every season reproduces the staged `press-189x-irish-league-table-*` event exactly (P W D L GF GA Pts, all clubs): 1893-94, 1894-95, 1895-96, 1896-97, 1897-98. Play-offs (1895-96 Distillery 2-1 Cliftonville, 1896-97 Cliftonville 3-2 Linfield, 1897-98 Cliftonville 2-0 Glentoran) are not league rows and not in the CSV.
- Cups: the winner of every tie (last non-void row, higher score, else the printed walkover/notes) plays a later round and no loser reappears, except the Welsh 1897-98 case below; the champion is the winner of F. Finals match the staged final events on score, date and crowd: Irish Distillery 2-2/3-2 Linfield (17 Mar, 18 Apr 1894), Linfield 10-1 Bohemians (23 Mar 1895), Distillery 3-1 Glentoran (14 Mar 1896), Cliftonville 3-1 Sherwood Foresters (20 Mar 1897), Linfield 2-0 St Columb's Hall Celtic (19 Mar 1898); Welsh Chirk 2-0 Westminster Rovers, Newtown 3-2 Wrexham (RSSSF prints Wrexham 2-3 Newtown), Bangor 3-1 Wrexham, Wrexham 2-0 Newtown, Druids 1-1, 2-1 Wrexham.
- Rows: round counts are printed per season in the build output (Irish R1 5/1/6/3/6, Welsh R1 8/13/12/14/11).

## Conflicts and oddities (kept as printed)
1. Welsh 1897-98 R3 Carnarvon Ironopolis 3-1 Rhyl Town (printed), yet Rhyl Town plays the quarter-final (Wrexham 2-1 Rhyl Town) and Carnarvon never again. RSSSF inconsistency, not resolved.
2. Welsh 1897-98 QF Oswestry United 2-1 Newtown: the page notes "Newtown progressed; probably a misprint for 1-2". Printed score kept. The page note on Wrexham 2-1 Rhyl Town is read as covering the Newtown line only (Wrexham are in the semi-final). R1 Swansea Association 6-0 Aberdare "awarded to Aberdare after protest"; R1 Rhyl Amateurs "o/w" Holywell (walkover, Holywell advanced: they play R2).
3. Welsh 1894-95: Barry District 5-1 Cardiff and Oswestry United 0-1 Wrexham were friendlies (void rows kept); Swansea 2-1 Knighton annulled (replay Knighton 6-1); Oswestry 1-0 Wrexham 2 Feb annulled (replay Wrexham 2-1 aet 2 Mar). Rhos 4-4 Wellington Town awarded to Rhos.
4. Welsh 1895-96: Wellington St George's 3-0 Druids replay annulled (second replay 1-0); Ironbridge 2-1 Druids: Ironbridge disqualified, Druids advanced; Druids 7-1 (also reported 7-0).
5. Welsh 1896-97: Rhyl 2-2 Holywell, Rhyl disqualified (referee mobbed), Holywell advanced; Builth 0-0 Rhayader (also 2-2), replay Rhayader w/o.
6. Welsh 1893-94 R1 Market Drayton 2-1 Ironbridge: Market Drayton disqualified (ineligible player), Ironbridge advanced. The staged Welsh final events (all 30 Apr, `season` certainty) differ from RSSSF Easter Mondays (26 Mar 1894, 15 Apr 1895, 6 Apr 1896, 19 Apr 1897) and 10/30 Apr 1898: staged dates look wrong, review.
7. Irish 1893-94: Bohemians 4-3 St Columb's Court R5, replay ordered after a protest, Bohemians refused, SCC advanced (bold). Final replay 18 Apr 1894 after the infobox end date 7 Apr (page contradiction).
8. Irish 1897-98 R2 Cliftonville 1-0 Glentoran: the page bolds Glentoran; Cliftonville play R3, so Cliftonville kept as advanced. R2 Derry Hibernians v Limavady replay ordered after a protest, second replay 1-2; R3 Bohemians 1-2 Yorkshire Regiment replayed (referee ended it six minutes early), replay a walkover to Bohemians.
9. Irish 1894-95: R1 only one tie (Celtic 4-0 Belview); the page also lists teams as byes into R4 that appear as winners of R3 walkovers (kept as printed).
10. Irish 1895-96/1896-97 "North End" vs 1894-95/1896-97 "Derry North End": the 1896-97 page lists Derry North End with a bye, then "North End" in R2; same club by context but ids kept apart (`derry-north-end`, `north-end`).

## Club ids
- Staged/core record used: linfield, glentoran, cliftonville, distillery, ulster, ligoniel, bohemians, donacloney, kilrea, limavady (R-481 dated record), strabane, milltown, moyola-park, bright-stars, st-columbs-court, st-columbs-hall-celtic (unsure, R-479), royal-inniskilling-fusiliers, leinster-nomads, dublin-university, athlone-town (also for "Athlone" 1897-98, unsure), sherwood-foresters-belfast, 2nd-scots-guards, 2nd-west-kent-regiment (for "2nd Battalion, Royal West Kent"), north-staffordshire-regiment, bangor, flint, holywell, portmadoc, rhos, brymbo-institute, rhostyllen-victoria, westminster-rovers, newtown, ironbridge, shrewsbury-town, wellington-st-georges, cardiff, llanidloes, oswestry-united, aberystwyth-town, druids, wrexham, chirk, llandudno-swifts, wrockwardine-wood, rogerstone, rhyl, mold, builth, rhayader, hereford (placeholder name-only record, unsure).
- `celtic` in the Irish files = `belfast-celtic` (founded 1891 as Celtic; the staged `celtic` is the Glasgow club).
- R-481 dated records reused for the same printed name: `whitchurch-1892`, `wellington-town-1892`, `aberdare-1889` (the plain staged `whitchurch`, `wellington-town`, `aberdare` are later clubs). Same name and competition, five years later: unsure, review.
- No record, slug of the printed name (none created): belview, derry-north-end, north-end, coleraine-ymca, lifford, montpelier, royal-west-kent-regiment, 13th-hussars, britannia, gpo, st-helens, hibernians-1895 (Belfast/Irish "Hibernians" 1895-98, year added to keep it apart from the Maltese `hibernians-fc`), derry-hibernians, dundalk (staged `dundalk-gnr` is 1903), yorkshire-regiment, kings-liverpool-regiment, market-drayton, mountain-ash, carnarvon-ironopolis, mold-red-stars, mold-alyn-stars, swansea, barry-district, knighton, new-tredegar, towyn-rovers, welshpool-united, rhyl-amateurs, rhyl-town, caergwrle-wanderers, buckley-town, newport, swansea-association, wem.
- Possible same clubs kept apart: `mold-alyn-stars` / `alyn-stars-gwersyllt`, `rhyl-town` / `rhyl-amateurs` / `rhyl`, `welshpool-united` / `welshpool-town`, `buckley-town` / `buckley`, `carnarvon-ironopolis` / `carnarvon-athletic`, `swansea` / `swansea-association`, `hibernians-1895` / `derry-hibernians`, `north-end` / `derry-north-end` / `north-end-athletic` (dissolved 1891, not used).

## Next
- Irish Cup early-round dates and a second source (RSSSF Ireland pages not reached); resolve conflict 1 (RSSSF wal1898 R3/QF) and the staged Welsh final dates (6).
- Dating the Irish League rows (club season pages) as in R-473.

## Fold (R-491, 2026-12-04)
- `incoming/R-491/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
