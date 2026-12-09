# R-153: Eastern Europe 1914-50 (Yugoslavia, Poland, Romania, Bulgaria, Czechoslovakia, USSR)

Validated: `python tools/data/staging.py validate --incoming R-153` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: Yugoslav First League, Yugoslav Cup, 1946-47, 1947-48, 1948-49 and 1950 Yugoslav First League; Ekstraklasa, the 1927 to 1938 Ekstraklasa pages, 1946 and 1947 Polish Football Championship, 1949 and 1950 Ekstraklasa; Liga I, the Divizia A season pages 1932-33 to 1940-41, 1946-47 to 1948-49 and 1950, Cupa Romaniei; First Professional Football League (Bulgaria), List of Bulgarian football champions, Football in Bulgaria; Czechoslovak First League and its season pages 1935-36 to 1938-39, 1945-46 to 1950; Soviet Top League and its season pages 1936 to 1940 and 1945 to 1950, Soviet Cup; the club pages of Gradanski, HASK, BSK Belgrade, SK Jugoslavija, Concordia Zagreb, Garbarnia Krakow, Chinezul Timisoara, UTA Arad, Olympia Bucuresti, Unirea Tricolor Bucuresti, Slavia, Levski and CSKA Sofia, Slovan Bratislava, Lokomotiv Moscow, Dinamo Tbilisi. Wikidata SPARQL (query.wikidata.org), two batches under 2000 characters, exact English label plus footballer occupation plus an en Wikipedia article, for 22 births.
Dead (404, not retried): en "1948 Polish Football Championship" (Cracovia is staged from the Ekstraklasa list only), en "1936 Soviet Top League (spring)" (the 1936 page holds both halves).

## Counts (incoming/R-153)
events 66: Yugoslavia 6 (champions 1923-40 aggregate with runners-up and top scorers; 1946-47, 1947-48, 1948-49, 1950 with full tables; cup finals 1947-50 and the pre-war cups); Poland 17 (1921-26 and 1948 aggregate; Ekstraklasa 1927-38, 1949 and 1950, and the 1946 and 1947 finals, each with the table); Romania 15 (champions 1909-10 to 1931-32 aggregate; Divizia A 1932-33 to 1940-41, 1946-47 to 1948-49 and 1950 with tables; Cupa Romaniei 1933-34 to 1949-50); Bulgaria 2 (1924-40, 1941-50, champions and runners-up); Czechoslovakia 11 (1935-36 to 1938-39, the 1939-44 Bohemian-Moravian league, 1945-46 to 1950, the unfinished 1948 season); USSR 15 (1936 spring and autumn, 1937-40, the 1941-44 break, 1945-50, the 1936 Soviet Cup final, the cup winners 1937-50). 59 tables are staged; each is checked in code (W+D+L = P, 2W+D = points, or 3-2-1 for 1936-37; goals for = goals against; wins = losses). Eight tables do not close as printed (Poland 1934, 1935, 1937, 1938, 1949; Romania 1936-37, 1940-41, 1946-47: the page lists a result or row incompletely) and say so in the note.
clubs 16 with en + es histories, grounds 6, people 22 (Wikidata births, top scorers of the seasons above). Country policy (proposal 8): Yugoslavia `serbia`, Czechoslovakia `czech-republic`, USSR `russia` with a note; Croatian clubs `croatia`, Slovak `slovakia`, Dinamo Tbilisi `georgia`.
The 1945 Dynamo Moscow tour of Britain was already staged and is only referred to in the 1945 Soviet note. Staged clubs reused as they stand: Partizan, Red Star Belgrade, Hajduk Split, Dinamo Zagreb, Ripensia, Venus, Rapid Bucuresti, Wisla Krakow, Cracovia, Warta Poznan, Pogon Lwow, Legia, Polonia Warszawa, Ruch Chorzow, Sparta, Slavia and Viktoria Zizkov, CSKA, Dynamo and Spartak Moscow; people Bican, Bobek, Wolfl, Matosic, Wilimowski, Peterek, Dobay, Bobrov, Nikolayev, Bradac and others already existed and were not duplicated.

## Conflicts and unsure
- Yugoslav titles: the First League page counts 1923-26 and 1932, 1936 as cup tournaments; the 1950 league season (calendar year) is the "1949-50" of the brief. Pre-war Yugoslav Cup and league 1923-26 are listed as two separate competitions on the pages; both are in the notes.
- Poland 1950: the table labels Gwardia Kraków champion, the infobox and the Ekstraklasa list say Wisła Kraków; the page does not explain it (not resolved here).
- Romania: the Liga I page prints UTA Arad for 1946-47 and 1947-48 while the season pages print ITA Arad; one club (staged as `uta-arad`, name ITA Arad). Romanian 1933-34 final: the page text is garbled (aggregate not staged).
- Top scorers differ between the infobox and the scorers table on several pages (Poland 1949, Romania 1932-33 and 1933-34 and 1948-49, Czechoslovakia 1937-38, Yugoslavia 1948-49); both figures are in the notes.
- Soviet 1940: the page prints a 14th row (Lokomotiv Tbilisi) with zeros; left out of the table. Soviet 1947: CDKA and Dynamo Moscow are level on 40 points and the page prints CDKA first (tie-break not read).
- Czechoslovakia 1945-46: only group A (the champion's group) was read; the play-off is not staged. The wartime Slovak league is not staged.
- No person births were staged for Hlaváček, Thierjung, Nastula (no Wikidata hit), Spodzieja, Glišović and Vaník (two Wikidata birth dates each, left unresolved).
- Date certainty: season-level placeholders except where a page printed a day (Poland 1927, 1946, 1947; USSR 1936-39 and the 1936 cup final; Czechoslovakia 1950).

## Gaps
- Bulgarian season tables (only champions, runners-up and a few top scorers); Bulgarian Cup (Tsar's Cup) results; Romanian Divizia A 1941-42 war leagues; Yugoslav league tables 1927-40 (champions only), Polish tables 1921-26 and 1948, Czechoslovak tables 1939-45 and the Slovak league.
- Squads, line-ups and grounds of most of the clubs named in the tables (only 6 grounds where a club page gave facts); clubs named only in tables (Wisła's rivals, Prahova, Colentina, Vladislav, Spartak Varna, SAŠK, Slavija Sarajevo, Torpedo Moscow, Dynamo Kyiv, Dynamo Tbilisi's neighbours) have no club record yet.

## Next
1. Squads and XIs: Hajduk Split, Partizan, Red Star, Dinamo Zagreb 1946-50; Ripensia and Venus 1932-40; Sparta and Slavia 1935-48; Dynamo Moscow and CDKA 1945-50.
2. Yugoslav 1927-40 league tables, Polish 1921-26 and 1948 tables, Bulgarian State Championship tables, Bulgarian Cup, Romanian wartime league.
3. The remaining clubs of the tables (Vladislav Varna, Colentina, Prahova, Slavija Sarajevo, SAŠK, Torpedo Moscow, Dynamo Kyiv, Spartak Subotica, Ferencváros-style rivals) and the Slovak wartime league.

## Fold (R-153, 2026-12-02)
- `incoming/R-153/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 66 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
