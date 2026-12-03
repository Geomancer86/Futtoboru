# R-334: Europe 2025-26, part 2 (national cup finals, Israel, calendar-year leagues) (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Events only (`incoming/R-334/era/events.json`, `press` news events, effects empty); no people, clubs or squads. League tables were typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions = points, points in order, GF sum = GA sum and wins = losses on full-league tables (round tables of a split league: first three checks only). All checked tables came out equal.

## Staged
Cup finals 2025-26 (one event each): Turkey (XIs), Austria, Switzerland, Greece (XIs), Czech Republic, Poland, Denmark, Serbia, Croatia, Cyprus, Romania, Bulgaria (with shoot-out), Hungary, Slovakia, Slovenia, Ukraine (XIs), Russia (XIs), Azerbaijan, Israel, Bosnia (two legs), North Macedonia, Moldova, Albania, Montenegro, Malta, Luxembourg, San Marino, Liechtenstein.
Leagues with champion and checked tables: Israel 2025-26 (regular season, championship round, relegation round), Finland 2025 (championship and relegation rounds), Iceland 2025 (regular season and both rounds), Georgia 2025 (with relegation play-offs), Armenia 2025-26, Belarus 2025, Kazakhstan 2025, Lithuania 2025, Latvia 2025, Estonia 2025, Faroe Islands 2025 (empty scope: no game country slug).

## Defects left as printed
- XIs are staged only where the page prints them (Turkey, Greece, Ukraine, Russia). Turkey, Greece, Russia: the lineup headings are not labelled with the clubs, tied by scorers and managers. Moldova: one list only with an inconsistent heading, not staged as an XI.
- Goal lists with no club label (Czech, Poland, Cyprus, Serbia, Israel, Malta, Luxembourg, San Marino, Denmark) are given as printed with no attribution.
- Malta: the match listing says 23 May, the body text 24 May. Czech final: no half-time score. Serbia: the shoot-out list is not marked hit or miss in the read.
- Finland: regular-season table not read (the page window ended); Finland top group shows 32 matches, bottom group 27, as printed.
- Israel: play-off section and title count not in the part read.

## NOT reached
- Cup finals: Russia read from the dedicated final page; Kosovo (Kupa e Kosoves, season page name unknown - one 404, the Kosovar Cup page was read: staged below if present), Andorra (Copa Constitucio, two 404 page names), Gibraltar (2025-26 Rock Cup read: Mons Calpe 0-5 Lincoln Red Imps staged), Finland/Iceland/Belarus/Kazakhstan/Georgia/Armenia/Lithuania/Latvia/Estonia/Faroe cups, Cyprus/Czech XIs. Leagues not reached: Bosnia, North Macedonia, Moldova, Albania, Montenegro, Kosovo, Malta, Luxembourg, Andorra, San Marino, Gibraltar top divisions (champions only appear as cup finals); Bulgarian relegation group and Czech middle group (offset reads not done).

## Club names (alias check)
Not matched to a staged id, listed only (no club records this batch): Trabzonspor, Konyaspor, LASK, Altach, Lausanne-Ouchy, St. Gallen, OFI, PAOK, Jablonec, Karviná, Gornik Zabrze, Rakow Czestochowa, Midtjylland, Brinje Grosuplje, Aluminij, Zira, Sabah, Chernihiv, Kosice, Zilina, Dukagjini, Ferizaj, Sileks, Shkendija, Dinamo City, Egnatia, Dečić, Mornar, Valletta, Gzira United, Differdange 03, Victoria Rosport, La Fiorita, Tre Fiori, Vaduz, Eschen/Mauren, Mons Calpe, Maccabi Tel Aviv, Hapoel Be'er Sheva, Zrinjski Mostar, Velez Mostar, Pafos, Apollon Limassol, Universitatea Cluj and Craiova, Ferencvaros (check ids), and every club in the new league tables (Finland, Iceland, Georgia, Armenia, Belarus, Kazakhstan, Lithuania, Latvia, Estonia, Faroe, Israel). Staged ids that this lane did not re-verify one by one: reuse `dinamo-zagreb`/`steaua-bucuresti`-style early-name ids from `clubs.json` before any club record is added.

## Next
1. R-334b: finish the lists above (Bosnia ... Gibraltar leagues, small countries' cups, Bulgarian relegation group, Czech middle group, Finland regular season).
2. Club records for the unmatched champions and cup winners.
