# R-266: Europe's other leagues 2006-07 to 2009-10 + national cup finals (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-266`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met; text on fetched pages was treated as data. English Wikipedia pages read through the fetch tool's small summariser, so every figure is `unverified`. No people, clubs or squads were added. Model: R-256.

## Counts (incoming/R-266)
- `era/events.json` 151, all `press`, news-only, effects empty.
- 60 league table events (15 countries x 4 seasons; calendar years 2006-2009 for Sweden and Norway): Belgium, Ukraine, Switzerland, Austria, Denmark, Sweden, Norway, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria. One event per final table, the note carries the table as printed and the code check (P = W+D+L, pts = 3W+D, points in order, wins = losses, GF = GA). Split formats (Belgium 2009-10: four parts; Slovakia 2006-07: two groups) list each printed table with its own check; Serbia 2006-07 prints a championship round and a relegation round that are merged in one 12-club table (so its "points out of order" is a merge artefact). Flags as printed; no deduction inferred: a deduction is written only where the page footnote prints it (Austria 2006-07 Sturm Graz 13 and Grazer AK 28; Sweden 2006 Hammarby 3; Ukraine 2008-09 Chornomorets 6 and FC Kharkiv 3; Croatia 2006-07 Kamen Ingrad 2 and 2008-09 Croatia Sesvete 1; Czech 2009-10 Bohemians (Střížkov) 20, later reduced to 15; Hungary 2006-07 Újpest 3; Bulgaria 2006-07 Chernomorets Burgas Sofia 3 and 2009-10 Botev Plovdiv 6; Poland 2009-10 Jagiellonia 10).
- 91 national cup final events (23 countries; 4 seasons each except Austria 3, Sweden 0): Belgium, Ukraine, Switzerland, Austria, Denmark, Norway, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Italy, Spain, Germany, France, Netherlands, Portugal, Greece, Turkey, Russia. Two-leg finals (Belgium none; Italy 2006-07, Croatia x4, Hungary 2007-08 and 2008-09, Netherlands 2009-10) are one event dated on the deciding leg with both legs in the note. Date, venue, attendance, referee, scorers and shoot-outs as printed. XIs staged where the page printed them: Swiss Cup 2007-08, Austrian Cup 2006-07, Polish Cup 2007-08 (and part of 2008-09), Czech Cup 2009-10, Danish Cup 2008-09, Serbian Cup 2006-07/07-08/08-09, Copa del Rey 2006-07 to 2009-10, Russian Cup 2008-09. Where a page's line-up blocks were mislabelled the note says how the summariser assigned them.
- Norway's Norwegian Cup is dated in the calendar year (2006-2009).

## Defects left as printed (code check)
- GF vs GA: Denmark 2006-07 555/556 (a result altered by the DBU is footnoted), Bulgaria 2006-07 696/732 (Slavia Sofia printed GA 75).
- Points vs 3W+D with no footnote deduction: none besides the Belgium 2009-10 championship play-off table (points carry over halved regular-season points) and the footnoted deductions listed above.
- Points out of order: Poland 2008-09 (ŁKS Łódź printed 16th on 35 points, above its position by points; the footnote says ŁKS was refused a licence), Serbia 2006-07 (merge artefact).
- Page conflicts left unresolved: Belgium 2006-07 Lierse relegation status; Sweden 2008 relegation (play-off text vs table); Serbia 2006-07 Red Star title count (25th vs 26th); Serbia 2007-08 relegated clubs; Croatia 2008-09 Dinamo title count and Austrian Cup 2008-09 date (16 vs 24 May 2009); Serbian Cup 2008-09 match-box year; Hungarian Cup 2009-10 date (8 vs 26 May 2010); Austria 2007-08 league start (8 vs 10 July 2007).

## Not done (source or time)
- Sweden Svenska Cupen finals 2006-07 to 2009-10: the English season pages 404 (as in R-250/R-256) and the main page lists winners only; nothing staged.
- Austrian Cup 2007-08 final: the English season page names tried ("2007-08 Austrian Cup", "2007-08 OEFB-Cup", "2007-08 Austrian Football Cup") all 404; the main page gave no usable row.
- Cup finals already staged were skipped by id grep (only the 2005-06 and earlier finals were staged for these countries); nothing in 2006-07 to 2009-10 overlaps.
- Many cup pages were read only up to 100,000 characters or by offset; each such event says so. Line-ups are mostly not printed on these pages.
- Calendar-year and some league tables carry a year/month-certainty placeholder date (30 June, 31 May, 31 December) where the page printed no last-match date.

## Club names in the league tables with no exact name match in staged or core `clubs.json` (heuristic on a normalised name; some may exist under another spelling or alias, so run a real alias check before writing records)
- austria: Austria Kärnten, Austria Wien, Kapfenberger SV, LASK Linz, Mattersburg, Pasching, Rapid Wien, Red Bull Salzburg, Rheindorf Altach, Wacker Innsbruck, Wacker Tirol, Wiener Neustadt
- belgium: Beveren, Brussels, Dender, Germinal Beerschot, Lokeren, Molenbeek Brussels Strombeek, Mons, Roeselare, Tubize, Zulte Waregem
- bulgaria: Belasitsa Petrich, Beroe, Cherno More, Chernomorets Burgas, Chernomorets Burgas Sofia, Lokomotiv Mezdra, Marek, Montana, Rilski Sportist, Rodopa Smolyan, Sliven, Sportist Svoge, Vidima-Rakovski, Vihren
- croatia: Croatia Sesvete, Inter Zaprešić, Istra 1961, Kamen Ingrad, Karlovac, Lokomotiva, Međimurje, Pula, Slaven Belupo, Varteks, Zadar
- czech-republic: Bohemians 1905, Bohemians Prague (Střížkov), Brno, Kladno, Marila Příbram, Mladá Boleslav, Most, Příbram, Slovácko, Tescoma Zlín
- denmark: Aalborg, Aarhus, Brøndby IF, Esbjerg, Esbjerg fB, HB Køge, Horsens, Midtjylland, Nordsjælland, OB, Odense, Randers, Randers FC, SønderjyskE
- hungary: Diósgyőr, Dunakanyar-Vác, Fehérvár, Ferencváros, Győr, Kaposvár, Kecskemét, Nyíregyháza, Paks, Pápa, Pécs, Rákospalota, Siófok, Sopron
- norway: Aalesund, Ham-Kam, HamKam, Odd Grenland, Sandefjord
- poland: Arka Gdynia, Dyskobolia, Górnik Łęczna, Jagiellonia Białystok, Korona Kielce, Lechia Gdańsk, Legia Warsaw, Piast Gliwice, Polonia Bytom, Polonia Warsaw, Widzew Łódź, Wisła Kraków, Wisła Płock, Zagłębie Sosnowiec, ŁKS Łódź, Śląsk Wrocław
- romania: Astra Ploiești, CFR Cluj, Dacia Mioveni, FC Timișoara, FC U Craiova, Gaz Metan Mediaș, Gloria Buzău, Internațional Curtea de Argeș, Jiul Petroşani, Otopeni, Oțelul Galați, Pandurii Târgu Jiu, Politehnica Iași, Politehnica Timișoara, Timișoara, Unirea Alba Iulia, Unirea Urziceni, Vaslui
- serbia: BSK Borča, Banat, Banat Zrenjanin, Bežanija, Borac Čačak, Jagodina, Javor Ivanjica, Metalac G.M., Mladi radnik, Mladost Apatin, Mladost Lučani, Napredak, OFK Beograd, Spartak Zlatibor Voda, Voždovac
- slovakia: Artmedia Bratislava, Artmedia Petržalka, Dubnica, Dukla Banská Bystrica, Eldus Močenok, FC Senec, Košice, Petržalka, Rimavská Sobota, Ružomberok, Senec, Senica, Slovan Duslo Šaľa, Tatran Prešov, Trenčín, ViOn Zlaté Moravce, ZTS Dubnica, Žilina
- sweden: GIF Sundsvall, Gefle IF, IF Brommapojkarna, Kalmar FF, Ljungskile SK
- switzerland: Bellinzona, Grasshopper, Schaffhausen, Thun, Vaduz, Zürich
- ukraine: Dnipro Dnipropetrovsk, FC Kharkiv, FC Lviv, Illichivets Mariupol, Metalist Kharkiv, Metalurh Zaporizhya, Metalurh Zaporizhzhya, Naftovyk-Ukrnafta Okhtyrka, Obolon Kyiv, Stal Alchevsk, Zakarpattia Uzhhorod, Zorya Luhansk
- Cup-final-only names are not listed (the finalists above largely overlap the table clubs; new ones include Haugesund, Sibir Novosibirsk, Sevojno, FK Zemun, Karlovac, Senec, Trenčín, Chernomorets Pomorie, Guingamp, Paços de Ferreira, Chaves, Kayseri Erciyesspor, Gençlerbirliği, AEL, Lausanne-Sport, Bellinzona, Getafe, Wiener Neustadt).

## Next
1. Club records for champions and cup winners/finalists of these countries, a country at a time, after a real alias check.
2. Sweden Svenska Cupen 2006-2010 and Austria Cup 2007-08 from a readable source; line-ups of finals from match-report pages.
3. 2010-11 to 2013-14 for the same leagues and cups.

## Sources (fetch tool)
en.wikipedia.org season pages of each league and cup (URLs in each event's `sources`).

## Fold (R-266, 2026-12-02)
- `incoming/R-266/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 151 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
