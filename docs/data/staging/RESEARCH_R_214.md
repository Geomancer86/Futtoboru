# R-214: Continental Europe 1982-83 to 1985-86 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-214`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so scores are `unverified`.

## Counts (incoming/R-214)
- `era/events.json` 234 (all `press`, news-only): 28 league tables checked in code (Bundesliga, Serie A, La Liga, Eredivisie, French Division 1, Primeira Divisao, Belgian First Division, 1982-83 to 1985-86); 88 European Cup ties without a British or Irish club (preliminary round to semi-finals, both legs with scorers where printed); the 1983 and 1986 European Cup finals, Cup Winners' Cup finals 1984 and 1986, UEFA Cup finals 1983, 1985, 1986 (both legs) all with XIs and substitutes in the notes; Euro 1984: the final with both XIs, the 14 other finals matches, and 80 qualifying matches (every group without its British/Irish matches, dates, venues, scorers from the group pages); DFB-Pokal, Coupe de France, Coppa Italia (both legs) and Copa del Rey finals 1983-86.
- `people.json` 143 new men: 104 with a Wikidata birth (exact label, footballer, club list holding a club the page places him at), 39 placeholders (1865). 72 existing men reused by id (exact name, not placeholders).
- `clubs.json` 2 new: `steaua-bucuresti` (founded 7 June 1947), `videoton` (1941). Real Madrid is `madrid-fc`, Atlético `athletic-club-de-madrid`.
- `seasons/1982-83` to `1985-86/squads.json`: 21 club-season entries from final XIs and substitutes (club squads only; national-team XIs are in the event notes).

## Tables checked in code
27 of 28 tables are clean (W+D+L = games, 2W+D = points, points in order, wins = losses, goals for = goals against). One page defect left as printed: Belgian First Division 1984-85 (Beerschot shows 32 games against 34 for the others; wins 215 v losses 213).

## Sources read (fetch tool)
en.wikipedia: 28 league season pages, European Cup season pages 1982-83 to 1985-86 (first 200,000 characters each), the 1983 and 1986 European Cup finals, Cup Winners' Cup finals 1984 and 1986, UEFA Cup finals 1983, 1985, 1986, UEFA Euro 1984 (first 100,000 of 140,087 characters), Euro 1984 final, Euro 1984 qualifying groups 1-7, Copa del Rey finals 1983-86, DFB-Pokal, Coupe de France and Coppa Italia 1982-83 to 1985-86, FCSB and Fehérvár FC (club founding). query.wikidata.org SPARQL (five batches, 470-880 characters).

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Liverpool, Aberdeen, Dundee United, Everton, Tottenham, Linfield, Shamrock Rovers, Athlone Town and others), the 1983-1986 Super Cups, the Intercontinental Cups, matches v British nations (Scotland, Wales, Northern Ireland, Ireland, England qualifying groups 1, 3, 4, 6, 7) and the 1986 World Cup.

## Conflicts and unsure
- The European Cup season pages are summarised in chunks; a few second legs without a date use the round's date as printed for other ties (first-round second legs 29 Sep 1982, 28 Sep 1983, 3 Oct 1984, 2 Oct 1985; second round 3 Nov 1982, 2 Nov 1983, 7 Nov 1984, 6 Nov 1985).
- 1984-85 first round Valletta v Austria Wien second leg: two tables give different scorers (Degeorgi/Steinkogler against Ogris x3); not settled. 1982-83 Dinamo Zagreb v Sporting first-leg date not printed.
- Walkovers 1982-83 Dynamo Kyiv v 17 Nëntori and 1983-84 Hamburg v Vllaznia are dated by year-level certainty (no date on the page).
- Euro 1984 semi-final Denmark v Spain: the bracket graphic prints the shoot-out differently; the match box (1-1, Spain 5-4 on penalties) is staged. Euro 1984 qualifying Group 6 Albania 1-1 Turkey: the page's goal lines print the own goal and Turkey's scorer in an odd order, staged as printed.
- DFB-Pokal 1984-85: the page was cut off before the final section; only the result (Uerdingen 2-1 Bayern) is staged. The 1983-84 final goals (Mill, Dremmler) are not attributed on the page read.
- Copa del Rey finals 1983-86 and the 1983 UEFA Cup final print the XIs under the wrong team headings; assigned by scorers, managers and nationalities (see the event and squad notes). The 1984 final prints Santiago Urquiaga as "Urkiaga".
- Lobo Carrasco = "Francisco Carrasco" = "Francisco José Carrasco" (Barcelona no. 7), Marcos = Marcos Alonso, Víctor = Víctor Muñoz, Dani = Dani Ruiz-Bazán, Endika = Endika Guarrotxena and Liceranzu = Iñigo Liceranzu are merged as one man each by club and role (a judgement from page context; not stated by a page).
- Ruben Sosa (Zaragoza 1986) was not reused: the existing `ruben-sosa-1936` is another man; a new `ruben-sosa-1966` is staged from Wikidata. `francisco-pineda-1959` (Real Madrid 1980-81) was not reused for Zaragoza 1986; he is a placeholder.
- Wikidata birth day conflicts for Pedraza and Paco Clos (two days for one item): year only. György Novath: Wikidata gives 1 January, year only.
- Steaua: the Wikidata club lists use FCSB (the name of the modern club that carries the Steaua record on Wikidata) and CSA Steaua București; accepted as the same club for the 1986 men.
- Placeholders (39): no Wikidata row whose club list holds the club (Gabi Balint, Vasili Rats, Bezsonov, Yakovenko, Zavarov, Bal, Yevtushenko, Reñones, Prieto, Quique Ramos, da Silva, Czerniatynski, Bastos Lopes, Solana, Wittman, Geils, João Pinto, Lima Pereira, Bonet and others) and mononyms that clash with unrelated men (Gerardo, Tente Sánchez, Agustín, Isidro, Ángel, Clemente, Balbino, Juan Carlos, Manolo Sanchís), staged with the club in the id. Oleg Kuznetsov, João Alves and Miguel Ángel Ruiz had Wikidata rows of other men and are placeholders.

## Gaps (source ceiling and time)
- Eastern European league tables, Dutch/Belgian/Portuguese cup finals (KNVB Cup, Taça de Portugal, Belgian Cup) not read; Coppa Italia, Coupe de France and DFB-Pokal finals have no XIs on the pages read.
- Euro 1984 group-match XIs (only the final), the Euro 1984 squads page, and the last 40,087 characters of the Euro 1984 page are not read.
- Cup Winners' Cup and UEFA Cup rounds before the finals not read; the 1984 and 1985 European Cup finals are English-club finals (staged elsewhere).

## Next
1. Cup Winners' Cup and UEFA Cup 1982-83 to 1985-86 non-British ties round by round; Eastern European league tables 1982-86.
2. Euro 1984 squads page (national-team men with Wikidata births) and group-match XIs; KNVB Cup, Taça de Portugal and Belgian Cup finals.
3. Full club squads for Hamburg 1983-84, Juventus 1983-86, Bayern 1984-86, Barcelona 1984-86.

## Fold (R-214, 2026-12-02)
- `incoming/R-214/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 234 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 138 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1982-83/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1983-84/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1984-85/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985-86/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `steaua-bucuresti` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wolfgang-rolff-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `miodrag-belodedici-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marius-lacatus-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `victor-piturca-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gabi-balint-1865` differs from the top-level record (top-level kept, sources/notes merged)
