# R-179: the 1966 World Cup (England)

Validated: `python tools/data/staging.py validate --incoming R-179` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1966 FIFA World Cup" (first 100,000 characters), "... Group 1/2/3/4", "... knockout stage", "... final", "... squads" (four slices), "... qualification" (first 100,000),
"White City Stadium", "FC Lausanne-Sport", "FC Zürich", "FC Nantes", "Club Universidad Nacional", "SV Werder Bremen", "PFC Lokomotiv Sofia".
de.wikipedia: "Fußball-Weltmeisterschaft 1966/Qualifikation" (every qualifier with date, city and half-time).
Wikidata SPARQL not used (the squads page prints every birth date). No dead site.

## Counts (incoming/R-179)
- events 160: 32 finals matches (24 group, 4 quarter-finals, 2 semi-finals, third place, final) each with both XIs by shirt number, manager, referee, crowd, goals and cautions;
  125 qualifiers as news-only events (UEFA groups 1-9 incl. the Bulgaria-Belgium, Spain-Ireland play-offs, CONMEBOL groups 1-3 incl. the Chile-Ecuador play-off, CONCACAF first and
  final rounds); one neutral line for the African boycott and North Korea v Australia at Phnom Penh; a qualification summary; the tournament summary. The final carries the
  third-goal dispute in one neutral passage and Hurst's hat-trick.
- people 207 new (145 of the 352 squad men were already staged and are reused); grounds 1 new (White City Stadium); clubs 6 new (Lausanne-Sport, FC Zürich, FC Nantes, Pumas UNAM,
  Werder Bremen, Lokomotiv Sofia) with en + es histories; `seasons/1966/squads.json` 103 club rows (World Cup squad men of each staged club, calendar-year season 1966);
  corrections 10 (births of the Pirri, Lima and Sandro Mazzola 1865 placeholders; 7 ground-note rows adding the 1966 matches and crowds).
- Reused ids: Manchester United men sit at `newton-heath` (the staged id of the club), Leicester City at `leicester-fosse`, Real Madrid at `madrid-fc`, Athletic Bilbao at `athletic-club`,
  Atlético Madrid at `athletic-club-de-madrid`, Peñarol at `curcc`, Arsenal at `royal-arsenal`, Palmeiras at `palestra-italia-sao-paulo`.

## 1964-66 events already staged
No 1966 World Cup qualifier or finals match was staged. Only England friendlies/Home Championship (press-1964/65/66-... England games) and European club finals exist for 1964-66, so no
note rows were needed. Ground notes of Wembley, Goodison, Old Trafford, Hillsborough, Villa Park, Ayresome Park and Roker Park get 1966 lines via corrections.

## Conflicts and unsure
- The group and knockout pages print several XIs under the opposing side's heading (Group 2 all six, Group 3 all six, Group 4 five, Group 1 match 3, knockout all); XIs assigned by names, managers and shirt numbers (same as R-173).
  The knockout bracket on the page shows some dates/venues that differ from the match sections (West Germany-Uruguay, Portugal-North Korea); the match sections are used.
- Page footnotes: Hungary-Bulgaria own goal credited to Davidov (also to Vutsov); the third-place goal credited to Malofeyev (also to Banishevskiy). Stiles' booking v France is printed at 44' on the group page.
- Alexandre Baptista: the staged `alexandre-baptista-1942` (Wikidata, 17 Feb 1942) is reused, the squads page prints 17 February 1941; the year is unresolved (id kept).
- Adelardo exists twice (`adelardo-1939`, `adelardo-rodriguez-1939`, same man, R-172/R-173); the squads reuse `adelardo-rodriguez-1939`. Pair to merge.
- `manga-1865` (R-170, 1959 Taça Brasil XI) was not reused: `manga-1937` (Botafogo goalkeeper) is new; they may be the same man if the 1959 XI was his club's.
- Qualifier scopes: Northern Ireland and Republic of Ireland both `ireland`, East/West Germany `germany`, Czechoslovakia `czech-republic`, Yugoslavia `serbia`, Soviet Union `russia`, Netherlands Antilles `netherlands`.
  North Korea exists in core countries (`north-korea`), so nothing is added to docs/design/STAGING_SCHEMA_PROPOSALS.md section 8.
- White City capacity: 93,000 from the stadium page; the tournament page's table lists capacities in an order that cannot be paired to stadiums with certainty (76,567 appears second), so the other seven grounds get no capacity change.
- Africa/Asia boycott: the withdrawal dates are not printed on the pages read; the line is dated to the second Phnom Penh match (24 Nov 1965).

## Gaps
- Squad men whose club is not staged have no 1966 squad row: all six North Korean clubs, Lyon, Monaco, Saint-Étienne, Varese, Stade Français, Spartak Sofia, Botev Plovdiv, Beroe, Tatabánya,
  Leixões, Atalanta, Cagliari, Brescia, Meidericher SV, Grenchen, Sion, La Chaux-de-Fonds, Córdoba, Veracruz, Monterrey, Grêmio, Cruzeiro, Green Cross Temuco, Torpedo/SKA/Zenit/Neftyanik/Dinamo Minsk (Torpedo staged) etc.
- No substitutions are printed by the pages read; 1966 qualifier line-ups, referees and crowds are not printed. The finalists' pre-tournament friendlies (June-July 1966) were not staged.

## Next
1. Club records for the unstaged 1966 squad clubs (Lyon, Spartak Sofia, Botev Plovdiv, Grêmio, Cruzeiro, the North Korean clubs).
2. 1966-67 English First Division (Manchester United champions) and the 1966-67 European club finals.
3. 1970 World Cup (Mexico) in the R-173/R-179 model.

## Fold (R-179, 2026-12-02)
- `incoming/R-179/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 160 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 204 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966/squads.json`: 101 new, 0 identical, 2 differing, 2 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `ladislao-mazurkiewicz-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pablo-forlan-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `juan-carlos-sarnari-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1966/squads.json: `curcc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1966/squads.json: `river-plate-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
