# R-112: the 1930 World Cup (Uruguay), the 1928 Olympic football tournament and FIFA's host decisions

Validated: `staging.py validate --incoming R-112` -> 0 errors.

## Sources read
Worked (fetch tool, no block): en Wikipedia "Football at the 1928 Summer Olympics" and its "Men's team squads" page; "1930 FIFA World Cup", "1930 FIFA World Cup squads", Groups 1-4, "knockout stage", "final", "qualification"; "FIFA Congress", "History of the FIFA World Cup"; Estadio Centenario, Estadio Gran Parque Central, Estadio Pocitos; John Langenus; CR Vasco da Gama, Colo-Colo, Club Olimpia, Alianza Lima, Universitario de Deportes; es Wikipedia "Copa Mundial de Fútbol de 1930"; pt Wikipedia "Copa do Mundo FIFA de 1930"; Wikidata SPARQL (query.wikidata.org, fetch tool, exact es label + footballer) for 36 Argentine/Uruguayan men.
Dead: pt Wikipedia page on Brazil's 1930 team (404; not retried). The en Wikipedia pages are long and the fetch tool cut them at 100,000 characters; Olympic first-round, quarter-final and semi-final line-ups were not on the part read.

## Counts (incoming/R-112)
clubs 5 (Vasco da Gama, Colo-Colo, Olimpia of Asunción, Alianza Lima, Universitario de Deportes); grounds 2 (Estadio Centenario, Estadio Pocitos); people 248 new (247 squad men + John Langenus; 17 existing staged men reused); events 44 = 19 Olympic matches (incl. 3 consolation) + 1 Olympic tournament summary + 2 FIFA congress decisions (Amsterdam 1928, Barcelona 1929) + FA rejection 18 Nov 1929 + entry deadline 28 Feb 1930 + Estadio Centenario opening + 15 group matches + 2 semi-finals + the final + 1 tournament summary; squads: 1928 11 entries, 1930 32 entries (calendar-year seasons); en + es histories for 5 clubs and 3 people (Langenus, Lucien Laurent, Stábile); proposed/staging_corrections.json 2 (Parque Central note, Tejera birth), proposed/dedupe.json 3 (Héctor Castro and Nilo certain, Víctor Morales probable).
All 18 World Cup matches carry referee, linesmen where printed, attendance, scorers with minutes and both XIs (the group-stage pages print XIs for all 15 matches; semi-finals and final too). Of the Olympic matches only the final replay has XIs (the pages read give no others); the Spain matches of 1928 were already staged (R-108) and were not repeated.
Existing staged ids reused (17): Mazali, Médici, Campolo, Tarasconi, Tejera, Batignani, H. Scarone, Elgueta, Andrade, Nasazzi, Bidoglio, Arispe, Cea, Petrone, S. Urdinarán, Poirier, Saldombide.

## Conflicts and unsure
- Amsterdam congress date: the brief said 28 May 1928; es and pt Wikipedia both say 26 May (used). Barcelona 18 May 1929 is from pt Wikipedia only (en and es give the year). Vote counts: es says 25-5 for a separate professional tournament; no vote count for the host choice.
- Estadio Gran Parque Central opening: 25 May 1900 (infobox) v 25 March 1900 (text); staged `parque-central-montevideo` is the same ground, enriched by a correction rather than a second record. Centenario 1930 capacity 90,000 (World Cup pages) v 60,235 today.
- 1930 attendances: the page prints 18,306 for both Yugoslavia-Bolivia and United States-Paraguay on 17 July (one is probably a slip); the final 68,346 (details) v 93,000 (lead). France-Mexico lists the French manager as 'Jacques Caudron' (elsewhere Raoul). Final kick-off 12:45 per the final page; the group pages give local times in 'UYT' (UTC-3:30).
- XI layout: the Wikipedia pages mislabel which XI belongs to which team in several matches; each XI was assigned by manager and known squads. Uruguay's third-place/fourth-place finish: the page says United States third, Yugoslavia fourth, disputed (no match played).
- Births: Nasazzi 24 May 1901 (staged; Wikidata, 1928 page) v 24 March 1901 (1930 page); Saldombide staged 18 Mar 1905 v 26 Oct 1903 (1930 page); Píriz: 1930 page 17 Jun 1905 (Conduelo, Wikidata 17 Jul 1905) v 1928 page 'Juan Piriz, 17 May 1902' (read as the same man); Tejera 22 Jul 1899 (squads pages, correction proposed) v Wikidata also 27 Sep; Muttis 12 Mar (squads) v 31 Aug 1899 (Wikidata); Ferreira 22 Oct 1905 (squads; Wikidata also 20 Oct).
- Squad pages: 1928 Uruguay squad has 22 men but its Petrone row has no number in the part read; the Olympic Argentina squad prints Helman without a birth (1865 placeholder). Paraguay men Saguier Carreras, Chamorro, Florentín, Ortega, Rivera and Bolivia's Noya have no birth (placeholders); Rodríguez 'Nue' (Peru) is printed so.
- Nationality: core has no `yugoslavia` country, so the 17 Yugoslav men and the Yugoslav match scopes use `serbia` (noted on each man). Mexico, Bolivia, Peru, Romania, Paraguay, Egypt are core countries.
- Club mapping: Uruguay's Peñarol = staged `curcc`; the French 'RC Paris' = staged `racing-club-de-france`; Racing (Argentina, Avellaneda) = `racing-club-avellaneda`. Chile's 'Everton' and 'Rangers', Uruguay's 'Olimpia', 'Racing Club', Miramar Misiones, Liverpool, Capurro, Central Español, and Mexican/Yugoslav/Romanian/US/Belgian clubs other than those listed have no club record, so no squad entry (men are in people.json).
- Hector Castro: staged `hector-castro-1865` (Nacional placeholder) merged into `hector-castro-1904` by proposed/dedupe.json (certain); `victor-morales-1865` (Chile 1924) probable into `victor-morales-1905`.

## Gaps
- Olympic 1928 line-ups for 18 of 19 matches; Uruguay's and Argentina's earlier-round XIs; first final (1-1) XIs; 1928 squads of the other 15 teams.
- Referees of the 1930 matches other than Langenus are named in event notes only (Lombardi, Tejada, Rêgo, Saucedo, Christophe, Warnken, Macías, Balvay, Mateucci, Vallarino) - no person records.
- Brazil's 1930 men are staged under their single names (Araken, Preguinho...); full names not read (pt page 404). Nilo is staged twice (nilo-1903 new, nilo-murtinho-braga-1903 existing, same birth): merged by proposed/dedupe.json (certain).
- Squads for clubs with no record (Mexico, USA, Yugoslavia, Romania, Bolivia, Paraguay's other clubs, Sochaux, Atlante...); Estadio Centenario 1930 rent/ownership; Gran Parque Central rebuilt 1930 details.

## Next
1. 1930 World Cup squads' clubs: Sochaux, Atlante, Marte, Club América, OFK Beograd, BASK, Juventus București, Oruro Royal, Bolívar, Anderlecht, Beerschot; Estudiantil Porteño, Sportivo Palermo, Sportivo Buenos Aires.
2. 1928 Olympic line-ups of the earlier rounds (Argentina 11-2 USA, Uruguay 4-1 Germany ...) via es/pt Wikipedia or football-reference pages, and the other 15 squads.
3. Copa América 1929/1935 and the Copa del Mundo's Uruguayan league 1930 (Uruguay's AUF/FUF season, Peñarol/Nacional 1930 champions).

## Fold (R-112, 2026-12-02)
- `incoming/R-112/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 44 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 247 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928/squads.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930/squads.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
