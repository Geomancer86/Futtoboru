# R-479 Irish Cup and Welsh Cup 1888-89 to 1892-93, all rounds

Files: `docs/data/irishcup_1888-89.csv` .. `irishcup_1892-93.csv`, `docs/data/welshcup_1888-89.csv` .. `welshcup_1892-93.csv` (columns of facup_*.csv: round, date, home_id, away_id, home_goals, away_goals, attendance, venue, source).

## Rows (ties incl. replays; byes are not rows)
| Season | Irish Cup | Welsh Cup |
|---|---|---|
| 1888-89 | 26 | 34 |
| 1889-90 | 36 | 26 |
| 1890-91 | 46 | 36 |
| 1891-92 | 40 | 30 |
| 1892-93 | 31 | 26 |
| Total | 179 | 152 |

Round codes: `R1`..`R5`, `SF`, `F`; replays add `r`, second replays `r2` (Irish `SFr`, `Fr`; Welsh `R2r2`, `R1r2`). Walkovers have empty goals and "walkover" in the source cell; an unplayed tie has empty goals and "not played"; annulled, protested and abandoned games are rows with the reason after the URL. Irish walkovers carry `advanced: X (bold in source)`: the Wikipedia wikitext bolds the winner, which the table order does not show. Welsh walkovers: the first-named side advanced except where the note says otherwise (1891-92 Wellington St George's w/o Shrewsbury Town: St George's scratched, Shrewsbury advanced).

## Sources (all fetched, free)
- Irish Cup: Wikipedia `18xx-yy Irish Cup` raw wikitext (`action=raw`) for all five seasons. Single source. RSSSF has no per-season Irish Cup page I could reach (guessing paths was not tried beyond the cited ones). The page prints dates, venue and crowd for finals only; early rounds are undated.
- Welsh Cup: RSSSF `tablesw/wal1889.html` .. `wal1893.html` (Karel Stokkermans; every tie with date and venue) is the primary source for all five seasons. Wikipedia `1888-89 Welsh Cup` and `1890-91 Welsh Cup` read as cross-checks (the 1889-90, 1891-92 and 1892-93 Welsh Cup pages do not exist: 404). Crowds from Wikipedia: 1888-89 semi-finals 2,000 and 3,000 (season page) and the five finals (`List of Welsh Cup finals`).
- The fetch tool returns a model-made conversion of the page, not the bytes; the checks below stand in for proofreading. RSSSF pages were read as tables of facts for the same reason. Years of RSSSF dates are the printed "Oct 13" read in the season (Aug-Dec first year, Jan-Jul second year).

## Checks in code (`.scratch/check.py`, not committed)
- Winner of every tie (higher score, last replay, walkover per bold/scratched note) appears in a later round, apart from the listed cases below. Round counts: Irish R1 12/14/20/12/9 ties (1888-89 .. 1892-93), Welsh R1 11/12/13/9/9.
- Finals match the staged final events on date, score and crowd: Irish 1889 Distillery 5-4 YMCA (16 Mar, 3,500), 1890 Gordon Highlanders 2-2 Cliftonville (8 Mar, 4,500) and replay 3-0 (12 Apr, 3,500), 1891 Linfield 4-2 Ulster (14 Mar, 5,000), 1892 Linfield 7-0 Black Watch (12 Mar), 1893 Linfield 5-1 Cliftonville (11 Mar); Welsh 1889 Bangor 2-1 Northwich Victoria (22 Apr, 4,000), 1890 Chirk 1-0 Wrexham (19 Apr, 3,500), 1891 Shrewsbury Town 5-2 Wrexham (30 Mar, 3,000), 1892 Chirk 2-1 Westminster Rovers (18 Apr, 4,000), 1893 Wrexham 2-1 Chirk. Welsh semi-finals 1889-92 also match the event notes.

## Conflicts and oddities (kept as printed)
1. Irish 1892-93 R4 replay: the page prints "Ivy 0-2 Clooney Park" with Ivy bold, and Ivy (not Clooney Park) plays the fifth round (Ivy 0-8 Linfield). Page contradiction; not resolved.
2. Irish 1892-93 R3 Rosemount 4-1 Ulster: Ulster advanced because Rosemount refused the ordered replay (footnote). The row keeps the 4-1.
3. Irish 1890-91 R2: Glendermott appears twice (1-8 Clooney Park and w/o St Columb's Swifts), and also won a first-round walkover; as printed.
4. Irish 1891-92 final crowd: the season page prints none; the staged event says 5,500 (left blank). 1889-90 replay: season page 3-0, the Irish Cup list says 3-1 (event notes); kept 3-0.
5. Welsh 1892-93 final: RSSSF dates it Easter Monday 3 Apr 1893 (Oswestry); the staged event `press-1893-welsh-cup-final-wrexham` is dated 30 Apr 1893 at "season" certainty, which looks wrong: review.
6. Welsh 1888-89: RSSSF has R2 Ruthin 9-2 Mold (annulled), Wikipedia 9-0; Llangollen Rovers v Alyn Stars first game actually 5-4 / reported 4-4; R1 Druids v Wrexham second replay not played (Wrexham refused after winning an appeal), Wrexham went through; Wikipedia gives no dates.
7. Welsh 1890-91: RSSSF R1 Group 2 Gresford v Brymbo Institute went to a second replay (Brymbo Institute 4-3 won) and Brymbo plays R2 (3-4 Westminster Rovers); Wikipedia has Gresford winning the replay 2-1 and playing R2. RSSSF kept; Wikipedia also prints Bangor 7-4 Colwyn Bay (RSSSF 7-1, annulled) and Rhyl v Mold R3 as 2-2 with Mold winning 3-2 aet (RSSSF 2-3 aet).
8. Welsh 1889-90: Over Wanderers withdrew after an annulled win over Westminster Rovers; Crewe Alexandra Hornets' R2 win annulled (no registered players) so they never appear again. RSSSF also prints alternative scores (Colwyn Bay 15-0 / 10-0, Rhostyllen 0-7 / 1-7 Chirk, etc.): first printed score kept, "also reported" in the source cell.
9. Welsh 1891-92 R3 Crewe Alexandra Hornets v Westminster Rovers abandoned 1-1; replay awarded to Westminster (Crewe scratched and left the FAW). R3r has no date (to be played by 25 Jan).

## Club ids
Exact name match to core or staged `clubs.json` (56 printed names, all with `exact` or `mapped`): e.g. `linfield`, `distillery`, `cliftonville`, `glentoran`, `ulster`, `oldpark`, `clarence`, `milford`, `black-watch-belfast`, `gordon-highlanders-belfast`, `lancashire-fusiliers`, `chirk`, `wrexham`, `druids`, `bangor`, `newtown`, `shrewsbury-town`, `northwich-victoria`, `westminster-rovers`, `rhostyllen-victoria`.
Mapped by hand: `YMCA` (Irish) = `belfast-ymca` (not `ymca-dublin`, a 1921 League of Ireland club); `Hartford and Davenham` = `hartford-davenham-united`; `Wynnstay (Ruabon)` = `wynnstay`; `Linfield Athletic` = `linfield`; `Over Wanderers` = `winsford-united` (staged unsure pair, decided by R-393); `Nantwich` = `nantwich-town` (1884 Nantwich FC, "same entity" not stated).
Unsure matches (name and era not clearly the same, review before promotion): `colwyn-bay-fc` (Old Colwyn, founded 1881), `st-columbs-hall-celtic` (the club formed in 1890 as St Columb's Hall), `magherafelt`, `buckley`, `flint`, `ironbridge` (placeholder records from FA Cup qualifying pages), `holywell`, `mold`, `rhos`, `builth` (table-only records), `dublin-university`, `north-end-athletic`.
Not matched, slug of the printed name with a year because the plain slug is a staged record of a later club: `aberdare-1889` (staged `aberdare` is the 1909 club), `east-lancashire-regiment` (staged `east-lancs-regiment`, an Army side of 1898), `wellington-town-1892` (staged `wellington-town` is table-only 1901-06), `whitchurch-1892` (staged `whitchurch` is 1905-07).
Clubs with no record (slug of the printed name, none created): alyn-stars-gwersyllt, banbridge, bangor-athletic, belfast-athletics, belfast-caledonians, bright-stars, buncrana, cardiff, carnarvon-athletic, city-factory, clooney-park, clooney-park-rovers, coleraine-ymca, corwen, crewe-alexandra-hornets, crewe-athletic, denbigh, distillery-rovers, donacloney, down-athletics, dublin-association, ellesmere-volunteers, fintona, glendermott, gloddaeth-rovers, gresford, hilden, ivy, kilrea, leinster-nomads, limavady, limavady-reserves, linfield-rangers, llangollen-rovers, llanidloes, londonderry-sentinel, montalto, mossley, moyola-park, newry-wanderers, newtownstewart, olympic, omagh-wanderers, overton, portmadoc, portrush, queens-college, rhayader, rock, rosemount, royal-inniskilling-fusiliers, royal-welsh-warehouse-newtown, ruabon, saltney, seapatrick, sentinel, sion-mills, st-asaph, st-asaph-wanderers, st-columbs-court-reserves, st-columbs-court-swifts, st-columbs-court-wanderers, st-columbs-swifts, strabane, united-steamship, victoria-ric, whiteabbey, wrexham-hibernians, wrexham-victoria, young-ireland, young-volunteers.
Possible same clubs kept apart: `limavady` (staged `limavady-united` note says the period club was Limavady FC), `rock` / `rock-ferry`, `crewe-alexandra-hornets` (the reserve side of `crewe-alexandra`), `sentinel` / `londonderry-sentinel`, `olympic` / `derry-olympic`, `st-asaph` / `st-asaph-wanderers`.

## Next
- A second source for the Irish Cup (RSSSF Ireland cup pages, Irish FA histories) and for early-round dates; the Wikipedia pages print none.
- Resolve conflicts 1 and 7, the Welsh 1892-93 final date in the staged event, and the Irish 1891-92 crowd.
- Club records for the Irish and Welsh minor clubs above, starting with those reaching the quarter-finals.

## Fold (R-479, 2026-12-03)
- `incoming/R-479/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
