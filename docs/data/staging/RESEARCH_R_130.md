# R-130: the 1938 World Cup (France) and Serie A 1935-36 to 1938-39

Validated: `python tools/data/staging.py validate --incoming R-130` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1938 FIFA World Cup", "... qualification", "... knockout stage" (all 18 matches with XIs, referees, assistants, attendances), "... squads" (15 teams with births and clubs), venue pages (Parc des Princes, Stade Olympique Yves-du-Manoir, Stade Vélodrome, Parc Lescure, Stade de la Meinau, Stade Chapou, Stadium Municipal (Toulouse), Stade Auguste-Delaune, Stade Jules Deschaseaux, Stade Victor Boucquey, Stade du Fort-Carré), Leônidas da Silva, club pages (Rapid Bucureşti, IK Sleipner, Venus Bucureşti, Fredrikstad FK, US Triestina, AIK, Landskrona BoIS, Mjøndalen IF), "1935-36" to "1938-39 Serie A".
Dead (404, not retried): en.wikipedia Centro Gallego de La Habana, Iberia Havana, Stade Jules-Deschaseaux (hyphen form; the underscore form worked). Wikidata not used (the squads page prints births).

## Counts (incoming/R-130)
people 202 new (107 existing men reused; nine reused despite a different printed birth, see below); events 26 (18 finals matches incl. the Switzerland-Germany, Cuba-Romania and Brazil-Czechoslovakia replays, each with both XIs, referee, assistants, crowd, scorers; host decision 13 Aug 1936; the qualifying note with the Argentina/Uruguay/Spain/Austria lines; the Sweden-Austria walkover as one neutral line; the tournament summary with Leônidas top scorer; Serie A champions 1935-36 to 1938-39 with full tables); grounds 9; clubs 8 (Rapid Bucureşti, IK Sleipner, Venus Bucureşti, Fredrikstad, Triestina, AIK, Landskrona BoIS, Mjøndalen; en + es histories); squads `seasons/1938/squads.json` 71 staged clubs, 215 men; en + es bio for Leônidas; proposed/staging_corrections.json 1 (Leônidas born 6 September 1913, R-120 had 6 November).
Brazil's men are named as the page prints them (nickname as last name, first name empty, `knownAs`).

## Tables checked in code
Every row: W+D+L = P and 2W+D = Pts, points non-increasing, 16 clubs x 30 matches; goals for = goals against: 1935-36 610 (page total 610), 1936-37 639 (page 639), 1937-38 617, 1938-39 593 (wins = losses 173/164/165/172). Champions: Bologna 1935-36 (third title) and 1936-37 (fourth), Ambrosiana-Inter 1937-38, Bologna 1938-39. Titles 1935-36 and 1938-39: Bologna (the brief named 1936-37, 1938, 1939; 1935-36 is also Bologna on the page). Season dates are not printed: staged 30 June, year certainty. Coaches not on the pages.

## Conflicts and unsure
- Countries: Czechoslovakia = `czech-republic`; Dutch East Indies = `indonesia` (core has no Dutch East Indies; flagged on each man and event). Ostmark/Vienna-club men of the Germany squad new here are staged `austria` as the already staged Raftl, Schmaus, Stroh, Wagner are (no birthplace read).
- Same man, different printed birth (reused id, not changed): Carlo Ceresoli (staged 14 Jun 1910, page 14 May), Pietro Serantoni (12 vs 11 Dec 1906), Vilmos Kohut (17 May vs 17 Jul 1906), Ferdinand Daučík (31 vs 30 May 1910), Oldřich Nejedlý (25 vs 26 Dec 1909), Nicolae Kovács (29 Dec vs 29 Oct 1911), Martim (`martim-1911`, staged 2 Mar 1911, page 21 Apr 1911, same name and club Botafogo, so reused). Only Leônidas got a correction (the player's own article agrees with the 1938 page).
- `gyula-baratky-1910` (Hungarian, R-127) and `iuliu-baratky-1910` (Romania, R-120) are the same man (same birth 14 May 1910); not merged, the 1938 XIs use the Romanian id.
- Attendances: Italy-Norway 19,000 (knockout page) v 18,000 (Stade Vélodrome page); Italy-Brazil 33,000 v 30,000; Sweden-Cuba and Sweden scorers' minutes differ from RSSSF (noted in the event); Hungary-Switzerland second goal 89 (RSSSF 90); Brazil replay second goal credited to Roberto (FIFA first gave Leônidas, changed 2006).
- XI blocks on the knockout page are offset from their headings; each XI was assigned by manager and squad. Position labels of the forwards are not stated in the events (page order only) since the extract and R-120 order differ. Referees Beranek (Germany) is described as Austrian by the page.
- The Switzerland-Germany match shows an unnamed red-card marker at 96'.
- The qualifying page does not name Uruguay; the main page says Argentina and Uruguay declined after the 1936 Peru v Austria affair. The Austria line is one neutral sentence (qualified, annexed March 1938, FIFA offered its place to England, no replacement).
- Colombes: the final's ground is staged as the existing `stade-du-matin-colombes` (same stadium: Stade du Matin 1907-19, Stade olympique de Colombes 1920-27, Yves-du-Manoir from 1928; 60,000 in 1938 on its page, staged capacity there is the 1910s figure of 20,000). Not edited; proposal: rename/capacity review at promotion.
- Parc Lescure: the page says the rebuilt stadium opened 12 June 1938, the same day as the first Brazil-Czechoslovakia match there. Reims: the page does not confirm that Stade Auguste-Delaune is the 1938 "Vélodrome Municipal" (navbox only).
- Toulouse: Cuba-Romania was played at the T.O.E.C. ground because the new Stadium Municipal was unfinished.

## Gaps
- Clubs without a record (their men are in people.json without a squad entry): Cuban (Centro Gallego, Iberia, Juventud Asturiana, Hispano America: no English pages), Dutch East Indies (HBS Soerabaja...), SC Ostmark Wien, Brazilian Portuguesa Santista, all single-man Swedish, Norwegian, Polish, German, Dutch, Belgian clubs and the Romanian CAO/Crişana/Juventus/AMEF/Victoria Cluj, Hungarian Szeged, Olympique Lillois, Metz, Rouen, SC Fives, Lucchese.
- Referees as person records; stadium capacities of 1938 for most grounds (not on the pages); 1938 Serie A coaches and champion XIs; Bologna's Coppa/Mitropa seasons; the other 1938 qualifying ties beyond the printed list.
- Italy's and Hungary's coaches Pozzo and Dietz as men: Pozzo already staged; Dietz and Schaffer appear in event notes only.

## Next
1. Cuban and Dutch East Indies football clubs/places (needs non-English sources) and the clubs left in the gap list.
2. Serie A 1938-39 to 1941-42 (Bologna 1938-39, Ambrosiana-Inter 1939-40, Bologna 1940-41, Roma 1941-42) with tables.
3. 1938 World Cup managers and referees as persons (Pozzo, Dietz, Pimenta, Langenus, Barlassina...).

## Fold (R-130, 2026-12-02)
- `incoming/R-130/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 199 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938/squads.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `afonsinho-1914` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `niginho-1912` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tim-1915` differs from the top-level record (top-level kept, sources/notes merged)
