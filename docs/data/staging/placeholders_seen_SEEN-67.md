# Placeholders seen in month one: Boca Juniors 1967 and Liverpool 1965-66 (SEEN-67)

Method: `python tools/data/placeholders_seen.py --club <pack> <season> <club>` reads the club's squad, people, ground, economy and
contracts records of its pack (data only, no headless run). Ranked by how many figures the secretary reads, then by how prominent
the screen is. The country-wide rule numbers (committee motions, training, fans, morale) are in `PLACEHOLDERS_1965_SEEN.md`.
The ratings and squads are being rebuilt by RAT-TOP50 (not touched here).
## Boca Juniors, 1967 (`season-1967`, Metropolitano opens in March)
| # | Placeholder | Screen, field | Seen | Source in staging? |
|---|---|---|---|---|
| 1 | Rating stars of all 29 men (club strength band) | squad list, player card, team sheet | every day | RAT-TOP50 in flight; per-man evidence none |
| 2 | Birth date of all 29 men (generated, "birth unprinted") | player card age, contracts, retirement | each card | YES for 17 of 29: `arg67_births_RB3-ARG67-BIRTHS.csv` has 3 sourced + 14 low (card P1) |
| 3 | Bank balance 11,646,000 m$n | Finances header, big number | first look, every month | none: research card R1 |
| 4 | Ground capacity 61,500 (band 1) | club page, ground card, gate ceiling | every home match | none: Bombonera pages print no 1960s figure (`RES-ARG-GROUNDS-A`: capacity null); card R2 |
| 5 | Gates, admission, friendly crowds, guarantees (league row = the 1965 row held in m$n) | Finances income, fixtures, friendly offers | each match | partial: `economy_1965_RP-31.json` already used; card R3 |
| 6 | Wage band, wage bill 33,967,000, every man's wage | contract screen, Finances | each contract | none: `RP-MON65` unverified; card R4 |
| 7 | 6 of 29 positions | squad list | squad list | none |
| 8 | Members' money (`socios` 58,200): provenance note silent | Finances income | monthly | none |
## Liverpool, 1965-66 (`season-1965-66`, season opens 21 Aug)
| # | Placeholder | Screen, field | Seen | Source in staging? |
|---|---|---|---|---|
| 1 | Rating stars of 15 of 20 men (band by percentile); 5 from RAT-E1 evidence | squad list, cards, team sheet | every day | RAT-TOP50 |
| 2 | Bank balance 63,300 gbp (the Everton accounts print no cash balance) | Finances header | first look | none: card R1 |
| 3 | Wage bill 94,700 gbp, so each man's wage (fitToBill), members' money 97,000, foreign guarantee 21,520 (Everton anchor x ratio) | contracts, Finances, friendly offers | each contract | none (estimates): card R4 |
| 4 | Anfield capacity 43,500 (band 1) | club page, ground card, gate ceiling | every home match | none: RP-H03/H03B/RP-30 print no 1965 capacity (a 6,700-seat 1963 stand only); card R2 |
| 5 | Ground value, land, rent (owned, generated) | ground card | on opening | none |
| 6 | Wage floor 100s, season wage min, pay shares (league row) | contract screen | each contract | none (Chester 1968 prints 1967 minimums only) |
| 7 | 4 positions, 4 birth dates, 2 whole men generated (flagged "generated") | cards | when opened | none |
| 8 | Manager (Shankly) and chairman (Reakes): `placeholder` confidence, but names and dates sourced | staff and committee pages | few | the name is sourced; only the confidence tag lags (promotion) |
## Honesty marks (D30/D46): found and fixed
- Bank balance on the Finances header showed with no "estimated" mark in either career (all start-pack balances are placeholders). Fixed.
- Members' money row (Finances ledger) had no mark while the gate rows did. Fixed (same economy rule as the gates).
- Already marked: ground capacity, record gate, running costs, wages, gates, generated men.
- Not marked yet, to fix next (card M1): foreign guarantee in the friendly offer, wage bill in the board's view, stars of a man whose rating is band-generated (needs the squad rating source on the card).
## Research and promotion cards (no numbers made by hand)
- R1 opening balances: AFA club accounts / memorias 1966-67 for Boca; Football League club accounts 1964-65 for Liverpool.
- R2 capacity of La Bombonera 1967 and Anfield 1965 (press, Liverpool Echo, El Grafico, club handbooks).
- R3 Argentine 1967 admission prices, socios dues, friendly guarantees (El Grafico, AFA).
- R4 wage bills and wage bands 1965-67 (AFA minimum wage, Chester Report 1968 for England).
- P1 promote the 17 Boca births of the csv (ids match `season-1967/people.json`; 12 Boca men have none) after RAT-TOP50 merges: people.json is that lane's file. Same csv covers other clubs.
- M1 extend the estimate marks to the lines listed above.
