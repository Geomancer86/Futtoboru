# RES-NAT-ROI (D88): FAI and the Republic of Ireland side 1965-72

Method: Wikipedia via WebFetch only (tool-summarised quotes). Pages read: Football_Association_of_Ireland (first 100k chars), Republic_of_Ireland_national_football_team (chars 0-200k), Republic_of_Ireland_national_football_team_results_(1960-1979) (chars 0-200k), UEFA (first 100k), Liam_Tuohy_(footballer), 1966 WC qual UEFA Group 9, UEFA Euro 1968 qual Group 1, 1970 WC qual UEFA Group 2, UEFA Euro 1972 qual Group 6, 1974 WC qual UEFA Group 9, 1972 Brazil Independence Cup. Dead/useless, not retried: Liam_Tuohy (disambiguation page). No page was refused. Authority model checked on origin/develop (core/authorities.json: id, name, shortName, country, parent, level, founded; core/era/bodies.json: nameHistory [{from, until, name}], kind, FIFA/UEFA memberships); fai_authority rows are field/value/quote rows, not yet authority records.

## 1 FAI (proposed/fai_authority_RES-NAT-ROI.json, 11 rows)
- Founded 2 Sep 1921 in Dublin by the Leinster FA (FAI page); team page gives only "1921". Day on one page only.
- Seat: only the present National Sports Campus, Abbotstown, Dublin. Historic seat NOT FOUND.
- Name: the brief's "FAIFS from 1921" is NOT printed; the page ties FAIFS to the 1923 FIFA admission. "Football Association of Ireland" readopted 1936 (year only, no day).
- FIFA: 1923 (both pages; no day). UEFA: infobox 15 June 1954 = UEFA's inauguration day (UEFA page, Basel); the UEFA page does not name Ireland as a founder, so "founding member" is unconfirmed.

## 2 National side names (same file)
Irish Free State 1924-36; Eire or Ireland (FAI usage) 1936-50; Republic of Ireland after FIFA's 1953 decree (neither team "Ireland" in competitions both could enter). 1950-53 NOT printed. Selection: committee of selectors 1924-69, Meagan first manager to select (team page + Mick_Meagan, two pages). Tuohy 1971, 500 pounds a year (single read).

## 3 Matches (proposed/roi_matches_1965_72_RES-NAT-ROI.json, 40 rows)
All matches of the results list from 24 Mar 1965 to 15 Nov 1972, including the abandoned 4 Dec 1968 Denmark tie (replayed 15 Oct 1969), the 1965 Paris play-off, the unofficial 4 Jan 1972 game and the four Brazil Independence Cup games. Competitions are in the period names as printed. `score_reference` is the print (Ireland named first only where the page names the sides); the results list's later rows print "(winner)" instead, kept in notes. Competition groups give a second read for 28 rows; the 12 friendlies/unofficial rows have a single read.
Disagreements kept in notes: Turkey home tie 26 Nov (list) vs 16 Nov 1966 (group page); Paris play-off Stade Colombes (list) vs Parc des Princes (group page); Minicopa venues (list vs Estadio do Arruda / Machadao); abandoned minute 51' vs 50th; Sevilla, Valencia, Florence, Prague stadium-name variants. Attendances/scorers not collected. Players omitted.

## 4 Selectors to Meagan 1969, second read
Team page: "Between 1924 and 1969, a committee of selectors chose the team... Mick Meagan was the first manager to actually select the team." Agrees with Mick_Meagan (earlier). Liam_Tuohy_(footballer) is silent on selection. Meagan's powers wording ("total control") still rests on the Mick_Meagan page alone.

## Fold (RES-NAT-ROI, 2026-12-09)
- `incoming/RES-NAT-ROI/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/fai_authority_RES-NAT-ROI.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/roi_matches_1965_72_RES-NAT-ROI.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
