# R-245: club gap fill 3 (1998 World Cup squad clubs)

Validated: `python tools/data/staging.py validate --incoming R-245` -> 0 errors. No new matches or people.

## Method
- The list is the club printed in the R-239 notes of `people.json` (414 men with an "R-239: 1998 FIFA World Cup squad of X, shirt N (club Y as printed" note; 234 distinct club strings). Each string was matched by normalised name, fullName, id and aliases to staged and core clubs, then by hand to early-name and renamed ids.
- Matched to an existing id (no new record): Croatia Zagreb `dinamo-zagreb`, Porto, Sporting CP, Atletico Madrid `athletic-club-de-madrid`, Manchester United `newton-heath`, Leicester `leicester-fosse`, Barcelona `fc-barcelona`, Marseille, Rapid/Austria Wien, Cannes, Nantes, Kaiserslautern, Duisburg `msv-duisburg`, Celta, Bayern, Wydad, Raja, Cheonan Ilhwa Chunma `seongnam-fc`, JEF United Ichihara `jef-united-chiba`, Busan Daewoo Royals `busan-ipark`, Bucheon SK `jeju-united` (Jeju page: Yukong 1982, Bucheon SK from 1997), Anyang LG Cheetahs `fc-seoul` (FC Seoul page: Anyang 1996-2003), Bellmare Hiratsuka `shonan-bellmare`, Ulsan Hyundai Horangi, Wimbledon `wimbledon-old-centrals` (staged fullName Wimbledon Football Club, 1889), Persepolis, PSV and others staged by R-233/R-240.
- Club pages: English Wikipedia through the fetch tool (a small model summarises each page, so each record is a page summary; a 404 = no record). Facts only as printed: founding year as printed, ground and capacity as printed (the present ground where the page names no 1998 ground), no coordinates, no opening years. Where the page is for a successor or a rebranded club, the note says so (Mouscron, Eendracht Aalst, Germinal Ekeren, Austria Salzburg, Hazard United = Portmore United, Seba United = Montego Bay United, Național = Progresul).
- Squad rows add only men already in `people.json` who sit in no `seasons/1998` row, under the club their note prints; no man was moved.

## Counts (incoming/R-245)
- clubs 71 new (en + es histories for all; no pt: no Portuguese or Brazilian club among them), grounds 67 new.
- `seasons/1998/squads.json`: 99 rows, 170 men (rows for existing clubs are unioned by the fold).

## Unsure
- `sv-austria-salzburg`: the page is the club refounded in 2005 (infobox 2005); staged founded 1933 for the predecessor (the club of the 1998 man), ground is the refounded club's.
- `royal-excel-mouscron` has no founding year: the page prints 1922 only "as RC Peruwelz" for the 2010 merger club. `germinal-ekeren`: the page is Beerschot (title K. Beerschot AC), founding 1920 as printed, ground is the Olympisch Stadion of 1999.
- `silkeborg-if`: the page summary also gave a 1993-94 title and a 1987 top-flight promotion that do not fit; only the consistent facts are staged.
- `supersport-united` (1994 v 1997), `sc-freiburg` (1904 origin clubs; the staged `freiburger-fc` is another club), `kaizer-chiefs`, `sd-compostela`, `antalyaspor` (page carries an LLM-text notice) and others print two capacities; notes list both.
- Columbus Crew, MetroStars, Tampa Bay, Kansas City: grounds of 1998 (Ohio Stadium, Giants Stadium, Tampa Stadium, Arrowhead) are named in the notes where printed; capacities of those grounds are not printed and not staged.

## Gaps
- No page or ambiguous (3 men, 3 strings): "Olympic Mvolye" (en page 404 per R-240), "Estudiantes" (a Paraguayan man; the page does not say which Estudiantes), "Galaxy" (a Jamaican man; the fetched Galaxy FC page is an Australian futsal club, not used).
- Not re-read: the 291 men R-239 matched to existing staged/core men carry no club note in `people.json` (their 1998 club is only on the squads page); clubs for them were not re-listed.

## Next
1. Read the 1998 squads wikitext again for the 291 reused men and check their printed clubs against staged ids.
2. Coordinates, opening years and 1998 grounds for the 67 grounds.
3. 1998 domestic seasons for the new clubs (Tunisia, Iran, South Africa, Jamaica).

## Fold (R-245, 2026-12-02)
- `incoming/R-245/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 67 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1998/squads.json`: 99 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
