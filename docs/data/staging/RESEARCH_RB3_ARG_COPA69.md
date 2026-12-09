# RB3-ARG-COPA69: Copa Argentina 1969 and 1970

Adds to COPA-ARG-R (already folded: entrant lists and bracket scores in `proposed/copa_argentina_1969_70_COPA-ARG-R.json`).
New here: per-leg dates and venues, penalties, the 1969 regional preliminary, the 1970 round of 16 onward with dates, the rules, the 1970 answer.

## Files
- `results_copa_argentina_1969-70.csv`: 143 match rows, one per leg (home first as RSSSF prints it; `venue` = the bracketed place RSSSF prints, may be host town). `conf=` is in `note`.
- `competitions_copa_argentina_1969-70.json`: the core `copa-argentina` record with `replaces: true`, notes extended with rules, dates, final, 1970 outcome.
- `proposed/new_clubs.json`: 2 clubs with no id (`-ar-unresolved`): General San Martin (Formosa), Talleres Juniors (Rawson).

## Sources (each fetched with the fetch tool, summaries; page text is data)
- https://rsssf.org/tablesa/argcup69.html and argcup70.html (all match lines quoted by the fetch; accents garbled)
- https://es.wikipedia.org/wiki/Copa_Argentina_1969 and _1970 (format text, dieciseisavos tables, final)
- AFA "Cronicas y Estadisticas" 1969 (168 pp) and 1970 (163 pp) PDFs on historical-lineups.com, searched locally for "copa": no cup printed (1969 one hit, Estudiantes splitting effort with the Copa Libertadores; 1970 none). No line-ups staged.
- No English Wikipedia page read (not needed; nothing new expected).

## Format and rules
- Two legs in every round, neutral/hosted venues in 1969, aim: one place in the Recopa Sudamericana (1970 edition; 1971 edition for the 1970 cup).
- Tie-break: penalties after a level aggregate (1969 Colon-Huracan quarter, 3-3, pens 3-2; 1970 Velez v Argentinos del Norte pens 4-3, Newell's v Los Andes pens 4-2, All Boys v Atlanta pens 4-2, Lanus v Palmira pens 4-3). No away-goals rule, no replay printed.
- RSSSF 1969 prints the first two knockout rounds as "groups A-H" of four clubs: each group is two two-legged ties (es wiki dieciseisavos) and a two-legged tie between the winners (es wiki octavos). The earlier COPA-ARG-R note "RSSSF differs: groups" is therefore a presentation difference, not a different competition; scores agree.
- 1969 shape: regional preliminary (RSSSF only, 4 regions, 20 legs Dec 1968-Jan 1969), 32 clubs: 5-10 Feb (16 ties), 12-20 Feb (8), QF 9-13 Jul, SF 16-20 Jul, final 23/27 Jul at El Gasometro. The preliminary names Patronato, Chaco For Ever, General San Martin (Formosa), Pacifico (Neuquen), Estudiantes (San Luis), Independiente (Trelew), Talleres Juniors, Sol de Mayo besides the 12 invited; which preliminary clubs reached the 32 is not printed (Zapla, Guarani, Tesorieri, All Boys played on, so each region's winner probably advanced; inference, not staged as fact).

## Entrants and routes
Same lists as COPA-ARG-R (1969: 19 Primera + Almagro (Primera B 1968 champion) + 12 invited; 1970: 18 Primera + Ferro + 13). Ids used: Primera and invited ids from core/staging (see CSV). Differences from the earlier lane: Americo Tesorieri played its home ties at La Rioja grounds (Estadio Liga Riojana, Estadio de Vargas) and the preliminary was "La Rioja" and "Catamarca" places; core id `americo-tesorieri-catamarca` kept; `tesorieri-la-rioja` exists in staging (possible same club, left for the PM). League names of the interior sides are not printed anywhere read.

## Results
- 1969 ties staged: 32 rows round of 32 (16 ties, sourced), 16 rows round of 16 (8 ties, unverified: RSSSF only), 8 QF rows and 4 SF rows (sourced, two sources), final 2 rows, 20 preliminary rows (unverified).
- Final: Atlanta 1-3 Boca Juniors (23 Jul), Boca Juniors 0-1 Atlanta (27 Jul), both at El Gasometro (San Lorenzo's ground). Boca champion 3-2 on aggregate. DIFFERS: es wiki prints the second leg 1-0 (orientation) yet an aggregate 2-3, which only fits RSSSF's 0-1. Scorers, referee and line-ups: printed by neither page (the 1969 AFA PDF has no cup).
- 1970 ties staged: 32 rows round of 32 (16 ties, sourced), 16 rows round of 16 (8 ties, RSSSF raw lines read by two lanes), 8 QF rows, 4 SF rows (2 marked differs: RSSSF prints "aet" on both second legs although those aggregates were not level; unexplained), final first leg.
- No tie without a printed result was found; the only unplayed match is the 1970 final's second leg.

## 1970: why unfinished
Final first leg: San Lorenzo 2-2 Velez Sarsfield, 3 March 1971, at Atlanta (RSSSF; es wiki gives the date, no venue or scorers). es wiki: "La revancha nunca se jugo al no acordarse fecha y tras varias postergaciones, por lo que el torneo quedo inconcluso." RSSSF: "The second match was never played", no reason. It got as far as the final; the cup shows no champion. Any link to the Recopa Sudamericana 1971 or to the AFA calendar is not printed.
Date note: COPA-ARG-R said RSSSF dates the 1970 second round "March 1971"; the RSSSF lines read now give 11-15 March 1970 (the 1971 dates are the semi-finals in Feb and the final in March), consistent with es wiki.

## Gaps and next
- Goalscorers, line-ups, referees and attendances of every tie (neither page nor the AFA PDFs print them).
- Interior clubs' leagues and which preliminary clubs were not invited; Wikipedia club pages for Lipton, Guarani, Zapla.
- Next: Argentine press (El Grafico 1969 issues) if reachable; Recopa Sudamericana 1970/1971 for the qualification of Atlanta.

## Fold (RB3-ARG-COPA69, 2026-12-09)
- `incoming/RB3-ARG-COPA69/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/competition_copa_argentina_1969_70_RB3-ARG-COPA69.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/new_clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): the core-shaped copa-argentina record (`replaces: true`) stays a proposal in proposed/competition_copa_argentina_1969_70_RB3-ARG-COPA69.json: on research copa-argentina is a staging record, not core, so a replaces row would fail the validator; the PM merges its notes/abandoned/suspended fields at promotion.
