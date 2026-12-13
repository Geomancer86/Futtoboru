# RB3-ARG-MZA-CBA: Mendoza "Torneo de los 4" 1968-72 and Liga Cordobesa 1966-72

Files: `mendoza_torneo_de_los_4_1968-72_RB3-ARG-MZA-CBA.csv` (119 rows: 40 entrants, 79 matches; all `sourced`), 14 Cordoba rows appended to `regional_members_1967-72_RB3-ARG-REG67B.csv`.
Mendoza source: RSSSF `arg-mendoza68`..`72` (Pablo Ciullini, from Los Andes), read raw: printed tables, dates, scores, penalty counts. The earlier fetch-and-summarise reads got the URLs wrong (`arg-mendoza1968` 404s; the pages are `arg-mendoza68.html`).

## Q1 Mendoza: settled
- **The year question is solved.** The Torneo de los 4 of year N is played mid-year N (June-July) and its winner plays the Liga champion of year N-1: 1968 IR (champion 1967) beat Argentino 1-0, 0-0; 1969 San Martin v Godoy Cruz (champion 1968) 1-1, 2-2, pens 8-7; 1970 Gimnasia (champion 1969) beat San Martin 0-0, 1-0; 1971 San Martin v IR (champion 1970) 0-0, 2-1 aet. RSSSF is right. Los Andes is wrong on one point only: Godoy Cruz (1968 champion) was NOT the champion who had to qualify in 1968; it lost a Torneo de los 4 semifinal 2-3 to Palmira that June. The champion is exempt from the four and waits for the final.
- **Entrants:** the top 4 of the Liga table after round 15 (1968, 1969), after round 18 (1971), or the top 2 of each zone (1970), leaving out the previous champion. Goal difference broke ties (Palmira over Huracan LH 1968, San Martin over Palmira 1969). Round-robin of 4 in 1970 and 1971, knockout of 4 in 1968-69.
- **A second Torneo de los 4 each year** (Nov 1968, Oct 1969, Sep 1971; "Copa Argentina" classification, for the national place of the NEXT season in 1971): entrants are the next best of the final table, champion exempt. 1971: San Martin beat champion Andes Talleres 1-0, 0-0 for the Nacional 1972. 1968 and 1969 versions fed a "Copa Argentina" (GC beat Maipu 3-2 Nov 1968; Palmira beat champion Gimnasia on pens Oct 1969); the 1970 Torneo de los 6 (Nov 1970) says "Copa Argentina 1971 was never played".
- **1972: Torneo de los 6** (places 2-7 of the table, Sep): Argentino won it, then lost the final v champion IR after two replays (1-1, 0-0; 0-2, 1-0; 1-1, 0-2): IR to the Nacional 1973.
- **Confidence:** all rows `sourced` as printed tables and scores (one source family, Los Andes via RSSSF; the Los Andes Godoy Cruz piece agrees on the structure). The 1970 IR-Godoy Cruz game was not played (n/p); Maipu-Andes (1970 T6) was suspended and the printed 1-0 kept.

## Q2 Cordoba: partly settled
- **Champions** 1966-72 (Racing 67, Sp. Belgrano San Francisco 68, Talleres 69, Belgrano 70-71, Instituto 72; Instituto 66) from the LCF own list + es Wikipedia; 1966-69 `sourced`, 1970-72 `medium`. Runners-up `medium`. **No first-division club list or final table found anywhere online** (RSSSF has none for Cordoba; LCF PDF is a champions list only).
- **Route to the Regional/Nacional (es Wikipedia Regional pages, `medium`):** 1967 Racing and Instituto both in Regional group 3 (Racing lost the final to Chaco For Ever); 1968 only Belgrano (won the unbeaten "Torneo Clasificacion de la LCF", not the Oficial); 1969 Talleres beat Sportivo Belgrano 1-1, 1-0 in a Cordoba tie then Chaco For Ever; 1970 Talleres beat Belgrano 2-0, 1-0 ("Zona Cordoba"); 1971 Belgrano fixed place; 1972 direct place for the champion.
- **Not found:** the 1968 Clasificacion entrants, format and table. Hypothesis, `unsure`: the Cordoba plaza = Clasificacion winner v previous-year Oficial champion (1969 Talleres v Sp. Belgrano; 1970 Belgrano v Talleres), as in Mendoza.
- **Conflicts:** 1970 champion Belgrano (list) v Talleres "won the 1970 Oficial" (es Talleres); 1972 Instituto (list) v Belgrano (es Belgrano).

## What it enables
- Mendoza LEAGUE_PLACE edges, all `sourced` now: previous champion v Torneo de los 4 winner for 1968, 1969, 1971 (Regional) and 1970, 1971-Oct (Nacional 1972); entrant rule "top 4 of the first-half table minus the champion". The 1968 Regional place goes to IR (champion 1967), not Godoy Cruz.
- Cordoba: 1969 and 1970 places are tie results (Talleres), 1971 a fixed place for the 1970 champion; promote only the champions list until a club list is found.
- Next: La Voz del Interior / LCF history for the club list; Sportivo Belgrano San Francisco's LCF membership.
