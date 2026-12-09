# R-233: club gap fill for the 1990 and 1994 World Cup squads

Validated: `python tools/data/staging.py validate --incoming R-233` -> 0 errors.

## Method
- The printed club of each squad man was read from the staged notes ("1990/1994 FIFA World Cup squad of X (club Y ...)"), written by R-220 and R-230 from the squads pages. 351 (year, club) strings; each matched by name to a staged or core club (name, fullName, id), by a small alias list for early names and native spellings (Barcelona, Bayern Munich, Real Madrid `madrid-fc`, Atletico Madrid `athletic-club-de-madrid`, Inter Milan, Penarol `curcc`, Marseille, Palmeiras, Celta Vigo, Grasshopper, Zurich, Defensor Sporting, Nantes, Santa Fe, Orgryte, SF Bay Blackhawks, Manchester City `ardwick`, Toulouse, Troyes, Valenciennes, Rapid Vienna `sk-rapid-wien`, Austria Vienna `fk-austria-wien`), or left unmatched.
- For unmatched clubs with the most men, the English Wikipedia club page was read through the fetch tool (a small model summarised each page, so every club record is a page summary; no site refused). Sporting CP also from pt Wikipedia (already staged as `sporting-clube-de-portugal`; its pt text was not re-added). Udinese's ground `stadio-friuli-udine` and Karaiskakis were already staged.
- Squad rows add only men already in `people.json` and not yet in any row of that season, under the club their note prints.

## Counts (incoming/R-233)
- clubs 49 new (en + es histories for all; no pt: the only Portuguese club read, Sporting CP, was already staged), grounds 45 new (name + capacity as the club page prints; no opening year or coordinates read, `ownedByClub` false as a default).
- `seasons/1990/squads.json`: 44 club rows, 91 men; `seasons/1994/squads.json`: 43 club rows, 83 men (includes men whose staged club exists but R-220/R-230 had not rowed them).
- No new people or matches.

## Unsure
- Parma 1990-94 and Bari/Cesena/Neuchatel Xamax: the page read is the present club; the 1990s club is staged under it by name (refoundations 2015, 2018, 2012 are in the notes).
- Universitatea Craiova: honours of 1948-91 disputed between two successor clubs (note). Al-Ahli (UAE) 1990 is staged as the Dubai club; the 1994 "Al-Ahli" (printed without a country) is not. Swarovski Tirol staged without a founding year (page prints none).
- Pages print differing capacities or founding dates in places (Sion, Monaco, Herediano, Rapid, Aarau, Neuchatel Xamax): the infobox value is staged and the other is in the notes.
- "United States Soccer Federation" (11 men, 1994) is not a club and has no record.

## Gaps: clubs still without a record (about 80 printed names)
Albany Capitals, Al Khaleej Club (UAE; two UAE clubs of that name on the pages read), Figueres, Washington Stars, Sporting Toulon Var, Cartagines, Olympic Mvoly, Blooming, FC Liege (RFC Liege vs the staged `fc-liegeois` not settled), Petrolul Ploiesti, TJ Vitkovice, Dunajska Streda, Inter Bratislava, Banik Ostrava, Gyori, Volendam, SV Meppen, Veracruz, Creteil, Stade Lavallois, CS Chenois, La Roche Vendee, Charleroi, Dynamo Minsk, Ramonense, Limonense, Municipal Puntarenas, Ostersund/Osters IF, Cannes (staged `as-cannes` not verified as the same club), Al Shaab, Al Shabab (UAE), Buducnost Titograd, Yukong Elephants, Konkuk and Korea University, Beira-Mar, Ghazl El-Mehalla, El-Olympi Alexandria (staged `olympic-club-alexandria` likely the same, not verified), Brasov, Prevoyance Yaounde, Logrones, Sangmu, Kyung Hee University, Deportes Temuco, Guabira, Yokohama Marinos, Merida, Pirin Blagoevgrad, Mulhouse, Apollon Athens, Go Ahead Eagles, Kortrijk, Eintracht Trier, Start, Tromso, Chateauroux, Duisburg, CO Casablanca, OC Khouribga, Farense, MC Oujda, Al-Ta'ee, Al-Ettifaq, Al-Ittihad, Al-Ahli (Saudi), US college and indoor teams (Virginia Cavaliers, Milwaukee Wave, Real Santa Barbara, Baltimore Blast, Portland Timbers, UCLA Bruins, Wake Forest Demon Deacons, Los Angeles Heat), one "club not visible in the read".

## Next
1. The remaining ~80 clubs (Portuguese pt for Beira-Mar, Farense; Scandinavian and Costa Rican clubs; Saudi and Moroccan clubs).
2. Re-read the squads pages for the men R-220/R-230 left without a printed club.

## Fold (R-233, 2026-12-02)
- `incoming/R-233/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 45 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1990/squads.json`: 44 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1994/squads.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
