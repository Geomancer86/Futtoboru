# RB3-ARG76SQ: Primera Division 1976 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG73SQ / RB3-ARG75SQ / RB3-ARG77SQ (same method, source family, file shapes and id scheme).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1976"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1976.pdf; plain GET, 200, no bot check; text with `pdftotext -enc UTF-8`, no -layout).
  Every match prints both XIs (full first names, surname in capitals), substitutes as "(NNm Name)" (the full stop and, in a few lines, the "m" are missing), the bench (SUP.) and the coach (DT).
  Parsed by script: 1306 DT lines = 1306 line-up blocks with a club heading; every block has exactly 11 starters. Staged: the 11 starters and the substitutes who came on;
  starts and substitute appearances counted per man in each squad note. Metropolitano blocks (before the heading "CAMPEONATO NACIONAL 1976") and Nacional blocks (after it, with the knockout rounds) are told apart for the two-clubs rule below.
- Clubs (34 squads): the 22 Metropolitano 1976 clubs (All Boys, Argentinos Juniors, Atlanta, Banfield, Boca, Chacarita, Colon, Estudiantes LP, Ferro, Gimnasia LP, Huracan, Independiente,
  Newell's, Quilmes, Racing, River, Rosario Central, San Lorenzo, San Telmo, Temperley, Union, Velez) and the 12 interior clubs of the Nacional (Aldosivi, Atletico Ledesma, Atletico Tucuman, Central Norte,
  Gimnasia Jujuy, Huracan Comodoro Rivadavia, Platense, San Lorenzo Mar del Plata, San Martin Mendoza, San Martin Tucuman, Sportivo Patria, Talleres). Club ids are those of
  `league_table_1976_argentina-*_RB3-ARG73R.csv` (no new club); Ledesma uses `atletico-ledesma-libertador-general-san-martin-ar-unresolved` and San Lorenzo MdP `san-lorenzo-mar-del-plata-1965` as printed there.
  Per-club block counts check out (Metropolitano clubs 31 or 33; Nacional 16-21).
- Fallback (es Wikipedia club-season articles, club rosters, BDFA, Wikidata): not needed, the 1976 volume exists and answered the whole row.

## Counts
34 squads, 977 squad entries, 977 distinct men: **0 reuse an existing id, 977 are new records** (1865 placeholder, see Gaps).
Rule (WS research PM, 9 Dec; replaces the first pass of this batch, which matched by name): no name matching of any kind. Every man printed in a 1976 line-up is a new record
whose source is the AFA chronicle (`sources` = the PDF URL with `#page=N`, N = the PDF page of his first line-up in the volume). No printed link (club page link, own article naming club and season) was read for this
batch, so no man is tied to an existing id; no Wikidata used. A man printed at two clubs is two records. Reconciliation with the other batches (same man, several ids) is left to a later link-based pass.

## Method
Only identity inside one club's line-ups: printed variants of one man within a club (prefix-compatible first names, bare surname, accent variants) are one record (45 merges logged in
`proposed/unsure_pairs_RB3-ARG76SQ.json` as `same-club-spelling-merge`). New ids are `first-names-surname-1865`; when that id is already taken by any staged or core man (or by another 1976 man) the id gets `-2`, `-3`... before `-1865`
(an id is only a unique key here, not a claim of identity; `oscar-mas-1865` is a dropped id of a dedupe merge, so Oscar Mas is `oscar-mas-river-plate-buenos-aires-1976`).

## Gaps
- **No births:** the PDF prints none; the 977 men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina (nationality not printed). Positions are not printed.
- One bare printed surname with no first name is not staged: "CACERES" (Aldosivi, one substitute appearance, no other Caceres at that club): a man needs first names to get an id.
- Three line-ups are split by page breaks in the PDF (Quilmes in a Nacional game: tail printed 64 lines earlier; River Plate 0 - Boca Juniors 2: the line-up sits above its heading; one Atletico Tucuman
  line-up prints "DTs:" for two coaches); patched by script. Bench men who never came on and coaches (DT) are not staged. Mixed-case printed names (no capital surname) are split as "first names + last token".

## Next ideas
1. Births only from non-Wikidata pages printing a full date; link-based reconciliation of the 1976 records with the same men in other batches.
2. Same PDF method for the 1974 volume (RB3-ARG74SQ).

## Validator (`validate_staging.py --incoming RB3-ARG76SQ`, ~18 min)
2 errors, both expected fold-order artefacts, 0 on the batch own records: "unknown club" `atletico-ledesma-libertador-general-san-martin-ar-unresolved` and `sportivo-patria-formosa`
(clubs staged by RB3-ARG73R/CL, not yet folded). No unknown-person errors (every man is a new record). 113085 warnings are the usual staging ones. (An earlier run found `oscar-mas-1865` dropped by a dedupe merge; renamed `oscar-mas-river-plate-buenos-aires-1976`.)
