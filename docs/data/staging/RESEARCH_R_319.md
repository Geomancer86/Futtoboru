# R-319: Rest of the world 2022-25 (partial)

Every fact comes from en.wikipedia.org pages read through the fetch tool (a small model summarises each page; long pages read with offsets). Skipped by brief: 2026 World Cup qualifiers and matches, South American national-team matches, Turkey and Russia. Model: Sonnet 5.5. Tables are code-checked (3 x W + D, W+D+L, goals for = goals against where the table is closed); differences are named in each event note.

## Done (events only; no people, clubs or squads added)
- AFCON 2023 (Ivory Coast, played Jan-Feb 2024): all 52 matches + six group tables + third-placed ranking. Ivory Coast beat Nigeria 2-1 in the final (attendance 57,094).
- AFC Asian Cup 2023 (Qatar, played Jan-Feb 2024): all 51 matches + six group tables + third-placed ranking. Qatar beat Jordan 3-1 in the final.
- CONCACAF Gold Cup 2023 (all 31 matches, four group tables; Mexico 1-0 Panama in the final) and 2025 (all 31 matches, four group tables; Mexico 2-1 United States in the final).
- AFC Champions League finals 2022 (played Apr-May 2023), 2023-24, 2024-25 Elite; CAF Champions League finals 2022-23, 2023-24, 2024-25; CONCACAF Champions League 2023 final, Champions Cup 2024 and 2025 finals (scorers, venues, attendances, referees).
- MLS Cups 2023, 2024, 2025 with both XIs, subs, cards, managers, officials; MLS 2023-25 conference tables (Supporters' Shield winners noted); Lionel Messi's move to Inter Miami as one event.
- Liga MX Apertura 2022 to Clausura 2025: six regular-season tables; finals for Clausura 2023, Apertura 2023, Clausura 2024, Apertura 2024, Clausura 2025 (earlier-round scores as printed).
- J1 League 2023, 2024, 2025; K League 1 2023-25; Chinese Super League 2023-25; Saudi Pro League 2022-23 to 2024-25; Israeli Premier League 2022-23 to 2024-25 (regular season + championship round; relegation round for 2024-25 only); A-League Men 2022-23 to 2024-25 with grand finals.

## Gaps
- No XIs for the AFC, CAF and CONCACAF finals: the season pages do not print them (dedicated final articles not read). Wikidata births, club pages (en + es) and people: not done (no men added; XIs live in the event notes only).
- Liga MX Apertura 2022 liguilla quarter-finals onward not legible in the read (champion Pachuca as printed); end dates of the regular seasons are not printed (events placed at the end of the half-season with season certainty).
- AFCON 2023: several attendance values repeat across matches in the read (15,478, 13,342, 12,847, 15,231, 15,650, 15,753) - unsure, staged as printed. Shoot-out scores in the knockout rounds were printed in an order the read could not fix (Egypt v DR Congo, Senegal v Ivory Coast, Cape Verde v South Africa, Nigeria v South Africa semi-final, third-place match): staged with the winner where a later round proves it and "order unsure". Third-place ranking advancement markers were not printed beyond the first row. Scorers for the Group A Nigeria v Equatorial Guinea match confirmed from the group page.
- Asian Cup: the Iraq v Jordan round of 16 prints only two scorers (Natiq, Hussein) for five goals; staged as printed.
- Gold Cup 2025: Suriname 0-2 Mexico (18 June) venue, attendance and referee not printed; a second read printed an unlabelled Group A match at AT&T Stadium with referee Selvin Brown, not used. The Final date is 6 July 2025 in one read and 7 July in another (the first used). Hong Kong, Martinique, Guadeloupe and Curaçao are not in core countries, so they are named in notes but left out of `scope.countries`.
- Saudi 2023 signings wave: the 2023-24 page prints no prose on it (only a foreign-players table), so no event was staged. Israeli relegation-round tables for 2022-23 and 2023-24 were cut off in the reads. A-League 2023-24 grand final: only the score (3-1 a.e.t.) was in the read.
- Israeli tables where printed points differ from 3 x W + D (2022-23 and 2023-24 and 2024-25 rounds) are staged as printed and the differences are named in the notes; the reads did not print a reason.
- J1 2024 rows 17-20 and CSL 2024 rows 8-16 come from a second read of the same page (the first read cut off).

## Next
1. Dedicated final articles for the AFC/CAF/CONCACAF finals 2022-25 (XIs), the Saudi 2023 foreign signings, Israeli relegation rounds, A-League 2023-24 grand final details.
2. Wikidata births for MLS Cup, Messi-era Inter Miami XIs and Gold Cup finals' men; club pages (en + es) for Auckland FC, Pyramids, Al Ain, Wuhan Three Towns and other new champions.
3. Cup finals of the Saudi, Chinese, Japanese, Korean and Israeli leagues; Leagues Cup 2023-25.

## Fold (R-319, 2026-12-03)
- `incoming/R-319/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 242 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
