# R-260: Rest of the world 2002-06 (partial)

Validated: `python tools/data/staging.py validate --incoming R-260` -> 0 errors; `squad_age_check.py` -> 0. All pages read through the fetch tool (a small model's read of each Wikipedia page); names as printed, accents dropped in event notes. Skipped by brief: 2006 World Cup qualifiers/matches, South American national-team matches (Gold Cup 2003 Brazil/Colombia and 2005 Colombia matches are not staged; one note event says so), Turkey.

## Done
- Athens 2004 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold: Argentina 1-0 Paraguay, Tevez 18'), standings with the four group tables; Argentina and Paraguay squads (26 new men plus placeholder birth corrections for Tevez, Willy Caballero and others already staged; births and clubs as printed on the squads page).
- AFCON 2004 (Tunisia; all 32 matches) and 2006 (Egypt; all 32 matches incl. the 12-11 Cameroon-Ivory Coast shoot-out and the final's 4-2 penalties), with group tables and standings events.
- 2004 AFC Asian Cup (China; all 32 matches; Japan 3-1 China final).
- Gold Cups 2003 and 2005 (every match not involving Brazil or Colombia; 2005 final United States-Panama on penalties).
- CAF Champions League finals 2003-06 (both legs, semi-final aggregates, group tables 2003/2006 in the notes); AFC Champions League 2002-03 (final played Oct 2003), 2004, 2005, 2006 finals and semi-finals.
- MLS 2003-06: regular-season conference tables (checked in code), full playoffs, four MLS Cups with both XIs, subs, managers, cards.
- Mexico Primera Apertura 2002 to Clausura 2006 (8 tournaments): tables (checked in code: one defect, Chiapas Apertura 2005 minus 3 points, explained by the page) and every liguilla tie, scorers for finals.
- J.League 2005 and 2006 final tables (checked), K League champions 2003-06, Israel champions 2002-03 to 2005-06 (champions, runners-up, third), A-League 2005-06 ladder and Grand Final with both XIs.

## Gaps
- Athens 2004 gold-medal match XIs: not printed on en.wikipedia (tournament, squads, Argentina pages), Olympedia, es/pt pages (404 or none); finalists' squads are staged instead. Bronze match XIs not printed either.
- AFCON 2004/2006 and Asian Cup 2004 and Gold Cup finals: line-ups, cards not printed on the pages read.
- Asian Cup 2004 Thailand 1-4 Japan: Thailand's scorer at 12' name cut off. AFCON 2004 Cameroon-Egypt kick-off not printed.
- MLS Cup XIs: births not staged (no Wikidata pass: time); names printed in the event notes only. Mexican and club-final line-ups not printed.
- A-League founding (announcement date, clubs' admission) not staged: the page read was cut before it; finals series scores not extractable. J.League 2003-04 two-stage seasons, K League tables, Israeli tables, AFC/CAF Cup Winners' Cups not reached. No new clubs (club pages with en+es histories not reached).
- Gold Cup 2003 tables print only two games per team (as on the page); Group C/D attendances repeat across matches (doubleheaders, as printed).

## Next
1. Wikidata births (club check, `p:P54/ps:P54`) for the MLS Cup 2003-06, A-League Grand Final and Athens-final men; club pages (en + es) for Pachuca, Toluca, Monterrey, Morelia, Enyimba, Al-Ittihad, Al Ain, Jeonbuk, Sydney FC, Gamba Osaka, Urawa, Maccabi Haifa and the MLS clubs.
2. J.League 2003-04 stages/championships, K League tables, Israeli tables, A-League founding and finals series, Gold Cup 2003/2005 matches only if the brief later allows South American sides.
3. CONCACAF Champions' Cup 2003-06 and the Copa Merconorte-style cups are not in any queue row.

## Fold (R-260, 2026-12-02)
- `incoming/R-260/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 231 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 6 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'nicolas-burdisso-1865', 'born', '"1981-04-12"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'nicolas-burdisso-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'carlos-tevez-1865', 'born', '"1984-02-05"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'carlos-tevez-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'clemente-rodriguez-1865', 'born', '"1981-07-31"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'clemente-rodriguez-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
