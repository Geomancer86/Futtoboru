# R-161: the 1954 World Cup (Switzerland)

Validated: `python tools/data/staging.py validate --incoming R-161` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1954 FIFA World Cup", "... qualification" (two slices, to character 200000), "... Group 1", "... Group 2", "... Group 3", "... Group 4", "... knockout stage", "... squads" (three slices; Switzerland's row 8 cut at a slice border, rest complete), "Battle of Berne (1954 FIFA World Cup)", "Miracle of Bern", "Wankdorf Stadium", "St. Jakob Stadium", "Hardturm", "Stade Olympique de la Pontaise", "Stadio Cornaredo", "Ferenc Puskás", "Sándor Kocsis", "Fritz Walter", "Helmut Rahn", "Sepp Herberger".
Dead: none. Wikidata was not used (the squads page prints every birth). "Battle of Berne" (no suffix) is a disambiguation page that mixes 1954 and 1958; the suffixed article was read.

## Counts (incoming/R-161)
- events 63: 42 qualifiers (groups 1, 2, 4 France-Luxembourg x2, 5, 8, 10, 11, 12, 13; the other 15 of the 57 qualifiers were already staged: Egypt-Italy x2, Spain-Turkey x3, Ireland-France x2, Ireland-Luxembourg x2, the British group matches), the Spain-Turkey play-off drawing of lots, a qualification summary, 18 finals matches with both XIs, referees (assistants for the quarter-final, Battle of Berne and final), crowds and goals, and the tournament summary.
- corrections 17: 7 event-note appends (Wikipedia cross-check, the Belgium, Switzerland and Uruguay XIs missing from the England events; attendance and minute conflicts on the Scotland, Italy and Spain-Turkey events), Puskás born 1927-04-02 -> 1927-04-01, Charmilles capacity 14,000 -> 35,997 (1954 tournament figure), Kralj and Kárpáti placeholders -> full births, 6 year-only births filled from the squads page.
- people 166 new (from the squads of all 16 teams; ~90 men reused) with births as printed on the squads page; bios en + es for Puskás, Kocsis, Fritz Walter, Rahn, Herberger (staged josef-herberger-1897).
- grounds 5: Wankdorf (1954 rebuild), St. Jakob (Basel), Hardturm, Pontaise, Cornaredo (Charmilles already staged).
- squads `seasons/1954/squads.json`: 92 club rows, the World Cup squad men of each staged club (not whole-club squads); 16 teams' men without a staged club have no row.
- No new clubs (gap list below).

## Conflicts and unsure
- Same man, different printed birth (staged id reused, staged value kept): César Ruminski (13 v 14 Jun 1924), Rajko Mitić (6 Sep v 19 Nov 1922), József Bozsik (28 v 25 Nov 1925), Zoltán Czibor (23 v 8 Aug 1929), Jock Aird (18 Dec v 18 Feb 1926), Tommy Docherty (24 Apr v 24 Aug 1928), Bobby Combe (29 Jan v 29 Feb 1924), Carlos Blanco (1927 v 1928-03-05), Oliver Eggimann (1919-01-28 v 1921-08-06). The squads page value is on the squads page only; re-check at promotion.
- Group pages: lineup headings are misaligned in groups 1 and 4 and on the knockout page (each XI assigned by its manager); the Hungary final XI shows Czibor as both OR and OL on the page, so the final's Hungary XI carries names with the position labels that are clean.
- Attendances: Hungary-Brazil bracket row on the knockout page says 30 June/Lausanne/a.e.t. against the match section and the Battle of Berne article (27 June, Wankdorf, 40,000, no extra time) (match section used). England-Belgium 14,000 (Wikipedia) v 29,000 (RSSSF staged). England-Switzerland 43,500 (staged and Group 4) v 43,119 (Wankdorf page). Italy-Belgium 24,000 (Group 4) v 26,000 (Cornaredo). Scotland-Austria 25,000 v 30,000 and Scotland-Uruguay 34,000 v 43,000 (staged from londonhearts). The staged Scotland-Uruguay XI prints "Jose Leandro Andrade" (a 1920s man) for Víctor Rodríguez Andrade.
- Goal minutes differ by one or two minutes between Wikipedia and the staged RSSSF/londonhearts events (England-Belgium, England-Uruguay, Scotland-Austria, Spain-Turkey play-off: Artetxe 11'/Escudero 78' v staged Arteche 18'/Escudero 79').
- The final's half-time score is not printed; 2-2 follows from the goal times and is marked so.
- Saarland has no country record: its qualifiers are scoped to germany. Yugoslavia is `serbia`, Czechoslovakia `czech-republic` (proposal 8); South Korea and Turkey exist in core.
- Korean names are staged family name first as lastName (precedent: none; reuse the convention in a later batch or fix at promotion).
- Wikipedia's page positions and shirt numbers for some Turkish and Mexican men differ between the lineup tables and the squads table (e.g. Turkey's number 20 Necmi Onarıcı); the lineup names are used as printed.

## Gaps
- Clubs not staged (their men have a person record but no squad row): São Paulo FC (Bauer, Alfredo, Mauro Ramos, Maurinho); Saint-Étienne, Monaco, Troyes, Toulouse, Lyon; Oro, Marte, Puebla, Atlas, Tampico, Toluca, Zacatepec; Vojvodina, Spartak Subotica, Lokomotiva, Radnički; Dorogi Bányász, Győr ETO, Salgótarján, Vasas; Fortuna Düsseldorf, SpVgg Fürth, Köln, Nürnberg, Augsburg, Kassel, Pirmasens; Karagücü, Kasımpaşa, Adalet, Karagümrük; the Korean army/navy/industrial sides; Wacker Wien, Linzer ASK; the ÚDA and other Czechoslovak clubs; Leicester, Birmingham, Sampdoria, La Chaux-de-Fonds, Chiasso, and eight Belgian clubs (Oostende, Berchem, Tongeren, White Star, Charleroi...).
- Referees and managers are in event notes only, not person records. The qualifiers' referees are not printed on the qualification page. Ground coordinates are staged in the descriptions, not as fields (the ground shape has no lat/lon).

## Next
1. New club records (en + es histories) for the clubs of the gap list that supplied three or more men: Palmeiras/São Paulo FC split check, La Chaux-de-Fonds, Rapid/Wacker, ÚDA Prague, Karagücü, the Mexican clubs.
2. The 1954 group fixtures' referees as person records and the 1954 qualifying referees from a federation page.
3. 1958 World Cup (Sweden) as the next in the series.

## Fold (R-161, 2026-12-02)
- `incoming/R-161/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 162 new, 0 identical, 4 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954/squads.json`: 86 new, 0 identical, 6 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `ferenc-machos-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jackie-henderson-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ken-green-1924` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ken-armstrong-1924` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `internazionale-milano` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `ac-milan` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `juventus` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `as-roma` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `bologna-fc-1909` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1954/squads.json: `acf-fiorentina` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: person `fritz-walter-1920` differs (the longer text kept, sources unioned)
  - text/es/history.json: person `fritz-walter-1920` differs (the longer text kept, sources unioned)
