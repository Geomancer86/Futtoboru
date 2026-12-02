# R-117 research: Scotland 1930-31 to 1934-35 and Ireland 1921-22 to 1929-30 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-117`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (Scottish Division One and Two season pages 1930-35, Scottish Cup final pages 1931-35, British Home Championship pages 1930-31 to 1934-35, John Thomson's page; League of Ireland and Irish League season pages 1921-22 to 1929-30, FAI Cup season pages and list, Irish Cup list, Ireland at the 1924 Olympics, Football at the 1924 Olympics, Irish Free State national team results, Republic of Ireland team page, 18 Irish club pages) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool; exact-label VALUES queries, footballer occupation, birth 1880-1920, club list shown). No curl. Two 404s: Fordsons A.F.C. (Wikipedia), a "results 1924-1939" page name (the real page is `Irish_Free_State_national_football_team_results`). Nothing copied from another season.

## Counts
- era/events.json 86: Scotland 31 (5 Division One + 5 Division Two champion events, every table complete with the arithmetic check below; 8 Scottish Cup events: 1931 final + replay, 1932 final + replay, 1933, 1934, 1935, each with both XIs; the John Thomson death 1931-09-05; 15 Home Championship matches); Ireland 55 (9 League of Ireland champion events with tables; 9 Irish League champion events with tables; 12 FAI Cup final events 1922-30 incl. 3 replays; 9 Irish Cup final events; 8 Free State internationals incl. the Olympic squad; 8 structure events: first season 1921, expansion 1922, FIFA admission 1923, Irish League 1923/1924/1929 changes).
- people.json 107: 48 with a Wikidata birth (Scotland 32, Ireland 16; eight are 1 January year-only, flagged) and 59 placeholders (1865): 27 Scotland men with no Wikidata match, 9 Free State Olympic squad men, 23 surname-only men of the 1922 FAI Cup final (ids `<surname>-1865-sjg` / `-shr`, firstName empty). Reused staged: Thomson, McGrory, Alec Thomson, Wilson, McStay, Hamilton, Gray, Meiklejohn, Archibald, Marshall, McPhail, Morton, Fleming, McDonald, Nicholson, Nibloe, Hugh Morton, Aitken, McEwan, Connell, McMenemy, Gebbie, McCabe, Moore.
- clubs.json 28 (all Irish): Shamrock Rovers, Athlone Town, Bray Unknowns, Drumcondra, Fordsons, Brideville, Dundalk G.N.R., Jacobs, Alton United, Queen's Island, Larne, Ards, Barn, Newry Town, Portadown, Coleraine, Derry City, Willowfield, Ballymena (Ballymena F.C. 1928-34, not Ballymena United) and nine extinct Dublin clubs with no club page (Olympia, Frankfort, Dublin United, YMCA, Pioneers, Midland Athletic, Rathmines Athletic, Shelbourne United, Brooklyn). grounds.json 2 (Glenmalure Park, Willowfield Recreation Grounds). text en + es: 19 club histories, John Thomson bio. seasons squads 12 (XI only): 1921-22 St James's Gate and Shamrock Rovers (surnames), 1930-31 Celtic/Motherwell, 1931-32 Rangers/Kilmarnock, 1932-33 Celtic/Motherwell, 1933-34 Rangers/St Mirren, 1934-35 Rangers/Hamilton.

## Table checks (all W+D+L = games and 2W+D = points unless noted; goals for = goals against unless noted)
- Division One 1930-31, 1931-32, 1932-33, 1934-35 balance. 1933-34: goals for 1,454 vs against 1,424 (30 off, page figure wrong, no single row found). Division Two 1930-31 and 1933-34, 1934-35 balance. 1931-32: 1,643 vs 1,635 (8 off). 1932-33: unequal games (34-37), Armadale and Bo'ness expunged (page shows zero rows), 1,378 vs 1,312.
- League of Ireland: all nine balance. 1925-26: Bohemians fined 2 points, given to Fordsons (the only two rows that differ from 2W+D, explained). Irish League: all nine balance; 1923-24 Queen's Island 2-point deduction (reason not on the page); 1928-29 table sums to 884 goals, the page text says 873.

## Conflicts and flags
- FAI Cup 1923 final scorer: season page "Ward", Alton United page "Andy McSherry". Irish Free State first home match: results page 12 June 1924, Republic's page 14 June; the Olympics page puts the Estonia friendly "the day after" the Dutch match (2 June), the results page 3 June. Attendances v Bulgaria 1,659 (results/Football at the 1924 Olympics) vs 1,500 (Olympics page), v Netherlands 1,506 vs 2,000.
- Athlone Town 1928: Athlone page "resigned", League of Ireland 1928-29 page "not re-elected". Shamrock Rovers 1922-23: "unbeaten in 21" on their page, one defeat in the table. FAI Cup 1925 final: the page prints an own goal by Glen without a side.
- 1932-33 Home Championship page: Scotland's Dewar and Duncan; Wales' own goal printed "Thomson".
- Irish Cup and FAI Cup list tables were summarised by the fetch tool ("restated in my own format"), so Irish Cup finals (scores, venues, crowds) are confidence unverified and have no scorers. The Irish Cup page's claim that Queen's Island's 1924 win was their "first since 1882" was not staged.
- Wikidata matches resting on exact name + a club list only (no second check): all Scotland and Irish births marked unverified. Year-only (1 January) births: Joe Murray, David Wilson (Hamilton), Jackie Cox, John Blair, Tommy McKenzie, Bob Ferrier, Paddy Duncan, Christy Robinson; Jimmy Dunne has two Wikidata dates (year taken). Frank Ghent matched on name and occupation only (no club in Wikidata).
- Not taken (club mismatch or no club): Allan McClory, John Johnman, Sandy Hunter, Allan Craig, James Leslie, Jock McEwan, Alex Venters, Robert Harrison, Tom Smith (Wikidata has one b. 1909-10-04 with a Scotland cap, Kilmarnock unconfirmed). Staged `john-mcmenemy-1908` reused for Motherwell's McMenemy (the Wikidata man lists Celtic and St Mirren only): check. `jimmy-mcstay-1865` (Hamilton 1935) left apart from `jimmy-mcstay-1893` (Celtic).
- The 1922 final line-ups are surnames only, positions coarse (GK, FB, HB, FW); the 23 men are not tied to the Olympic squad men of the same surnames (Duncan, Dowdall, Heaney, Cowzer, Fullam, Flood all appear in both).

## Gaps
- Scotland: Division One top scorers, title-clinching dates, line-ups of the Home Championship matches, referees and goal minutes of the 1931, 1933, 1934, 1935 finals; John Thomson's collision minute and birthplace check (the page says Kirkcaldy). Celtic and Rangers full squads.
- Ireland: XIs of the 1923-30 FAI Cup finals (the season pages give none; only 1922 does), all Irish Cup line-ups and scorers, 1920s club histories of Shelbourne, Bohemians, St James's Gate, Linfield, Glentoran, Distillery, Belfast Celtic, Cliftonville, Glenavon, Bangor (not read), grounds of most clubs (coordinates and capacities not on the pages read: Dalymount, Shelbourne Park, Tolka Park, Iveagh Grounds, Windsor Park, Solitude, Oval), the FAI/IFA split beyond the staged events, Free State squads beyond the Olympics, the 1928 Olympics (not checked), Irish Free State XIs and attendances for the 1926-30 matches, born dates for the 55 placeholders.

## Next batch ideas
1. Ireland 1930-40: League of Ireland and Irish League champions, FAI Cup finals 1931-39 with XIs, Free State internationals 1931-39 (the 1934 and 1938 World Cup qualifiers, Paddy Moore's four against Belgium), Bohemians/Shelbourne/Shamrock Rovers squads, Dalymount/Glenmalure/Tolka grounds with coordinates.
2. Irish club depth 1921-30: Shelbourne, Bohemians, St James's Gate, Linfield, Glentoran, Belfast Celtic squads from Irish Cup finals and match pages (needs a source with line-ups other than Wikipedia), Joe Bambrick, Elisha Scott.
3. Scotland 1935-40: Division One and Two champions with tables, Scottish Cup finals 1936-39 with XIs, Home Championship 1935-39.

## Fold (R-117, 2026-12-02)
- `incoming/R-117/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 86 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 107 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
