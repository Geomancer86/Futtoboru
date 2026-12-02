# R-220: the 1990 World Cup (Italy)

Validated: `python tools/data/staging.py validate --incoming R-220` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1990 FIFA World Cup" (first 100,000 characters), "... Group A" to "... Group F", "... knockout stage" (read in three slices to character 250,000), "... squads" (23 of 24 squads), "... qualification (UEFA)", "(CONMEBOL)", "(CONCACAF)", "(AFC)", "(CAF)", "(OFC)", the results pages of Scotland (1980-1999), Wales (1980-1999), Northern Ireland (1980-1999), Republic of Ireland (1980-1989 and 1990-1999), and eight stadium pages. Wikidata SPARQL (one batch of 20 Irish names, exact label, footballer, birth window).
Dead or unusable: "Republic of Ireland national football team results (1980-1999)" (404), "Republic of Ireland at the 1990 FIFA World Cup" (404). The squads page is cut at 330,000 characters: the Republic of Ireland table (last on the page) is not readable.
Every page was summarised by a small model, so XIs, minutes, cards and attendances are `unverified`; the summaries contradicted themselves in places and those places are flagged in the event notes.

## Counts (incoming/R-220)
- events 167: all 52 finals matches (referees, assistant referees, crowds, scorers with minutes, cards, substitutions, both XIs by shirt number with managers and captains where printed: Cameroon 1-0 Argentina with two Cameroon sendings-off; Ireland 0-0 Romania with the full shoot-out; Cameroon 2-3 England; the semi-final West Germany 1-1 England (4-3 on penalties, Gascoigne's booking is a card line only); the final West Germany 1-0 Argentina with Monzon and Dezotti sent off); 91 dated qualifiers (Scotland 8, Republic of Ireland 8, Northern Ireland 7, Wales 6, CONMEBOL 18, CONCACAF 18, AFC final round 15, CAF final round 4, OFC 10; England's six are staged by an earlier lane); 7 UEFA group events, 14 overview events for the other confederations (AFC first round 6 groups, CAF early rounds, second round and final round, CONMEBOL tables, CONCACAF and AFC final-round tables, OFC) and 3 tournament events; the abandoned Brazil v Chile match (3 Sep 1989) in one neutral event; Italy's host selection (19 May 1984), the draw (9 Dec 1989) and the result event (Schillaci top scorer, 6).
- grounds 8 new: Olimpico, Delle Alpi, San Nicola, Sant'Elia, San Paolo, Bentegodi, Friuli, Renzo Barbera (La Favorita), each with opening, architect where printed, capacity as printed, coordinates in the note and its 1990 matches. Four staged grounds are the same sites and got note rows in `proposed/staging_corrections.json` (San Siro `stadio-san-siro-milan`, Luigi Ferraris = `stadio-marassi-genoa`, Comunale/Artemio Franchi = `stadio-giovanni-berta-florence`, Renato Dall'Ara = `stadio-littoriale-bologna`).
- people 370 new (141 of the 508 squad men reused by id or birth date plus family name; Ireland: 3 new from Wikidata, 13 reused); `seasons/1990/squads.json` 106 club rows (only clubs staged under some id; early-name ids for newton-heath (Manchester United), madrid-fc, athletic-club-de-madrid, leicester-fosse, curcc).
- No new clubs and no Spanish or Portuguese text (clubs not staged have no row).

## Already staged and reused
England's six qualifiers (1988-89 to 1989-10-11) with XIs are in `era/events.json` from R-216; the per-group UEFA event refers to them. The Scotland, Ireland, Wales and Northern Ireland 1988-90 friendlies are staged by R-217; no 1990 finals match or other qualifier was staged. Country slugs: West Germany and East Germany `germany`, Soviet Union `russia`, Northern Ireland and Republic of Ireland `ireland`, Czechoslovakia `czech-republic`, Yugoslavia `serbia`, North Yemen `yemen`, Chinese Taipei `taiwan`, Zaire `democratic-republic-of-the-congo`. UAE, Costa Rica, Cameroon and Egypt are core countries. Hong Kong has no core country (left out of scope lists).

## Conflicts and unsure
- UEFA Group 1: the page's text says Denmark went through as a runner-up and later lists Denmark among the eliminated runners-up; only Romania is staged as qualified.
- Several finals XIs as read have 12 or fewer than 11 names (Czechoslovakia in Group A matches 4 and 5, England v Netherlands, Italy v Uruguay, Group F England line-ups); kept as read with a FLAG each. Several substitution lines do not balance (Yugoslavia, Colombia, Brazil v Argentina, Ireland v Egypt) and are quoted as read.
- Final: the summary printed an early booking for Dezotti at 5' and the sending-off at 87'; the other card minutes (Voller 52', Troglio 84', Maradona 87') are as read and flagged. Aldridge's yellow at 21' and exit at 22' (Ireland v Romania) is as printed.
- Brazil v Chile 3 Sep 1989: the page says the result was awarded 2-0 to Brazil and Chile were barred from the 1994 qualifying; the brief's "Chile expelled" is not on the page and is not staged.
- CAF first round: the Tunisia-Guinea aggregate read as 8-3 and 5-3 in two readings; second-round group points do not add up for Tunisia (quoted as read).
- Attendances: 1990 tournament page printed match attendances beside the stadium list, so no capacities come from it; ground capacities are the figures on the stadium pages (current or original, stated in each note), not 1990 capacities except Olimpico (85,000 seats printed for 1990) and Delle Alpi (67,229 after FIFA segregation).
- Birth conflicts: none against existing staged records (every reused id matched the printed date). Two spellings: the squads page prints "Emile Mbouh", the group pages "M'Bouh"; "Luis Herrera" (squads) = "Luis Fernando Herrera" (matches), id from the squads page name.

## Gaps
- Republic of Ireland squad table and clubs (page cut off): 3 new Irish men from Wikidata births (club not staged); Irish club rows missing.
- Clubs of the squads not staged under any id (about 99, for example Rapid Vienna, Swarovski Tirol, Sampdoria, Herediano, Sharjah, Al-Wasl, Daewoo Royals, Hyundai Horangi, Paris Saint-Germain, Universitatea Craiova, Udinese, Atalanta, Cremonese, Sporting CP, Athletic Bilbao, Everton, Leicester stays as `leicester-fosse`) have no squad row and no club record.
- Assistant referees for South Korea v Spain; colours of several card entries (Spain-Yugoslavia, Uruguay-Spain, Ireland-Italy, Czechoslovakia-West Germany, Cameroon-England, semi-final) were not printed in the summary and are stated without colour.
- Qualifying: UEFA matches other than the 27 dated ones (Scotland, Ireland, Northern Ireland, Wales), AFC first round, CAF first and second round and the CONCACAF qualification round have no dates or scorers; the Colombia-Israel play-off legs have no dates, venues or scorers; Northern Ireland 3-0 Malta has no date. Scorers on the Scotland, Wales and Northern Ireland results pages carry minutes for NI and Ireland only.
- Referees, managers and assistants are named in event notes only (no officials staged); the main tournament page was read only to character 100,000.

## Next
1. Club records (en + es) for the unstaged 1990 squad clubs and a Republic of Ireland squad from another page (Irish club rows).
2. 1990-91 English First Division and the 1990-91 European club season; the back-pass rule (1992) and the 1990 UEFA readmission follow-up.
3. 1994 World Cup qualifiers and finals in the same model (Ireland, Scotland-out, England-out).

## Fold (R-220, 2026-12-02)
- `incoming/R-220/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 167 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 337 new, 0 identical, 33 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1990/squads.json`: 105 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `paolo-maldini-1968` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-donadoni-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-sensini-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `silviu-lung-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `iosif-rotariu-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gheorghe-hagi-1965` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gheorghe-liliac-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ricardo-gomes-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dunga-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `romario-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carlos-mozer-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `aldair-1965` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jonas-thern-1967` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mats-magnusson-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rene-higuita-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andres-escobar-1967` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gildardo-gomez-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leon-villa-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `leonel-alvarez-1965` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `raimond-aumann-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-perdomo-1965` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alfonso-dominguez-1965` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `santiago-ostolaza-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eduardo-pereira-1954` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-castro-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hans-van-breukelen-1956` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `berry-van-aerle-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-rijkaard-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ronald-koeman-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerald-vanenburg-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marco-van-basten-1964` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ruud-gullit-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wim-kieft-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1990/squads.json: `ac-milan` differs from the top-level record (top-level kept, sources/notes merged)
