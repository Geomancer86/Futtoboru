<!-- develop-side run of R-491 by the D60 PM session, 2026-12-04, folded directly into develop; kept for reference at the research reconcile. Not the research R-491. -->
# R-491 Irish League results, Irish Cup and Welsh Cup 1893-94 to 1897-98

Files: `docs/data/irish_results_1893-94..1897-98.csv` (30, 12, 12, 30, 30 played matches = 114; columns as results_*.csv, all undated), `irishcup_1893-94..1897-98.csv` (23, 28, 22, 16, 25 = 114 ties) and `welshcup_1893-94..1897-98.csv` (24, 35, 35, 32, 33 = 159 ties); columns of facup_*.csv. Replays add `r`/`r2` (`SFr`); Welsh division rounds are R1-R3 (division in the source cell), R4 = round four (1897-98: the quarter-finals).

## Sources
- Irish League: Wikipedia season pages `18xx-yy Irish League` (raw wikitext, results grids). No dated source reachable (see R-473). Rows undated; the 2nd/3rd and title play-offs (Distillery 2-1 Cliftonville 11 Jan 1896; Cliftonville 3-2 Linfield 1897; Cliftonville 2-0 Glentoran 1898) are not league matches and are not in the CSVs.
- Irish Cup: Wikipedia `18xx-yy Irish Cup` raw wikitext (bold marks the side that advanced). Finals carry date, venue, crowd; other rounds undated. Single source.
- Welsh Cup: RSSSF `tablesw/wal1894..wal1898.html` (dated lists; 1897-98 has no dates except the finals and few venues). The year of each printed "Oct 28" is read from the season.
- The fetch tool returns a model-made conversion, not the bytes; the code checks below stand in for proofreading.

## Checks in code
- Irish League: all five seasons reproduce the staged `press-189x-irish-league-table-*` events exactly (P W D L GF GA Pts for every club; 1893-94 table totals 145 goals while the infobox says 146, kept as printed).
- Cups: every winner reappears only where a printed note or page contradiction explains it (list below). Finals match the staged final events on winner, score, date and crowd for the Irish Cup (1894 Distillery 2-2, 3-2 on 18 Apr; 1895 Linfield 10-1, 2,000; 1896 Distillery 3-1, 6,000; 1897 Cliftonville 3-1, 5,000; 1898 Linfield 2-0, 3,000). Welsh finals match on winner and score (1894 Chirk 2-0, 1895 Newtown 3-2, 1896 Bangor 3-1, 1897 Wrexham 2-0, 1898 Druids 2-1 in the replay).

## Conflicts and oddities (kept as printed)
1. Staged Welsh Cup final events 1894-98 are dated 30 Apr of the year with `dateCertainty: season`; RSSSF dates: 26 Mar 1894, 15 Apr 1895, 6 Apr 1896, 19 Apr 1897, 10 Apr 1898 (1-1, replay 30 Apr 1898). All Easter Mondays except 1898. PM may correct the events.
2. Irish 1897-98 R2 Cliftonville 1-0 Glentoran: wikitext bolds Glentoran but Cliftonville play R3 (page contradiction).
3. Irish 1894-95 R3 Britannia w/o Montpelier: Montpelier plays R4; row records the walkover and that the advance is inferred from the next round.
4. Irish 1893-94 R5 Bohemians 4-3 St Columb's Court: replay ordered on protest, Bohemians refused, St Columb's Court went through (footnote).
5. Irish 1897-98 R2 replays (Limavady protest) and R3 Bohemians 1-2 Yorkshire Regiment (replay ordered, Bohemians then given a walkover) as printed.
6. Welsh 1893-94 R1 Market Drayton 2-1 Ironbridge (Market Drayton disqualified, Ironbridge play on); 1895-96 R1 Ironbridge 2-1 Druids (Ironbridge disqualified, Druids play on); 1896-97 R2 Rhyl 2-2 Holywell (Rhyl disqualified); R1 Builth v Rhayader 0-0 (page also 2-2) then Rhayader w/o.
7. Welsh 1897-98: R1 Rhyl Amateurs "o/w" Holywell but Holywell plays R2; R1 Swansea Association 6-0 Aberdare awarded to Aberdare after protest; R3 Carnarvon Ironopolis 3-1 Rhyl Town but Rhyl Town play the quarter-final; quarter-final Oswestry United 2-1 Newtown printed, Newtown progressed (page: probably a misprint for 1-2).
8. Welsh 1894-95: R1 Rhos 4-4 Wellington Town awarded to Rhos; R4 Oswestry United v Wrexham played three times (one friendly, one annulled, final replay Wrexham 2-1).
9. Welsh 1895-96: R2 Druids v Wrockwardine Wood also reported 7-0; Wellington St George's v Wellington Town protest, no replay; the Dec 14 replay Wellington St George's 3-0 Druids annulled.

## Club ids
Exact id matches to core/staged for the main clubs (`linfield`, `glentoran`, `cliftonville`, `distillery`, `ulster`, `ligoniel`, `bohemians`, `belfast-celtic` for the Belfast "Celtic", `north-staffordshire-regiment`, `st-columbs-court`, `chirk`, `wrexham`, `druids`, `newtown`, `bangor`, `westminster-rovers`, `shrewsbury-town`, `oswestry-united`, ...).
Year-suffixed because the plain staged slug is a later or table-only club (as in R-479): `aberdare-1889`, `wellington-town-1892`, `whitchurch-1892`, `rogerstone-1895` (staged `rogerstone` is a 1905-06 table-only club).
Unsure (staged placeholder, era not confirmed): `cardiff`, `flint`, `hereford`, `ironbridge`, `holywell`, `mold`, `rhos`, `builth`, `portmadoc`, `rhayader`, `wrockwardine-wood`, `wellington-st-georges`, `st-columbs-hall-celtic`, `athlone-town`, `milltown`, `limavady`.
No club record (slug of the printed name, none created): 13th-hussars, barry-district, belview, britannia, buckley-town, caergwrle-wanderers, carnarvon-ironopolis, derry-hibernians, derry-north-end, dundalk, gpo, hibernians-dublin (Dublin Hibernians), kings-liverpool-regiment, knighton, lifford, market-drayton, mold-alyn-stars, mold-red-stars, montpelier, mountain-ash, new-tredegar, newport, north-end, rhyl-amateurs, rhyl-town, rogerstone-1895, royal-west-kent-regiment (printed "Royal West Kent Regiment" and "2nd Battalion, Royal West Kent", merged), scots-guards-2nd-battalion, sherwood-foresters, st-helens, swansea, swansea-association, towyn-rovers, welshpool-united, wem, yorkshire-regiment. Possible same clubs kept apart: `north-end` / `derry-north-end`, `swansea` / `swansea-association`, `rhyl` / `rhyl-town` / `rhyl-amateurs`.

## Next
- Dates for the Irish League matches and Irish Cup early rounds (club histories, a press archive the fetch tool can read); Irish Cup second source.
- Resolve the 1897-98 Welsh Cup page contradictions (item 7) and fix the Welsh final event dates (item 1).
- Club records for the clubs above with no record, starting with Knighton, Welshpool United, Wem, Sherwood Foresters, Yorkshire Regiment.
