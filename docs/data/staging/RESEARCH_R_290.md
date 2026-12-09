# R-290: Europe's other leagues 2010-11 to 2013-14 + national cup finals (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-290`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met (en.wikipedia.org); text on fetched pages was treated as data. English Wikipedia pages read through the fetch tool's small summariser, so every figure is `unverified`. No people, clubs or squads were added. Model: R-266 (one press event per final table with the code check in the note; cup finals one event on the deciding date).

## Counts (incoming/R-290)
- `era/events.json` 150, all `press`, news-only, effects empty.
- 56 league table events (14 countries x 4 seasons; calendar years 2010-2013 for Sweden and Norway): Switzerland, Austria, Denmark, Sweden, Norway, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus. Each note carries the table as printed and the code check (P = W+D+L, pts = 3W+D, points in order, wins = losses, GF = GA). Split formats: Cyprus (first round/phase table + second-round group tables, the group tables are checked for P, W+D+L, pts and order only because their GF/GA include games against clubs of other groups), Poland 2013-14 (championship + relegation round, 37 matches; printed points are not 3W+D, so the points rule is not applied there and no deduction is inferred), Bulgaria 2013-14 (championship and relegation groups merged in one 14-club table, so its "points not in order" is the merge, as in R-266 Serbia 2006-07).
- 94 national cup final events: 4 seasons for Switzerland, Austria, Denmark, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus, Italy, Spain, Germany, France, Netherlands, Belgium, Greece, Turkey, Russia, Ukraine; Norway 3 (2010, 2011, 2012), Portugal 3 (2010-11, 2011-12, 2013-14). Two-legged finals (Croatia x4, Poland 2012-13) are one event dated on the second leg with both legs in the note. Date, venue, attendance, referee, scorers, shoot-outs as printed; XIs staged where printed: Czech Cup 2010-11, Serbian Cup 2010-11 and 2011-12, Russian Cup 2011-12 (blocks not labelled on the page), Swiss Cup 2011-12, 2012-13 and 2013-14, Austrian Cup 2012-13 and 2013-14, Copa del Rey 2012-13, Russian Cup 2012-13 (blocks not labelled on the page except "Anzhi" on the first).

## Defects left as printed (code check)
- GF vs GA: Poland 2010-11 578/582 and Hungary 2010-11 690/689 (both re-fetched with a columns-only prompt and gave the same numbers), Hungary 2011-12 649/647, Switzerland 2011-12 403/402 (Neuchâtel Xamax printed as a row of zeros), Croatia 2011-12 579/561 (Varaždin played 24 matches).
- Points vs 3W+D with a footnote that prints a deduction: Switzerland 2011-12 Sion (36), Czech 2011-12 Sigma Olomouc (9), Croatia 2011-12 Karlovac (1) and Varaždin (1), Hungary 2011-12 Vasas (2), Norway 2012 Odd Grenland (1), Poland 2012-13 Zagłębie Lubin (3), Romania 2012-13 Oțelul Galați (2), Slovakia 2012-13 Nitra (3) and 2013-14 DAC Dunajská Streda (6), Austria 2013-14 Admira (8, changed to 5 on appeal as printed), Cyprus 2012-13 Olympiakos Nicosia (3) and AEP Paphos (several), Cyprus 2013-14 Nea Salamis, Enosis, Alki Larnaca (-39 points printed). Deductions are written only where the page footnote prints them.
- Page conflicts left unresolved: Hungary 2010-11 season end (22 vs 27 May 2011); Bulgaria 2010-11 relegated clubs (infobox vs introduction); Switzerland 2012-13 Sion deduction (body text) vs the printed Sion row 48 pts = 3W+D; Austria 2010-11 top scorer; Croatia 2013-14 Cup calendar (7 and 21 May) vs second leg 13 May; Polish Cup 2012-13 end date (3 May vs 2 and 8 May); Romania 2013-14 top scorer (14 vs 15); Hungarian Cup 2011-12 shoot-out printed 7-8 while the result line says Debrecen won 8-7.
- Dates with no printed last-match date use a month-certainty placeholder (31 May): Serbia 2011-12 and 2013-14, Czech 2012-13, Denmark 2013-14, Poland 2013-14.

## Not done (source or time)
- Sweden Svenska Cupen finals 2010-11 to 2013-14: the English season pages 404 (as in R-250/R-256/R-266); nothing staged.
- Norwegian Cup 2013 final (Rosenborg v Molde, 24 November 2013): the fetch tool truncates the page before the match details; score not printed in the part readable, so nothing staged.
- Taça de Portugal 2012-13 final (26 May 2013): the page text is truncated before the final in every readable part; nothing staged.
- Polish league 2010-11/2011-12/2012-13 and several other pages were read only up to 100,000 characters (each such event says so).
- Cup finals' line-ups are mostly not printed on these pages.

## Club names in the tables and finals with no exact name match in staged or core `clubs.json` (heuristic on a normalised name; some may exist under another spelling or alias, so run a real alias check before writing records; a few entries come from a loose parse of the finalist names, e.g. Apollon, Omonia, Real Madrid and Atlético Madrid are staged under early names)
- austria: Admira Wacker Mödling, Austria Lustenau, Austria Wien, Grödig, Kapfenberger SV, LASK Linz, Pasching, Rapid Wien, St. Pölten, Wacker Innsbruck, Wiener Neustadt, Wolfsberger AC
- bulgaria: Akademik Sofia, Beroe, Botev Vratsa, Chernomorets Burgas, Etar, Kaliakra, Ludogorets Razgrad, Lyubimets, Montana, Neftochimic 1986, Pirin Gotse Delchev, Sliven, Svetkavitsa, Vidima-Rakovski
- croatia: Karlovac, Lokomotiva, Lučko, RNK Split, Varaždin
- cyprus: AEK Kouklia, AEK Larnaca, AEL Limassol, AEP Paphos, APOP Kinyras, Alki Larnaca, Anagennisi Deryneia, Apollon Limassol, Aris Limassol, Ayia Napa, Doxa Katokopias, Enosis Neon Paralimni, Ermis Aradippou, Ethnikos Achna, Nea Salamis Famagusta, Olympiakos Nicosia, Omonia
- czech-republic: Bohemians 1905, Jablonec, Příbram, Vysočina Jihlava, Znojmo, Ústí nad Labem
- denmark: Esbjerg, HB Køge, Horsens, OB, SønderjyskE, Vestsjælland, Nordsjælland
- france: Evian, Guingamp, Lille, Quevilly
- greece: Asteras Tripolis, Atromitos
- hungary: Eger, Ferencváros, Győr, Kaposvári Rákóczi, Kecskemét, Mezőkövesd, Paks, Puskás Akadémia, Pápa, Pécs, Siófok, Szolnok, ZTE
- italy: Palermo
- netherlands: PEC Zwolle, Twente
- norway: Follo, Hødd, Hønefoss, Odd Grenland, Sandnes Ulf, Sarpsborg 08
- poland: Lechia Gdańsk, Legia Warsaw, Piast Gliwice, Podbeskidzie Bielsko-Biała, Polonia Bytom, Polonia Warsaw, Widzew Łódź, Wisła Kraków, Zawisza Bydgoszcz, ŁKS Łódź, Śląsk Wrocław
- portugal: Rio Ave, Sporting CP, Porto
- romania: ACS Poli Timișoara, Astra Giurgiu, Astra Ploiești, Botoșani, CSMS Iași, Concordia Chiajna, Corona Brașov, FC U Craiova, Gaz Metan Mediaș, Mioveni, Oțelul Galați, Pandurii Târgu Jiu, Sportul Studențesc București, Săgeata Năvodari, Turnu Severin, Târgu Mureș, Vaslui, Victoria Brănești, Viitorul Constanța, Voința Sibiu
- russia: Alania Vladikavkaz, Krasnodar
- serbia: BSK Borča, Donji Srem, Inđija, Jagodina, Javor Ivanjica, Metalac G.M., Novi Pazar, OFK Beograd, Radnički, Radnički 1923, Sloboda Point Sevojno, Sloboda Užice, Spartak Subotica, Spartak Zlatibor Voda, Voždovac
- slovakia: Dubnica, Dukla Banská Bystrica, Košice, Myjava, Senica, Tatran Prešov, Trenčín, Žilina
- sweden: IF Brommapojkarna, Mjällby AIF, Syrianska FC, Åtvidabergs FF
- switzerland: Grasshopper, Zürich
- turkey: Eskişehirspor, İstanbul B.B.

## Next
1. Club records for champions and cup winners/finalists of these countries, a country at a time, after a real alias check.
2. Sweden Svenska Cupen 2006-2014 from a readable source; Norwegian Cup 2013 and Taça de Portugal 2012-13 finals from a source that is not truncated; line-ups of finals from match-report pages.
3. 2014-15 to 2017-18 for the same leagues and cups.

## Sources (fetch tool)
en.wikipedia.org season pages of each league and cup (URLs in each event's `sources`); the 2013 Copa del Rey final page for Copa del Rey 2012-13.

## Fold (R-290, 2026-12-02)
- `incoming/R-290/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 150 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
