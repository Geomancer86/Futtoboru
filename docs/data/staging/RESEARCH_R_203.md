# R-203: Rest of the world 1974-78

Validated: `python tools/data/staging.py validate --incoming R-203` -> 0 errors.

## Counts
- events 168 (all `press`, news-only): 1976 Montreal Olympic football (all 22 group/knockout matches, the gold-medal match with both XIs and substitutes, four group tables recomputed from the staged scores, medals); AFCON 1976 (18 matches, three tables, standings) and 1978 (17 matches incl. the awarded third-place match, two tables, standings); 1976 AFC Asian Cup (10 matches, two tables, standings); 1978 Asian Games football (33 matches, six group tables, standings, shared gold); CONCACAF Championship 1977 as ONE summary line (no matches); NASL 1975-78 (tables with bonus points, play-offs and Soccer Bowls, Pele's signing 10 Jun 1975 and farewell 1 Oct 1977, Chinaglia and Beckenbauer arrivals); US Open Cup finals 1975-78; Mexican Primera Division 1974-75 to 1977-78 (group tables + play-off/champion events: Toluca, America, Pumas UNAM, UANL) and Copa Mexico 1974-76; Japan Soccer League Division 1 1975-78, Turkish 1. Lig 1974-75 to 1977-78, Israeli Liga Leumit 1974-75 to 1977-78; African Cup of Champions Clubs finals 1975-78 and Cup Winners' Cup finals 1975-78.
- clubs 12 (Tampa Bay Rowdies, Toronto Metros-Croatia, Minnesota Kicks, Seattle Sounders (NASL), Portland Timbers (NASL), Fort Lauderdale Strikers, Tigres UANL, Hapoel Be'er Sheva, Trabzonspor, MC Alger, Enugu Rangers, Tonnerre Yaounde), each with en + es history.
- people 7: the 1976 Olympic final men not yet staged (East Germany: Doerner, Riediger, Haefner, Groebner, Hartmut Schade; Poland: Wawrowski, Mowlik), births and clubs from the en.wikipedia squads page.
- No 1978 World Cup match or qualifier staged.

## Checks done in code
- Olympic, AFCON, Asian Cup and Asian Games group tables recomputed from the staged scores (2 points a win): every printed table agrees.
- League tables (Mexico, JSL, Turkey, Israel, CONCACAF 1977): W+D+L = P, 2W+D = Pts (JSL 1977 and 1978 excluded: the page has no draws column, D derived from shoot-outs, points not 2W+D), total GF = GA (Mexico: all groups together). All pass.
- NASL tables: points use bonus-goal points, not recomputed; GF = GA balances for 1975, 1976 and 1978; 1977 does not (GF 780, GA 770), quoted as printed and flagged in the event.

## Sources read (fetch tool)
en.wikipedia pages only (listed per event): 1976 Olympic football page and its squads page; 1976 and 1978 African Cup of Nations; 1976 AFC Asian Cup; Football at the 1978 Asian Games; 1977 CONCACAF Championship; NASL 1975-78 season pages; New York Cosmos; four Mexican season pages and Copa Mexico; JSL 1975-78; Turkish 1.Lig 1974-78; Israeli Liga Leumit 1974-78; African Cup of Champions Clubs 1975-78; List of African Cup Winners' Cup finals; List of U.S. Open Cup finals; club pages. No bot checks hit.
Dead: en.wikipedia `1974-75_1._Lig` style titles with a space return 404 (the pages are `1.Lig`); the "Men's tournament" title of the 1976 Olympics page 404s (page is `Football_at_the_1976_Summer_Olympics`). Wikidata SPARQL not used (the squads page prints the births and clubs).

## Conflicts and unsure
- 1976 Olympic page text was cut after the top scorers (positions 5-16 not read); medals and fourth place only.
- Olympic squads page prints Szarmach born 10 May 1950; staged `andrzej-szarmach-1950` has 1950-10-03 (not changed; the PM may fold a correction). Jan Tomaszewski, Deyna, Lato etc. agree with the staged births.
- Asian Games 1978: venues and many scorers/minutes not printed; the Saudi Arabia-Qatar 2-2 goal text mixes an own goal and Al-Saqeer for Saudi Arabia (as printed); Bangladesh-India etc. only named scorers. Group C, Japan 0-2 Kuwait and Bahrain 0-4 Japan are consistent with the printed tables.
- AFCON 1978 third-place match: printed 2-0 awarded after Tunisia walked off at 1-1.
- Mexico 1977-78: first-leg quarter-final date printed 1977 (typo); UANL-Tecos aggregate printed 3-2 but the scores total 4-2; both quoted. Mexico 1975-76 final attendance 105,000 as printed.
- African Cup Winners' Cup 1977: first leg printed "Canon 1-4 Enugu Rangers" with Canon as home in both legs; aggregate 5-2 agrees. Years only, no dates (placeholder day).
- 1976 African Champions Cup shoot-out: 3-1 on the season page, 4-1 on the MC Alger page; staged both in the event/club note.
- Horoya AC (1978 Cup Winners' Cup winner, Guinea) is not linked to `hafia-fc` here (no page read says they are the same club); Shooting Stars and Stella Club d'Adjame have no club records.
- Country slugs: Soviet Union russia, East Germany germany, Zaire democratic-republic-of-the-congo, Congo republic-of-the-congo, Upper Volta burkina-faso, South Yemen yemen, Burma myanmar. Match notes are ASCII-folded; people and club histories keep accents.

## Gaps
- No starting XIs printed for any AFCON, Asian Cup, Asian Games match; Olympic XIs only for the final (other teams' squads not staged).
- NASL: no rosters; Soccer Bowl '75-'78 scorers only; Miami Toros, Rochester, Chicago, St. Louis, San Jose, Vancouver, Dallas not given new histories (Dallas, Los Angeles Aztecs, Cosmos, Rochester already staged).
- Mexico: no scorers or venues beyond the 1975 final group and the finals; Segunda and Campeon de Campeones not read. Copa Mexico finals have no dates.
- JSL Division 2, Emperor's Cup, Israel State Cup, Turkish Cup, Iranian league (Takht Jamshid Cup), Egyptian league and Ghana/Nigeria leagues not read. Wikidata SPARQL births not done (no club-list match needed so far).
- Persepolis/Taj/Pas not staged; Pele's Santos farewell has no scorers.

## Next
1. Squads for East Germany and Poland at the 1976 Olympics (squads page already read) and the AFCON 1976/1978 squads pages; NASL 1975-78 rosters of the Cosmos (Pele, Beckenbauer, Chinaglia, Carlos Alberto) with Wikidata births.
2. Iranian league (Takht Jamshid Cup 1974-78) and Persepolis/Taj, Egyptian league, Ghana and Nigerian leagues 1974-78.
3. Mexican Segunda 1974-78 and the Copa Mexico finals, JSL Division 2 and Emperor's Cup 1975-78.

## Fold (R-203, 2026-12-02)
- `incoming/R-203/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 168 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
