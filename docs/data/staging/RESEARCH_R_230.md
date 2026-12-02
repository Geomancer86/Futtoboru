# R-230: the 1994 World Cup (USA)

Validated: `python tools/data/staging.py validate --incoming R-230` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1994 FIFA World Cup" (to character 100,000), "... Group A" to "... Group F" (each to 100,000 of about 102,000), "... knockout stage" (to 243,000), "... squads" (to character 327,000: Sweden and Russia squads and Saudi Arabia 5-22 not readable), "... qualification (UEFA / CONMEBOL / CONCACAF / AFC / CAF / OFC)", the results pages of Scotland, Wales, Northern Ireland and the Republic of Ireland (1980-1999 / 1990-1999), the Zambia plane crash article, the articles of Andrés Escobar and Diego Maradona, and nine stadium pages. RSSSF `eng-intres90.html` (England XIs of the ten qualifiers). Every page was summarised by a small model, so XIs, minutes, cards and attendances are `unverified`; contradictions are flagged in the event notes.
Dead: "England national football team results (1990-1999)" (404), `rsssf.org/tablese/eng-intres-det.html` (404). No bot check met.

## Counts (incoming/R-230)
- events 230: all 52 finals matches (referees and linesmen where printed, crowds, scorers, cards, substitutions, both XIs by shirt number with managers and captains; the final Brazil 0-0 Italy with the shoot-out kicks of each side listed separately as the page prints them); 160 dated qualifiers (UEFA: Scotland 10, Wales 10, Group 3 (Northern Ireland and Republic of Ireland, overlapping matches once), England 10 with RSSSF XIs; CONMEBOL 32; CONCACAF 49; AFC final round 15; OFC first round 12); 6 UEFA group events with result matrices, UEFA qualified-teams (England and Scotland out, Ireland and Norway in, San Marino's first-minute goal v England), CONMEBOL tables and the Argentina-Australia play-off, AFC first-round tables and final table, CAF group tables and qualifiers, CONCACAF tables, OFC groups and play-offs; the Zambia air disaster (27 Apr 1993) as one neutral event; host selection (4 Jul 1988), the draw (19 Dec 1993), Maradona's removal (dated to the year, no date printed), Escobar's killing (2 Jul 1994), the result and awards.
- grounds 9 new (Rose Bowl, Giants Stadium, Pontiac Silverdome, Soldier Field, Cotton Bowl, Foxboro Stadium, RFK Stadium, Citrus Bowl, Stanford Stadium) with opening, architect, capacity and coordinates as the stadium pages print them and the 1994 matches in the description.
- people 327 new (142 squad men matched to staged or core men by birth date plus a name token and reused); births as printed on the squads page. `seasons/1994/squads.json`: 133 club rows for squad men whose club is a staged club (early-name ids: `madrid-fc`, `athletic-club-de-madrid`, `newton-heath`, `ardwick`, `royal-arsenal`, `palestra-italia-sao-paulo`).
- No new clubs and no Spanish or Portuguese text (no club added; Brazil clubs reuse staged ids).

## Conflicts and unsure
- Stadium pages v group pages: USA-Colombia crowd 93,469 (Rose Bowl) v 93,869; Nigeria-Bulgaria dated 23 Jun (Cotton Bowl) v 21 Jun; Germany-South Korea 28 Jun v 27 Jun; staged as the group pages print.
- Germany-Spain referee read as "Filippi Cavani (Uruguay)"; the Group A page names "Ernesto Filippi (Uruguay)" as fourth official; not corrected.
- Knockout stage page: assistant referees and fourth officials not printed; the third-place Bulgaria XI has 9 names (two cut off) and no full substitutions; Mexico-Bulgaria and Romania-Sweden shoot-out sequences as read (the scores in the page's header are 3-1 and 5-4); Zola's red card in Nigeria-Italy as read.
- Northern Ireland v Republic of Ireland (17 Nov 1993): Quinn 74'/73' and McLoughlin 78'/76' differ between the two results pages (both given).
- Wales 20 May 1992 and Cyprus-Wales 14 Oct 1992: the Wales results page's home/away labels are garbled; staged with Wales' score first as printed and the venue (Cyprus 0-1 Wales agrees with the UEFA matrix).
- England 29 May 1993 at Chorzow is dated 29 May on RSSSF (other readings 28 May). England's substitutes carry only the minute; which player each replaced is not printed.
- Group B (Russia-Cameroon): Salenko's five goals printed 15', 41', 44' (pen.), 72', 75'.
- Argentina-Australia play-off legs and OFC second round: the scores as printed do not reconcile with the printed aggregates in order; flagged in the events.

## Gaps
- Squads: Sweden, Russia (only 4 men) and Saudi Arabia (4 men) squads were beyond the readable part of the squads page; Bulgaria's No. 14 and Morocco's No. 3 club were cut off. Sweden and Russia XIs are in the event notes without staged men.
- Clubs not staged under any id (about 100: for example Parma, Sampdoria, Sion, Monaco, Olympiacos, AEK Athens, Rosenborg, Paris Saint-Germain, Sporting CP, Hyundai Horangi) have no squad row and no club record.
- UEFA qualifiers other than the 52 dated ones (Scotland, Wales, Northern Ireland, Republic of Ireland, England) have scores only (result matrices), no dates; AFC first round and CAF matches (the CAF page prints no match list); CONCACAF Group A last rows (page cut); Argentina-Australia and Canada-Australia play-off dates, venues and scorers.
- No officials staged (referees and managers are in event notes only); Maradona's test and removal dates not printed; Hong Kong, Faroe Islands, Puerto Rico, Bermuda, Tahiti and Netherlands Antilles have no core country slug (left out of event scopes).

## Next
1. Squads of Sweden, Russia, Saudi Arabia and the missing club clubs (en + es, Brazil pt) for the unstaged 1994 squad clubs.
2. 1994-95 English FA Premier League and the 1994-95 European club season; the 1996 European Championship qualifiers.
3. CAF 1994 qualifying matches and the AFC first-round matches from another page.

## Fold (R-230, 2026-12-02)
- `incoming/R-230/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 230 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 324 new, 0 identical, 3 differing, 0 squads unioned
- `seasons/1994/squads.json`: 130 new, 0 identical, 3 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `abelardo-fernandez-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `santiago-canizares-1969` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luis-enrique-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1994/squads.json: `ac-milan` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1994/squads.json: `sao-paulo-futebol-clube` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1994/squads.json: `velez-sarsfield` differs from the top-level record (top-level kept, sources/notes merged)
