# R-288: South America 2011-14 (Libertadores, Club World Cups, Recopa, Sudamericana finals, Copa América 2011, Brasileiro)

Validated: `python tools/data/staging.py validate --incoming R-288` -> 0 errors; `python tools/data/squad_age_check.py` -> 0 implausible.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2011-14 (100,000-character windows: first phase, 8 groups, knock-outs), Recopa Sudamericana 2011-14, Copa Sudamericana 2011-14 (finals, semi-finals), Copa América 2011. en Wikipedia: 2011-14 Copa Libertadores Finals (XIs), 2011-14 FIFA Club World Cup and the 2011, 2012, 2014 final pages, 2011 Copa América and its final page. pt Wikipedia: Campeonato Brasileiro de Futebol de 2011-14 - Série A. Wikidata SPARQL (12 batches of 9-15 names, each under 2000 characters, `p:P54/ps:P54`, exact English label + a club the page places the man at).
The fetch tool returns a model summary of each page, not raw text; every group table and league table was typed into scripts (`.scratch`, untracked) and recomputed in code (W+D+L = P, points = 3W+D, sum GF = sum GA, group tables recomputed from the printed match list and compared with the printed table: 29 of 29 Libertadores groups equal where a printed table was read (2013 Groups 6-8: computed only), 3 of 3 Copa América groups equal).

## Counts (incoming/R-288)
- `era/events.json` 79: Libertadores 2011-14 (4 champion events with the first phase, all 8 groups with every match, date and venue town, and every knock-out tie with both legs, aggregates and penalties; 8 final-leg events with both XIs, benches, coaches, officials, cards); FIFA Club World Cup 2011-14 (4 champion events listing the 8 matches of each tournament; the 2011, 2012 and 2014 finals with XIs; the other matches of South American clubs: 2011 semi-final Santos, 2012 semi-final Corinthians, 2013 semi-final and third-place match Atlético Mineiro, 2014 semi-final San Lorenzo); Recopa Sudamericana 2011-14 (8 leg events with XIs where printed, 4 champion events); Copa Sudamericana finals 2011-14 (8 leg events, 4 champion events with the semi-finals); Copa América 2011 (26 match events with scorers, venues, referees, attendances; the final with both XIs; 1 champion event with the three recomputed group tables); Campeonato Brasileiro 2011-14 (4 champion events with the 20-row tables checked in code).
- `people.json` 242 new (90 with a Wikidata birth date, 152 placeholders 1865); `seasons/2011..2014/squads.json` for the finals clubs (flagged as not full squads).

## Not done (source or time ceiling; do not retry the same pages)
- League champions 2011-14 other than the Brasileiro: Argentina, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela. Batch idea "R-288b: South America 2011-14 league tables" (es pages "Campeonato de Primera División 2010-11 ... 2013-14", pt "Campeonato Paulista de Futebol de 2011" etc., as R-269 did).
- Clubs new to staging: Jaguares de Chiapas, Xolos de Tijuana, Real Garcilaso, Deportivo Anzoátegui, Deportivo Lara, Independiente del Valle, San Luis, Deportivo Petare appear in the Libertadores group and first-phase notes only (events carry no club ids); no club pages were read, so no club records, grounds or histories were written (ids to use: `jaguares-de-chiapas`, `xolos-de-tijuana`, `real-garcilaso`, `deportivo-anzoategui`, `deportivo-lara`, `independiente-del-valle`, `san-luis-de-potosi`, `deportivo-petare`). Ponte Preta is `ponte-preta-campinas`, River Plate `river-plate-buenos-aires` (already staged).
- Wikidata births for the benches and the Copa América nationals not in an earlier staged squad were only taken for the starters; names with no result (Carlos Valdez, Alejandro Martinuccio, Ganso, Agustín Orión, Juan Román Riquelme, Paulo André, Réver, Juan Mercier, Emmanuel Más, Raúl Piris and others), with two birth dates on Wikidata (Matías Mier, Alejandro González, Salustiano Candia, Herminio Miranda, Matías Defederico) or whose club list lacks the club of the page (Guillermo Rodríguez, Sebastián Martínez, Zé Eduardo, Franco Sosa, Marco Pérez, David Mendoza, Gustavo Gómez, Ricardo Mazacotte at Olimpia) stay placeholders. Agustín Marchesín has a Wikidata birth of 1945-03-16 (implausible, rejected).

## Flags (as printed, not corrected)
- Libertadores 2011 quarter-final Peñarol v Universidad Católica first leg: score 2-0 from the es page fragment "Peñarol 2:0 (cut off)"; the opponent is named only by the second leg and the next round. 2011 semi-final Vélez Sarsfield 2-1 Peñarol: scorers Tobio 45+2', Silva 67', Mier 34' printed without sides; Peñarol reached the final (2-2 on goals). Group 5 2011 match Deportivo Táchira 0-0 Santos: date 15 February from the first window.
- 2012: first-phase second legs of the es table were printed from the first-named club's side (the summary said "reconstructed from the global score"); 2012 Group 5 matches fetched in a second window. Libertadores 2012 final attendances 51,901 (en) v 41,901 (es); 2013 final first leg 40,000 / 35,000 / 32,000; the en 2013 first-leg Atlético Mineiro line-up prints 12 names (Bernard left out of the staged XI). 2013 quarter-final Boca Juniors v Newell's Old Boys: the first read said Boca won 10-9 on penalties, the second read Newell's won 10-9; Newell's is in the semi-finals, so the second read stands. 2013 Groups 6-8 have no printed table in the text read (computed only). 2014 Group 5 match Universidad de Chile 1-0 Real Garcilaso (18 March): venue not printed in the window read.
- Club World Cup 2011 bracket graphic shows Santos 0-1 Espérance de Tunis with no match section: not staged. Club World Cup 2012 final and 2011 final pages print headings over the wrong XIs; only the substitutes who came on are listed. The 2012 final page prints the Corinthians man as "Emerson" (shirt 11): staged under that name, very probably Emerson Sheik of the Libertadores final, not merged.
- Copa América 2011: attendances and some referees differ between the en and es pages (both in the match notes; the final 65,921 on the en final page, 57,921 on the en tournament page); Peru v Mexico (8 July) printed as Mexico 0-1 Peru on the es page; Paraguay's 11th starter in the final is unclear (Néstor Ortigoza printed with an "on 64'" marker among the starters). Penalty takers of the 3 shoot-outs not staged.
- Brasileiro 2013: Flamengo (3W+D = 49, printed 45) and Portuguesa (48, printed 44) lost 4 points each before the STJD (footnote of the page). 2012-14 title dates are not printed (31 December year-certainty placeholders); 2011 title decided 4 December.
- Recopa 2013: substitutes not staged (the blocks do not map to a club in the text read). Recopa 2012: second-leg substitutions assigned to a club by the player.

## Unsure id pairs
- `rafael-1865`/`rafael-santos-1865` and `rafael-cabral-1990` (CWC 2011 final "Rafael Cabral" v the Libertadores finals' "Rafael"); `tinga-1978` v the 2010 placeholder `tinga-internacional-1865`; `emerson-corinthians-1865` v `emerson-sheik-1978`: not merged here, certain by name stem only after a dedupe lane.

## Next
- R-288b: league champions and tables 2011-14 for the 10 countries (as R-269).
- R-288c: club pages for Jaguares de Chiapas, Xolos de Tijuana, Real Garcilaso, Independiente del Valle, Deportivo Anzoátegui, Deportivo Lara, San Luis, Deportivo Petare with en + es histories.
- R-288d: Libertadores 2011-14 quarter-final to final scorer lists and XIs of the semi-finals, Club World Cup XIs of the semi-finals.

## Fold (R-288, 2026-12-02)
- `incoming/R-288/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 238 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/2011/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2012/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2013/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2014/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `bolivar-internacional-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leo-santos-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `indio-internacional-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `maxi-pereira-1984` differs from the top-level record (top-level kept, sources/notes merged)
