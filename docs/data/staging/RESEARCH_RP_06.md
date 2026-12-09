# RP-06: Scotland 1965-66 (Division One, Division Two, League Cup, Scottish Cup)

Sources read, one request at a time: Wikipedia "1965-66 Scottish Division One" (table + results grid), "1965-66 Scottish Division Two" (table only, no grid), "1965-66 Scottish League Cup" (nine group tables with dated matches, supplementary round, quarter-finals, semi-finals, final), "1965-66 Scottish Cup" (all rounds, dates only from the semi-finals); RSSSF https://www.rsssf.org/tabless/scot66.html (both final tables, no results); londonhearts.com club pages `scores/a1960/<club>1966.htm` for all 37 clubs (date, venue, attendance, competition, round per match; the only source with Division Two results). Wikidata not used. (The brief's guess tablesss/scot66.html does not exist; tables are under tabless/.)

Method: every match is staged once from its home club's page; the opposing club's page (Division Two: every club page was read, all away rows cross-checked, 0 conflicts) and the printed table or grid were compared. No row was changed to fit a table.

| Competition | Clubs | Rows | Table check | Exceptions |
|---|---|---|---|---|
| Scottish Division One (`scottish_results_1965-66.csv`, `league_table_1965-66_scottish-first.csv`) | 18 | 306 results (all dated, 306 = 18 x 17) | all 306 scores equal the Wikipedia grid; every club's P W D L GF GA Pts equals the Wikipedia and RSSSF tables | none |
| Scottish Division Two (`scottish_results_1965-66_second.csv`, `league_table_1965-66_scottish-second.csv`) | 19 | 342 results (all dated, 19 x 18) | all 19 clubs equal the RSSSF table; Wikipedia agrees except Queen of the South | Queen of the South: RSSSF 83-53, Wikipedia 73-46 (staged RSSSF = rows) |
| Scottish League Cup (`leaguecup_1965-66.csv`) | 37 | 120: 9 groups (8 x 12 + 10), supplementary round 2, quarter-finals 8, semi-finals 3 (one replay), final 1 | all nine printed group tables equal the staged rows; Wikipedia dates equal londonhearts dates wherever both print one | none |
| Scottish Cup (`scottishcup_1965-66.csv`) | 45 (5 new) | 58 ties incl. replays: P1 7, P2 11, R1 20, R2 10, QF 5, SF 3, F 2 | every tie's score equals on Wikipedia and londonhearts except the QF replay (below) | Celtic v Hearts replay |

Rules applied: no award rows and no same-club or repeated-round lines occurred. Replays and the second replay (Arbroath 2-3 Cowdenbeath, P2) carry notes starting "replay". Round labels follow Wikipedia (P1, P2, R1, R2, QF, SF, F); londonhearts calls the quarter-finals R3.

Exceptions (`table_exceptions_RP-06.json`, kind conflict): (1) Queen of the South Division Two goals, RSSSF 83-53 vs Wikipedia 73-46. (2) Scottish Cup QF replay 9 March 1966 at Celtic Park: Wikipedia Celtic 3-1 Hearts (Celtic go on to the semi-final), londonhearts.com (Celtic page and Hearts page, read twice) prints Celtic 1-3 Hearts; staged as Wikipedia, date/venue/attendance (72,100) from londonhearts.

Notes and small differences, kept as printed:
- Division Two: RSSSF spells Dumbarton "Dunbarton"; londonhearts prints "Queens Park" for Queen's Park (id `queens-park`).
- Dates: londonhearts prints a weekday that does not fit its own date for Hamilton v St Johnstone ("Sat Apr 20 1966", a Wednesday) and one Wikipedia-derived read gave East Stirlingshire v Dumbarton as "Wed Aug 14" (Dumbarton's page prints Sat Aug 14); the day-of-month is staged. Gala Fairydean v Selkirk (P1) has no date on any page read and stays blank.
- Attendances: Wikipedia prints League Cup final 107,609 (londonhearts 107,647), cup semi-final Aberdeen v Rangers 49,360 and replay 40,852 (londonhearts 49,280 and 40,851); Wikipedia's figure is staged for those, londonhearts for the rest. Celtic v Hibernian League Cup semi-final venue (Ibrox, 46,074) and replay (Ibrox, 51,023), Rangers v Kilmarnock (Hampden Park, 54,473) are londonhearts; Wikipedia prints none.
- Wikipedia lists Falkirk v Dundee United and Dundee United v Falkirk (first round) without marking the replay; the londonhearts pages date them: 0-0 at Dundee United 7 Feb, replay Falkirk 1-2 Dundee United 16 Feb.
- League Cup group matches carry dates from Wikipedia; attendance and venue come from the London Hearts rows I fetched (the Division Two clubs and the Division One clubs' league-cup rows were not all fetched, so 68 of 120 have an attendance).

Clubs: all 37 League clubs reuse their existing ids (record notes say they are the same continuous clubs; Stirling Albion `stirling-albion-fc`, Stranraer `stranraer-fc`, Greenock Morton `greenock-morton`, Queen's Park `queens-park`). Reused non-League ids: `elgin-city-fc` (present club formed 1893), `inverness-caledonian` (the original club, record says not the 1994 Caledonian Thistle), `ross-county`. Five new ids in `clubs.json`, none merged on name alone: `selkirk-1965`, `peebles-rovers-1965`, `glasgow-university-1965`, `fraserburgh-1965` (each has a same-name placeholder from older research) and `gala-fairydean-rovers` (printed "Gala Fairydean" on Wikipedia, "Gala Fairydean Rovers" on londonhearts; the staged `gala-fairydean` is from 1919-22).

Competitions: `scottish-league` (core) for Division One; new `scottish-league-second`, `scottish-cup`, `scottish-league-cup` in `competitions.json`. `seasons/1965-66/season.json` keeps all six existing editions and the calendar, adds `scotland` to countries and four editions (Division One, Division Two, Scottish Cup, League Cup). Folding note: the top-level 1965-66 `season.json` already exists, so the fold keeps it and lists this file as differing: copy the four editions and the country by hand.

Left: Scottish Cup attendances/venues for ties between two clubs not fetched are blank where no page printed them; Scotland's calendar (opening day, weekdays) is not in `countryCalendars`; squads, grounds and clubs' evidence are RP-07.

## Fold (RP-06, 2026-12-06)
- `incoming/RP-06/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
