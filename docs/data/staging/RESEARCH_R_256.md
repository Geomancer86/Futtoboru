# R-256: Europe's other leagues 2002-03 to 2005-06 + national cup finals (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-256`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met; text on fetched pages was treated as data. English Wikipedia season pages read through the fetch tool's small summariser, so every figure is `unverified`. No people, clubs or squads were added.

## Counts (incoming/R-256)
- `era/events.json` 149, all `press`, news-only, effects empty.
- 61 table events, one per final table, each note carrying the table as printed and the code check (W+D+L = P, pts = 3W+D, points in order, wins = losses, GF = GA). Countries and seasons (2002-03 to 2005-06; calendar years 2002-2005 for Russia, Sweden, Norway): Turkey, Russia, Ukraine, Switzerland (2002-03 as qualification round + championship round, 2003-06 single table), Austria, Denmark, Sweden, Norway, Poland, Czech Republic, Croatia and Hungary (championship + relegation group of 6 in one event, checked as one 12-club table), Romania, Serbia and Montenegro (`serbia`), Bulgaria. Flags are as printed; a deduction is only written where the page text prints it (Russia 2005 Terek 6, Swiss 2002-03 Luzern 2, Swiss 2004-05 Servette 3, Denmark 2003-04 AB Copenhagen 9, Czech 2004-05 Liberec 6 / Slovácko 12 / Opava 6, Serbia 2005-06 Budućnost Podgorica 3, Hungary 2004-05 MTK 1 / Fehérvár 3 / Békéscsaba 15, Bulgaria Lokomotiv Plovdiv 3 in 2002-03 and Lokomotiv Sofia 3 in 2004-05).
- 88 national cup final events (22 countries x 4 seasons: Italy, Spain, Germany, France, Netherlands, Portugal, Belgium, Greece, Turkey, Russia, Ukraine, Switzerland, Austria, Denmark, Norway, Poland, Czech Republic, Croatia, Romania, Serbia, Hungary, Bulgaria). Two-leg finals (Italy, Poland, Croatia) are one event dated on the deciding leg, the note lists both legs. Date, venue, attendance, referee, scorers and shoot-outs as printed; the pages print no managers or line-ups for these finals, so no XIs were staged (Swiss 2005 shows part of one XI only).
- The 2001-02 finals and the big-four, Eredivisie, Portugal, Belgium, Greece league tables of 2002-06 were already staged (R-250, R-254) and were skipped.

## Defects left as printed (code check)
- GF vs GA: Turkey 2002-03 853/854, Denmark 2005-06 554/553, Serbia 2003-04 581/593, Bulgaria 2005-06 556/559 (wins 167 vs losses 169; includes the annulled FC Pirin Blagoevgrad row of 2 matches). Russia 2005 wins 171 vs losses 161: the Dynamo Moscow row is printed with P 20 (W-D-L 12-2-6; every other club has 30 matches), probably a summariser or page slip.
- Points vs 3W+D with no deduction printed: Ukraine 2003-04 Zirka Kirovohrad 14 vs 17; Romania 2005-06 Sportul Studenţesc 55 vs 56. Poland 2005-06 Lech Poznań is printed 16th with 42 points (11-9-10) and an (R) flag, below Polonia Warsaw 25 (the page marks Lech "Dissolved").
- Rows whose points differ from 3W+D by a deduction the page prints are listed in each note's code-check line as defects "left as printed"; they are not corrections.
- Page conflicts left unresolved: Ukraine 2002-03 Oleksandriya (D) in the table vs relegated in the infobox; Ukraine 2003-04 relegated clubs in the table vs infobox; Ukraine 2004-05 cup final date 29 May 2004 vs 2005; Spain 2004-05 cup final 11 June vs 1 June 2005; Italy 2005-06 aggregate 4-2 vs 4-1; Austria 2002-03 cup final 3-0 vs 3-2; Hungary 2005-06 last day 3 vs 2 June; Swiss 2005-06 dates; Poland 2002-03 and 2003-04 relegations; Bulgaria 2005-06 "Pirin" relegated clubs.

## Not done (source or time)
- Sweden's Svenska Cupen finals 2002-03 to 2005-06: the English season pages 404 (as in R-250), so no sourced final was staged. Allsvenskan tables are staged.
- No line-ups or managers were printed on any of the cup pages read; XIs for these finals would need other sources (match reports), none read. Several long pages (DFB-Pokal, Taça de Portugal, Greek cup) were read by offset; the unread tails are named in each event note.
- Calendar-year and some split-season tables carry a year-certainty placeholder date (30 June / 31 December) where the page printed no last-match date.
- Not checked against staged ids beyond the heuristic below.

## Club names with no exact name match in staged or core `clubs.json` (heuristic match on a normalised name; some may exist under another spelling or alias, so run a real alias check before writing records)
- Austria: Admira Wacker Mödling, Austria Wien, Bregenz, Grazer AK, Kärnten, Mattersburg, Pasching, Rapid Wien, Red Bull Salzburg, Wacker Tirol (Austria Wien and Rapid Wien exist as `fk-austria-wien` and `sk-rapid-wien`, Grazer AK as a R-250 club).
- Bulgaria: Belasitsa Petrich, Beroe, Cherno More, Chernomorets Burgas, Makedonska slava, Marek, Naftex Burgas, Nesebar, Pirin 1922 Blagoevgrad, Rilski Sportist, Rodopa Smolyan, Vidima-Rakovski, Vihren.
- Croatia: Inter Zaprešić, Kamen Ingrad, Marsonia, Međimurje, Pomorac, Pula 1856 / Pula Staro Češko, Slaven Belupo, Varteks, Zadar.
- Czech Republic: Blšany, Bohemians Prague, Brno, Marila Příbram, Mladá Boleslav, Most, Opava, Slovácko, Synot, Tescoma Zlín, Vysočina Jihlava, České Budějovice.
- Denmark: AB Copenhagen, AC Horsens, Aalborg BK, Aarhus GF, BK Frem, Esbjerg fB, FC Midtjylland, FC Nordsjælland, Farum BK, Herfølge BK, Køge BK, Randers FC, SønderjyskE, Viborg FF.
- Hungary: Békéscsaba, Diósgyőr, Dunaferr, Fehérvár, Ferencváros, Győr, Kaposvár, Kispest Honvéd, Lombard Pápa, MTK Budapest, Nyíregyháza, Pécs, Rákospalota, Siófok, Sopron.
- Norway: Aalesund, Ham-Kam, Odd Grenland.
- Poland: Arka Gdynia, Dospel Katowice, Dyskobolia Grodzisk, Górnik Polkowice, Górnik Łęczna, KSZO Ostrowiec Świętokrzyski, Korona Kielce, Legia Warsaw, Polonia Warsaw, Szczakowianka Jaworzno, Widzew Łódź, Wisła Kraków, Wisła Płock, Świt Nowy Dwór Mazowiecki.
- Romania: Apulum Alba Iulia, Astra Ploiești, Bacău, CFR Cluj, FC Oradea, Jiul Petroșani, Oțelul Galați, Pandurii Târgu Jiu, Politehnica Timișoara, Politehnica Iași, Sportul Studențesc București, UTA Arad, Vaslui.
- Russia: Alania Vladikavkaz, Amkar Perm, CSKA Moscow, FC Moscow, Kuban Krasnodar, Rostselmash, Rubin Kazan, Saturn, Shinnik Yaroslavl, Sokol Saratov, Terek Grozny, Tom Tomsk, Torpedo-Metallurg Moscow, Torpedo-ZIL Moscow, Uralan Elista, Zenit St. Petersburg.
- Serbia: Borac Čačak, Budućnost Banatski Dvor, Budućnost Podgorica, Hajduk Beograd, Javor Ivanjica, Jedinstvo Bijelo Polje, Kom, Mogren, OFK Beograd, Radnički Beograd, Radnički Niš, Radnički Obrenovac, Rudar Pljevlja, Sartid, Sutjeska, Voždovac, Zeta, Železnik.
- Sweden: Assyriska FF, Djurgårdens IF, Enköpings SK, GIF Sundsvall, Gefle IF, Halmstads BK, Helsingborgs IF, Kalmar FF, Trelleborgs FF.
- Switzerland: Grasshopper, SR Delémont, Schaffhausen, Thun, Wil.
- Turkey: Adanaspor, Akçaabat Sebatspor, Altay, Ankaraspor, Denizlispor, Diyarbakırspor, Elazığspor, Gaziantepspor, Göztepe, Kayseri Erciyesspor, Konyaspor, MKE Ankaragücü, Malatyaspor, Manisaspor, Sakaryaspor, Sivasspor, Çaykur Rizespor.
- Ukraine: Borysfen Boryspil, Dnipro Dnipropetrovsk, FC Kharkiv, Illichivets Mariupol, Metalist Kharkiv, Metalurh Zaporizhzhia, Obolon Kyiv, PFC Oleksandriya, Stal Alchevsk, Volyn Lutsk, Vorskla Poltava, Zakarpattia Uzhhorod, Zirka Kirovohrad.
- Cup-final-only names (not matched at all): Recreativo, União de Leiria, Vitória de Setúbal, La Louvière, Sint-Truiden, Beerschot, Zulte Waregem, Mouscron, Alemannia Aachen, Châteauroux, Sedan, Uljanik Pula, Khimki, Spartak Moscow v. Rostov (check Rostov), Kärnten, Wil, Randers, Esbjerg, Bodø/Glimt, Molde, Brann, Lyn, Odd, Dyskobolia, Zagłębie Lubin, Wisła Płock, Teplice, Jablonec, Železnik, Sartid, Debrecen, Sopron, Videoton, Vasas, Cherno More.

## Next
1. Club records (clubs, grounds, en + es histories) for the champions and cup winners and finalists above, a country at a time, after a real alias check against clubs.json.
2. Sweden Svenska Cupen finals 2003-2006 from a readable source; Swiss 2002-03 relegation/promotion group tables; line-ups of finals from match-report pages.
3. 2006-07 to 2009-10 for the same leagues and cups.

## Sources (fetch tool)
en.wikipedia season pages of each league and cup and season named above (URLs in each event's `sources`).

## Fold (R-256, 2026-12-02)
- `incoming/R-256/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 149 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
