# RB3-ARG65BIRTH: births for the real men of the 1965 Argentina pack with a placeholder birth (proposals only)

Pack: season-1965/people.json has 197 real (non-"Generated") men on `placeholder`: 157 players from the AFA 1965 Primera line-ups
(18 clubs, none from Primera B: the B squads are generated fillers, not real men) and 40 presidents/coaches. Not 300; that is all there is.
Csv: arg65_births_RB3-ARG65BIRTH.csv, same columns as the 1967 file (person_id, name, club, birth, sources, confidence, note);
`birth` empty when `none`. Order: players by starts (+0.3 per sub), then officials. Note carries the pack's placeholder birth and starts.

Counts: sourced 1 (Wikidata + es.wikipedia infobox agree: Griguol 1934-09-04), low 12 (one read), none 184.
Differs: 1 (aldo-pedro-poy-1945: Wikidata 1945-07-28, the 1967 csv has 1945-09-14, itself low; unresolved, kept as low).
D108: no 1965 placeholder man is in same_man_links.json; the 1967 csv was read by name + club (2 hits: de la Mata copied as one read, Poy disagrees).

Tried: (1) WDQS per-club SPARQL: Newell's gave 88 rows, then 429 with Retry-After 1000 s on every later club; stopped.
(2) wbsearchentities (es) by full name + wbgetentities claims: keep a man only if label matches and P54 names his club with a span
covering 1965 (no qualifiers = not accepted). 157 players searched, all with 429 back-offs (55 s). (3) es.wikipedia raw infobox
(fechadenacimiento / {{fecha}} forms) as the second read. (4) 1967 csv. Officials: es.wikipedia by full name only (low; club not checked).
Not reachable/not used: BDFA (closed), national-football-teams.com (not tried: no time after the rate limits).

Commonest failure (143 of 157 players): no Wikidata/es article for the man at all. Most of these are the "-u" men printed by
initial or surname in the historical-lineups PDF (e.g. "A. Yubatti"): no full name, no entity. Second: es article exists but has no
infobox birth, so a Wikidata one-read stays low (6 men). Only one man reached two reads.
