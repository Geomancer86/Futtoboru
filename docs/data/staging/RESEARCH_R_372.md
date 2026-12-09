# R-372: national teams Sept-Nov 2026 (news-only press events)

Validated with `python tools/data/staging.py validate --incoming R-372`.

## Sources read (fetch tool only; a small model summarises each page, so every figure is unverified)
- en.wikipedia.org: "2026-27 UEFA Nations League" (main page, windows 0 and 100,000), "2026-27 UEFA Nations League A" (windows 0 and 100,000), "... B" (windows 0, 80,000, 100,000), "... C" (windows 0 and 90,000), "... D"; "27th Arabian Gulf Cup"; "2026 FIFA ASEAN Cup" (windows 0 and 90,000, which holds the Challenge Cup); "2026 SAFF Championship"; "2026 in association football" (to see which senior tournaments fell in the window; first 100,000 characters only).
- englandstats.com matches.php?mid=1091 to 1096 (all six England Nations League matches, with both XIs).
- londonhearts.com/scotland/games/20260926, 20260929, 20261003, 20261006 (Scotland XI only). 20261113 and 20261116 returned 404 (not yet on the site); /games/index.html 404.
- Dead sources (not retried): irishfa.com (404), fai.ie (403). Wales, Northern Ireland and Republic of Ireland pages with XIs were not found.

## Counts (`incoming/R-372/era/events.json`, 28 news-only press events, confidence unverified)
- UEFA Nations League 2026-27 league phase (Sept-Nov 2026): 14 group events, one per group (A1-A4, B1-B4, C1-C4, D1-D2), 150 matches, each with date, kick-off (with UTC offset where printed), venue, attendance, referee and scorers as printed, plus the printed final table. League phase finished on 17 November 2026 (page: "All statistics correct as of 17 November 2026"); quarter-finals (25-30 March 2027), promotion/relegation play-offs and the Finals (June 2027) not yet played, not staged. Every group table recomputed in code from the match results (W+D+L, GF, GA, 3W+D) and compared with the printed table: **0 defects in all 14 groups**. Groups D1 and D2 have three teams (4 matches each).
- England: 6 match events (Nations League A3, englandstats 1091-1096), both XIs, substitutions, cards, managers, officials, scorers with assists, notes (Kane's penalty miss v Spain, Anderson's red card in Madrid, Alex Scott's debut, Kane's record 126th cap).
- Scotland: 4 match events (B1 rounds 1-4, londonhearts), Scotland XI, substitutions, cards; opposition XIs not printed. Rounds 5-6 (13 Nov v North Macedonia, 16 Nov v Switzerland) have only the group event (no londonhearts page).
- Other confederations: 4 events, each one page: 27th Arabian Gulf Cup (Jeddah, 23 Sep-6 Oct, Saudi Arabia champions; both group tables checked), 2026 FIFA ASEAN Cup (Indonesia, Indonesia champions; both group tables checked), 2026 FIFA ASEAN Challenge Cup (Hong Kong, Hong Kong champions; both group tables checked), 2026 SAFF Championship (Dhaka, India champions; both group tables checked). All four finished. No people, no squads, no grounds.

## Skipped or not applicable
- Nothing in the window was already staged (grep of `era/events.json` for 2026-08 to 2026-12 found only the CONCACAF Nations League, UEFA club and South American club events).
- AFCON 2027 qualifying and CONMEBOL friendlies: the "2026 in association football" page lists none in September-November 2026 (read only to character 100,000; the CONMEBOL and OFC parts were beyond the window read). Not staged.
- Asian Games 2026 men's football (14 Sep-2 Oct, Japan): an age-group event (not read). FIFA U-17 and U-20 events: age-group, not staged.

## Gaps and conflicts (said exactly)
- Wales, Northern Ireland and Republic of Ireland: no XIs (no page found); their six matches each are in the B2, B3 and A4 group events only. Wales is in A4, Northern Ireland B2 (promoted), Republic of Ireland B3.
- Scorers on the group pages are printed without side labels in many rows; kept in printed order, with team labels only where the reading printed them. B2/B4/C1 rows with trailing scorers (e.g. B4 Sweden v Poland "Szymanski 43'") are as printed, so team attribution is not stated.
- Printed oddities kept: Serbia v Germany (13 Nov) lists "Babic 56'" and also "Babic 3' (o.g.)" in the same line; B1 Switzerland v Slovenia lists Vipotnik 2' after Janza 10' (o.g.) and Ndoye 38'; B4 Romania v Bosnia lists Birligea 6' last. Kazakhstan v Faroe Islands (6 Oct) lists four scorers in a non-chronological order. The A1 Turkey v France venue is the Kocaeli Stadium, Izmit (printed). Ukraine home matches in Trnava and Kosice (Slovakia), Israel home matches in Debrecen (Hungary) and Backa Topola (Serbia, closed doors, Republic of Ireland v Israel), Belarus home matches in Budapest (closed doors), Romania v Bosnia closed doors (attendance printed 0).
- League A Group A3 and A2 tie-break wording was not read (the reading printed only that a tie-break note exists); A2 says three teams level on 11 points, separated by head-to-head.
- Scotland v North Macedonia (3 Oct): londonhearts prints half-time 1-0 although the goals are 7' and 70' for Scotland; kept as printed, flagged. Scotland captain v Switzerland unconfirmed (captain icon beside Josh Doig, a substitute at 74'). Londonhearts titles these matches "UEFA Nations League 2026 Qualifying".
- England v Czech Republic (29 Sep): the reading printed "Eze (21)" without first name for the half-time substitute; kept as printed. In the 26 Sep match the substitutions list the "off" and "on" names in two lists; the pairing in the event follows list order. England v Croatia (3 Oct) does not say who replaced whom.
- Arabian Gulf Cup: the reading did not print the Oman v Iraq group-table tie-break beyond the draw of lots on 29 September 2026; the page's reading of "Group B" marks UAE first on equal points with Qatar (tie-break not printed). The ASEAN Cup final's venue, attendance and referee came from the second window (offset 90,000).
- SAFF Championship: India played a "B team" (as printed); Bangladesh v Pakistan semi-final etc. as printed. ASEAN Challenge Cup final has no bronze final (printed).
- Country scopes: only existing game country slugs are listed in `scope.countries`; Northern Ireland and the Republic of Ireland both use `ireland` (as the staged NI events do); Gibraltar, the Faroe Islands and Hong Kong have no country record and are named in the text only; Timor-Leste is `east-timor`.

## Unmatched XI men (no people records created, per the brief)
All men in the 10 England and Scotland XIs and every scorer in the group events are named in event text only. Natural match for a later people pass: the 2025-26 and 2026 World Cup squads (R-330 `seasons/2026/squads.json`; R-331 England and Scotland men, e.g. Harry Kane, Jude Bellingham, Bukayo Saka, Jordan Pickford, Andy Robertson, John McGinn). England men in these XIs: Jarell Quansah, Elliot Anderson, Myles Lewis-Skelly, Nico O'Reilly, Alex Scott, Rio Ngumoha, Morgan Rogers, Dan Burn, Ben White, Eberechi Eze, James Garner, Morgan Gibbs-White, Trevoh Chalobah, Lewis Hall, Declan Rice, Trent Alexander-Arnold. Scotland: Angus Gunn, Aaron Hickey, Nathan Patterson, Jack Hendry, Scott McKenna, Stephen Welsh, Luis Binks, Billy Gilmour, Oli McBurnie, Robbie Ure, Kieron Bowie, Lewis Ferguson, Ryan Christie, Ben Gannon-Doak, Josh Doig, Findlay Curtis, Josh McPake, Luke Graham. Match by name and full birth date, check eras.

## Next (ideas)
1. R-372B: XIs of the Nations League league phase for the other sides (opposition XIs of England are in the six England events; Wales, Northern Ireland and Republic of Ireland XIs need a page that prints them) and Scotland rounds 5-6 once londonhearts has them.
2. Nations League 2026-27 play-off, quarter-finals and Finals (March-June 2027), when played.
3. Asian Games 2026 men's football, CONMEBOL and CAF friendlies of Sept-Nov 2026 once a page lists them; CONCACAF Nations League League A final standings.

## Fold (R-372, 2026-12-03)
- `incoming/R-372/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
