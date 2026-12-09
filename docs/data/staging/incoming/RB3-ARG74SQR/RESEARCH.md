# RB3-ARG74SQR: Primera Division 1974 (Metropolitano and Nacional clubs) squads and men

Redo of RB3-ARG74SQ (held: it matched names). Same method, file shapes and id scheme as RB3-ARG76SQ.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1974"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1974.pdf; plain GET, 169 pages). Every match prints both XIs (full first names, surname in capitals;
  a few men in mixed case), substitutes as "(NNm. Name)", the bench (SUP) and the coach (DT).
- Reading: the pages are two-column; each page was cut per column with PyMuPDF (left half, then right half), the running header dropped, and the line-ups parsed by script
  (club heading line, a goals line, then the text up to "SUP"/"DT:"). **1048 line-up blocks, every one with exactly 11 starters.** Per-club block counts equal the season's
  (Metropolitano clubs 36 plus the finals: Boca 47, Rosario Central 48, Newell's 48, San Lorenzo 45, Ferro 44, Independiente 43, Velez 43, Huracan 39, Talleres 25; interior clubs 18 each).
  Print faults absorbed by the script: a page number inside a line-up (pages 78, 99, 100, 105), double parentheses around two substitutes (pages 11, 26, 27, 31, 70, 78, 79, 108, 116),
  a missing "(" before a substitute minute (page 104), a minute printed with an apostrophe (page 83), " e " for " y " (page 113).
- Clubs: the 18 Metropolitano 1974 clubs and the 18 interior clubs of the Nacional = 36 squads. Club ids are those of `league_table_1974_*_RB3-ARG73R.csv`; the five `-ar-unresolved` ids use the
  RB3-ARG73CL resolutions (`altos-hornos-zapla-palpala`, `atletico-regina`, `huracan-san-rafael`, `jorge-newbery-junin`, `puerto-comercial-ingeniero-white`), "unknown club" until that batch folds
  (San Lorenzo Mar del Plata is `san-lorenzo-mar-del-plata-1965`, as in the tables).
- No fallback source needed; no Wikidata; no birth pages read.

## Counts
36 squads, 941 squad entries, 941 distinct men: **0 reuse an existing id, 941 are new records** (all on the 1865 placeholder, see Gaps).
Rule (WS research PM, 9 Dec): no name matching of any kind. Every man printed in a 1974 line-up is a new record whose `sources` is the PDF URL with `#page=N`
(N = the PDF page of his first line-up in the volume). No printed link was read, so no man is tied to an existing id. A man printed at two clubs is two records.
Reconciliation with other batches is left to a later link-based pass.

## Method
Only identity inside one club's line-ups: printed variants of one man within a club (prefix-compatible first names, accent variants, bare surname) are one record; a variant that could
belong to two men of the club is not merged (none occurred). 23 merges logged in `proposed/unsure_pairs_RB3-ARG74SQR.json` as `same-club-spelling-merge`.
New ids are `first-names-surname-1865`; when that id is already taken by any staged, core or held-batch man (or by another 1974 man) the id gets `-2`, `-3`... before `-1865`
(an id is only a unique key here, not a claim of identity). Surname = from the first all-capitals token (with lowercase particles before it); mixed-case names split as first names + last token (with particles).

## Gaps
- **No births:** the PDF prints none; 941 men sit on the 1865 placeholder (births later, from non-Wikidata pages printing a full date). Country = argentina (nationality not printed). Positions not printed.
- Two printed mononyms are not staged (a man needs first names for an id): ZEZINHO (All Boys, 26 starts, 1 sub appearance) and MICHELI (Atletico Regina, 1 start).
- Bench men who never came on and coaches (DT) are not staged.

## Validator
See the report line of the lane (`validate_staging.py --incoming RB3-ARG74SQR --quiet`); expected folding artefacts only: "unknown club" for the five ids staged by RB3-ARG73CL.
