# R-255: South America 2003-06 (Libertadores, Intercontinental, Club World Cup, Copa América 2004, Sudamericana finals)

Validated: `python tools/data/staging.py validate --incoming R-255` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2003, 2004, 2005, 2006 (groups with dates and venue towns, knock-out legs with venues; read in 100,000-character windows). en Wikipedia: 2003-2006 Copa Libertadores Finals (XIs, officials, cards), 2003 and 2004 Intercontinental Cup, 2005 FIFA Club World Championship (+ final page), 2006 FIFA Club World Cup (+ final page), 2004 Copa América, 2003-2006 Copa Sudamericana (+ 2006 Finals), Recopa Sudamericana. pt Wikipedia: São Paulo Futebol Clube (first 100,000 characters). The fetch tool returns a model summary of each page, not raw text; every table was typed into scripts (`.scratch`, untracked) and recomputed (W+D+L = P, points = 3W+D, sum GF = sum GA).
Dead: none hit. Not read: Wikidata (births), league season pages (see Gaps).

## Counts (incoming/R-255)
- events 69: Libertadores champion events 2003-06 (every group match with date and venue town, every knock-out leg with venue, shoot-outs, ties computed; all 33 group tables recomputed equal the printed ones); 8 final-leg events with both XIs, coaches, benches, officials, cards; Intercontinental Cup 2003 (Milan v Boca Juniors, Yokohama, penalties 3-1) and 2004 (Porto v Once Caldas, 0-0, penalties 8-7) with XIs; FIFA Club World Championship 2005 and 2006 (12 matches + 2 champion events; the finals São Paulo 1-0 Liverpool and Internacional 1-0 Barcelona with XIs); Copa América 2004 (26 match events with scorers, venues, referees, attendances, shoot-outs + a champion event with the 3 recomputed group tables); Copa Sudamericana finals 2003-06 (8 leg events); Recopa 2003-06 (4 thin events, year-certainty dates).
- people 169 new placeholders (1865; nationality = club country), clubs 1 (São Paulo FC, `sao-paulo-futebol-clube`) + 1 ground (Morumbi) with en/es/pt histories, squads 2003-06 for the finals clubs (flagged as not full squads).

## Flags (as printed, not corrected)
- 2003 Libertadores: the en page's group grids differ from the es page in some scores (e.g. Deportivo Cali v Emelec 2-1 en, 1-0 es); the es page matches its printed table and is used. Knock-out first/second legs of Cerro Porteño v Medellín and Pumas v Cobreloa are printed in a different order on en and es; es used. 2006 Round of 16 Estudiantes (LP) v Goiás ends 3-3 on aggregate with no shoot-out printed; Estudiantes appear in the quarter-finals (tie-break not stated on the page).
- 2004: nine groups; the es page says 18 first/second-placed sides were drawn and the round of 16 holds 16; qualification is not claimed in the notes.
- 2005 final second leg: es page and en infobox 14 July, en match summary 24 July (14 July used).
- Final pages print line-up blocks under the wrong club headings (every final); blocks are assigned by coach, scorers and nationality.
- Intercontinental 2004: Diego's card record is unclear (one yellow listed, a yellow-red at the shoot-out). Club World Cup 2006: Márquez listed under both América and Barcelona in the goal tables.
- Copa Sudamericana 2005 second leg: the page does not label which side each scorer belongs to.
- Recopa page prints no per-leg data; 2006 "4-1 on points" wording unresolved.

## Conflicts and unsure
- Common-name men reused by a single staged namesake (not checked against club pages): see ids in people notes; André Luís (`andre-luis-1865`), Luis Perea, Carlos Alberto, Fernando Morientes, Clarence Seedorf reuse staged placeholders.
- Juan Carlos González and Luis García were NOT reused (the staged namesakes are other men); new placeholders `juan-carlos-gonzalez-once-caldas-1865`, `luis-garcia-liverpool-1865`.
- Pepe Reina printed as Pepe Reina (a staged José Manuel Reina may exist as another id).

## Gaps (not reached in the time budget)
- Wikidata births: 6 batches of 9-12 names (each query about 450 characters; human, exact en label, enwiki sitelink, club in his club list) gave 54 births (`proposed/staging_corrections.json`, 108 rows: born + confidence, `applied: false`). Not dated: no row or two dates (Fabiano Eller 1977-11-16 / -19), club check failed (Samuel Vanegas: Wikidata's man lists only FC Barcelona and Junior; Pablo Álvarez 1997 FC Karpaty Lviv), a first query returned no row for Fabián Vargas, Xavi, Fabão, Josué, Lenílson, Diego Arango, Édgar Cataño, Jorge Agudelo, and every mononym or not-queried man (about 110 placeholders remain).
- Same-man pairs to decide (probable, not applied): Iarley (certain, `proposed/dedupe.json`: staged once per club), Rubén Velásquez / Rubén Velázquez (Once Caldas, two spellings on the pages), Jefrey Díaz / Jeffrey Díaz, Willy / Wilfredo Caballero, Raúl Cascini / Alfredo Cascini (the 2004 final page prints "Alfredo Cascini"); the two Renan ids (São Paulo 2005 bench, Internacional 2006 bench) are different clubs and not asserted to be one man.
- League champions 2003-06 with tables (Argentina Apertura/Clausura, Brasileiro, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela) and the clubs they need.
- Copa América 2004 line-ups (not printed on the page); Libertadores group/knock-out scorers; the Copa Sudamericana semi-final legs; Recopa leg data.

## Next (ideas)
1. League champions 2003-06 from es/pt season pages (R-243 method) with the clubs those tables name.
2. Wikidata births for the 169 placeholders of this batch (club check, batches under 2000 characters).
3. Libertadores/Sudamericana clubs without ids (Paysandu is staged twice, Fénix, Maracaibo, Santo André, Rocha, Sydney FC, Auckland City, Jeonbuk): club pages with en + es + pt histories.

## Fold (R-255, 2026-12-02)
- `incoming/R-255/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 69 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 169 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 108 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2003/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2004/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2005/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2006/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `text/pt/history.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - text/en/history.json: club `sao-paulo-futebol-clube` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `sao-paulo-futebol-clube` differs (the longer text kept, sources unioned)
  - text/pt/history.json: club `sao-paulo-futebol-clube` differs (the longer text kept, sources unioned)
