# R-207: Continental Europe 1978-79 to 1981-82 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-207`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so scores are `unverified`.

## Counts (incoming/R-207)
- `era/events.json` 221 (all `press`, news-only): 28 league tables checked in code (Bundesliga, Serie A, La Liga, Eredivisie, French Division 1, Primeira Divisao, Belgian First Division, 1978-79 to 1981-82); 83 European Cup ties without a British or Irish club (preliminary to semi-finals, both legs with scorers where printed); Cup Winners' Cup finals 1979, 1981, 1982; UEFA Cup finals 1979, 1980, 1982 (both legs), with XIs and substitutes in the notes; Euro 1980: the final with both XIs, third place, 9 group matches (England's three skipped), 76 qualifying matches (every group without its British/Irish matches); German Cup, Copa del Rey, Coupe de France and Coppa Italia finals 1979-82 (scores; XIs only where printed: the four Copa del Rey finals); the 1980 Totonero scandal as one neutral event.
- `people.json` 132 new men: 99 with a Wikidata birth (exact label, footballer, club list holding the club the page places him at), 33 placeholders (1865). Existing men reused by id (70 by exact name).
- `clubs.json` 1 new: `sporting-gijon` (no founding date on the pages read). Real Madrid is `madrid-fc`.
- `seasons/1978-79` to `1981-82/squads.json`: 19 club-season entries from final XIs and substitutes (club squads only; national-team XIs are in the event notes).

## Tables checked in code
28 tables: W+D+L = games, 2W+D = points, points in order, wins = losses, goals for = goals against. Exceptions (as printed on the pages): Serie A 1979-80 (Milan and Lazio listed last after the Totonero sanction, so points are not in order); Serie A 1980-81 (Bologna, Avellino, Perugia: 2W+D exceeds the printed points, point deductions not read); La Liga 1979-80 Malaga (2W+D = 22 against 19 printed, cause not read). All other tables clean.

## Sources read (fetch tool)
en.wikipedia: 28 league season pages, European Cup season pages 1978-79 to 1981-82 (first 200,000 characters), Cup Winners' Cup finals 1979/1981/1982, UEFA Cup finals 1979/1980/1982, UEFA Euro 1980, Euro 1980 final, Euro 1980 qualifying groups 1-7 (group pages for dates and venues), DFB-Pokal, Copa del Rey, Coupe de France and Coppa Italia pages 1979-82. query.wikidata.org SPARQL (eleven batches, 420-450 characters).

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Forest, Liverpool, Celtic, Rangers, Aberdeen, Aston Villa, Dundalk, Linfield, Athlone Town, Limerick, Glentoran and others), the 1979, 1980 and 1982 Super Cups (Forest, Villa), England's three Euro 1980 matches, the Intercontinental Cups, matches v British nations (Scotland, Wales, Northern Ireland, Ireland, England qualifying groups), the 1982 World Cup.

## Conflicts and unsure
- Euro 1980 group 6 results: the qualifying summary page and the per-group page disagree on several scores; the group page values are staged. Dates for Euro 1980 qualifying come from the group pages.
- Euro 1980 final date: 22 June in the infobox, 21 June in the page's text; 22 June staged.
- The Coupe de France 1982 final scorer lines are not attributed to a side (page layout).
- The UEFA Cup 1982 second-leg team headings are swapped on the page; matched by names and managers. The Copa del Rey 1979 and 1981 lineups sit under the other team's heading; matched by managers and scorers.
- 1981-82 first round BFC Dynamo-Zurich second-leg venue and the AZ-Start second-leg details are not read.
- Placeholders (33): no Wikidata row whose club list holds the club (Hubert Schmitz, Pedro Artola, Tente Sanchez, Jose Albaladejo, Gerhard Hoppe, Giorgi Tavadze, Thomas Wernersson, Lothar Matthaus, Jose Cervero (list holds only Valencia Mestalla), Roberto Martinez of Real Madrid and others) and mononyms that clash with unrelated existing ids (Abel, Joaquin, Angel, Agustin, Francisco Martinez, Esteban, Manolo, Gerardo, Cundi, Pedro, Ito, Andres), staged with the club in the id.
- Existing duplicate not merged: `jos-daerden-tongeren-1865` reused for the Standard man of the same name (not confirmed to be one man).

## Gaps (source ceiling and time)
- Eastern European league tables and Dutch/Belgian/Portuguese cup finals with XIs are not read; KNVB Cup, Taca de Portugal and Belgian Cup not read.
- European Cup first-round second-leg dates for a few ties, Cup Winners' Cup and UEFA Cup rounds before the finals, and Euro 1980 group-match XIs (only the final has them) are not read.
- Super Cups 1978-82 all involve British clubs (nothing to stage).

## Next
1. Cup Winners' Cup and UEFA Cup 1978-79 to 1981-82 non-British ties round by round; Eastern European league tables 1978-82.
2. Euro 1980 squads page (national-team men with Wikidata births) and group-match XIs; national cup finals not yet read (KNVB, Taca de Portugal, Belgian Cup).
3. Full club squads for Hamburg 1979-82, Bayern 1979-82, Real Sociedad 1980-82, Juventus 1980-82.

## Fold (R-207, 2026-12-02)
- `incoming/R-207/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 221 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 132 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1978-79/squads.json`: 5 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1979-80/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980-81/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1981-82/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1978-79/squads.json: `borussia-monchengladbach` differs from the top-level record (top-level kept, sources/notes merged)
