# RB3-ARG75SQR: Primera Division 1975 (Metropolitano and Nacional clubs) squads and men

Redo of RB3-ARG75SQ (held: it matched names across clubs). Same method, file shapes and id scheme as RB3-ARG76SQ.

## Sources read
- **Only source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1975"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1975.pdf; plain GET, 200, no bot check; text with `pdftotext -enc UTF-8`, no -layout; PDF page N = the Nth form-feed page).
  Every match prints both XIs (full first names, surname in capitals), substitutes as "(NNm. Name)" (nested forms "((7m. A) (66m. B))" and "((51m. A (79m. B))" occur), the bench (SUP.) and the coach (DT).
  Parsed by script: 1330 DT lines = 1330 line-up blocks, each with exactly 11 starters (club heading, score, line-up). Staged: the 11 starters and the substitutes who came on;
  starts and substitute appearances counted per man in each squad note.
- Clubs (32 squads): the 20 Metropolitano 1975 clubs and the 12 interior clubs of the Nacional (Aldosivi, Atletico de la Juventud Alianza, Atletico Tucuman, Bartolome Mitre, Belgrano, Cipolletti,
  Gimnasia Jujuy, Gimnasia Mendoza, Jorge Newbery Junin, Juventud Antoniana, San Martin Tucuman, Talleres). Club ids are those of
  `league_table_1975_argentina-*_RB3-ARG73R.csv` (no new club); Jorge Newbery uses `jorge-newbery-junin-ar-unresolved` as printed there.
  Block counts per club check out (Metropolitano clubs 54 each, finalists more; interior clubs 16, or 23 with the final stage).
- Nothing else was read: no Wikipedia, no Wikidata, no BDFA.

## Counts
32 squads, 1047 squad entries, 1047 distinct men: **0 reuse an existing id, 1047 are new records** (1865 placeholder, see Gaps).
Rule (WS research PM, 9 Dec): no name matching of any kind. Every man printed in a 1975 line-up is a new record whose `sources` is the PDF URL with `#page=N`
(N = the PDF page of his first line-up). No printed link (club page, own article naming club and season) was read, so no man is tied to an existing id. A man printed at two clubs is two records;
reconciliation with other batches is left to a later link-based pass.

## Method
Identity only inside one club's line-ups: printed variants of one man within a club (accent variants, prefix-compatible first names, bare surname) are one record
(25 merges logged in `proposed/unsure_pairs_RB3-ARG75SQR.json` as `same-club-spelling-merge`). A shorter printed form is merged only when exactly one longer form of that surname exists at the club.
New ids are `first-names-surname-1865`; when that id is taken by any person on origin/develop (core, season packs, staging), on origin/research (top-level staging and every incoming folder), on the pushed
RB3-ARG74SQR branch, or by a dropped id of a dedupe merge, or by another 1975 man, the id gets `-2`, `-3`... before `-1865` (an id is only a unique key, not a claim of identity).

## Gaps
- **No births:** the PDF prints none; the men sit on the 1865 placeholder. Country = argentina (nationality not printed). Positions are not printed.
- One line-up pair is split by a page break (Cipolletti 1 - Ferro Carril Oeste 2, PDF page 149: the Ferro heading sits inside the Cipolletti line-up and the Cipolletti tail "STRAK y Carlos Alberto AVANZI ... DT: Juan Carlos Murua" sits 64 lines earlier); patched by script.
- Bench men who never came on and coaches (DT) are not staged. Mixed-case printed names (no capital surname; 6 men) are split as "first names + last token". The mononym ZEZINHO (All Boys) is staged as `zezinho-all-boys-1975` with no first name.
- Stats tables in the volume (player lists with page-break spacing) were not used.
- Sibling lanes running at the same time (e.g. 77SQR) may pick the same free suffix; the fold reports differing records with equal ids, so check that at fold time.

## Next ideas
1. Births only from non-Wikidata pages printing a full date; link-based reconciliation of the 1975 records with the same men in other batches.
2. Same PDF method for the remaining volumes (1973 and earlier).

## Validator (`validate_staging.py --incoming RB3-ARG75SQR --quiet`)
2 errors, 113226 warnings, ~18.5 min. Both errors are expected fold-order artefacts, none on the batch own records: "unknown club" `cipolletti` and `jorge-newbery-junin-ar-unresolved` (clubs staged by RB3-ARG73R/CL, not yet folded into develop). No unknown-person errors (every man is a new record). Warnings are the usual staging ones.
