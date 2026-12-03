# R-334: Europe 2025-26, part 2 (national cup finals, Israel, calendar-year and small leagues) (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Events only (`incoming/R-334/era/events.json`, 52 `press` news events, effects empty); no people, clubs or squads. League tables were typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions = points, points in order, GF sum = GA sum and wins = losses on full-league tables (split-league round tables: the first three checks only; halved-point rounds of Moldova and Albania checked by hand as halved start plus points won). All checked tables came out equal except North Macedonia (printed GF sum 611, GA sum 612, left as printed).

## Staged
- National cup finals 2025-26, one event each: Turkey, Austria, Switzerland, Greece, Czech Republic, Poland, Denmark, Serbia, Croatia, Cyprus, Romania, Bulgaria, Hungary, Slovakia, Slovenia, Ukraine, Russia, Azerbaijan, Israel, Bosnia (two legs), North Macedonia, Moldova, Albania, Montenegro, Kosovo, Malta, Luxembourg, San Marino, Liechtenstein, Gibraltar. XIs printed and staged for Turkey, Greece, Ukraine, Russia, Kosovo.
- League events with champion and checked tables: Israel 2025-26 (regular season, championship round, relegation round), Finland 2025, Iceland 2025, Georgia 2025, Armenia 2025-26, Belarus 2025, Kazakhstan 2025, Lithuania 2025, Latvia 2025, Estonia 2025, Faroe Islands 2025, Bosnia, North Macedonia, Moldova (both phases), Albania (with the Final four), Montenegro, Malta, Luxembourg, San Marino (with the Conference League play-off), Gibraltar; Bulgarian groups (championship rows 1-4 and relegation group, with the relegation play-off) and the Czech relegation group with its play-offs.
- Faroe Islands and Gibraltar have no game country slug, so those events carry an empty scope.

## Defects left as printed
- Lineup headings are not labelled with the clubs on the Turkey, Greece, Russia and Kosovo pages: tied by scorers and managers (noted in each event). Moldova: one list only with an inconsistent heading, not staged as an XI.
- Goal lists with no club label (Czech, Poland, Cyprus, Serbia, Israel, Malta, Luxembourg, Gibraltar, San Marino first goal) are given as printed with no attribution.
- Malta cup: the match listing says 23 May, the body text 24 May. Serbia: shoot-out hit or miss marks not read. Czech and Bulgarian group events: the Czech group date is not printed (placed on the staged champions date, flagged in the event); Bulgarian events use the printed play-off date.
- Bulgaria championship group: only rows 1-4 read (window cut). Czech middle group: no final table on the page (two-round bracket only), not staged. Finland: regular-season table not read; top group shows 32 matches, bottom group 27, as printed.
- Israel: title count and any play-off not in the part read. San Marino: no season end day printed. Montenegro: relegation play-off not read. Malta: Opening/Closing Round tables not staged.

## NOT reached
- Cup finals: Finland, Iceland, Belarus, Kazakhstan, Georgia, Armenia, Lithuania, Latvia, Estonia, Faroe Islands (the calendar-year countries' cups), Andorra (Copa Constitució page name returned 404 twice), Cyprus/Czech/other XIs (not printed on the season pages), Russia (read from the dedicated final page), Bulgaria XIs; other small UEFA countries not tried.
- Leagues: Kosovo top division, Andorra (404), Finland regular season, Bulgaria championship group rows 5-8.
- Dead names (404): `2026_Austrian_Cup_final`, `2026_Swiss_Cup_final`, `2026_Czech_Cup_final`, `2026_Polish_Cup_final`, `2026_Danish_Cup_final`, `2025–26_Kupa_e_Kosovës`, `2025–26_Copa_Constitució`, `2025–26_Andorran_Cup`, `2025–26_Belarusian_Premier_League`, `2025_Icelandic_Premier_League`, `2025–26_Bulgarian_First_League`, `2025–26_Campionato_Sammarinese`-style Andorra league name.

## Club names (alias check)
No club records this batch; ids were not looked up one by one. Clubs seen in the new events that must be checked against clubs.json (name, fullName, aliases, nameHistory; early-name ids such as `steaua-bucuresti`, `videoton`) before any club record is written: Trabzonspor, Konyaspor, LASK, Altach, Lausanne-Ouchy, St. Gallen, OFI, PAOK, Jablonec, Karviná, Górnik Zabrze, Raków Częstochowa, Midtjylland, Aluminij, Brinje Grosuplje, Zira, Sabah, Chernihiv, Košice, Žilina, Dukagjini, Ferizaj, Sileks, Shkëndija, Dinamo City, Egnatia, Dečić, Mornar, Valletta, Gżira United, Floriana, Differdange 03, Victoria Rosport, Atert Bissen, La Fiorita, Tre Fiori, Vaduz, Eschen/Mauren, Mons Calpe, Lincoln Red Imps, Maccabi Tel Aviv, Hapoel Be'er Sheva, Zrinjski Mostar, Velež Mostar, Borac Banja Luka, Vardar, Petrocub Hîncești, Sutjeska, Pafos, Apollon Limassol, Universitatea Cluj, Universitatea Craiova, CSKA 1948, KuPS, Víkingur Reykjavík, Iberia 1999, Ararat-Armenia, Maxline Vitebsk, Kairat, Kauno Žalgiris, Riga, Flora, KÍ, and every other club in the new league tables.

## Next
1. R-334b: the cups of the calendar-year countries, Kosovo and Andorra leagues, Bulgaria championship group rows 5-8, Finland regular season, Czech middle group via another page, small UEFA countries not listed.
2. Club records for the unmatched champions and cup winners (alias check first).

## Fold (R-334, 2026-12-03)
- `incoming/R-334/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 52 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
