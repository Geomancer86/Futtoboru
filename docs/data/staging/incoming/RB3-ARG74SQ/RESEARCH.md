# RB3-ARG74SQ: Primera Division 1974 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG73SQ (same source family, same file shapes and id scheme); 1974 volume, so no fallback to es Wikipedia was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1974"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1974.pdf; plain GET, 200, 169 pages). Each match prints both XIs with full names (surname in capitals),
  substitutes with the minute, the bench (SUP) and the coach (DT).
- Reading: the pages are two-column; text was cut per column from the PDF's span geometry (PyMuPDF), then parsed by script (header line "CLUB  goals", the line-up up to "SUP:" / "DT:").
  **1048 line-up blocks parsed, every one with exactly 11 starters.** Staged: the 11 starters and the substitutes who came on; starts and substitute appearances are counted per man in each squad note.
  Per-club blocks match the season: Metropolitano clubs 36 (18 Metropolitano + 18 Nacional) plus the finals (Boca 47, Rosario Central 48, Newell's 48, San Lorenzo 45, Ferro 44, Independiente 43, Velez 43, Huracan 39, Talleres 25), interior clubs 18 each.
  Three source typos were absorbed by the parser (a substitute minute printed without "(", a missing "DT:" colon, one missing "DT:" line).
- Clubs: the 18 Metropolitano 1974 clubs and the 18 interior clubs of the Nacional = 36 squads. Club ids are those of `league_table_1974_*_RB3-ARG73R.csv`; the five `-ar-unresolved` ids use the RB3-ARG73CL resolutions
  (`altos-hornos-zapla-palpala`, `atletico-regina`, `huracan-san-rafael`, `jorge-newbery-junin`, `puerto-comercial-ingeniero-white`). These five are "unknown club" until RB3-ARG73CL folds.

## Counts
36 squads, 942 squad entries = 942 distinct men: **726 reuse an existing staged id, 216 are new** (on the 1865 placeholder, see Gaps).
Reuse by kind: 528 exact (same club + same full first names), 41 exact-prefix (same club, first names prefix-compatible), 156 probable (same full first names + surname at another club, born 1905-1955 or on the placeholder, South American country), 1 mononym (ZEZINHO at All Boys).
New 216 = 198 with no candidate + 18 split (below).

## Method of identity (one man = one id)
Index: every person of staging `people.json`, every `incoming/*/people.json` (RB3-ARG65SC, 66SQ, 67F, 67SQ, 67SQ2, 69SQ, 71SQ, 73SQ, 75SQ, 77SQ), core people and season-pack people;
only men who sit in some staged or pack squad are candidates; `generated` fillers and retired ids are never used. A printed name is matched by squashed surname + first-name tokens:
exact first (same club + equal tokens), then prefix (same club + token prefix), then probable (equal tokens at another club). Several candidates: the one with a dated birth, else the shortest id. Initial-only first names are never matched.
Within a club a man printed with prefix-compatible first names is one man. New ids: `first-names-surname-1865` (-2 on a clash with any staged or retired id).
**Same id at two 1974 clubs (brief: one id, one club per year):** the stronger match (kind, then starts) keeps the id; the other gets a new id. 18 splits, in the unsure file as `same-man-at-two-clubs-in-1974-split`
(each row names the other club and the shared id; many are real moves between the Metropolitano and Nacional squads, e.g. Aldosivi/Newell's, so a fold-time check is advised).
`proposed/unsure_pairs_RB3-ARG74SQ.json`: every reuse that was not an exact name at the same club (156 probable, 41 exact-prefix, 1 mononym), the 18 splits, and 1 mononym not staged.

## Gaps
- **No births:** the PDF prints none; 216 new men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina for new men (nationality not printed). Positions are not printed in the line-ups and are not staged.
- Mononym not staged: MICHELI (Atletico Regina; no first names printed in any block).
- Bench men who never came on and coaches (DT) are not staged.
- A man listed at two clubs in one year would be a validator warning: avoided by the split rule; no `moves` rows (no transfer dates printed).
- The probable reuses are by name only: common names can join two men (see the unsure file).
- 75SQ ids were taken from origin/b3/R-RB3-ARG75SQ (pushed, not folded); they sit in the ids-not-on-develop file.

## Unknown-person ids (reuse of ids that are not on develop)
649 reused ids exist only in origin/research or origin/b3 incoming folders (RB3-ARG71SQ 164, 77SQ 129, 69SQ 111, 73SQ 108, 67SQ 107, 65SC 46, 75SQ 34, 67F 27, 66SQ 11, 67SQ2 8; some in several);
list with the folders in `proposed/ids_not_on_develop_RB3-ARG74SQ.json`. They are "unknown person" errors for `validate_staging --incoming` on a develop base until those folders fold.

## Next ideas
1. Births for the 216 + earlier placeholder men (es Wikipedia -> Wikidata P569 with the club in P54; RB3-ARGBIRTH method).
2. Same PDF method for 1976 and the Primera B line-ups.

## Validator
`validate_staging.py --incoming RB3-ARG74SQ` (~19 min): 657 errors, 112265 warnings; all errors are expected folding artefacts, 0 on the batch's own records. 652 distinct "unknown person" ids: the 649 in `ids_not_on_develop_RB3-ARG74SQ.json` plus `hugo-spadaro-u`, `jorge-ubaldo-traverso-u` and `roberto-medina-1945` (season-pack ids the core view does not load, as in RB3-ARG73SQ); 5 "unknown club" (`altos-hornos-zapla-palpala`, `atletico-regina`, `huracan-san-rafael`, `jorge-newbery-junin`, `puerto-comercial-ingeniero-white`, staged by RB3-ARG73CL, not yet folded). Warnings are the usual staging ones.
