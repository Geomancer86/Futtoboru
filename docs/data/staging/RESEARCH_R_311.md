# R-311: Rest of the world 2018-22 (partial)

Every page read through the fetch tool (en.wikipedia.org only; a small model summarised each page, long pages read with offsets). Skipped by brief: 2022 World Cup qualifiers and matches, South American national-team matches, Turkey and Russia. Model: Sonnet 5.5. Tables are code-checked (3 x W + D and W+D+L; goals for = goals against where the table is closed); the differences are named in each event note (Liga MX Clausura 2019 Veracruz -6 deduction; CSL 2022 Shanghai Shenhua -6, Wuhan Yangtze River -9, Hebei -9).

## Done
- Tokyo 2020 Olympic men's football (played July-August 2021): all 32 matches, four group tables, medals; the gold medal match Brazil 2-1 Spain a.e.t. with both XIs, substitutes, cards, managers and officials (knockout-stage page), the bronze match XIs, and the Brazil (22) and Spain (22) squads with births (people).
- AFCON 2019 (Egypt) all 52 matches + six group tables + third-placed ranking; AFCON 2021 (Cameroon, played Jan-Feb 2022) all 52 matches with shoot-out takers + tables; AFC Asian Cup 2019 all 51 matches + tables; CONCACAF Gold Cup 2019 and 2021 all matches + tables.
- CAF Champions League finals 2019 (both legs, the abandoned second leg and the CAS story), 2020, 2021, 2022 with XIs; AFC Champions League finals 2019 (2 legs), 2020, 2021, 2022 (2 legs, played into 2023) with XIs; CONCACAF Champions League 2019 final (2 legs, XIs), 2020-2022 semi-finals and finals (scorers, no XIs).
- MLS Cups 2019-2022 with XIs; MLS 2019-2022 conference tables and Supporters' Shield (2020 pandemic suspension and points-per-game ordering as printed).
- Liga MX Apertura 2018, Clausura 2019, Apertura 2019, Guardianes/Guard1anes 2020, Guard1anes 2021, Apertura 2021, Clausura 2022 tables with the liguilla where printed; Clausura 2020 cancellation (one event). J1 League 2019-22, K League 1 2019-22, Chinese Super League 2019-22, Saudi Professional League 2018-19 to 2021-22, Israeli Premier League 2018-19 to 2021-22 (regular season, championship round, relegation round). Pandemic disruptions as printed, one neutral line each.

## Gaps
- A-League 2018-19 to 2021-22 and grand finals: not reached. Club pages (en + es) for new champions: none added (all champions were already staged or not reached). Wikidata births for the finals' men: not done (no men added from finals; XIs are in event notes only, so no placeholders were created).
- Olympic group matches: attendance not printed for most (Tokyo 2020 was played mostly behind closed doors; two matches print 4,471 and 4,294). Group C Australia v Spain: the match header was cut off in one read, date/score from one read and venue/referee from another (said in the note). Olympic squads: births from the squads page (Brazil's Claudinho's club from a second read).
- AFCON 2019: Uganda v Zimbabwe attendance not assigned (73,589 sat beside two matches); finals' line-ups not printed. AFCON 2021: final line-ups not printed; third-place play-off extra time not printed. Asian Cup and Gold Cup finals: no line-ups printed.
- CAF 2020 final: the page's two line-up blocks carry unclear team labels (assigned by the men's clubs). CAF 2016-style gaps: none. CONCACAF 2019 semi-finals printed without team labels (staged as printed). CONCACAF 2020-22: line-ups, cards, managers not printed.
- Liga MX: Guard1anes 2021 and Clausura 2022 liguilla not printed in the sections read; Guardianes 2020, Guard1anes 2021, Apertura 2021 and Clausura 2022 end dates not printed (events placed at the start date or a printed match date with season certainty). Clausura 2020: only points after 10 rounds.
- J1 2019, K League Final A/B group tables (only fixture grids printed), J1 2022 rows 18-20, CSL 2020 championship and relegation tables and Group B positions 6-8, CSL 2021 Group B and later stage tables: not printed in the text read. Israel 2020-21 relegation round table not printed.
- Countries outside the scope list (Martinique, Bermuda, Curaçao, Guadeloupe) are named in the notes but left out of `scope.countries`.

## Unsure
- People reused by name + birth year with an existing id are not verified to be the same man (8 of the 44 Olympic squad men already had ids).

## Next
1. A-League 2018-19 to 2021-22 with grand finals; CONCACAF Champions League 2019-22 early rounds; Liga MX Guard1anes 2021 and Clausura 2022 liguillas (dedicated final articles).
2. Wikidata births for the Olympic final XIs and the AFC/CAF/CONCACAF finals' men; club pages (en + es) for Wuhan Three Towns, Wydad AC, Seattle Sounders and other new champions.
3. Saudi, Israeli and CSL cup finals; Olympic tournament squads of the other medallists (Mexico, Japan).

## Fold (R-311, 2026-12-03)
- `incoming/R-311/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 366 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 26 new, 0 identical, 10 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gabriel-menino-2000` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bruno-guimaraes-1997` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `richarlison-1997` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `antony-2000` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `reinier-2002` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gabriel-martinelli-2001` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `unai-simon-1997` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carlos-soler-1997` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pedri-2002` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dani-olmo-1998` differs from the top-level record (top-level kept, sources/notes merged)
