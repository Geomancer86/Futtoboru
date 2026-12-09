# RB3-ARG73SQ: Primera Division 1973 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG71SQ (same method, same source family, same file shapes and id scheme).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1973"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1973.pdf; plain GET, 200, no bot check; text read with `pdftotext -enc UTF-8`).
  Each match prints both XIs with full first names + surnames (surname in capitals), substitutes with the minute, the bench (SUP.) and the coach (DT).
  Parsed by script: 1006 line-up blocks (= the 1006 DT lines of the volume), every one with exactly 11 starters. Staged: the 11 starters and the substitutes who came on
  (1504 substitute entries); starts and substitute appearances are counted per man in each squad note.
- Clubs: the 17 Metropolitano 1973 clubs (All Boys, Argentinos Juniors, Atlanta, Boca, Chacarita, Colon, Estudiantes LP, Ferro, Gimnasia LP, Huracan, Independiente, Newell's, Racing, River, Rosario Central, San Lorenzo, Velez)
  and the 13 interior clubs of the Nacional (Atletico Tucuman, Belgrano, Chaco For Ever, Cipolletti, Gimnasia Jujuy, Independiente Rivadavia, Instituto, Juventud Antoniana, Kimberley, San Lorenzo MdP, San Martin Mendoza, San Martin Tucuman, Desamparados) = 30 squads.
  Club ids are those of `league_table_1973_argentina-*_RB3-ARG73R.csv` (RB3-ARG73R / RB3-ARG73CL): no new club needed.
- Club roster pages at the end of the PDF (letter-spaced text layer), es Wikipedia, BDFA and Wikidata: not read this batch (the PDF answered the whole row; no births are printed in it).

## Counts
30 squads, 827 squad entries (Metropolitano 17 clubs, Nacional interior 13), 822 distinct men: **563 reuse an existing staged id, 259 are new** (on the 1865 placeholder, see Gaps).
Reuse by kind: 379 exact (same club + same full first name), 43 exact-prefix (same club, first names prefix-compatible), 146 probable (same full first name + surname at another club, born 1905-1955 or on the placeholder, South American country; before the split rule below).
Racing 47, Chacarita 47 etc. match the volume's per-club match counts (Metropolitano clubs 47, finalists River/San Lorenzo/Rosario Central/Atlanta 50, interior clubs 15).

## Method of identity (one man = one id)
Index of every staged person on origin/research (top-level, every incoming folder incl. RB3-ARG66SQ / 67F / 67SQ / 67SQ2 / 69SQ / 71SQ / 65SC) plus core and season-pack people; clubs per man from every `squads.json`.
A printed name is matched by squashed surname + first-name tokens as in RB3-ARG71SQ (same club + equal first names, same club + token prefix, else equal first names at another club); several candidates: the one with a dated birth, else the shortest id.
`generated` fillers, retired ids and alias keys are never used; new ids (`first-names-surname-1865`, suffix -2 on a clash) avoid every staged and retired id. Initial-only first names are never matched.
A man printed twice in one club with prefix-compatible first names is one man (also a bare surname/mononym that has exactly one full form in the club: ZEZINHO, MANOEL MARIA).
**Same id at two 1973 clubs:** kept only when it is one Metropolitano club and one Nacional-only appearance set (a move between the two tournaments is possible); otherwise the weaker match gets a new id
(4 splits: Giachello Chacarita/Independiente, Ojeda Chacarita/Gimnasia Jujuy, Hugo Pena River/Argentinos, Juan Jose Lopez San Lorenzo MdP/River), listed in the unsure file (`same-name-at-two-clubs-in-1973`).
The one-man-two-ids risk of that rule is the price of never putting two men on one id; a fold-time check of those four is advised.
All reused pairs that were not an exact name at the same club: `proposed/unsure_pairs_RB3-ARG73SQ.json` (195 rows, includes the 4 splits and 2 mononyms).

## Gaps
- **No births:** the PDF prints none; 259 new men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina for new men (nationality not printed; foreigners are not flagged). Positions are not printed in the line-ups (formation order only) and are not staged (squad records hold club, players, notes only).
- Mononyms not staged: PUJOL and PABLINO (Chaco For Ever; no first names printed anywhere in the club's blocks).
- Mixed-case printed names (no capitalised surname) were split as "first names + last token": Ruben Norberto Diaz (All Boys), Daniel Buglione (Huracan), Gabriel Arias (Rosario Central), Pedro Alexi Gonzalez (San Lorenzo), Mario Gabriel Flores (Estudiantes), Miguel Angel Mulet (Desamparados), Jose Andres Monserrat (Instituto): all reuse the 71SQ/69SQ ids where they exist. `arturo-c-ceballos-1865` has an initial in its first name (printed "Arturo C. CEBALLOS").
- One Racing line-up (6th round Zona A of the Nacional) is printed after the match details in the PDF's two-column layout; it is patched by hand in the parser (found by its first line). No other block was out of order (per-club counts match).
- Bench men who never came on and coaches (DT) are not staged. A man's start count counts only blocks with 11 parsed starters (all 1006 do).
- A man listed in two clubs in one year is a validator warning; no `moves` rows (no transfer dates printed).
- The probable (146) reuses are by name only: common names can join two men (see the unsure file); the 71SQ batch had the same exposure.

## Unknown-person ids (reuse of ids that are not on develop)
490 reused ids exist only in origin/research incoming folders (RB3-ARG71SQ 195, 67SQ 133, 69SQ 115, 65SC 52, 67F 36, 66SQ 11, 67SQ2 5; some in several); list with the folders in `proposed/ids_not_on_develop_RB3-ARG73SQ.json`.
They are an "unknown person" error for `validate_staging --incoming` on a develop base until those folders fold.

## Next ideas
1. Births for the 259 + earlier placeholder men (es Wikipedia -> Wikidata P569 with the club in P54; RB3-ARGBIRTH method), busiest men first.
2. Same PDF method for 1974-76 volumes (same upload folder naming) and the Primera B / Ferro-San Telmo reclasificatorio line-ups.
3. Layout-aware read of the club roster pages at the end of the PDF (full name, matches, previous club) to give transfers and men missing from the blocks.

## Validator (`validate_staging.py --incoming RB3-ARG73SQ`, ~10 min)
499 errors, all expected folding artefacts, 0 on the batch's own records: 493 "unknown person" (490 ids that live only in other incoming folders, listed in `proposed/ids_not_on_develop_RB3-ARG73SQ.json`,
plus 3 season-1965-pack ids `hugo-spadaro-u`, `jorge-ubaldo-traverso-u`, `santiago-rico-u` that the core view does not load, as in RB3-ARG71SQ) and 1 "unknown club `cipolletti`" (staged by RB3-ARG73CL, not yet folded). Warnings are the usual staging ones.
