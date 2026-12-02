# R-265: South America 2007-10 (Libertadores, Club World Cups, Sudamericana finals, Recopa, Copa América 2007, league champions)

Validated: `python tools/data/staging.py validate --incoming R-265` -> 0 errors; `python tools/data/squad_age_check.py` -> 0 implausible.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Copa Libertadores 2007, 2008, 2009, 2010 (groups with date and venue town, knock-out legs; read in 100,000-character windows), Copa Sudamericana 2007 and 2008, Recopa Sudamericana 2007-2010, Copa América 2007, Campeonato de Primera División 2006-07 to 2010-11 (Argentina), Campeonato Paraguayo de Fútbol 2007, Waitakere United. en Wikipedia: 2007-2010 Copa Libertadores Finals (XIs), 2008 and 2010 Copa Libertadores (group-match gaps), 2007-2010 FIFA Club World Cup and final pages, 2009 and 2010 Copa Sudamericana, 2007 Copa América (+ final page), 2007-08 Uruguayan Primera División, Recopa Sudamericana, Waitakere United. pt Wikipedia: Campeonato Brasileiro Série A 2007-2010, Copa América de 2007 (shoot-out), Wikidata SPARQL (11 batches of 10-14 names, each about 420 characters, `p:P54/ps:P54`).
The fetch tool returns a model summary of each page, not raw text; every table was typed into scripts (`.scratch`, untracked) and recomputed in code (W+D+L = P, points = 3W+D, sum GF = sum GA).
Dead (404): en "2008-09, 2009-10, 2010-11 Uruguayan Primera División", es "Campeonato Uruguayo 2008-09 to 2010-11", es "Campeonato Paraguayo de Fútbol 2008, 2009, 2010", es "Primera División de Paraguay 2008". Not tried again.

## Counts (incoming/R-265)
- `era/events.json` 88: Libertadores 2007-10 (4 champion events with all 8 groups recomputed and 16 knock-out ties each with venues, shoot-outs and aggregates; 8 final-leg events with both XIs, benches, coaches, officials, cards); Club World Cup 2007-10 (4 champion events listing every match of the tournament as printed; the 4 finals with XIs; the 5 other matches of South American clubs: 2007 semi-final Boca Juniors, 2008 semi-final LDU Quito, 2009 semi-final Estudiantes, 2010 semi-final and third-place match Internacional); Copa Sudamericana finals 2007-10 (8 leg events); Recopa 2007-10 (8 leg events with XIs where printed + 4 champion events); Copa América 2007 (25 match events plus the final event with scorers, venues, referees, attendances, 1 champion event with the 3 recomputed group tables, the final with both XIs); league champions: Argentina 8 tournaments Clausura 2007 to Apertura 2010 (the 9th is Apertura 2006, staged by R-258), Brasileiro 2007-10, Uruguay 2007-08, Paraguay Apertura and Clausura 2007 and the 2007 final.
- `people.json` 223 new (109 with a Wikidata birth date, 114 placeholders 1865; nationality = club or national-team country); `seasons/2007..2010/squads.json` (the finals clubs, flagged as not full squads); `clubs.json` 1 (Waitakere United) + en/es histories.

## Flags (as printed, not corrected)
- Every final page prints line-ups under the wrong club headings; each is assigned by coach and scorers (flagged in each event).
- Libertadores 2007 final first leg attendance 50,993 (en) v 39,993 (es); second leg 51,851 v 53,952 on the same page. Group 7 Cienciano 3-0 Boca Juniors: date 4 April and Cuzco are matched from a cut-off row. 2007 Group 8 has no printed table (computed only).
- 2008: the Group 6 match Guadalajara 3-2 Santos (9 April) comes from the en page (es text cut off); the second-leg final is 3-1 for Fluminense with 5-5 aggregate and penalties 3-1 for LDU Quito (the page prints "after extra time").
- 2009: Palmeiras-Nacional quarter-final decision not read; semi-final legs from a fragment of the page; Groups 5-8 printed tables read in a later window equal the recomputed ones.
- 2010: Group 6 Monarcas Morelia 1-1 Banfield from the en page; the semi-final São Paulo v Internacional aggregate decision is not stated on the page text read.
- 2007 Club World Cup: the fetched bracket listed a quarter-final Boca Juniors 2-1 Waitakere United; Waitakere United had lost the play-off and the South American champion enters at the semi-final, so it is a reading error and not staged.
- Sudamericana 2007: es text prints aggregate 3-3 while the leg scores sum to 4-4 (Arsenal through on away goals). Sudamericana 2010 semi-final summary was internally inconsistent and the semi-finals are not staged. Copa América 2007: attendances and some referees differ between the en, es and pt pages (both are in the match notes; the Uruguay v Brazil semi-final shoot-out is 4-5, takers not staged).
- Brasileiro 2007 and 2008: the printed goal tables sum unequally (GF 1047 v GA 1048; 1035 v 1033) while each row GF minus GA equals the printed goal difference; flagged in the notes. 2010 Grêmio Prudente 28 points after a printed 3-point deduction.
- Argentina dates: tournament-level start and end dates are not on the season pages (year-certainty placeholders, 31 December); Apertura 2008 is dated 23 December 2008 (the play-off date).
- Births: the Wikipedia article URL cited for each dated man is built from his exact English label (the sitelink was not queried).

## Gaps (not reached in the time budget)
- League champions 2007-10 still missing: Argentina Apertura 2006 is R-258; Uruguay 2008-2010 (pages 404), Paraguay 2008-2010 (404), Paulista, Carioca, Chile, Colombia, Ecuador, Peru, Bolivia, Venezuela (none read).
- Libertadores/Sudamericana/CWC scorers of group matches; the Sudamericana semi-finals; Libertadores 2007 first-phase (none existed); club pages for the clubs named in the tables that are still without an id (not checked beyond finalists and champions, which are all staged except Waitakere United, now added).
- Births for the 114 placeholders: mononyms (Fábio, Gilberto, Dida...), names whose query returned no club match, and ambiguous ones (Cata Díaz has two birth dates on Wikidata; Carlos Eduardo and Omar Arellano/Enzo Pérez/José Calderón/Juan Díaz returned a different man). Same-man pairs to decide: Juan Salgueiro (Estudiantes 2009) / Juan Manuel Salgueiro (LDU 2010), Claudio Morel / Claudio Morel Rodríguez, Paul Aguilar / Paúl Aguilar, Néicer Reasco spellings, Andrezinho / Andrézinho, Jesús Datolo / Dátolo.

## Next (ideas)
1. Uruguay 2008-2010 and Paraguay 2008-2010 with other page titles (es "Primera División de Uruguay 2008-09"/"Torneo Apertura 2008" style), then Chile, Colombia, Ecuador, Peru, Bolivia, Venezuela champions 2007-10 (R-243 method) and the Paulista/Carioca tables.
2. Wikidata births for the remaining 114 placeholders of this batch.
3. Copa Libertadores and Sudamericana 2007-10 knock-out scorers and the 2009/2010 Sudamericana semi-finals.

## Fold (R-265, 2026-12-02)
- `incoming/R-265/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 223 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2007/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2008/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2009/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
