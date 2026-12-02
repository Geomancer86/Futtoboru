# R-226: South America 1991-94 (Libertadores, Intercontinental, Supercopa, CONMEBOL, Recopa, Copa América 1991 and 1993, league champions)

Validated: `python tools/data/staging.py validate --incoming R-226` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en Wikipedia: 1991-94 Copa Libertadores (season and Finals pages), 1991-94 Intercontinental Cup, 1991-94 Supercopa Libertadores, Copa CONMEBOL, Recopa Sudamericana (first 100,000 characters), 1991 and 1993 Copa América, 1990-91 to 1993-94 Argentine Primera División, 1991-94 Campeonato Brasileiro Série A, champion-list pages of Uruguay, Colombia, Chile, Ecuador, Paraguay, Bolivia, Carioca, Peru (cut off). es Wikipedia: Copa Libertadores 1993 and 1994 (group matches with dates, knock-out ties; the 1994 page read to 100,000 characters plus a window). pt Wikipedia: Campeonato Paulista 1991-94. Wikidata SPARQL (query.wikidata.org, fetch tool, one batch of 17 labels, query 556 characters, club list returned with every row). The fetch tool returns a model summary of each page, not raw text; every table was recomputed in code.
Skipped as briefed: every 1994 World Cup qualifier and match, every tie with a European club except the Intercontinental Cup.

## Counts (incoming/R-226)
- events 121: Libertadores 1991-94 champion events (1991: 5 groups, 3 knock-out rounds; 1992: 5 groups, 3 rounds; 1993: 5 groups with dates plus 2 play-offs and all knock-out matches with venues; 1994: 5 groups and all knock-out matches) and 8 final-leg events with both XIs; 4 Intercontinental Cup events (Tokyo, both XIs, referees, attendances, cards); 4 Supercopa Libertadores events (every tie, 1993 and 1994 final detail); 3 Copa CONMEBOL finals and 1 Recopa line (no 1991 CONMEBOL edition exists); Copa América 1991 (26 matches with scorers, venues, referees, attendances) and 1993 (26 matches) plus 2 champion events with recomputed group tables; Argentina 4 (Apertura and Clausura tables 1990-91 to 1993-94); Brasileiro 4 (first-stage or group tables 1991-94, finals); Paulista 4; Carioca, Uruguay, Colombia, Chile, Ecuador, Paraguay, Bolivia 4 champion lines each; Peru 3.
- people 78 new (10 with a Wikidata birth, 68 placeholders 1865); 41 men of the XIs reuse a staged id by name (born 1945-1978 or placeholder, unique name match). squads: seasons 1991-94 (Colo-Colo, Olimpia, São Paulo, Newell's, Universidad Católica, Vélez, Red Star, Barcelona, Milan; XIs plus the men who came on). No new clubs staged.

## Checks in code
- Libertadores 1991-94: all 20 group tables recomputed from the printed grids or dated match lists (2-1-0 points) and equal the printed standings. 1992 group 1 has five teams (8 matches each).
- Knock-out ties 1991: aggregates equal the printed legs.
- Copa América 1991 (groups A, B, final round) and 1993 (groups A, B, C): recomputed from the match events and written into the champion events.
- Argentina: W+D+L=19 holds in all eight tables; points = 2W+D holds except River Plate and San Martín (T) 1992-93 Apertura (2 points deducted each, noted by the page); GF = GA fails as printed in 1990-91 Apertura (406 v 408) and 1991-92 Clausura (371 v 381); each result is in the event.
- Brasileiro first-stage and group tables: W+D+L=P and points = 2W+D hold in all 10; GF = GA fails in 1992 first stage (422 v 432), kept as printed. Paulista tables: see the check line in each event.

## Conflicts and unsure
- 1991 Libertadores final first leg: Finals page 22 May (details) and 29 May (infobox); attendance 48,000 / 51,000 (season page 29 May and 48,000: used). 1992 final attendances 35,000/45,000 and 71,986/105,185 as printed. 1994 final first leg: Finals page 42,000, season page 55,000; second leg 92,650 v 93,000.
- 1992 Libertadores page says 98 matches and 236 goals; the listed grids and ties add to 99. 1991 Supercopa: infobox says 26 matches, 22 legs listed; its quarter-final Peñarol-Santos repeats the first-round Peñarol-Racing scores as printed.
- 1994 Libertadores: the English bracket is flattened and contradicts the Spanish page in places (Vélez-Defensor penalties 5-2 v 4-3); the Spanish page is used for every knock-out match. The English page does not name the 21st team; the Spanish page names São Paulo (1993 champion, no group).
- 1993 Libertadores: the English page prints no grids; group matches come from the Spanish page.
- 1991 Copa América, Peru 5-1 Venezuela: the scorer list credits Del Solar with an own goal for Venezuela as well as a Peru goal; staged as printed. Match 21 referee Carlos Maciel is listed Paraguayan but linked to the Uruguayan association.
- Copa CONMEBOL and Recopa pages print no dates; year-end dates (31 December, dateCertainty year) are placeholders. The Recopa page was cut at 100,000 characters.
- Same-man merges by name only (unsure): all 41 reused ids (e.g. Mario Ramírez, Gabriel González, Luis Monzón, Remigio Fernández, Gerardo Martino, José Basualdo, Dejan Savićević) come from a unique staged-name match.
- Placeholders: Luis Pérez (two Wikidata rows, different dates), Juan Carlos Peralta (row lists only Magallanes), César Castro (no club list), Leonel Herrera (no row), and every man not queried (only one 17-label Wikidata batch was run).

## Gaps
- Libertadores 1991-92 group-match dates, venues and scorers; Copa América line-ups; league tables of Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru and Bolivia (champion lines only, from list pages); Peru 1994 champion; the Argentina 1991-92 Octogonal bracket.
- Clubs: none staged this batch (no club page read). Unstaged finalists and group clubs to add with en + es (+ pt) histories after a grep of clubs.json: Cobreloa, El Nacional, Sporting Cristal, Valdez, Criciúma, Bella Vista, Colegiales, Sport Boys, Minervén, Unión Española and others.
- Births: Wikidata batches for the 68 placeholders (Red Star, Barcelona, Milan, São Paulo, Vélez, Newell's and Universidad Católica XIs).

## Next (ideas)
1. Libertadores 1991-92 group matches from es pages; clubs and grounds with histories.
2. Wikidata births for the finals and Intercontinental XIs; Copa América 1991 and 1993 line-ups.
3. League tables of Chile, Colombia, Uruguay, Ecuador, Paraguay, Peru, Bolivia and Carioca 1991-94 from es/pt season pages.

## Fold (R-226, 2026-12-02)
- `incoming/R-226/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 121 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1991/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1992/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1993/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1994/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
