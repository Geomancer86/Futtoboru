# R-295: South America 2015-18 (Libertadores, Club World Cups, Recopa, Sudamericana finals, Copa América 2015 and Centenario, Brasileiro)

Validated: `python tools/data/staging.py validate --incoming R-295` -> 0 errors; `python tools/data/squad_age_check.py` -> 0 implausible.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2015-18 (100,000-character windows: first phase, 8 groups, knock-outs), Copa Sudamericana 2015-18 (knock-out windows), Recopa Sudamericana 2015-18, Final de la Copa Libertadores 2018. en Wikipedia: 2015-18 Copa Libertadores Finals (2018 page lineups unusable, es Final page used), 2015-18 FIFA Club World Cup and the 2015 and 2017 final pages, 2015 Copa América and its final, Copa América Centenario and its final. pt Wikipedia: Campeonato Brasileiro de Futebol 2015-18 Série A, Associação Chapecoense de Futebol. Wikidata SPARQL (batches under 2000 characters of URL, `p:P54/ps:P54`, exact English label + a club the page places the man at).
The fetch tool returns a model summary of each page, not raw text; every group table and league table was typed into scripts (`.scratch`, untracked) and recomputed in code (W+D+L = P, points = 3W+D, group tables recomputed from the printed match lists and compared with the printed standings: 32 of 32 Libertadores groups equal except Group B 2018 Delfín, printed GA 6 v computed 9 (the printed column sums do not balance, flagged in the note); 3 of 3 Copa América 2015 and 4 of 4 Centenario group tables equal).

## Counts (incoming/R-295)
- `era/events.json` 113: Libertadores 2015-18 (4 champion events with the first phase, all 8 groups with every match, date and city, and every knock-out tie; 8 final-leg events with both XIs, benches and officials); Club World Cups 2015-18 (4 champion events listing every match of each tournament, River Plate 2015 semi-final and final with XIs, Atlético Nacional 2016 semi-final and third place, Grêmio 2017 semi-final and final with XIs, River Plate 2018 semi-final and third place); Copa Sudamericana 2015-18 (4 champion events with the quarter-finals, semi-finals and final, 8 final-leg events, the 2016 Chapecoense air disaster as one neutral event and the title awarded to Chapecoense as another); Recopa Sudamericana 2015-18 (8 leg events with XIs where the page gave names, 4 champion events); Copa América 2015 (26 match events with scorers, venues, attendance, referees, a champion event with three recomputed group tables, the final with XIs) and Centenario 2016 (32 match events, a champion event with four recomputed group tables, the final with XIs); Campeonato Brasileiro 2015-18 (4 champion events with 20-row tables checked in code).
- `people.json` about 167 new (reused where a staged man of the same name has one plausible birth); `seasons/2015..2018/squads.json` for the finals clubs (flagged as not full squads). National-team XIs have no squad entries (people only).
- `clubs.json` 1 new (`chapecoense`), 1 ground (`arena-conda-chapeco`), en + es + pt histories.

## Not done (source or time ceiling; do not retry the same pages)
- League champions 2015-18 other than the Brasileiro: Argentina, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela. Batch idea "R-295b".
- Clubs from the tables with no staged id (River Plate, Boca, Tigres, Lanús... were already staged; none beyond Chapecoense added).
- Club World Cup 2016 and 2018 semi-final and third-place XIs, 2015 and 2017 semi-final XIs: the page read prints none. 2018 Libertadores final first-leg benches not assigned (the page's bench block was unlabelled). 2017 Libertadores Group 1 and the 2018 preliminary Phase 3 list were read in part (the 4th Phase 3 tie of 2018 is cut off). 2018 Libertadores knock-outs came from a model summary with errors flagged in the note (Boca v Libertad aggregate 6-4 v legs summing to 6-2; Estudiantes v Grêmio aggregate).
- Wikidata births: names not returned by the query, with several birth dates, or whose club list lacks the page's club stay placeholders (1865): e.g. Carlos Izquierdoz (Boca not in his list), Pablo Pérez, Ramón Ábila, Rafael Borré, Lucas Pratto, Davinson Sánchez, Orlando Berrío, Macnelly Torres, Julio Angulo (two dates), Alexis Henríquez (two dates), Gonzalo Martínez of River Plate (only a 1975 namesake returned), Javier Pinola (River not in his list), Milton Casco.
- Copa América 2015 and Centenario squad lists, group-stage XIs, and the Centenario match tables beyond 200,000 characters.

## Flags (as printed, not corrected)
- Libertadores 2015 attendances: es 40,000 / 69,000 v en 42,000 / 62,000 for the two finals; both kept. 2016 final second leg: en 46,000 v es 48,545. Goal minutes of the 2015 and 2018 finals differ by a minute between es and en pages (both given).
- Libertadores 2015 Round of 16 River Plate v Boca Juniors second leg: printed 0-0 'w/o', Boca disqualified (the match was suspended at half-time), one line as printed; no cause beyond the printed text was added.
- Libertadores 2018 final: second leg moved to the Santiago Bernabéu in Madrid after the attack on Boca's bus; one neutral line as the es page prints it.
- Copa Sudamericana 2016: the es page dates the air disaster to 28 November 2016; the title was announced for Chapecoense on 5 December 2016 after Atlético Nacional asked Conmebol. Copa Sudamericana 2015 semi-final aggregate Huracán v River Plate printed 4-2 while the legs sum to 3-2.
- Brasileiro 2016: sum GF 912 v GA 918 as read; Santa Cruz 28 after a 3-point deduction. Brasileiro 2018: Sport printed 39 points against 42 computed from 11-9-18 (no deduction printed in the text read). Title days (not printed) are replaced by the season end date, said in each note.
- Copa América Centenario Ecuador 2-2 Peru: the score came from the scorers printed (Ecuador 2, Peru 2) and a page reference title, the first read cut the score off.

## Next
1. R-295b: league champions 2015-18 for Argentina, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela (as R-291 did).
2. R-295c: the missing births (see above) and national-team squads of the two Copa América tournaments.
