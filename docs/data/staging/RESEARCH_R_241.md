# R-241: South America 1999-2002 (Libertadores, Intercontinental, Mercosur/Merconorte/Sudamericana finals, Copa América 1999 and 2001, Wikidata births, Argentina and Brasileiro champions)

Validated: `python tools/data/staging.py validate --incoming R-241` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 1999, 2000, 2001, 2002 (groups, first 100,000 characters; knock-outs from the part after it); Campeonato de Primera División 1998-99, 1999-00, 2000-01, 2001-02, 2002-03 (Argentina, titles with "(Argentina)"). en Wikipedia: 1999 Copa Libertadores and Finals, 2000, 2001, 2002 Copa Libertadores Finals; 1999-2002 Intercontinental Cup (title "YYYY_Intercontinental_Cup"; the "(football)" titles 404); 1999, 2000, 2001 Copa Mercosur; 2000, 2001 Copa Merconorte; 2002 Copa Sudamericana; 1999 and 2001 Copa América. pt Wikipedia: Campeonato Brasileiro 1999, 2001, 2002 Série A, Copa João Havelange, Associação Desportiva São Caetano. Wikidata SPARQL (query.wikidata.org, 14 batches of 3 to 14 labels, each query under 600 characters; human, exact en label, club label in the man's club list, enwiki sitelink). The fetch tool returns a model summary of each page, not raw text; every table was typed into scripts (`.scratch`, untracked) and recomputed (W+D+L = P, 3W+D, sum GF = sum GA).
Dead (404): en "(football)" Intercontinental Cup titles; es Campeonato de Primera División 1999-00 etc. without the "(Argentina)" suffix.

## Counts (incoming/R-241)
- events 88: Libertadores champion events 1999-2002 (every group match with venue town, groups recomputed and equal to the printed tables in all 32 groups, every round-of-16 to final tie with both legs, aggregates and penalties computed and checked against the next round); 8 final-leg events with both XIs; 4 Intercontinental Cups (Tokyo/Yokohama, both XIs, referees, cards); Copa Mercosur 1999, 2000 (three-match final), 2001 (semi-finals and final); Merconorte 2000, 2001; Sudamericana 2002; Copa América 1999 and 2001 (26 match events each with scorers, venues, referees, attendances, penalties, plus a champion event each with the recomputed group tables, all 6 equal to the printed ones; the 2001 event holds the Argentine withdrawal in one neutral line as the page prints it); Argentina Clausura 1999 to Apertura 2002 (8 full 20-row tables); Brasileiro 1999, 2001, 2002 Série A (first-stage tables, finals) and 2000 Copa João Havelange (Módulo Azul table, header facts).
- people 169 new placeholders (1865; nationality = club country, not printed). 95 of them carry a Wikidata birth in `proposed/staging_corrections.json` (190 rows: born + confidence), club check done in the same query. `proposed/dedupe.json` 9 rows: 1 certain (Paulo Sérgio, same name and date as the staged man), 8 probable (Óscar Córdoba, spelling variants such as Julio Enciso / Julio César Enciso).
- squads 1999-2002: the XI clubs of the finals and Intercontinental Cups (Deportivo Cali, Palmeiras, Boca Juniors, Cruz Azul, Olimpia, São Caetano, Manchester United as `newton-heath`, Real Madrid as `madrid-fc`, Bayern), each flagged as not a full squad.
- clubs 1 (São Caetano, `associacao-desportiva-sao-caetano`), 1 ground, en + es + pt history.

## Flags (as printed, not corrected)
- Argentina: Clausura 1999 Colón (printed 23, 3W+D = 26; three points deducted per the page) and sum GF 488 against GA 489; Apertura 1999 San Lorenzo, Vélez, Instituto, Belgrano 3 points each; Clausura 2000 Boca Juniors and Lanús 3 each; Clausura 2001 Los Andes 3 points.
- Libertadores: 1999 en page group table and es page tables agree; Liga de Quito appears as "LDU Quito" in the round of 16 in the same event. Finals: attendance/minute disagreements between the en and es pages are kept in the event text (1999 first leg 46,000 v 37,000; 2000 second leg 75,000 v 69,195; 2001 first leg 115,000 v 110,000, goal 85' v 79'; 2002 first-leg kick-off 21:45 v 20:45). 2002 Cobreloa v Olimpia (23 April) was suspended at 1-1 and awarded 2-0; scorers of the goals not on the page. The fetch summaries of the es knock-out sections sometimes inferred goal sides, so scorers are staged only for the finals.
- Copa Mercosur 2001 final penalty lists have six names a side on the page and do not reconcile to 4-3; Merconorte 2001 shoot-out lists are unlabelled and do not give the printed 1-3.
- Intercontinental Cup 2000: some substitute minutes not printed; 2001: Alou Diarra without entry minute.

## Conflicts and unsure
- Óscar Córdoba: Wikidata prints 1970-03-02 and 1970-02-03; the staged man (R-230) has 1970-02-03; the new placeholder is not dated.
- Left undated (two Wikidata dates or no row): Javier Villarreal, José Amarilla, Néstor Isasi, Mauro Caballero, Óscar Miñambres, and every mononym or man with no exact-label row (Marcos, Zinho, Alex, Júnior, Rogério, Galeano, Pena, Euller, Oséas, Neném, Russo, Daniel, Dininho, Adãozinho, Robert, Somália, Ailton, Anaílson, Serginho, Marlon and others; Cruz Azul's José Hernández, Carlos Pérez, Juan Palencia, Julio Pinheiro, Norberto Ángeles, Omar Rodríguez, Oscar Pérez).
- Reused ids: two-token names with a single staged namesake were reused (e.g. Roberto Carlos, Zinedine Zidane, Fernando Morientes); common-name men may be wrong.
- Chiqui Arce (Intercontinental 1999) and Francisco Arce (Libertadores finals) are kept as two ids; the dedupe row is probable.
- Copa América final line-ups and assistant referees are not printed in the part of each page read; 1999 Brazil v Chile fog stoppage is as summarised by the fetch tool (not checked in the original text).
- Brasileiro 2000: the page text read does not reach the final-phase legs; the Vasco-São Caetano finals are not staged. Brasileiro 1999, 2001, 2002 quarter- and semi-finals not staged (bracket unreadable in the fetch result).

## Gaps (not reached in the time budget)
- League champions 1999-2002 for Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela (none staged); Brasileiro 2000 final phase.
- Clubs new to staging for those leagues; Libertadores group/knock-out match scorers; final-leg XIs for Copa Mercosur/Merconorte/Sudamericana (not printed).
- Wikidata second pass for the left placeholders (Spanish/Portuguese full names).

## Next (ideas)
1. Paulista, Carioca and the eight small national leagues 1999-2002 from es/pt season pages (same page patterns as R-238), with the clubs they need.
2. Brasileiro 2000 final phase from the Copa João Havelange page after character 200,000 or the 2000 Série A page, plus the 1999-2002 Argentine relegation play-offs.
3. Wikidata second pass with full names for the left placeholders of R-232, R-235 and R-241.

## Fold (R-241, 2026-12-02)
- `incoming/R-241/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 169 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 190 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1999/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2000/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2001/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
