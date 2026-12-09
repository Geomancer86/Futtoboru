# R-307: South America 2019-22 (Libertadores, Club World Cups, Sudamericana and Recopa finals, Copa América 2019 and 2021, Brasileiro)

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2019, 2020, 2021, 2022 (100,000-character windows: preliminary rounds, 8 groups, knock-outs), Recopa Sudamericana 2022, Copa Sudamericana 2019 (octavos/cuartos only, not staged). en Wikipedia: 2019 Copa Libertadores final stages, 2019-2022 Copa Libertadores finals, 2022 Copa Libertadores (preliminary stages), 2019-2022 FIFA Club World Cup and the 2019 and 2021 finals, 2019/2020(21) Copa Sudamericana finals (2019, 2020, 2021, 2022), 2019-2022 Recopa Sudamericana, 2019 and 2021 Copa América and their finals. pt Wikipedia: Campeonato Brasileiro Série A 2019-22 (first 100,000 characters). Wikidata SPARQL (batches under 2000 characters of URL, `p:P54/ps:P54`, exact English label, club label filtered with `STR(?cl)`).
The fetch tool returns a model summary of each page, not raw text; every group table and league table was typed into scripts (`.scratch`, untracked) and recomputed in code (W+D+L = P, points = 3W+D, sum GF = sum GA; group tables recomputed from the printed match lists and compared with the printed standings: 32 of 32 Libertadores groups equal, 3 of 3 Copa América 2019 and 2 of 2 Copa América 2021 group tables equal, 4 of 4 Brasileiro tables balance). Dead (404): en "2019 Copa Libertadores Finals", "2019 Copa Sudamericana finals".

## Counts (incoming/R-307)
- `era/events.json` 98: Libertadores 2019-22 (4 champion events with the preliminary rounds, all 32 groups with every match, date and city, every knock-out tie with scorers where printed; 4 final events with both XIs, benches and officials); Club World Cups 2019-22 (8 events: every match of a South American club, finals 2019 and 2021 with XIs; 2020 and 2022 finals not read); Copa Sudamericana 2019-22 (4 final events with XIs and 4 champion events); Recopa Sudamericana 2019-22 (8 leg events with XIs and 4 champion events); Copa América 2019 (26 match events with scorers, venues, attendance, referees, one champion event with three recomputed group tables, the final with XIs) and 2021 (28 match events, a champion event with two recomputed group tables, the final with XIs); Campeonato Brasileiro 2019-22 (4 champion events with 20-row tables checked in code).
- `people.json` 135 new men of the Libertadores finals (Flamengo, Palmeiras, Santos, River Plate, Athletico Paranaense) and of the Copa América finals (Brazil, Peru, Argentina), 49 with a Wikidata birth date (`unverified`) and 86 as 1865 placeholders (no row for the club the finals page places them at, or two items with different dates, or a mononym the summary could not settle); the rest reuse staged ids (match by name + birth date). Liverpool and Chelsea men (Club World Cup finals) are in the event notes only. `seasons/2019..2022/squads.json` for the five finals clubs (flagged as not full squads). No staged placeholder was re-dated (an existing `dudu-1865` is a 1968 man, so no staged 1865 placeholder is reused for a dated man).

## Flags
- Country of every new man = the club's or national team's country: the finals pages do not print nationality (foreigners at Flamengo, Palmeiras and River Plate, for example Pablo Marí, Arrascaeta, Viña, Piquerez, Gustavo Gómez, Borré, De la Cruz, carry the club's country). A nationality pass (Wikidata P27) is the first next step.
- Wikidata rows are model-summarised: where a man's row for the finals club was not returned (e.g. Bruno Henrique, Gabriel Barbosa, Éverton Ribeiro, Rony, Everton, Alisson, Javier Pinola, Milton Casco, Léo Pereira, Hugo Moura, Vitor Bueno) he stays a placeholder rather than taking a row for another club. Same-label pairs with two dates for one club (Hugo Souza, Gabriel Batista, Paulo Díaz, Lucas Veríssimo, Jorginho) were not resolved.
- Libertadores 2019: the Grêmio v Palmeiras quarter-final is 2-2 on aggregate with Grêmio advancing (en: away goals); 2020: Liga de Quito v Santos 2-2 (Santos advanced, tiebreak not printed), Guaraní v Grêmio penalties not printed; 2021: the Fluminense v Barcelona and Atlético Mineiro v Palmeiras tiebreaks are not printed; 2022: the Flamengo v Deportes Tolima aggregate is not printed (legs 0-1 and 7-1 as printed). Borré's goal minute in the 2019 final is 14' (en) v 15' (es).
- Club World Cup 2020 and 2022: the finals (Bayern v Tigres, Real Madrid v Al-Hilal) were not read, so the edition rows are dated by the last South American match. The 2022 edition was played in February 2023.
- Sudamericana 2020, 2021 and Recopa 2020, 2022 line-up blocks are unlabelled or out of order on the pages; the XIs were assigned by the page reader from coaches, captains or substitution times (said in each note). Recopa 2022 XIs come from the es page. The Sudamericana 2019 semi-finals and the 2019-22 Sudamericana knock-outs are not staged.
- Copa América 2021 Brazil v Colombia (23 June): the venue and referee were cut off in the text read (printed as Estádio Olímpico Nilton Santos, Rio de Janeiro). 2019 Brazil v Paraguay quarter-final referee not printed.
- Brasileiro: title days are not printed (2019, 2021, 2022 year placeholders; 2020 uses the printed end of the competition period 25 February 2021).

## Not done (time ceiling)
- League champions 2019-22 other than the Brasileiro: Argentina, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela (no pages read).
- Clubs new to staging from club pages (none added: every finals club was already staged; Santos, Flamengo, Palmeiras, River, Athletico ids reused).
- Squads of the national sides and births for the Sudamericana/Recopa XIs.

## Next
1. R-307b: league champions 2019-22 with tables (the eleven leagues above) and pandemic one-liners, clubs from club pages.
2. R-307c: nationality (Wikidata P27) and birth pass for the 86 placeholders; Club World Cup 2020/2022 finals; Sudamericana 2019 semi-finals.

## Fold (R-307, 2026-12-03)
- `incoming/R-307/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 98 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 132 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2019/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2020/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2021/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2022/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `lautaro-martinez-1997` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leandro-paredes-1994` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `matias-vina-1997` differs from the top-level record (top-level kept, sources/notes merged)
