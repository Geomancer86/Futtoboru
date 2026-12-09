# RB3-ARG75SQ: Primera Division 1975 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG73SQ / RB3-ARG77SQ (same method, source family, file shapes and id scheme).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1975"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1975.pdf; plain GET, 200, no bot check; text with `pdftotext -enc UTF-8`, no -layout).
  Every match prints both XIs (full first names, surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
  Parsed by script: 1330 DT lines = 1329 line-up blocks with a club heading + 1 fragment; every block has exactly 11 starters. Staged: the 11 starters
  and the substitutes who came on; starts and substitute appearances counted per man in each squad note.
- Clubs (32 squads): the 20 Metropolitano 1975 clubs (All Boys, Argentinos Juniors, Atlanta, Banfield, Boca, Chacarita, Colon, Estudiantes LP, Ferro, Gimnasia LP, Huracan, Independiente,
  Newell's, Racing, River, Rosario Central, San Lorenzo, Temperley, Union, Velez) and the 12 interior clubs of the Nacional (Aldosivi, Atletico de la Juventud Alianza, Atletico Tucuman,
  Bartolome Mitre, Belgrano, Cipolletti, Gimnasia Jujuy, Gimnasia Mendoza, Jorge Newbery Junin, Juventud Antoniana, San Martin Tucuman, Talleres). Club ids are those of
  `league_table_1975_argentina-*_RB3-ARG73R.csv` (no new club); Jorge Newbery uses the id `jorge-newbery-junin-ar-unresolved` as printed there.
  Per-club block counts check out (Metropolitano clubs 38 + 16 Nacional = 54; finalists more; interior clubs 16, or 23 with the final stage).
- Fallback (es Wikipedia club-season articles), club roster pages, BDFA, Wikidata: not needed, the 1975 volume exists and answered the whole row.

## Counts
32 squads, 1045 squad entries, 989 distinct men: **721 reuse an existing staged id, 268 are new** (1865 placeholder, see Gaps).
Reuse by kind: 414 exact (same club + same full first names), 50 exact-prefix (same club, first names prefix-compatible), 256 probable (same full first names + surname at another club,
South American country, born 1905-1960 or placeholder), 1 mononym (ZEZINHO at All Boys -> `jose-carlos-andrade-zezinho-1865`).
Printed-name pairs: 449 exact, 50 prefix, 273 probable (a man with several printed spellings counts once above).

## Method of identity (one man = one id)
Index: every person of core + season packs on develop, top-level staging on origin/research, and every `incoming/*/people.json` there (incl. 65SC, 66SQ, 67F, 67SQ, 67SQ2, 69SQ, 71SQ, 73SQ, 77SQ);
clubs per man from every `squads.json` (develop, top-level, incoming). Match order: exact, then prefix, then probable; several candidates: dated birth first, then shortest id.
Initial-only first names never match; a dated birth outside 1905-1960 never matches. Printed variants of one man inside a club (prefix-compatible first names, bare surname) are one man.
Page-footer noise inside a line-up and substitutes printed "(72’ Name)" instead of "(72m. Name)" are handled; nested "((7m. A) (66m. B))" substitutions count both men.
**Same id at two 1975 clubs:** kept only when one club has Metropolitano appearances and the other Nacional-only ones; otherwise the weaker match gets a new id
(2 splits: Carlos Alberto Vidal Rosario Central/Ferro, Ruben Angel Guibaudo Racing/Temperley). New men printed at two clubs under the same rule share one id (Sanabria, Osvaldo Simon Gonzalez,
Ramon Orlando Gomez, Ricardo Enrique Salvador, Walter Mario Trueba; two same-club spelling merges are logged with the same kind). One-man-two-ids risk is the price of never merging two men.
All pairs that were not an exact name at the same club: `proposed/unsure_pairs_RB3-ARG75SQ.json` (333 rows, including the splits and merges).

## Gaps
- **No births:** the PDF prints none; 268 new men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina for new men (nationality not printed). Positions are not printed.
- One Cipolletti line-up (Ferro Carril Oeste 2 - Cipolletti 1) is split by a page break in the PDF: its tail ("STRAK y Carlos Alberto AVANZI ... DT: Juan Carlos Murua") sits 170 lines earlier; patched by hand.
- Bench men who never came on and coaches (DT) are not staged. Mixed-case printed names (no capital surname) are split as "first names + last token".
- The probable reuses are by name only: common names can join two men (see the unsure file).

## Unknown-person ids (reuse of ids that are not on develop)
699 reused ids exist only on origin/research (top-level staging or incoming): RB3-ARG77SQ 241, RB3-ARG71SQ 149, RB3-ARG69SQ 92, RB3-ARG73SQ 90, RB3-ARG67SQ 85, research-top-level 62,
RB3-ARG65SC 44, RB3-ARG67F 18, RB3-ARG66SQ 9, RB3-ARG67SQ2 4 (some in several). List with folders: `proposed/ids_not_on_develop_RB3-ARG75SQ.json`.
They are an "unknown person" error for `validate_staging --incoming` on a develop base until those folders fold.

## Next ideas
1. Births for the 268 + earlier placeholder men (es Wikipedia -> Wikidata P569 with the club in P54; RB3-ARGBIRTH method).
2. Same PDF method for 1974 and 1976 volumes.

## Validator (`validate_staging.py --incoming RB3-ARG75SQ`, ~40 min)
693 errors, all expected folding artefacts, 0 on the batch own records: 690 "unknown person" (ids that live only in other incoming/top-level staging folders, listed with folders in `proposed/ids_not_on_develop_RB3-ARG75SQ.json`) and 3 "unknown club" (`atletico-de-la-juventud-alianza-san-juan`, `cipolletti`, `jorge-newbery-junin-ar-unresolved`: staged by RB3-ARG73R/CL, not yet folded). Warnings are the usual staging ones.
