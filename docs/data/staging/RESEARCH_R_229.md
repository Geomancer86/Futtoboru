# R-229: South America 1991-94 follow-up to R-226 (placeholder births, clubs, league tables)

Validated: `python tools/data/staging.py validate --incoming R-229` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
Wikidata SPARQL (query.wikidata.org, fetch tool; 7 batches of 8 to 12 labels, each query under 600 characters, Wikipedia article and the club list returned with every row). es Wikipedia club pages: Colegiales (Paraguay), Coquimbo Unido, Deportes Concepción, Caracas FC, Deportivo Táchira, Universidad de Los Andes FC, Valdez Sporting Club, Club San José (Oruro), Club Sport Marítimo de Venezuela (La Guaira); pt Wikipedia: Criciúma Esporte Clube. es Wikipedia season pages: Primera División de Chile, Campeonato Ecuatoriano, Campeonato colombiano, Campeonato Descentralizado (Peru), Campeonato Paraguayo, Primera División de Bolivia, 1991-94; en Wikipedia Uruguayan Primera División 1991-94; pt Wikipedia Campeonato Carioca 1991-94. The fetch tool returns a model summary of each page, not raw text; every table was recomputed in code.
Dead / not found: es pages for Minervén (three titles tried), Campeonato Uruguayo 1991-94 and Primera División de Uruguay 1991 on es Wikipedia (404; the en pages were used).

## Counts (incoming/R-229)
- (a) 52 `staging_corrections` rows (kind person, field born) for the R-226 placeholders, each with the Wikidata row whose club list holds a club the man's staged R-226 squad places him at; the Wikipedia article is cited. 16 stay placeholders (below). No `dedupe.json` rows: the name check (accent-insensitive, then last name + first-name prefix) found no staged dated man with the same name whose club fits (Luis Pérez b. 1906 Mexico and Félix Torres b. 1922 Ecuador do not fit; Andoni Goikoetxea b. 1956 is a different man from Jon Andoni Goikoetxea b. 1965).
- (b) clubs 10 (criciuma-esporte-clube, colegiales-lambare, coquimbo-unido, deportes-concepcion, caracas-fc, deportivo-tachira, universidad-de-los-andes-fc, valdez-sporting-club, club-san-jose-oruro, club-sport-maritimo-de-venezuela), grounds 9, en + es histories for all, pt for Criciúma. R-226's squads name none of them (squads cover only the nine XI clubs), so no squad rows. All other Libertadores group clubs of 1991-94 were already staged (Barcelona = barcelona-sc, Bella Vista = bella-vista-montevideo, Defensor Sporting = defensor-montevideo, Olimpia = olimpia-asuncion, Universitario = universitario-de-deportes, Palmeiras = athletica-das-palmeiras-sao-paulo, Corinthians = sport-club-corinthians-paulista).
- (c) 31 `staging_corrections` rows (kind event, field notes) that append the season tables to the R-226 champion-line events (Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, 1991-94; 105 tables), plus one new event for the Peru 1994 champion (Sporting Cristal; runner-up Alianza Lima), which had no line.

## Checks in code
Every table: W+D+L = P, points = 2W+D, sum GF = sum GA; flags are written in the event note after each table, never silently fixed. Flag families: fractional bonus points in the Colombian, Ecuadorian and Paraguayan stage tables (the page prints decimals); Bolivia 1991 Chaco Petrolero (9 v 7) and Independiente Petrolero (7 v 11), 1992 San José, 1994 group sums; Carioca 1992 Itaperuna (0 v 5), Americano and Itaperuna in the Taça Rio, 1993 América de Três Rios (-7 as printed), 1994 group sums; Colombia 1993 Cúcuta Deportivo (W+D+L = 41, P = 44); Ecuador 1993 and 1994 hexagonal sums; Peru 1991 Regional I Zona Metropolitana (GF 159 v GA 184), 1994 Sporting Cristal (53 v 51); Uruguay 1994 Peñarol and Nacional (points 14/34 and 11/28 against 18/38 and 15/32 by 2W+D). These are source or summary slips of the page read, not corrected.

## Conflicts and unsure
- Paraguay 1991 (page read under the 1991 title): the first and second stage tables print only played and points; champion Sol de América over Cerro Porteño (matches the R-226 line).
- Peru 1991: the page was cut at 100,000 of 146,779 characters, so the Final Nacional and cumulative tables are unread; only Zona Metropolitana and the liguillas are staged.
- Valdez: infobox city Durán, text Milagro. Caracas FC and Táchira ground opening dates are not staged (the page contradicts itself or repeats the founding date). Universidad de Los Andes FC (Mérida) is not Estudiantes de Mérida (its rival); the Spanish Libertadores 1992 page links the group name to ULA FC, once to Unión Local Andina.
- Wikidata labels with two rows of different dates (Luis Pérez 1961/1964 at Colo-Colo and Universidad Católica, Raúl Cardozo 26/28 October 1967, Rodrigo Barrera 30 March/30 October 1970, Cristian Domizzi 9 June/9 July 1969) stay placeholders; so do rows whose club list lacks the staged club (Juan Carlos Peralta, Gustavo Raggio, Antônio Carlos, André Luiz, César Castro, Jorge Villalba, Julio Zamora, Marcos Adriano) and men with no row (Alfredo Berti, Claudio Husain, Fabián Fernández, Leonel Herrera).
- Same-man check by club only: a Wikidata row of the same name whose club list holds the staged club (e.g. the Chilean Andrés Romero b. 1967, not the Argentine b. 1989; Sergio Vázquez b. 1965 Argentina, not the Uruguayan b. 1972).

## Gaps
- Minervén (Venezuela, Libertadores 1993-94): no page found. Libertadores 1991-92 group-match dates and scorers (task d of the batch row) not done in this run.
- Peru 1991 Final Nacional table; Uruguay tables of the 1991-93 Apertura/Clausura (the en pages print one league table); the Carioca 1993-94 Taça Rio tables and finals' scores are as the pages print them.

## Next (ideas)
1. Libertadores 1991-92 group matches from es pages; Minervén from another page title.
2. Wikidata for the 16 remaining placeholders by their Spanish or Portuguese label.
3. Copa América 1991 and 1993 line-ups.

## Fold (R-229, 2026-12-02)
- `incoming/R-229/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 83 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
