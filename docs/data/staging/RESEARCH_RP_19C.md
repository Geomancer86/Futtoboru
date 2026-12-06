# RP-19c: Netherlands and Portugal 1965-66 (club pools and top-flight tables; no results)

Pages read, one request at a time: Wikipedia "1965-66 Eredivisie" and "1965-66 Eerste Divisie" (tables), "1965-66 Primeira Divisão" (table), national-football-teams.com Portugal 1965 (the 28 II Divisão clubs by zone, list positions only, no figures), pt Wikipedia "Campeonato Português de Futebol - II Divisão" (champion Sanjoanense, final 0-0 and 2-1 v Atlético CP only). Dead: pt/en Wikipedia season pages for the II Divisão 1965-66 (404, titles not found), RSSSF tablesp/port66.html (404), zerozero.pt (403). Wikidata not used. Results are not staged (not reached).

| League | Pool | Existing / new ids | Table | Exceptions |
|---|---|---|---|---|
| Eredivisie | 16 | 10 existing / 6 new (DWS, GVAV, Fortuna '54, FC Twente, DOS, Elinkwijk) | final table, all 16 rows internally consistent (W+D+L=P, 2W+D=Pts, GF total = GA total) | none |
| Eerste Divisie | 15 | 8 existing / 7 new (Sittardia, Alkmaar '54, Velox, DHC, Holland Sport, RBC, Blauw-Wit) | final table, consistent | none |
| Primeira Divisão | 14 | 11 existing / 3 new (Varzim, CUF Barreiro, Lusitano de Évora) | final table, consistent | none |
| II Divisão (Portugal) | 28 (Norte 14, Sul 14) | 9 existing / 19 new | none: participants only, no figures found | none |

Notes:
- Existing ids reused only where the staged record is the same continuous club: Ajax, Feyenoord, ADO, Go Ahead (Deventer), Sparta, PSV, Willem II, Telstar, MVV, Heracles, Xerxes (Rotterdam), NAC, NEC, Volendam, Cambuur, FC Eindhoven, De Volewijckers, VVV; Sporting, Benfica, Porto, V. Guimarães, V. Setúbal, Académica, Belenenses, Braga, Beira-Mar, Leixões, Barreirense; Penafiel, Oliveirense, Famalicão, Boavista, Atlético CP, Portimonense, Torreense, Olhanense, Casa Pia. Judgement calls: `willem-ii` and `xerxes-rotterdam` are minimal staged records (no founding year), reused as the only club of that name; `twente` (1974-75 record, no founding) NOT reused, new `fc-twente-1965`; Fortuna '54 and Alkmaar '54 NOT merged with `fortuna-sittard` (1968) or `az-alkmaar` (1967): new ids.
- The Eredivisie page's location table is captioned 1968-69, so no cities are staged. Feijenoord/Feyenoord spelling is as printed. Eerste Divisie and Eredivisie page infobox "promoted" line not staged.
- II Divisão: the first phase had zones Norte and Sul of 14; the zone roster page prints list positions, which are not read as final standings. The edition lists the 14 Norte clubs first, then the 14 Sul clubs. The final phase is not staged.
- `table_exceptions_RP-19c.json` is an empty list.
- Fold: `season.json` already exists in staging; copy the four editions and the two countries by hand (as RP-06 / RP-19a). No `countryCalendars` entry written.

## Fold (RP-19c, 2026-12-06)
- `incoming/RP-19c/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
