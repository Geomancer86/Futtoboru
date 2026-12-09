# R-300: Europe's other leagues 2014-15 to 2017-18 + national cup finals (lane, 2026-12-03)

Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data (a few pages made the summariser say it ignored "embedded instructions": those were re-fetched with a plainer prompt). English Wikipedia pages read through the fetch tool's small summariser, so every figure is `unverified`. No people, clubs or squads added. Model: R-290.

## Counts (incoming/R-300/era/events.json): 101 events, all `press`, news-only, effects empty
- 56 league table events (14 countries x 4 seasons; calendar years 2014-2017 for Sweden and Norway): Switzerland, Austria, Denmark, Sweden, Norway, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus. Each note carries the table as printed and the code check (P = W+D+L, pts = 3W+D, points in order, wins = losses, GF = GA). Split formats (Denmark 2016-18, Poland, Serbia 2015-18, Romania, Slovakia 2017-18, Bulgaria, Cyprus): regular season/first phase checked in full; the championship and relegation group tables are cumulative, so only P, W+D+L and order are checked and, where the printed group points are not 3W+D (carry-over at the split), the points rule is not applied and no deduction is inferred.
- 45 cup final events: Italy, Spain, Germany, France, Switzerland, Austria, Denmark, Poland 2014-15 to 2017-18 (all four; XIs where printed except France 2016 and Austria 2015-16, Poland 2017-18 where the summary could not tell which XI belonged to which club); Norway 2014, 2015, 2017; and 2014-15 only for the Netherlands, Portugal, Belgium, Czech Republic, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus.

## Defects left as printed (code check)
- Points vs 3W+D with a footnote that prints the deduction: Norway 2015 Lillestrom (1), Poland 2015-16 (four clubs, 1 each), 2016-17 Ruch Chorzow (4), 2017-18 Lechia Gdansk (1), Croatia 2014-15 Hajduk (3), Serbia 2015-16 Spartak Subotica (2), 2017-18 Red Star and Partizan (2 each), Romania 2015-16 CFR Cluj (10) and Petrolul (6), 2016-17 CFR Cluj, Pandurii, Poli Timisoara, Targu Mures, Hungary 2014-15 Dunaujvaros (1), Cyprus 2015-16 AEL (2) and 2016-17 AEZ and Ermis (6 each). Deductions are written only where a footnote prints them.
- Order defect printed: Slovakia 2017-18 regular stage (ViOn Zlate Moravce 25 points listed below Podbrezova 20).
- Page conflicts left unresolved: Hungary 2014-15 (infobox 25 July 2014-31 May 2015 vs body 26 July-1 June 2015) and 2015-16 (infobox 18 July 2015-30 April 2016 vs body 17 July-8 May 2016); Denmark 2014-15 top scorer (17 in the table vs 15 each in the infobox); Austria Cup 2015-16 final date (19 May in the match section vs 20 May in the introduction); Czech Cup 2014-15 (27 May vs 26 May); Slovakia 2016-17 top scorer (infobox 20 for Soumah vs 3 in the scorer table).
- Bulgaria 2015-16: Litex Lovech expelled, printed as a row of zeros with the played counts in brackets.
- Month-certainty placeholders (last-match date not printed): Denmark 2014-15 and 2015-16 (31 May), Poland 2014-15 and 2015-16, Czech 2014-15 and 2015-16, Serbia 2014-15 (31 May), Sweden 2016 (30 November, the page says it ended in November).
- Serbia 2016-17: the first read of the page was refused by the summariser; a second read gave the three tables (top scorers Uros Djurdjevic and Leonardo with 24 as printed); Serbia and Croatia 2016-17 notes say so.

## Not done (source or time)
- Cup finals not staged: Sweden (Svenska Cupen: English season pages 404 in R-250/R-256/R-266/R-290, not retried); Norway 2016 (the page read to character 100,000 of 274,581 and from offset 195,000 shows no final: date 20 November 2016, Rosenborg v Kongsvinger, score not printed, nothing staged); Slovakia, Greece, Turkey, Russia and Ukraine 2014-15 (the part of the page read does not print the final: dates 1 May, 23 May, 3 June, 21 May (Astrakhan), 30 May 2015 only; Dynamo Kyiv v Shakhtar, Lokomotiv Moscow v Kuban, Olympiacos v Xanthi, Galatasaray v Bursaspor, Trencin v Senica are winners/runners-up as the infoboxes print them, scores not printed).
- 2015-16 to 2017-18 cup finals for the Netherlands, Portugal, Belgium, Greece, Turkey, Russia, Ukraine, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus. Season pages of the large cups exceed 100,000 characters; the final section needs `offset` (total length minus about 80,000) or a dedicated "2016 ... Final" page.
- The league pages were read only to character 100,000 (each note says so); footnotes beyond that may be missed.
- Spanish and Dutch cup pages for a few seasons list the XIs without labels; XIs staged only where the summary tied them to a club.

## Club names in the tables and finals with no staged id (heuristic; run a real alias check before writing records)
Not checked against clubs.json in this lane (no club records were added). Names new in 2014-18 relative to R-290's list: Switzerland Lugano, Lausanne-Sport, Vaduz (Liechtenstein), Aarau; Austria LASK, SCR Altach, Mattersburg, Sturm Graz; Denmark Midtjylland, Hobro, Lyngby, Helsingor, Viborg, AGF, Silkeborg, Randers, Aalborg; Sweden Oestersunds FK, Hammarby, Falkenbergs FF, GIF Sundsvall, Joenkoepings Soedra, AFC Eskilstuna, IK Sirius, Trelleborgs FF; Norway Kristiansund, Mjondalen, Sandefjord, Tromso, Lillestrom, Stabaek, Jerv, Ranheim; Poland Arka Gdynia, Wisla Plock, Termalica Nieciecza, Sandecja, Gornik Leczna, Jagiellonia, Cracovia; Czech Fastav Zlin, Karvina, Sigma Olomouc, Hradec Kralove; Slovakia AS Trencin, Zilina, Podbrezova, Skalica, Zemplin Michalovce, Nitra, Tatran Presov; Croatia Inter Zapresic, Rudes, Cibalia, Istra 1961, Gorica; Serbia Cukaricki, Radnik Surdulica, Zemun, Macva Sabac, Backa, Napredak Krusevac, Mladost Lucani; Romania FCSB, Viitorul Constanta, Voluntari, Juventus Bucuresti, Sepsi OSK, CSM Politehnica Iasi; Hungary Honved, Vasas, Haladas, Mezokovesd, Balmazujvaros, Gyirmot, Dunaujvaros; Bulgaria Vereya, Septemvri Sofia, Vitosha Bistritsa, Litex Lovech, Marek Dupnitsa, Haskovo; Cyprus Karmiotissa, AEZ Zakakiou, Alki Oroklini, Pafos FC, Othellos Athienou, Anagennisi Deryneia; cups Angers, Les Herbiers, Auxerre, Alaves, Wolfsburg, Eintracht Frankfurt.

## Next
1. 2015-16 to 2017-18 cup finals for the 15 countries above (dedicated final pages or offset reads), Sweden Svenska Cupen from a readable source, Norway 2016 final.
2. 2014-15 finals missing for Slovakia, Greece, Turkey, Russia, Ukraine.
3. Club records for champions and cup winners, a country at a time, after a real alias check.

## Sources (fetch tool)
en.wikipedia.org league season pages and cup season pages / final pages (URLs in each event's `sources`).

## Fold (R-300, 2026-12-03)
- `incoming/R-300/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 101 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
