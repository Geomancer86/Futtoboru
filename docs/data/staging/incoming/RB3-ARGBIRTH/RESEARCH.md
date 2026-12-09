# RB3-ARGBIRTH: sourced births for the 1865-placeholder men of the B3 Argentina squad batches

## Scope and counts
- Men on the 1865 placeholder in the people.json of RB3-ARG66SQ, RB3-ARG67SQ, RB3-ARG69SQ, RB3-ARG67F, RB3-ARG65SC (read from origin/research): **735** distinct ids
  (ARG66SQ 217, ARG69SQ 482 incl. overlap, ARG67F 36; ARG67SQ and ARG65SC hold none). 3 are initial-only names ("A. Gomez"): not searchable.
- Ranked by starts (the figure in each man's person note, the busiest season when he has several); the top **201** were tried (starts 41 down to 11).
  **534 men (10 starts and fewer) were not reached**: the rate limit (below) set the pace.
- **Found: 33 births** in `proposed/staging_corrections.json` (`applied: false`, shape of RB3-ARG66SQ plus `confidence` and `place`; all 33 carry a P19 place).
  Tied by a Wikidata P54 statement for the staged club; 31 of them have an es Wikipedia sitelink (confidence `medium`), 2 are `low`.
- **Conflicts: 1.** Otmar Pellegrini (Rosario Central): the only club-tied entity is born 1974, impossible for a 1965-72 man: namesake, no birth set.
  No man had two club-tied candidates with different dates.
- 47 further name-only candidates (exact first + last name, a footballer, but no P54 for the staged club) are in
  `proposed/name_only_candidates_RB3-ARGBIRTH.json`: NOT staged (no tie to his club). Many are namesakes (born 1960s-2000s).

## Method
For each man: Wikidata `wbsearchentities` (es, exact staged name; first + last name only if the full name found nothing), then `wbgetentities`
(P569, P19, P54, P106, P31, sitelinks) in batches of 50 and a label pass for the P54 clubs and P19 places. A candidate counts only if it is a human footballer
(Q5 + Q937857), its label holds the staged first and last name, and one of its P54 clubs matches a club the man is staged in (keyword match on club labels), day-precision birth.
The es Wikipedia article was not opened: the club tie is the Wikidata statement, the sitelink title is listed in the note. SPARQL was not used.

## Rate-limit history (api.php on wikidata.org, honest UA `futtoboru-research/1.0`, no other hosts)
- Started at one request per 1.5 s: HTTP 429 within the first 25 men (Retry-After 44-53 s). Slowed to one request per 5 s, honoured each Retry-After (9-53 s).
- Even so, about one 429 per minute for the rest of the run (52 in total, logged); real pace about 5-9 men per minute, so the run stopped at 201 men (~80 minutes).
- A next batch should start at 6-8 s per request or use SPARQL batches by club (one query per club for 1965-72 players).

## Notes and unsure pairs
- carlos-griguol-1865 (Rosario Central) is tied to Q2009438 (Carlos Timoteo Griguol, 1934-09-04). **carlos-alfredo-griguol-1865** (Talleres, 13 starts) matched the same entity by name only and
  is probably the same man or a different id for him: not staged; a dedupe decision for the PM.
- roque-alberto-avallay-1865 (Huracan) = Q6112052, born 1945-12-14; the squads already hold **roque-avallay-1945** (RB3-ARG66SQ note): likely one man, check before applying.
- roberto-juan-martinez-1865 (Union): tied Q2414634 (1946-09-25); the name-only Q72584047 (1927, "Tachero") is another man.
- alberto-mario-jorge-1865: Wikidata gives 1950-01-01, maybe a year-only birth at day precision (flagged in the note).
- walter-machado-da-silva-1865: tied Q2709912 (1940-01-02, "Silva Batuta"); the 1967 namesake Filho is not tied.

## Next
1. Remaining 534 men (10 starts and fewer) at 6-8 s per request, or one SPARQL query per club.
2. Confirm the 2 `low` rows (no es sitelink) from a club page; open the es articles to read the club years.
3. The name-only file: check each against a club history page (laferropedia, historiadeboca) before staging.
