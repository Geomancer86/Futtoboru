# R-167: the 1958 World Cup (Sweden)

Validated: `python tools/data/staging.py validate --incoming R-167` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1958 FIFA World Cup", "... qualification", "... qualification (UEFA)", "... qualification (CONMEBOL)", "... qualification (AFC and CAF)", "... Group 1/2/3/4", "... knockout stage", "... squads" (slices to character 200000 and a scan of the rest), "Nya Ullevi", "Malmö Stadion".
de.wikipedia: "Fußball-Weltmeisterschaft 1958/Qualifikation" (dates, cities and half-times of every qualifier; the Belfast friendly passage).
Dead / not found: rsssf.org wc58qual (404), en "Battle of Belfast (1957)" (404; the bare title is the Boer War battle), en CONCACAF qualification page (404), en NI results page (404).

## Counts (incoming/R-167)
- events 123: 35 finals matches (24 group matches, 3 play-offs, 4 QF, 2 SF, third place, final) each with both XIs (by shirt number from the squads page), referee, crowd, goals and managers; 85 qualifiers as news-only events (UEFA groups 1-9 incl. the Group 6 play-off in Leipzig, the Wales v Israel play-off two legs, CONMEBOL groups 1-3, CONCACAF both first-round groups and the final round, the Asia/Africa first round with scorers); the Belfast 4 Dec 1957 friendly as one line; a qualification summary; the tournament summary (Brazil champions, Fontaine 13 goals, the four British nations).
- people 180 new (rest of the 352 squad men reused); grounds 11 new (Råsunda was staged); `seasons/1958/squads.json` 112 club rows (World Cup squad men of each staged club, calendar year); corrections 5 (Gregg's full birth date; notes on the four staged England qualifiers: 5-2 Denmark, 5-1 Ireland, Denmark-England, Ireland-England); en + es bio for Just Fontaine.
- No new clubs.

## Conflicts and unsure
- Staged birth kept where the squads page differs by days: Harry Haddock (28 v 26 Jul 1925), Bengt Gustavsson (13 v 15 Jan 1928), Karl Koller (9 v 8 Feb 1929), Zito (8 v 18 Aug 1932).
- Group 1 page prints "11 FW Cruz" for Argentina's first match; Cruz's squad number is 22 (Labruna is 11), so 22 is used.
- Group pages: the lineup headings are misaligned on the knockout page (and Group 4); XIs assigned by names and managers. Wales' quarter-final XI has Webster as centre-forward and Medwin on the right wing as printed; Northern Ireland's quarter-final XI prints Cush as left-half, Casey inside-right, Scott centre-forward.
- Soviet Union-England play-off: Ilyin 69' (group page) v 67th minute (tournament page); the group page value is used and the other noted.
- The squads page prints Eligio and Eliseo Insfrán with the same birth date (27 Oct 1935); both kept as printed. Luis Santos Silva and Claudio Lezcano (Paraguay) have no birth date on the page: 1865 placeholder.
- Matches' half-time scores are not printed on the group/knockout pages (the final's 2-1 is deduced from goal times and marked so in the event).
- The brief names the "Battle of Belfast" as one neutral line: the de.wikipedia passage gives 2-2, referee Michael Thomas Ross (Northern Ireland) because the appointed referee was stuck in London fog; no crowd or scorers. The en.wikipedia qualification page prints the group result 2-1 for 15 January 1958 only.
- East Germany staged as `germany`, Curaçao as `netherlands` (no countries in core); Yugoslavia `serbia`, Czechoslovakia `czech-republic`, USSR `russia`, West Germany `germany`; Northern Ireland as `ireland` like the staged events.
- Name matches deliberately NOT made: Bobby Smith, Bill Brown, Alfredo Pérez, Jackie Scott, Archie Robertson, Carlos González, Salvador Villalba, Juan Vicente Lezcano, Nikola Radović were NOT matched to staged 1865 placeholders of similar name (different men or unprovable); new records created. A later dedupe pass could pair Archie Robertson (scotland placeholder) and Nikola Radović (serbia placeholder).

## Gaps
- Qualifiers: scorers, referees, crowds and line-ups are not printed on the pages read (only the Asia/Africa ties have scorers). The 1957-58 British home internationals (Scotland, Wales, Northern Ireland qualifiers) are in the table above as results only; the England qualifiers were staged by R-162.
- Clubs not staged (men have a record, no squad row): Leicester City; São Paulo FC, Palmeiras; Saint-Étienne, Monaco, Lyon, Nîmes, Angers, Sedan, Real Madrid; Wuppertaler SV, 1. FC Köln, SV Sodingen, SG Düren 99; Dukla Prague, CH Bratislava, Spartak Trnava, Dynamo Praha, Spartak Praha Sokolovo, Slavia Karlovy Vary, Dukla Pardubice; Vojvodina, OFK Belgrade, Radnički, Željezničar; Djurgården, Örebro, Atalanta, Norrby, Motala; Vasas, Tatabánya, Diósgyőr, Salgótarján, Dorog; Toluca, Atlas, Zacatepec, Irapuato, Cuautla; Wacker Wien, Sturm Graz, Grazer AK, Kapfenberg; Zenit, Torpedo Moscow, Dynamo Kyiv.
- Venue opening dates and coordinates only for Ullevi and Malmö Stadion (pages read); the other ten venues carry the tournament page capacity and no opening date.
- Wikidata SPARQL not used (the squads page prints every birth date but two).

## Next
1. New club records (en + es histories) for the clubs of the gap list that supplied three or more men: Dukla Prague, CH Bratislava, Toluca, Vasas, Wacker Wien, 1. FC Köln, Vojvodina.
2. Qualifier details: scorers, referees and crowds for the 1957-58 qualifiers from federation pages (Czech, Hungarian, Spanish, Brazilian match archives) and the Wales v Israel legs.
3. The 1962 World Cup (Chile) as the next in the series.

## Fold (R-167, 2026-12-02)
- `incoming/R-167/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 123 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 164 new, 0 identical, 16 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1958/squads.json`: 112 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `uwe-seeler-1936` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alfred-kelbassa-1925` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wolfgang-peters-1929` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dominique-colonna-1928` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maurice-lafont-1927` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `yvon-douis-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `celestin-oliver-1930` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kurt-hamrin-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rudolf-szanwald-1931` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `franz-swoboda-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paul-kozlicek-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-buzek-1938` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `helmut-senekowitsch-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `herbert-ninaus-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ignaz-puschnik-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bruno-engelmeier-1927` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: person `just-fontaine-1933` differs (the longer text kept, sources unioned)
  - text/es/history.json: person `just-fontaine-1933` differs (the longer text kept, sources unioned)
