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
