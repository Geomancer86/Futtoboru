# R-489 Scottish Cup 1893-94 to 1897-98, all rounds

Files: `docs/data/scottishcup_1893-94.csv` .. `scottishcup_1897-98.csv` (columns and round codes of R-475; see `RESEARCH_R_475.md`).

## Rows
| Season | Rows | Rounds (ties incl. replays) |
|---|---|---|
| 1893-94 | 202 | P1 85 (79 + 6 replays), P2 40, P3 28 (19 + 7 + 2 second replays), P4 13, R1 16, R2 10, QF 6, SF 3, F 1 |
| 1894-95 | 169 | P1 71, P2 36, P3 17, P4 5, R1 20, R2 9, QF 5, SF 5, F 1 |
| 1895-96 | 34 | R1 18, R2 8, QF 5, SF 2, F 1 |
| 1896-97 | 38 | R1 17, R2 13, QF 5, SF 2, F 1 |
| 1897-98 | 35 | R1 18, R2 8, QF 4, SF 4, F 1 |

Round codes: `P1`..`P4` (preliminary rounds, printed on the separate "preliminary rounds" pages of 1893-94 and 1894-95), `R1`, `R2`, `QF`, `SF`, `F`; replays `r`, second replays `r2`. 1895-96 to 1897-98 have no Scottish Cup preliminary rounds on Wikipedia: the pages mention the separate Scottish Qualifying Cup (an own competition, an external link only) and give no ties, so no P rows. `venue` filled where the page prints grounds (1893-94 and 1894-95 preliminary pages, 1893-94 main page, finals). Walkovers: empty goals, note "walkover; X scratched, Y advanced" as printed.

## Sources (all fetched)
Wikipedia raw wikitext via the fetch tool (`action=raw`, which returns a model-made table conversion, not the bytes): `1893-94`..`1897-98 Scottish Cup`, `1893-94 Scottish Cup preliminary rounds`, `1894-95 Scottish Cup preliminary rounds`. stevesfootballstats / RSSSF were not tried (no time-boxed second source), so scores have no second source.

Dates: 1893-94 prints every tie's date. 1894-95 to 1897-98 print only each round's first-match date on the main page: those rows carry that date and the source-cell note "date is the round's first-match date from the page calendar; the tie's own date is not printed"; replays, second replays and walkovers there have an empty date (not printed). 1894-95 preliminary pages print dates and grounds per tie.

## Checks in code
- Round progression (script in the lane's scratch, not committed): every tie's winner (last game; both sides where the page says both advanced; the "X scratched, Y advanced" side for walkovers) appears in a later round. Only exceptions are as printed: Denny (scratched from the 1893-94 P2 replay), Kirkcaldy (scratched from the second replay, 1893-94 P3), Dundee East End and Dundee Our Boys (included in the 1893-94 draw in error), and the two sides of drawn "both advanced" ties.
- Round sizes: R1 32 clubs to 16, R2 16 to 8, QF 8 to 4, SF 4 to 2 in every season (1893-94 and 1894-95 incl. the preliminary winners, 1894-95 P4 four winners plus the page's bye list fill R1).
- Finals match the staged final events (`press-1894/1895/1896/1897/1898-scottish-cup-final-*`) on date, score, ground (where printed) and attendance: 1894 Rangers 3-1 Celtic 17 Feb, 17,000; 1895 St Bernard's 2-1 Renton 20 Apr, 12,000; 1896 Hearts 3-1 Hibernian 14 Mar; 1897 Rangers 5-1 Dumbarton 20 Mar, 15,000; 1898 Rangers 2-0 Kilmarnock 26 Mar, 14,000.

## Conflicts and oddities (kept as printed)
1. 1895-96 final attendance: staged event says 16,034, the Wikipedia tournament page prints none (left blank). The page names the ground "New Logie Green" (as the event).
2. 1896-97 R2 Third Lanark 5-2 Hearts: the staged event says 6 February; the page's R2 first-match date is 23 Jan 1897, which the CSV carries as the round date. The R2 had void games and replays; the tie's own date is not printed. Not resolved.
3. 1893-94 final: the calendar prints 10 Feb 1894 for the final, the match box 17 Feb (= staged event); 17 Feb used. The 10 Feb date is the semi-final replay.
4. 1893-94 P1 Forfar Athletic 1-6 Strathmore: the conversion listed it as "Strathmore 6-1 Forfar Athletic" with a note giving Forfar Athletic 1-6 Strathmore at Station Park, Forfar; recorded as Forfar home.
5. 1893-94 P3 Kirkcaldy v Mossend Swifts: not played on 14 Oct, replay 28 Oct 3-3, second replay "Kirkcaldy scratched, Mossend Swifts advanced" (the conversion hedged; Mossend plays P4). 1893-94 P3 Strathmore v Arbroath: Arbroath won the protest, 3-3 replay, second replay Arbroath 3-1.
6. 1893-94 P3 Cronberry Eglinton v Battlefield: abandoned after 86 minutes (darkness) with 1-3 on the page, replayed 1-5.
7. 1894-95 main page R1 and R2 void notes (Abercorn-Leith, Raith-5th KRV, Slamannan Rovers-Renton, St Mirren-Battlefield, Hibernian-Celtic) are kept on the first game; the page names no reason. The SF Dundee 1-2 Renton "played as a friendly due to difficult field conditions" was replayed (3-3) and a second replay Renton 3-0.
8. 1894-95 replay home sides (Abercorn v Leith Athletic, Hibernian v Celtic) are printed as listed; the page does not mark ground changes.
9. 1894-95 preliminary page: "Hamilton Harp 0-0 Northern", "Cowdenbeath 3-3 Raith Rovers", "Victoria United 4-4 Orion" and the second-round replays are as printed. 1894-95 P1 Mossend/Kilsyth P2 "protest upheld, replay ordered" kept.
10. `fairfield`: the 1893-94 P1 Fairfield (Hamilton Harp w/o) is mapped to the slug `fairfield` (Scottish, no club created). R-475's 1892-93 CSV uses the staged `fairfield-droylsden` (English club, Lancashire League) for the same printed name; probably wrong and left untouched (out of this lane's files).

## Club ids
Reuse of core/staged ids (R-475/R-481 method): `third-lanark` (3rd Lanark RV, Third Lanark), `greenock-morton` (Morton, Greenock Morton), `heart-of-midlothian`, `queens-park`, `st-bernards`, `kings-park`, `boness`, `5th-kirkcudbright-rv` (5th KRV). Dated records: `aberdeen-1881` (Aberdeen), `armadale-1880`, `mid-annandale-1877`, `clydebank-1888`. `johnstone`, `beith`, `galston`, `clackmannan`, `dykehead`, `forfar-athletic` (table-only records linked by R-481). `thistle-glasgow` for the Glasgow "Thistle" (Braehead Park, Glasgow, 1893-94 R1 v Battlefield); `northern-glasgow` for "Northern" (Hyde Park, Glasgow, 1893-94 and 1894-95); `peterhead-fc` (Recreation Park, Peterhead; founded 1891); `dundee` (the 1893 merger club, 1893-94 P1/P2 and later).

Slugs with no club record (31, none created): 4th-vb-scottish-rifles, 6th-galloway-rv, argyll-and-sutherland-highlanders, barholm-rovers, black-watch, blantyre, bridge-of-weir, carfin, cartvale, cathcart-volunteers, dumfries-hibernians, dunach, duncrub-park, fairfield, fraserburgh-wanderers, gaelic, garlieston, gordon-highlanders, grasshoppers, hawthorn, kelso, kilsyth-hibernians, kilwinning-eglinton, loch-rangers, newton-thistle, paisley-academicals, paisley-celtic, rob-roy, thistle-lochmaben, uphall, west-end.
Not mapped to similar staged records: `black-watch` and `gordon-highlanders` (staged `-belfast` records are Belfast clubs; these are the Scottish regimental sides), `grasshoppers` (staged Grasshopper Club Zurich is unrelated), `thistle-lochmaben` (the 1893-94 P1 "Thistle" v 5th Kirkcudbright RV, ground printed as Innerfield Park, Lochmaben; the slug names that printed ground, a different club from `thistle-glasgow`).

## Next
- A second source for scores (RSSSF, stevesfootballstats) to proofread the tool-converted tables; tie dates for 1894-95 to 1897-98 (the main pages print round dates only).
- Club records for the 31 slugs above, starting with those reaching R1 (Blantyre, Cartvale, Duncrub Park, Dumfries Hibernians, Paisley Academicals).
- Scottish Qualifying Cup 1895-96 onward as an own file once a free source prints the ties.

## Fold (R-489, 2026-12-03)
- `incoming/R-489/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
