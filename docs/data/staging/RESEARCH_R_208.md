# R-208: Rest of the world 1978-82

Validated: `python tools/data/staging.py validate --incoming R-208` -> 0 errors.

## Counts
- events 179 (all `press`, news-only): Mexican Primera Division 1978-79 to 1981-82 (group tables + title/play-off events: Cruz Azul 1979 and 1980, UNAM 1981, UANL 1982, with the relegation play-offs, semi-final groups and finals); NASL 1979-82 (division tables, play-offs and Soccer Bowls: Vancouver Whitecaps 1979, Cosmos 1980 and 1982, Chicago Sting 1981); U.S. Open Cup finals 1979-82; AFCON 1980 (16 matches, 2 tables, standings) and 1982 (16 matches, 2 tables, standings); African Cup of Champions Clubs finals 1979-82 and Cup Winners' Cup finals 1979-82; AFC Asian Cup 1980 (24 matches, 2 tables, standings); Asian Games 1982 football (31 matches, 4 tables, standings; the bronze match was not played); JSL Division 1 1979-82, Turkish 1. Lig 1978-79 to 1981-82, Israeli Liga Leumit 1978-79 to 1981-82 (one event per season with the full table); 1980 Moscow Olympic football (31 matches incl. quarter-finals, semi-finals, bronze, 4 group tables, standings with the boycott in one neutral line, and the gold-medal match with both XIs); CONCACAF Championship 1981 as ONE summary event (no matches).
- clubs 10 (Vancouver Whitecaps, Chicago Sting, Houston Hurricane, San Diego Sockers, Montreal Manic, Union Douala, JS Kabylie, Fujita Industries SC, Yomiuri FC, Hapoel Kfar Saba), each with en + es history.
- people 24: the 1980 Olympic final men (Czechoslovakia 13, East Germany 11) with birth date and club as printed on the squads page (Schnuphase already staged).
- No 1982 World Cup match or qualifier staged; the 1981 CONCACAF qualifying round is one summary line.

## Checks done in code
- Mexico: group tables W+D+L = P, 2W+D = Pts, total GF = GA, for all four seasons; second-stage groups 1978-80 also pass. No Mexican table needed a correction.
- Turkey, Israel (Rishon LeZion 1978-79: 2 points deducted, as printed), JSL 1980-82: same checks, all pass. JSL 1979: W+PKW+PKL+L = P and 4W+2PKW+PKL = Pts for every row.
- AFCON, Asian Cup, Asian Games and Olympic group tables recomputed from the staged match scores (2 points a win): every printed table agrees.
- NASL: points include bonus goals and are not recomputed; total GF = GA for 1979, 1980 and 1982; 1981 does not balance by one (GF 1234, GA 1235), quoted as printed.

## Sources read (fetch tool)
en.wikipedia pages only: the four Mexican Primera season pages, four NASL season pages, List of U.S. Open Cup finals, AFCON 1980 and 1982, AFC Asian Cup 1980, Football at the 1982 Asian Games, Football at the 1980 Summer Olympics (two reads) and its squads page, CAF Champions Cup 1979-82 season pages, CAF Cup Winners' Cup 1979-82 season pages, JSL 1979-82, Turkish 1. Lig 1978-79 to 1981-82, Liga Leumit 1978-79 to 1981-82, Copa Mexico, 1981 CONCACAF Championship, club pages. No bot checks hit. Dead: the `African_Cup_of_Champions_Clubs` list page (no finals rows read; used season pages), `1979-80_African_Cup_of_Champions_Clubs` 404, `Chicago_Sting_(1975-1988)` and `Chicago_Sting_(NASL)` 404 (page is `Chicago_Sting`), `Atletico_Espanol_(Mexico)` 404 (no club record). Wikidata SPARQL not used (the squads page prints births and clubs).

## Conflicts and unsure
- The fetch tool returns a model's read of each page, not raw text; tables were checked in code but scorers, dates and venues may carry small misreads. The Olympic page text read stops at 200,000 characters (the last 4,000 not read).
- Copa Mexico: the page says the cup was not held 1976-1987, so there is nothing to stage for 1978-82.
- Mexico 1980-81: relegation play-off aggregate printed 2-3 for Atlas (legs total Atlas 3-2); the second-leg scorer list is without sides. Semi-final group scores not read, only the tables. 1981-82: the page text gives two aggregates differently from the legs (Neza-Zacatepec, UANL-America); leg scores quoted.
- NASL: bonus-point column only on the 1979 page; later pages print points only. The home side of some playoff game rows is inferred from the venue. Soccer Bowl '80 and '81 scorers incomplete (minutes not printed). 1979 final times printed as clock minutes (12:37 etc.) are rounded.
- JSL 1980 page says 3 points a win from that season, but its table agrees with 2 points a win; quoted both.
- Olympic Kuwait-Nigeria 3-1: goal list printed with the own goal in Nigeria's column and one more goal than the score; quoted as printed. The page's final-ranking rows disagree with the matches and are not used (medals and fourth place from the infobox). The East Germany-Iraq quarter-final row is cut off after the scorers (no stadium, attendance or referee). The page's remark that Spain sent its team under the IOC flag was not staged (not checked against another page).
- Asian Games 1982: no attendances; Group B venues not printed; fourth place not stated. The bronze match (North Korea v Saudi Arabia, 2 December) is printed as not played and Saudi Arabia is given the bronze.
- African Cup Winners' Cup 1979-82: only leg scores (home order not given), no dates, venues or scorers; the events carry a placeholder month.
- Country slugs: Libya `lybia` (core spelling), Czechoslovakia `czech-republic`, East Germany `germany`, Soviet Union `russia`, Yugoslavia `serbia`, Zaire `democratic-republic-of-the-congo`, Burma `myanmar`, South Yemen `yemen`. Match notes are ASCII-folded; people and club histories keep accents.
- Clubs in the data but not staged as club records: all Mexican, NASL and Turkish/Israeli clubs not listed above, AS Bilima, Hearts of Oak (staged as `accra-hearts-of-oak-sc`), Gor Mahia, Power Dynamos, Africa Sports. No coordinates, capacities or grounds records were added (none read as data on a page apart from the capacities quoted inside club notes).

## Gaps
- No starting XIs printed for any AFCON, Asian Cup, Asian Games or other Olympic match; only the Olympic gold-medal match XIs are staged.
- Segunda Division Mexico, Campeon de Campeones, Emperor's Cup, JSL Division 2, Turkish and Israeli cups, Iranian, Egyptian, Ghana and Nigerian leagues not read; US Open Cup dates and scorers not printed.

## Next
1. NASL 1979-82 rosters (Cosmos, Whitecaps, Sting) and Mexican Primera 1978-82 title squads with Wikidata births.
2. Olympic 1980 squads (other teams), AFCON 1980/1982 squads pages, 1982 Asian Games squads.
3. Iran/Egypt/Ghana/Nigeria leagues 1978-82, Emperor's Cup and JSL Division 2, Israel and Turkish cups.

## Fold (R-208, 2026-12-02)
- `incoming/R-208/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 179 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
