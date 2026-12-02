# R-201: Continental Europe 1974-75 to 1977-78 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-201`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so scores are `unverified`.

## Counts (incoming/R-201)
- `era/events.json` 199 (all `press`, news-only): 28 league tables checked in code (Bundesliga, Serie A, La Liga, Eredivisie, French Division 1, Primeira Divisao, Belgian First Division, 1974-75 to 1977-78); 72 European Cup ties without a British or Irish club (rounds 1 to semi-finals, both legs with scorers, venues, attendances where printed); the 1976 final (Bayern 1-0 Saint-Etienne) with both XIs; Cup Winners' Cup finals 1975, 1977, 1978 and UEFA Cup finals 1975, 1977, 1978 (both legs) and the 1975 Super Cup (both legs) with XIs and substitutes in the event notes; Euro 1976: 3 quarter-finals (non-British), 2 semi-finals, third place and the final with XIs/subs, 66 qualifying matches (every group without its British/Irish matches), with dates, venues, scorers.
- `people.json` 110 new men: 102 with a Wikidata birth (exact label, footballer, club list holding a club the page places him at), 8 placeholders (1865). Existing men reused by id (Maier, Beckenbauer, Zoff, Heynckes, the Dynamo Kyiv and Anderlecht men of earlier lanes and more, 70 matched by exact name).
- `clubs.json` 3 new: `saint-etienne`, `twente`, `bastia` (no founding dates on the pages read). Others reused: fc-bayern-muenchen, dynamo-kyiv, ferencvarosi-tc, borussia-monchengladbach, juventus, athletic-club, hamburger-sv, rsc-anderlecht, fk-austria-wien, psv-eindhoven.
- `seasons/1974-75`, `1975-76`, `1976-77`, `1977-78/squads.json`: 15 club-season entries from final XIs and substitutes (club squads only; national-team XIs for Euro 1976 are in the event notes, the pack has no national-team squads).

## Tables checked in code
28 tables: W+D+L = games, 2W+D = points, points in order, wins = losses, goals for = goals against. Exceptions: Serie A 1976-77 Napoli 2W+D=29 against 28 printed; French Division 1 1974-75 and 1975-76: the points column is the offensive-bonus system (2W+D not checked); all other tables clean. Belgian relegation marks are as printed and flagged in the notes (1974-75 three clubs tied on 23 points, one of them still in the 1975-76 league per the next page).

## Sources read (fetch tool)
en.wikipedia: the league season pages above (28), European Cup season pages 1974-75 to 1977-78 (chunks 0-200,000), 1976 European Cup final, Cup Winners' Cup finals 1975/1977/1978, UEFA Cup finals 1975/1977/1978, 1975 European Super Cup, UEFA Euro 1976 (finals), final and quarter-finals pages, qualifying page and groups 1-8. query.wikidata.org SPARQL (nine batches, 460-520 characters).

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Leeds 1975, Liverpool 1977/78, Derby, Celtic, Rangers, Dundalk, Linfield, Bohemians, Crusaders, Glentoran, Sligo), 1976 Cup Winners' Cup (West Ham), Wales v Yugoslavia, Intercontinental Cups, every match v British/Irish nations, 1978 World Cup.

## Conflicts and unsure
- European Cup 1975-76: first round Wacker-Gladbach second leg lists seven scorers for a 6-goal score; Malmo-Magdeburg shoot-out printed 1-2 and 2-1 in different places. 1977-78: Ajax-Juventus quarter-final aggregate 2-2 with a "3-0 on penalties" summary; Wacker-Gladbach second-leg labelling inverted by the page summary (scores follow the aggregate); Benfica-Torpedo penalties 4-1 as printed.
- The Super Cup 1975 second-leg headings and the 1976/1977/1978 final team headings sit out of order on the pages; XIs assigned by nationality, managers and scorers (noted in each event).
- Euro 1976: group 6 match 30 April 1975 venue disputed on the page (Zurich or Basel); Euro 1976 Czechoslovak and Dutch semi-final first names for Pollak and Jansen not printed.
- Placeholders (8): Oleksandr Damin, Ferenc Szabo (three Wikidata rows), Jaap Bos (two rows), Kalle Oranen and Jan Jeuring (club list lacks Twente), Dani, Jose Ignacio Churruca, Jose Lasa (no row for the label). The Athletic Bilbao scorer "Ruiz" (78', second leg 1977) is not staged as a man.
- Wikidata rows with two candidates resolved by plausibility: Benny Nielsen (1951-03-17 with Anderlecht, not 1951-03-07), Janos Mate (1948-12-23, the other rows are 1936 and 1990), Kees Krijgh (1950), Felix Gasselich (1955).
- Existing duplicates not merged: `uli-hoeness-1952` and `uli-hoene-1952`; `dino-zoff-1942` and `dino-zoff-italy-euro-1865`.
- Country slugs as earlier lanes: Soviet Union and Dynamo Kyiv `russia`, Yugoslavia `serbia`, East Germany `germany`, Czechoslovakia `czech-republic`.

## Gaps (source ceiling and time)
- Eastern European and other league tables are not read (no Soviet, Polish, Hungarian, Czechoslovak, Yugoslav, Romanian, Bulgarian, Greek, Turkish, East German, Swiss, Austrian, Nordic tables); national cup finals with XIs not read; Taca de Portugal, Belgian Cup not read.
- European Cup 1977-78 and 1975-76 final pages not needed (British final). Cup Winners' Cup and UEFA Cup rounds before the finals not read.
- Euro 1976 squads/people (national-team XIs) only in event notes; shirt numbers and first names of some Czechoslovak/Yugoslav/Dutch men not printed on the summaries.
- Group-stage 1976 Euro matches v Britain/Ireland skipped as instructed (Group 1 England, Group 2 Wales, Group 3 N. Ireland, Group 4 Scotland, Group 6 Ireland).

## Next
1. Cup Winners' Cup and UEFA Cup 1974-75 to 1977-78 non-British ties round by round; Eastern European league tables 1974-78.
2. National cup finals 1975-78 with XIs (DFB-Pokal, Copa del Rey, Coppa Italia, Coupe de France, KNVB Cup, Taca de Portugal, Belgian Cup).
3. Euro 1976 squads page (national-team men with Wikidata births) and full club squads for Gladbach 1975-77, Bayern 1975-77, Saint-Etienne 1975-76, Juventus 1976-77.

## Fold (R-201, 2026-12-02)
- `incoming/R-201/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 199 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 109 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1974-75/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1975-76/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1976-77/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1977-78/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `udo-horsmann-1952` differs from the top-level record (top-level kept, sources/notes merged)
