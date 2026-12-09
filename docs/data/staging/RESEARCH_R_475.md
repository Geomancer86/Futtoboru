# R-475 Scottish Cup 1888-89 to 1892-93, all rounds

Files: `docs/data/scottishcup_1888-89.csv` .. `scottishcup_1892-93.csv` (columns of facup_*.csv: round, date, home_id, away_id, home_goals, away_goals, attendance, venue, source).

## Rows
| Season | Rows | Rounds (ties incl. replays) |
|---|---|---|
| 1888-89 | 188 | R1 84, R2 45, R3 25, R4 14, R5 10, QF 6, SF 2, F 2 |
| 1889-90 | 183 | R1 81, R2 45, R3 30, R4 14, R5 5, QF 4, SF 2, F 2 |
| 1890-91 | 188 | R1 89, R2 48, R3 24, R4 12, R5 6, QF 6, SF 2, F 1 |
| 1891-92 | 211 | P1 90, P2 47, P3 26, P4 9, R1 17, R2 10, QF 7, SF 3, F 2 |
| 1892-93 | 207 | P1 84, P2 48, P3 29, P4 10, R1 18, R2 9, QF 5, SF 2, F 2 |

Round codes: `R1`..`R5`, `QF`, `SF`, `F`; replays add `r` (`R1r`, `QFr`, `Fr`), second and third replays `r2`, `r3`. 1891-92 and 1892-93 add `P1`..`P4` for the four preliminary rounds (Wikipedia's separate "preliminary rounds" articles). Walkovers have empty goals and the note "walkover"; void, protested and abandoned games are rows with the reason in the `source` cell (after the URL, `;`-separated); a tie "not played" has empty goals. `venue` is filled only for 1892-93 (the page prints grounds).

## Sources (all fetched)
Wikipedia pages read through the fetch tool with `action=raw` (the tool returns a model-made table conversion, not the bytes; the checks below stand in for proofreading): `1888-89`..`1892-93 Scottish Cup` and `1891-92`, `1892-93 Scottish Cup preliminary rounds` (`https://en.wikipedia.org/wiki/<season>_Scottish_Cup`). 1888-89..1890-91 print every round on the main page (no preliminaries). RSSSF has no Scottish Cup season page at the guessed path (`tabless/scotcup.html` 404); not reached, so no second source for scores. Attendances only where the page prints one.

## Checks in code
- Every round's winners (last non-void game of each tie; both sides when the last replay is a draw that the page says let both through) appear in a later round; byes account for skips. The only winners that never appear again are the Northern (below), Clydesdale (below) and walkover pairs whose table does not mark the winner.
- Round sizes: 1891-92 and 1892-93 R1 each 32 clubs to 16, R2 16 to 8, QF 8 to 4, SF 4 to 2, matching the printed calendars.
- Finals match the staged Scottish Cup final events (`press-1889/1890/1891/1892/1893-scottish-cup-final-*`) on date, score, attendance and void replay: 1889 Third Lanark 3-0 void, replay 2-1 Celtic; 1890 Queen's Park 1-1, replay 2-1 Vale of Leven; 1891 Hearts 1-0 Dumbarton; 1892 Celtic 1-0 void, replay 5-1 Queen's Park; 1893 Celtic 1-0 void, replay Queen's Park 2-1.
- 1890-91 final attendance: event says 14,000, the Wikipedia table prints none (left blank).

## Conflicts and oddities (kept as printed)
1. 1889-90 R3 Northern 2-1 Carfin Shamrock (void) and replay Northern 3-2 Carfin Shamrock, 2 Nov: Carfin Shamrock, not Northern, plays the fourth round (lost 4-2 to Moffat). The page's fourth-round table or the replay line is wrong; not resolved.
2. 1891-92 P1 replay is printed "Whitefield 7-0 Clydebank" for the tie Clydesdale 2-2 Whitefield: kept as printed (Clydebank), so Clydesdale has no winner; Clydesdale probably intended, not inferred.
3. Walkover rows: the table does not mark which side advanced (1888-89 and 1889-90 print no notes; in several the next round shows the second-named side advanced, e.g. Ayr Thistle w/o 2nd Ayrshire RV). Order kept as printed. 1890-91 and the preliminary pages give "X scratched, Y advanced" notes in the source cell.
4. 1888-89 R2 Woodvale 3-2 1st Renfrew RV (void, protest) then replay "1st Renfrew RV w/o Woodvale". 1888-89 R1 replay Broxburn Shamrock v West Calder unplayed, second replay West Calder 2-1.
5. Edinburgh University enters R3 (1889-90, 1890-91), P3 (1891-92) and P4 (1892-93) with no earlier tie printed (a bye or an omitted tie); Glasgow University R3 1888-89 likewise.
6. 1890-91 R2 `Carlton w/o Glengowan`: note says Carlton scratched and Glengowan advanced (first-named side lost); recorded with the note.
7. Dates "per Calendar" (1889-90 QF and SF) come from the page's calendar table, flagged in the source cell. 1890-91 R3 Heart of Midlothian v Methlan Park was moved to Meggatland (Edinburgh exhibition).
8. Spelling variants merged: Penicuick/Penicuik Athletic, 5th Kirkcudbrightshire/Kirkcudbright RV. Kept apart (could be one club): Pollockshaws / Pollokshaws, Smithston / Smithstone Hibs, United Abstainers / United Abstainers Athletic, Strathmore / Strathmore Athletic, Erin Rovers (Perth) `erin-rovers-perth` vs Erin Rovers (Bathgate) `erin-rovers`.

## Club ids
Matched by exact name to core or staged clubs.json (`third-lanark` for 3rd Lanark RV, `greenock-morton` for Morton, `erin-rovers` = the Bathgate club per its record). Unsure id pairs: matched to a "table-only" staged record (1921-26 Scottish League club, identity with the 1880s club not read): `beith`, `armadale`, `mid-annandale`, `clackmannan`, `galston`, `johnstone`, `dykehead`, `forfar-athletic`, `clydebank` (the 1888 club may differ from the 1914 one). `Aberdeen` (1881 club) is NOT the staged `aberdeen` (formed 1903 by merger): slug `aberdeen-1881`. `Dundee` clubs, `Brechin`, `Dunfermline`, `Lochee` are not the staged Brechin City / Dunfermline Athletic / Lochee United: slugs.

Clubs with no record (slug of the printed name, no club created): 10th-argyll-rv, 1st-argyll-rv, 1st-renfrew-rv, 21st-royal-scots-fusiliers, 2nd-ayrshire-rv, 5th-kirkcudbright-rv, aberdeen-1881, aberdeen-rovers, adventurers, airdriehill, alva, annan, annbank, arbroath-wanderers, ayr-athletic, ayr-thistle, balaclava-rangers, bathgate-rovers, battlefield, bellshill, bellstane-birds, blairadam, blairgowrie-our-boys, bon-accord, bonnyrigg-rose-athletic, bowling, brechin, bridge-of-allan, bridgend-athletic, broughty, broxburn, burnbank-swifts, burntisland-thistle, bute-rangers, caledonian, caledonian-rangers, cambuslang-hibernian, cambuslang-st-brides, camelon, campbeltown-athletic, campsie, campsie-hibernians, carfin-hibernians, carfin-shamrock, carlton, carrington, cartha, cathcart, catrine-thistle, champfleurie, clachnacuddin, clydebank-athletic, clydesdale, coatbridge, coupar-angus, crieff, cronberry-eglinton, cumnock-springbank, dalmuir-thistle, dalry, darnconner-britannia, denny, douglas-rovers, dumbarton-union, dumfries, dumfries-harp, dumfries-st-johns, dumfries-wanderers, dunblane, dundee-east-end, dundee-harp, dundee-our-boys, dunfermline, dunipace, duntocher-harp, edinburgh-university, erin-rovers-perth, fair-city-athletic, fort-william, gairdoch, girvan-athletic, gladstonians, glasgow-hibernian, glasgow-perthshire, glasgow-university, glasgow-wanderers, glengowan, govan-athletic, grangemouth, greenock-abstainers, greenock-rangers, hamilton-harp, inveraray, inverness-thistle, inverness-union, irvine, jamestown, johnstone-harp, johnstone-wanderers, kelvinside-athletic, kilbarchan, kilmarnock-athletic, kilmarnock-thistle, kilsyth-standard, kilsyth-wanderers, kirkcaldy, kirkcaldy-wanderers, kirkintilloch-athletic, kirkintilloch-central, kirriemuir, lanemark, lassodie, laurieston, leith-harp, levendale, lindertis, linlithgow-athletic, lochee, lochgilphead, lochwinnoch, lugar-boswell, maryhill, mauchline, maybole, methlan-park, milton-of-campsie, monkcastle, motherwell-shamrock, muirhouse-rovers, neilston, newton-stewart, newton-stewart-athletic, nithsdale, norton-park, oban, oban-rangers, old-kilpatrick, orion, our-boys, paisley-athletic, penicuik-athletic, pollockshaws, pollokshaws, pollokshaws-harp, pollokshields-athletic, polton-vale, portland-lybster, redding-athletic, renfrew, rising-thistle, rosebank, rutherglen, saltcoats-victoria, sanquhar-rangers, selkirk, shettleston, shettleston-swifts, slamannan, slamannan-rovers, smithston-hibs, smithstone-hibs, southern-athletic, southfield-rangers, st-cuthbert-wanderers, stevenston-thistle, stewarton-cunninghame, stonehaven, strathmore, strathmore-athletic, summerton-athletic, temperance-athletic, thornhill, thornliebank, tillicoultry, townhill, uddingston, union, united-abstainers, united-abstainers-athletic, vale-of-atholl, vale-of-bannock, vale-of-gala, vale-of-leven-hibernian, vale-of-leven-wanderers, vale-of-nith, vale-of-ruthven, victoria, victoria-united, wanderers, whifflet-shamrock, whitefield, wick-rovers, woodvale.

## Next
- A second source for scores (RSSSF Scottish Cup pages, fitbastats, Mathers 2017) to proofread the tool-converted tables, mainly R1/R2 scores.
- Resolve the Northern / Carfin Shamrock tie and the Clydesdale replay.
- Club records for the minor clubs above (the Scottish Cup entrants of the 1880s), starting with those reaching the fourth round or later.

## Fold (R-475, 2026-12-03)
- `incoming/R-475/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
