# RB3-ARG73SQR: Primera Division 1973 (Metropolitano and Nacional clubs) squads and men

Redo of RB3-ARG73SQ (held: it matched names). Same method, source family, file shapes and id scheme as RB3-ARG76SQ (on research).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1973"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1973.pdf; plain GET, 200; text with `pdftotext -enc UTF-8`, no -layout).
  Every match prints both XIs (full first names, surname in capitals; a few surnames in mixed case), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
  Parsed by script: 1005 line-up blocks with a club heading, every block has exactly 11 starters. Staged: the 11 starters and the substitutes who came on;
  starts and substitute appearances counted per man in each squad note.
- Blocks: Metropolitano 544 (17 clubs x 32), Nacional 461 (30 clubs; zone games, plus the 3-match final round of Atlanta, River Plate, Rosario Central, San Lorenzo).
  Per-club counts check out (Metropolitano 32 each; Nacional 14-18).
- Clubs (30 squads): the 17 Metropolitano 1973 clubs (All Boys, Argentinos Juniors, Atlanta, Boca, Chacarita, Colon, Estudiantes LP, Ferro, Gimnasia LP, Huracan, Independiente,
  Newell's, Racing, River, Rosario Central, San Lorenzo, Velez) and the 13 interior Nacional clubs (Atletico Tucuman, Belgrano, Chaco For Ever, Cipolletti, Gimnasia Jujuy,
  Independiente Rivadavia, Instituto, Juventud Antoniana, Kimberley, San Lorenzo Mar del Plata, San Martin Mendoza, San Martin Tucuman, Desamparados). Club ids are those of
  `league_table_1973_argentina-*_RB3-ARG73R.csv` (no new club); San Lorenzo MdP is `san-lorenzo-mar-del-plata-1965` as printed there.

## Counts
30 squads, 827 squad entries, 827 distinct men: **0 reuse an existing id, 827 are new records** (all placeholder, see Gaps).
Rule (WS research PM, 9 Dec): no name matching of any kind. Every man printed in a 1973 line-up is a new record whose source is the AFA chronicle
(`sources` = the PDF URL with `#page=N`, N = the PDF page of his first line-up in the volume). No printed link (club page link, own article naming club and season) was read for this
batch, so no man is tied to an existing id; no Wikidata used. A man printed at two clubs is two records. Reconciliation with the other batches is left to a later link-based pass.

## Method
Only identity inside one club's line-ups: printed variants of one man within a club (prefix-compatible first names with the same surname, bare surname, accent and apostrophe variants) are one record
(64 merges logged in `proposed/unsure_pairs_RB3-ARG73SQR.json` as `same-club-spelling-merge`; e.g. "ZEZINHO" = "Jose Carlos Andrade ZEZINHO", "MANOEL MARIA" = "Evangelista Barbosa Dos Santos MANOEL MARIA").
New ids are `first-names-surname-1865`; when that id is already taken by any staged or core man (develop plus origin/research staging, the held 73SQ excluded) or by another 1973 man, the id gets `-2`, `-3`... before `-1865`
(an id is only a unique key here, not a claim of identity).

## Gaps
- **No births:** the PDF prints none; the 827 men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina (nationality not printed). Positions are not printed.
- Two printed names with no first names are not staged (logged `not-staged-no-first-names`): "PUJOL" (Chaco For Ever goalkeeper, 5 starts) and "PABLINO" (Chaco For Ever, one substitute appearance).
- One line-up is missing in the PDF: Nacional zone A, 6th round, Racing Club 4 - Chacarita Juniors 1 (played 26 Oct) prints the Racing heading and score with no line-up (Chacarita's is printed). Racing has 14 Nacional blocks, not 15.
- Bench men who never came on and coaches (DT) are not staged. Mixed-case printed surnames ("Rubén Norberto Diaz", "Daniel Buglione") are split as "first names + last token".

## Next ideas
1. Births only from non-Wikidata pages printing a full date; link-based reconciliation with the same men in other batches.
2. Same method for the 1974 and 1975 volumes.
