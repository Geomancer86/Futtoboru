# R-196: Rest of the world 1970-74

Validated: `python tools/data/staging.py validate --incoming R-196` -> 0 errors.

## Counts
- events 199 (all `press`, news-only): 1972 Munich Olympic football (all 38 matches, six group tables recomputed from the staged scores, bronze and gold-medal matches, the gold-medal final with both XIs and substitutes, final ranking, one neutral line on the attack on the Israeli team); 1972 AFC Asian Cup (13 matches, two group tables, standings); AFCON 1972 (16 matches, tables, standings) and 1974 (17 matches including the 2-2 final and the 2-0 replay, tables, standings); CONCACAF Championship 1971 (15 matches, table) and 1973 (one summary event, no matches); 1974 Asian Games football (35 matches, six group tables, standings); Mexican Primera Division 1971-72, 1972-73, 1973-74 (two group tables each, playoffs and champions: Cruz Azul three times) and Copa Mexico 1970-74; NASL 1971-74 (tables and playoff/final events: Dallas 1971, New York Cosmos 1972, Philadelphia Atoms 1973, Los Angeles Aztecs 1974); US Open Cup finals 1971-74; Japan Soccer League Division 1 tables 1971-74; Turkish 1. Lig 1971-72 to 1973-74 tables; Israeli Liga Leumit 1970-71 to 1973-74 tables; African Cup of Champions Clubs finals 1971-74 and a 1970-74 winners line.
- clubs 13 (Dallas Tornado, New York Cosmos, Philadelphia Atoms, Los Angeles Aztecs, Canon Yaounde, Hafia FC, AS Vita Club, CARA Brazzaville, Yanmar Diesel SC, Hitachi SC, Maccabi Netanya, Hakoah Ramat Gan, CF Monterrey), each with en + es history.
- people 19: the 1972 Olympic gold-medal match men not yet staged (12 Poland incl. substitute Szymczak, 7 Hungary incl. substitutes Kocsis and Toth), births and clubs from the en.wikipedia squads page.

## Checks done in code
- Olympic group tables (first and second round), Asian Cup, AFCON 1972/1974, CONCACAF 1971 and Asian Games tables recomputed from the staged scores (2 points a win); every printed table agrees except CONCACAF 1971 (below).
- League tables (Mexico, JSL, Turkey, Israel): W+D+L = P, 2W+D = Pts, total GF = total GA (Mexico: both groups together). All pass.
- NASL tables: points use bonus goal points, not recomputed; goals checked: 1972 and 1974 balance (156, 488); 1971 (GF 306, GA 326) and 1973 (GF 246, GA 227) do not, quoted as printed and flagged in the event.

## Sources read (fetch tool)
en.wikipedia pages (listed per event): the 1972 Olympic football page and its men's team squads page, 1972 Summer Olympics, 1972 AFC Asian Cup, 1972 and 1974 African Cup of Nations, 1971 and 1973 CONCACAF Championship, Football at the 1974 Asian Games, the three Mexican seasons, Copa Mexico, four NASL seasons, List of U.S. Open Cup finals and 1971 National Challenge Cup, JSL pages 1971-74, Turkish and Israeli season pages, African Cup of Champions Clubs 1971-74, club pages. No bot checks hit. No site other than en.wikipedia was used.
Dead or thin: es/en "Atletico Espanol (Mexico)" page (404, no club record); U.S. Open Cup main page (no finals); African Cup of Champions Clubs main page (no details); 1971 National Challenge Cup (no final details); Wikidata SPARQL was not used (the squads page prints the births and clubs).

## Conflicts and unsure
- CONCACAF 1971: the match lines give Trinidad and Tobago 7 goals for and Haiti 2 against; the printed table says 6 and 1. The recomputed table follows the match lines. Own goal by Ramon Moraldo (51') counted in Haiti's six. No per-match venue.
- Asian Cup 1972: the page's group tables list two games a team because three "preliminary" matches (South Korea-Iraq 0-0, Iran-Khmer Republic 2-0, Thailand-Kuwait 0-2) fall outside the group sections; staged as printed.
- Asian Games 1974: Malaysia 11-0 Philippines lists only named goal counts as printed; two second-stage matches were awarded 2-0 to Israel (North Korea and Kuwait did not play); several minutes missing; attendance and referees only for the final (and one referee).
- Olympic bronze match: score 2-2 from the page text (Blokhin 10', Khurtsilava 30'; Kreische 33' pen., Vogel 78'); the fetch tool returned part of this section only.
- Mexico 1971-72 liguilla: the page says America beat Monterrey 5-4 on aggregate while the listed scores total 5-3; relegation bracket text conflicts with the semi-final text (also in 1972-73). 1973-74 top scorer 24 (table) or 26 (infobox); a semi-final printed as 1973 is evidently 1974.
- Canon Yaounde 1971 final: first leg printed Asante Kotoko 0-3 Canon with scorers who are Kotoko players; the third match was abandoned.
- Hungary squad births on the squads page differ from staged men: Istvan Geczi printed 13 July 1944 (staged 1944-06-13), Ede Dunai printed 14 June 1949 (staged 1949-07-14). Not changed here; the PM may fold a correction. Peter Juhasz is a new man (not istvan-juhasz-1945).
- Maccabi Netanya page title for the 1970-71 champions list says "1971"; staged by season.
- Country slugs: Soviet Union russia, both Germanys germany, Khmer Republic cambodia, Burma myanmar, Zaire democratic-republic-of-the-congo, Congo republic-of-the-congo, Netherlands Antilles netherlands. Hong Kong has no slug (referee only). Match notes are ASCII-folded; people and club histories keep accents.

## Gaps
- No starting XIs printed for any AFCON, Asian Cup, Asian Games or CONCACAF match; Olympic XIs only for the final (other teams' squads not staged).
- NASL: no rosters; the 1974 final scorers are unlabelled on the page and not attributed; Miami Toros/Gatos, Rochester, Atlanta, St. Louis, Toronto, Montreal clubs not given records or histories.
- US Open Cup: finals only, no scorers; US Open Cup winners (New York Hota, Maccabee Los Angeles) have no club records.
- Mexico: Segunda and Campeon de Campeones not read; Atletico Espanol, Veracruz, Laguna and others no histories; Copa Mexico finals have no dates or venues.
- Japan: no Division 2 tables; Israel State Cup, Turkish Cup, Egyptian league and cups, Iranian and Thai leagues not read.

## Next
1. Squads for the other 1972 Olympic teams (West Germany, East Germany, Soviet Union, Denmark) from the squads page already identified; AFCON 1972/1974 squads pages.
2. Egyptian league and Ghanaian clubs 1970-74, Iran Takht Jamshid Cup and Persepolis/Taj, Israel State Cup.
3. NASL rosters and Wikidata births for Cosmos, Atoms, Aztecs, Tornado players; Mexican Segunda 1970-74.

## Fold (R-196, 2026-12-02)
- `incoming/R-196/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 199 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
