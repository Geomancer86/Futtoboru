# R-193: South America 1971-74 (champions with tables, Copa Libertadores 1971-74, Intercontinental Cups 1971-74)

## Sources read (fetch tool, no block)
en Wikipedia: Copa Libertadores 1971-74 (season pages), Copa Libertadores Finals 1971-74, Intercontinental Cup 1971-74, Argentine Primera División 1971-74 (Metropolitano and Nacional), Campeonato Brasileiro Série A 1971-74, Uruguayan Primera División 1971-74, List of Peruvian football champions, Primera División Paraguaya and Bolivian Primera División (champion lists), Panathinaikos F.C., Karaiskakis Stadium. es Wikipedia: Copa Libertadores 1971-74 (group matches with dates and cities), Primera División de Chile 1971-74, Campeonato colombiano 1971-74, Campeonato Ecuatoriano 1971-74, Unión San Felipe, Club Deportivo Oriente Petrolero. pt Wikipedia: Campeonato Paulista 1971-74, Campeonato Carioca 1971-73, Clube Atlético Mineiro. Wikidata SPARQL (query.wikidata.org, fetch tool, 6 batches of 17-19 labels under 1,000 characters plus 2 for the English Wikipedia article URLs).
Dead (404, not retried): pt Campeonato Carioca de Futebol de 1974; en "1972/1973/1974 Intercontinental Cup (football)" titles (the plain "Intercontinental Cup" titles were used); es Campeonato de Primera División de Chile 1971-74 under the old short title. Skipped as briefed: every 1974 World Cup match and qualifier. Not read: RSSSF, the last 100,000+ characters of the long club pages (Panathinaikos, Karaiskakis, Atlético Mineiro, Unión San Felipe, Oriente Petrolero), Peru/Paraguay/Bolivia season pages, es Libertadores 1972 page beyond 100,000 characters (finals come from the en pages).

## Counts (incoming/R-193)
- events 348: Copa Libertadores 1971-74 first-round, second-round and tie-break matches = 275 group matches with date, city and score (no scorers printed) + 11 final matches (1971 x3, 1972 x2, 1973 x3, 1974 x3 incl. the play-offs) with both XIs, coaches, substitutes, scorers, referee and attendance + 4 champion events with all group tables recomputed in code; Intercontinental Cups 1971-74 = 7 matches with both XIs and coaches + 4 champion events; league champion events with tables: Argentina Metropolitano and Nacional 1971-74 (8), Uruguay (4), Chile (4), Colombia (4), Ecuador (4), Brazil Brasileiro (4), Paulista (4), Carioca (3); champion-list events (no tables) for Peru, Paraguay, Bolivia 1971-74 (12).
- people 113: 75 with births from Wikidata (exact label, footballer, the club list holds the club the page places him at; English Wikipedia article cited where Wikidata returned one), 38 placeholders (1865) for men with no usable match; every other XI man reuses a staged id (42).
- clubs 4 with en + es histories (pt for Atlético Mineiro): Panathinaikos, Atlético Mineiro, Unión San Felipe, Oriente Petrolero. grounds 1: Karaiskakis Stadium (coordinates and capacity from the page read).
- squads 13 (XI men and substitutes of the finals and Intercontinental matches, season keys 1971-74, 1971-72, 1972-73, 1973-74, 1974-75, 1975; notes say they are not full squads).

## Checks in code
- Libertadores group tables recomputed from the printed results (2-1-0): 28 groups, all equal to the printed tables. Two readings needed: 1971 group 1 (Boca Juniors withdrew; the two later Boca matches are recorded 0-0 and the points go to Universitario and Rosario Central, the printed table agrees) and 1972 group 3 (Olimpia 2-2 Atlético Mineiro suspended with Atlético down to six players; the printed table gives it to Olimpia).
- League tables (W+D+L = P, points 2-1-0, goals for = against, wins = losses on single tables): clean on 33 tables. Flags kept as printed: Argentina 1972 Metropolitano Banfield 0 points (21 deducted); the Argentine Nacional zone tables of 1971-74 (cross-zone matches, totals need not balance); Brazil 1973 and 1974 overall tables as printed by the pages (match counts differ by club, GF 599 v GA 411 and 614 v 421).

## Conflicts and unsure
- Libertadores 1972 final first leg attendance 45,000 v 45,473; 1974 first leg 50,000 v 51,000 and referee Edilson v Edison Pérez; play-off attendance 45,000 (finals page) v 60,000 (season page); second-leg stadium name differs between infobox and match box. 1974 Intercontinental second leg: Irureta's goal at 34' (table) v 23' (prose). 1971 Intercontinental first leg attendance 35,000 v 38,440.
- XI assignment: the en pages print the team headings swapped or out of order for the 1971, 1973 and 1974 finals, the 1971 and 1972 Intercontinental legs and the 1974 Intercontinental Cup; XIs were assigned by manager, scorers and nationality. Substitution minutes are printed as a'/b' on several pages (kept as "on for X").
- Argentine Nacional 1974: the page says San Lorenzo's 9th title in the text and 11th in the infobox. 1973 Brazilian page: Palmeiras "sixth title" is the page's wording. Paulista 1973 shared title Santos and Portuguesa (final decided on penalties 2-0 for Santos).
- Peru 1971: champion Universitario de Deportes, runner-up Alianza Lima (champion list). Ecuador 1973: the page's general table puts Universidad Católica first while naming El Nacional champion.
- Births: Humberto Ballesteros (the 1972 pages) matches the Wikidata label whose article is titled Horacio Ballesteros (Universitario club list checked). Not used: Chicão and Anthimos Kapsis (two Wikidata men each), Zé Carlos (two men, the 1968-born one holds São Paulo FC), Gilberto Sorriso and Gerardo Castañeda (club list lacks the club the page places them at), Luis Giribet (Rosario Central only), José A. Pérez (two José Pérez), Silva.
- Unsure id pairs (one man = one id): Manga uses the staged Uruguayan placeholder (`manga-1865-2`); a Brazilian Manga born 1937 is staged and may be the same man. Brazilian mononyms (Nelson, Paranhos, Arlindo, Ademir, Piau, Mirandinha) are new placeholders or reuse `ademir-1865`; staged namesakes may be the same men. Julio C. Morales/Julio Morales and Juan C. Mamelli/Juan Carlos Mamelli unified by the aliases of this lane.

## Gaps
Carioca 1974 (page 404), Libertadores group-match scorers/referees/attendances (none printed), Nacional (Argentina) 1973 and 1974 final-tournament dates, Uruguay league dates and relegations, Peru/Paraguay/Bolivia 1971-74 tables, Brazil 1971-74 first/second-phase match results, Colombian and Ecuadorian dates, grounds with coordinates for the finals other than Karaiskakis (Libertadores de América, Morumbi, Vicente Calderón, Olympic Stadium Amsterdam, Stadio Olimpico, Estadio Nacional Lima/Santiago, Centenario existing), clubs of the groups still unstaged (Deportivo Italia, Deportivo Galicia, América de Quito, Rentistas, Central Español, Fénix, Sud América, Coritiba, Ceará).

## Next (ideas)
1. Grounds with coordinates and capacities for the 1971-74 finals and Intercontinental venues, and Spanish/Portuguese histories for the unstaged first-round clubs.
2. Peru, Paraguay and Bolivia 1971-74 season tables (RSSSF-style pages), Brazil 1971-74 second-phase matches, Carioca 1974.
3. South America 1975-78 (Copa América 1975, Libertadores 1975-78, Brasileirão, Argentina Metropolitano/Nacional) or the missing Argentina Nacional 1973-74 final-tournament dates.

## Fold (R-193, 2026-12-02)
- `incoming/R-193/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 348 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 108 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1971-72/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972-73/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973-74/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1974-75/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1974/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1975/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `luciano-spinosi-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `francesco-morini-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gianpietro-marchetti-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `franco-causio-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-bettega-1950` differs from the top-level record (top-level kept, sources/notes merged)
