# RB3-ARG67-BIRTHS: births for the real men of the 1967 Argentina pack (proposals only)

Pack: season-1967/people.json holds 915 real (non-`generated`) men, all `placeholder` with an estimated birth (Roma 1942, Onega 1945).
Csv: arg67_births_RB3-ARG67-BIRTHS.csv (person_id, name, club, birth, sources, confidence, note); `birth` empty when `none`.

Counts: sourced 24 (two different sources agree), low 147 (one read), none 744. Differs: 0.
- none 744 = 107 initial-only prints (ARG67-INT, "A.Arata": no full name to search) + 637 men no read tied to club and 1967.
- Primera clubs (22 of the 1967 Metropolitano): 22 clubs in the csv, about 20 percent covered; all others (Primera B/C/D, interior) almost none.

Reads used (Wikidata never):
1. 1965 pack record, same full name, same club in its notes or a D108 link (same_man_links.json): copied with the 1965 source (en Wikipedia squad pages).
   Example: Antonio Roma 1932-07-13 (Boca), sourced with es+en Wikipedia.
2. Earlier proposals (births_RB3-ARG67BIRTH, BIRTH2, ARG69BIRTH, ARG69BIRTH2) matched by person-id stem (same name and club): one es/en Wikipedia page each.
3. Hand read: Ermindo Onega 1940-04-04 (es Wikipedia, River 1957-68); Daniel Onega 1945-03-17 (low).
4. A search pass on es/en Wikipedia for the top-start Primera men with no read: 11 men tried, 0 ties (the same men earlier lanes tried); stopped.

Clubs not reached by a search pass: every club except the hand reads; the interior and lower-division clubs have no reads at all.

Code lane applies: for `sourced` and `low` rows set `born` to the csv birth and keep `confidence` placeholder-to-low per the sourced/low column
(never `sourced` on one read); leave `none` rows alone. Roma and Ermindo Onega are in. Next research: BDFA and AFA prints for the 637 searchable men.

## Second pass (RB3-ARG67-BIRTHS2)
- BDFA refuses scripts: Cloudflare 403 on the search (buscar.asp), every player page (jugadores-*.html) and season/club-year pages, also through WebFetch. The open club page (clubese-*, historico-*) lists only all-time top players and the current squad, no 1967 squad.
- Other squad pages found: ESPN, Soccerway, fichajes, Cancha Llena (current squads only); 11v11 and national-football-teams (national sides / no births). The AFA 1967 print (historical-lineups.com) gives full names in lineups but no births.
- Scripted es/en Wikipedia pass (search by full name, accept only if the page text has the birth, 1967 and the club): about 20 men tried across Argentinos, Atlanta, Newell's, Boca, Banfield (about 15 s per man, stopped, one hit).
- New reads: 1 low (Ediberto Luis Righi, Banfield, 1934-07-04, es Wikipedia "Edilberto Righi", spelling differs). Sourced 0 new, upgrades 0, disagreements 0.
- Clubs not reached: all but the few men above; the 636 other searchable men stay `none`. Next: a source with 1967 squads and births (club history books, El Grafico squad photos with ages) or a BDFA export obtained by the producer.
