# RB3-ARG71SQ: Primera Division 1971 and 1972 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG69SQ (same method, same source family).

## Sources read
- **Main source:** historical-lineups.com PDFs "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1971 / 1972"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1971.pdf and .../1972.pdf; fetched with plain curl/fetch, no bot check; text read with `pdftotext -enc UTF-8`).
  Each match prints both XIs with full first names + surnames, substitutes with the minute, the bench (SUP.) and the coach (DT).
  Parsed by script: 1054 (1971) and 989 (1972) blocks ending in a line-up with a club heading; blocks with exactly 11 starters are staged
  (8 blocks had another count and were skipped). Every man in `seasons/<y>/squads.json` is a man printed as a starter or as a substitute who came on;
  starts and substitute appearances are counted per man in each squad note.
- 1971: 19 Metropolitano clubs + the Nacional interior clubs (Belgrano C., Huracan Comodoro Rivadavia, Huracan Ingeniero White, Juventud Antoniana, San Martin Mendoza, San Martin Tucuman,
  Kimberley, Gimnasia Mendoza, Guarani Antonio Franco) = 28 squads. 1972: Metropolitano + Nacional clubs = 26 squads (San Lorenzo MdP, Bartolome Mitre, Independiente Trelew, Desamparados, Belgrano, San Martin Mza/Tuc, Gimnasia Mza).
- Club ids from the RB3-ARG69SQ squads and `incoming/RB3-ARG67F` (clubs.json / club resolutions); no new club needed.
- Club roster pages at the end of each PDF (letter-spaced text layer), RSSSF, es Wikipedia, Wikidata: not read this batch.

## Counts
1971: 28 squads, 973 squad entries. 1972: 26 squads, 684 entries. 1231 distinct men: 631 reuse an existing staged id, 600 are new (all on the 1865 placeholder, see Gaps).

## Method of identity (one man = one id)
Index of every staged person on origin/develop and origin/research (top-level plus all incoming folders incl. RB3-ARG66SQ / 67F / 67SQ / 69SQ), core and season-pack people.
A printed name (full first names + surname) is matched by squashed surname + first-name tokens: same club + same full first name -> exact; same club + token prefix -> exact-prefix;
same full first name + surname at another club, born 1905-1955 or on the 1865 placeholder, South American country -> probable. Several candidates -> the one with a dated birth, else the shortest id.
`generated` fillers, `retired` ids and ids dropped by dedupe merges (resolved to the kept id) are never used; new ids avoid every staged, retired and dropped id (suffix -2, -3 on a clash).
Initial-only first names are never matched. A man printed twice in one club with prefix-compatible first names is one man.
All reused pairs that were not an exact name at the same club: `proposed/unsure_pairs_RB3-ARG71SQ.json` (375 rows, deduped by club/printed/id).

## Gaps
- **No births:** 600 new men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina for new men (nationality not printed).
- Mononym entries not staged: "Marcos" (Newell's), "Zezinho" (1972), "Jerez" (1972), a garbled "Ricardo Ovidio FERLICH. A.S. ..." entry. Their blocks are otherwise staged.
- Mixed-case printed names (no capitalised surname) were split as "first names + last token": Mario Gabriel Flores, Luis Felix Leeb, Pedro Alexi Gonzalez, Daniel Buglione, Narciso Doval, Alfredo Salvador Frener, Ruben Norberto Diaz, Gabriel Arias, Hugo Carlos Pini (kind `mixed-case-print` in the unsure file).
- RB3-ARG69SQ staged some of these men with the whole name in `firstName` and an empty `lastName` (e.g. `daniel-buglione-1865`); this batch reuses those ids. The 69SQ records need a name fix at fold time.
- Bench men who never came on, coaches (DT) and positions are not staged. Garbled blocks (interleaved columns) and 1971 blocks not detected by the parser (about 28 fewer than the DT count) are skipped, so start counts can be low by a few.
- Garbled/unparsed matches also hide men who appear only there; Ferro Carril Oeste 1971 reclasificatorio-type matches are included as printed (the club is a 1971 Metropolitano club).
- A man listed in two clubs in one year (mid-season move) is a validator warning; no `moves` rows (no transfer dates in the text).
- 1971 Nacional: during the players' strike clubs fielded amateurs, so some squads are large (San Lorenzo 51); all are printed line-up men.

## Unknown-person ids (reuse of ids that are not on develop)
509 reused ids exist only on origin/research incoming folders (RB3-ARG69SQ 215, RB3-ARG67SQ 217, RB3-ARG67F 50, RB3-ARG66SQ 27); list in `proposed/ids_not_on_develop_RB3-ARG71SQ.json`.
They are an "unknown person" error for `validate_staging --incoming` on a develop base until those folders fold.

## Next ideas
1. Births for the 600 + earlier placeholder men (es Wikipedia -> Wikidata P569 with the club in P54) once rate limits allow (RB3-ARGBIRTH).
2. Same PDF method for 1967 / 1968 Primera ("1967.pdf", "1968.pdf" in the same upload folder) if not covered by RB3-ARG67SQ, then Primera B / Ferro and San Telmo reclasificatorio line-ups.
3. Layout-aware read of the club roster pages (full name, matches, previous club) to give transfers and men missing from garbled blocks.
