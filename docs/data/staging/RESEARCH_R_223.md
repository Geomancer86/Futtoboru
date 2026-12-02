# R-223: Rest of the world 1986-90

Validated: `python tools/data/staging.py validate --incoming R-223` -> 0 errors.

## Counts
- events 185 (all `press`, news-only): 1988 Seoul Olympic football (32 matches incl. quarter-finals, semi-finals, bronze, 4 group tables, standings; the gold-medal match with both XIs); AFCON 1988 (16 matches, 2 tables, standings) and 1990 (16 matches, 2 tables, standings); 1988 AFC Asian Cup (24 matches, 2 tables, standings); 1990 Asian Games football (every men's match, 4 tables, standings); Mexican Primera 1986-87 to 1989-90 (group tables, titles, finals with scorers where printed, Copa Mexico 1987-90); USA (FIFA award of the 1994 World Cup 4 Jul 1988, Western Alliance/Soccer League 1985-89, ASL 1988-89, National Pro Soccer Championship 1989, ASL/WSA merger 22 Feb 1990, APSL 1990 standings and final, U.S. Open Cup 1986-90, MISL one note); CONCACAF 1989 as ONE summary event; African Champions Cup and Cup Winners' Cup finals 1986-90; Asian Club Championship 1986-90; JSL Division 1, Turkish 1.Lig and Israeli Liga Leumit tables 1986-87 to 1989-90.
- clubs 15 (Puebla, Maryland Bays, San Diego Nomads, San Francisco Bay Blackhawks, Raja CA, MC Oran, Entente de Setif, Al-Sadd, Liaoning, Nissan, Beitar Jerusalem, Maccabi Haifa, Bnei Yehuda, Nkana Red Devils, BCC Lions), each with en + es history. Existing ids reused (pumas-unam, cruz-azul, tigres-uanl, js-kabylie, zamalek-sc, al-ahly ...) were not duplicated.
- people 24: the Soviet Union and Brazil men of the 1988 Olympic final (births from the squads page, club as printed). No Wikidata used (the squads page prints the births).

## Checks done in code
- Olympic, AFCON, Asian Cup and Asian Games group tables recomputed from the staged match scores (2 points a win): every printed table agrees.
- Mexico 1986-90: every row W+D+L = P and 2W+D = Pts; total GF = GA each season (the 1986-87 page's "1,024 goals" does not equal the table total of 985; quoted as printed).
- JSL (2 points to 1987-88, 3 from 1988-89), Turkey (2 points 1986-87, 3 from 1987-88 as the page says), Israel (3): all rows pass except **Hapoel Petah Tikva 1988-89** (15 wins, 11 draws = 56, printed 54, no deduction printed; quoted as printed and flagged in the event).

## Sources read (fetch tool)
en.wikipedia pages only (plus es.wikipedia `Primera_División_de_México_1986-87` and `1987-88` for the finals): football at the 1988 Olympics (main page, two read windows; squads page for USSR and Brazil), AFCON 1988/1990, AFC Asian Cup 1988, Football at the 1990 Asian Games (men's page), Mexican Primera 1986-87 to 1989-90, Copa Mexico, Western Soccer League, ASL 1988-89, 1990 APSL, 1994 World Cup, U.S. Open Cup finals list, MISL, 1989 CONCACAF Championship, African Cup of Champions Clubs 1986-90, African Cup Winners' Cup 1986-90, Asian Club Championship 1986, 1987, 1988-89, 1989-90, JSL 1986-87 to 1989-90, 1.Lig and Liga Leumit 1986-87 to 1989-90. No bot checks. Dead (404): `Football_at_the_1990_Asian_Games` has no match list (used the `_–_Men's_tournament` page), `1994_FIFA_World_Cup_bids`, `1986–87_1._Lig` (the page is `1.Lig`), `Süper_Lig` season pages, es.wikipedia `Temporada_19xx-xx_de_la_Primera_División_de_México`.

## Conflicts and unsure
- The fetch tool returns a model's read of each page; scorers, dates and venues may carry small misreads.
- Olympic knockout bracket on the first read was garbled; the second read window gave the quarter-finals, semi-finals, bronze and gold match; the page prints no XIs for the semi-finals or bronze match. The semi-final shoot-out Brazil v West Germany: the listed kicks do not add up to the 3-2 and are quoted without an order. The page text for the Italy-Sweden quarter-final printed the referee "Gérard Biguet" without nationality (he is given as France for the final). Brazil's number 10 is printed "Careca II" in the match XI and "Careca" (born 1968-09-27) on the squads page; staged as `careca-1968`, distinct from the staged `careca-1960`.
- AFCON 1988: the semi-final shoot-out list (Nigeria 9-8) has more kicks than a normal shoot-out; quoted as listed. No XIs for any AFCON, Asian Cup or Asian Games match.
- Mexico: the liguilla brackets are flattened on the English pages; only the finals (and 1986-87 quarter-final aggregates from the Spanish page, the 1988-89 semi-final groups) are staged. 1987-88 quarter/semi-final legs partly unclear.
- WSL 1987/1988: the text and the page's champions table disagree on the finals (quoted both ways). Eichmann's 1989 goal minute is "about 75".
- USA: US Open Cup finals have no exact dates (season-certainty events with a placeholder September date). FIFA vote count not printed ("a little over half").
- African Cup Winners' Cup 1986-90: only leg scores with home order not given for 1986-89; placeholder month dates. 1986 African Champions Cup final shoot-out printed ambiguously.
- Asian Club Championship 1986: "Al-Hilal 3-4 Furukawa Electric" printed without scorers. 1987 final was a walkover. 1990-91 final (played 1991) not staged.
- Hong Kong is staged under country `china` (no separate slug); Zaire `democratic-republic-of-the-congo`, USSR `russia`, Yugoslavia `serbia`, West Germany `germany`. Match notes are ASCII-folded; people and club histories keep accents.

## Gaps
- Not staged: Mexican Segunda, Copa Mexico final dates/scorers, 1986-90 US Open Cup scorers, the Asian Cup Winners' Cup, Turkish Cup and Israeli State Cup finals, JSL Cup / Emperor's Cup, African regional (CECAFA etc.), match-level data for the Asian Club Championship group stages, coordinates/capacities (none read as data).
- 1990 Olympic qualifying is outside the period; the Seoul Games' other XIs are not printed.

## Next
1. Mexico 1986-90 liguilla legs (RSSSF or a Spanish page with labelled legs), Copa Mexico finals.
2. Emperor's Cup / JSL Cup finals 1986-90, Turkish Cup, Israeli State Cup, Asian Cup Winners' Cup.
3. Births for the 1988 Asian Cup and AFCON squads (squads pages) once XIs exist.

## Fold (R-223, 2026-12-02)
- `incoming/R-223/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 185 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 19 new, 0 identical, 5 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `sergei-gorlukovich-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `igor-dobrovolski-1967` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claudio-taffarel-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jorginho-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bebeto-1964` differs from the top-level record (top-level kept, sources/notes merged)
