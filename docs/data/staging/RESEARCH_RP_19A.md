# RP-19a: Italy and Spain 1965-66 (top flights with results, second tiers as club lists + tables)

Pages read, one request at a time through the fetch tool: Wikipedia "1965-66 Serie A" (table; results grid read one home row at a time for Internazionale, Atalanta, Bologna, Brescia and Cagliari, the rest dropped once RSSSF gave all 306 dated), RSSSF https://www.rsssf.org/tablesi/ital66.html (all 34 matchdays, dates per matchday, a few matches with their own printed date), Wikipedia "1965-66 Serie B" (table only, no city printed), Wikipedia "1965-66 La Liga" (table, location table, the 16 grid rows read one home row per request), Wikipedia "1965-66 Segunda Division" (two groups, locations, play-offs). RSSSF span66/spai66 URLs for Spain returned 404, so Spain has Wikipedia only. Wikidata not used.

| League | Rows | Clubs reproducing their table | New clubs | Exceptions |
|---|---|---|---|---|
| Serie A (`results_1965-66_italy.csv`, `league_table_1965-66_italy.csv`) | 306 results, all dated (RSSSF matchday pages) | 18 of 18 (P W D L GF GA Pts) | 1 (Varese) | none |
| La Liga (`results_1965-66_spain.csv`, `league_table_1965-66_spain.csv`) | 240 results, no dates (grid prints none) | 16 of 16 | 1 (Pontevedra) | none |
| Serie B (`league_table_1965-66_italy-b.csv`) | table only, 20 clubs | table internally consistent (W+D+L=P, 2W+D=Pts, GF=GA total) | 7 | none |
| Segunda Division (`league_table_1965-66_spain-b.csv`) | tables only, 2 x 16 clubs (groups marked in the note) | same internal checks | 16 | none |

Notes:
- Serie A dates are as RSSSF prints them: Inter-Varese 4 Sep 1965, Vicenza-Inter 29 Sep, Inter-Atalanta 21 Sep, Juventus-Inter 1 Jan 1966 (round dated 2 Jan), Milan-Lazio 9 Mar 1966 (round dated 23 Jan), Inter-Spal 9 Apr 1966 (round dated 10 Apr). All other matches carry their matchday date. Cagliari-Bologna (matchday 18) was read as Cagliari at home as the page lists it; one read noted it was played in Bologna, no separate date.
- Serie A: the 12th place three-way tie (Foggia, Lazio, Atalanta on 29) in the order Wikipedia prints.
- Wikipedia's Serie A grid row for Internazionale (read once) agrees with RSSSF except that the extractor listed Sampdoria 2-1 and SPAL 1-1, the reverse of RSSSF (Inter-Sampdoria 1-1, Inter-Spal 2-1, 9 Apr); the table reproduces only with the RSSSF order, which is staged. Other grid rows read (Atalanta, Bologna, Brescia) were not compared one by one; the 18 table rows reproduce from the RSSSF scores.
- Spain: Segunda's group names are North and South as printed. Playoffs and relegation play-offs are not staged.
- `table_exceptions_RP-19a.json` is an empty list.
- Clubs: reused ids for the clubs that have a continuous staged record (Atletico Madrid = `athletic-club-de-madrid`, Atletico Bilbao = `athletic-club`, Real Madrid = `madrid-fc`, Atletico Ceuta = `ad-ceuta-fc` (founded 1956 as Club Atletico de Ceuta), Malaga = `malaga-cf` (record says renamed 1994 from CD Malaga)). New `-1965` ids, none merged on the name alone: Italy `varese-1965`, `venezia-1965` (placeholder `venezia-fbc` is a 1909-12 side), `lecco-1965`, `verona-1965` (placeholder `hellas-verona-fbc`), `messina-1965`, `potenza-1965`, `pro-patria-1965`, `trani-1965`; Spain `pontevedra-1965`, `real-gijon-1965` (printed "Real Gijon", not merged with `sporting-gijon`), `real-santander-1965` (not merged with `racing-santander`), `burgos-cf-i-1965` (the 1936-83 Burgos CF; `burgos-cf` is the 1985 club), `indauchu-1965`, `condal-1965`, `lerida-1965`, `badalona-1965`, `langreo-1965`, `hospitalet-1965`, `baracaldo-1965`, `algeciras-1965`, `mestalla-1965`, `calvo-sotelo-1965`, `constancia-1965`, `melilla-1965`, `badajoz-1965`. Italian new records have no city (no page printed one); Spanish cities are from the Wikipedia location tables and sit in the record notes (clubs.json has no city field).
- Competitions: new `serie-a`, `serie-b` (level 2), `la-liga`, `segunda-division` (level 2). Editions `serie-a-1965-66`, `serie-b-1965-66`, `la-liga-1965-66`, `segunda-division-1965-66` (32 participants, both groups) in `seasons/1965-66/season.json`, which also adds `italy` and `spain` to countries. The top-level season.json already exists, so the fold keeps it: copy the four editions and two countries by hand (as RP-06). No `countryCalendars` entry was written (the existing one is empty and no calendar was read).

## Fold (RP-19a, 2026-12-06)
- `incoming/RP-19a/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
