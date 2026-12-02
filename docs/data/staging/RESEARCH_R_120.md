# R-120: the 1934 World Cup (Italy) and the 1936 Berlin Olympic football tournament

Validated: `staging.py validate --incoming R-120` -> 0 errors.

## Sources read
Worked (fetch tool, no block): en Wikipedia "1934 FIFA World Cup", "... qualification", "... knockout stage" (all 17 matches with XIs, referees, assistants, attendances), "... squads"; "Football at the 1936 Summer Olympics" and its "Men's team squads" page; stadium pages (Stadio Nazionale PNF, San Siro, Renato Dall'Ara, Artemio Franchi, Luigi Ferraris, Giorgio Ascarelli, Benito Mussolini, Giuseppe Grezar, Olympiastadion, Poststadion, Mommsenstadion); Enrique Guaita, Luis Monti, Raimundo Orsi, Attilio Demaria, Vittorio Pozzo.
Dead: en Wikipedia "Football at the 1936 Summer Olympics - Men's tournament" (404, not retried). Wikidata was not used (the squads pages print births).

## Counts (incoming/R-120)
people 394 new (45 existing staged men reused); events 39 (17 finals matches incl. the Italy-Spain replay, host decision 9 Oct 1932, qualifying/Uruguay boycott note, US-Mexico qualifier 24 May 1934, tournament summary; 16 Olympic matches with scorers, the Peru-Austria walkover affair, the gold-final XIs event, tournament summary); grounds 10 (Rome, Milan, Bologna, Florence, Naples, Turin, Trieste, Olympiastadion, Poststadion, Mommsenstadion; Marassi and Gesundbrunnen reused); squads 1934 (50 clubs) and 1936 (17 clubs) for staged clubs only; proposed/staging_corrections.json 4 (notes on Monti, Orsi, Pozzo, Langenus); en+es histories for Guaita and Demaria.
Every 1934 match carries both XIs (page order GK, RB, LB, RH, CH, LH, OR, IR, IL, OL, CF), referee, assistants, attendance, scorers with minutes, managers. Olympic matches: scorers/referees/attendances only (no XIs on the page) except the final.

## Conflicts and unsure
- Czechoslovakia is staged as `czech-republic` (no core country; proposal 8), with a note on each man and event. Daucik (Bratislava) may be Slovak; no birthplace read.
- XI blocks on the knockout page are sometimes mislabelled; each XI was assigned by manager and squad. The Hungary XI of the Austria-Hungary quarter-final was assembled from two fetch chunks.
- Capacities are the 1934 World Cup page's; stadium pages disagree (Genoa 30,000 in 1934 v 36,703; Turin 28,140 v 65,000 standing; Florence 47,290 v 47,282/24,786). No coordinates read, so none given.
- Peru-Austria 1936: the page says three of five Peru extra-time goals were disallowed but lists four Peru goals; the decision date is not given (11 Aug = the rescheduled replay date used). Semi-final prose vs match boxes differ on scorers (boxes used).
- Argentine-born Italy men: Monti, Orsi (already staged as argentina), Guaita, Demaria staged `argentina`; Guarisi, Ferraris etc. `italy` (no birthplace read). Real Madrid 1934 is mapped to staged `madrid-fc` (same club, name until 1920); MTK is `Hungária` in 1934.
- Men without a printed birth (Egypt 9, Switzerland 4, USA Lynch) are 1865 placeholders; Argentine reserves with no birth were created as placeholders as well.

## Gaps
- Clubs not staged (Roma, Fiorentina, Napoli, Servette, Zamalek, Al Ahly, Sochaux, Ripensia, Sport Boys...): their men are in people.json without squad entries.
- 1936 Olympic XIs of every match but the final; Peru, Norway, Poland, Great Britain squads' club entries; Great Britain is scoped as `england`.
- 1934 referees as person records; stadium coordinates; the 1934 Czechoslovak/Italian domestic season context.

## Next
1. Clubs for the 1934/1936 men: Roma, Fiorentina, Napoli, Servette, Zamalek, Al Ahly, Ripensia Timisoara, Sport Boys, Lyn, Ruch Chorzow.
2. 1938 World Cup (France) with the same method (Italy's second title, Pozzo, Leonidas).
3. 1936 Olympic line-ups for the earlier rounds (Poland v Great Britain 5-4, Peru 7-3 Finland) via Polish/Norwegian Wikipedia pages.

## Fold (R-120, 2026-12-02)
- `incoming/R-120/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 394 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934/squads.json`: 50 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936/squads.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
