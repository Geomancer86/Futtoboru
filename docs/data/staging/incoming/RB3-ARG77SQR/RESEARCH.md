# RB3-ARG77SQR: Primera Division 1977 (Metropolitano and Nacional clubs) squads and men, redo of RB3-ARG77SQ

Redo of RB3-ARG77SQ (held: it matched names to existing ids and took 2 births from Wikidata). Method copied from RB3-ARG76SQ (same PDF family, file shapes, id scheme). It supersedes RB3-ARG77SQ (never fold that one).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1977"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1977.pdf; plain GET, no bot check; text with `pdftotext -enc UTF-8`, no -layout; 213 PDF pages).
  Every match prints both XIs (full first names, surname in capitals), substitutes as "(NNm. Name)", the bench ("SUP:" or "SUP.:") and the coach (DT).
  Parsed by script on the page-joined text (some pages print one line-up per wrapped line, others a whole line-up per line; page footers dropped):
  1496 DT lines = 1496 line-up blocks with a club heading. 1494 have the 11 starters as printed; two are staged as printed with fewer
  (Independiente, PDF page 8: 10 men printed, one name is missing in the PDF; Ferro Carril Oeste, PDF page 71: 9 men, the 45 minutes replayed after the match was suspended).
  Staged: the starters and the substitutes who came on; starts and substitute appearances counted per man in each squad note ("as printed": a replayed half counts its starts again).
- Clubs (35 squads): the 23 Metropolitano 1977 clubs and the 12 interior Nacional clubs. Club ids are those of RB3-ARG77R / RB3-ARG77CL on research (no new club), as in RB3-ARG77SQ.
  Printed "CIRC. DEP. (Nicanor Otamendi)" stays `circulo-deportivo-mar-del-plata` (77R/77CL resolution kept; the town may need a check).
- No Wikidata, no BDFA, no es Wikipedia read. The PDF answered the whole row.

## Counts
35 squads, 1071 squad entries, 1071 distinct men: **0 reuse an existing id, 1071 are new records** (1865 placeholder, see Gaps).
Rule (WS research PM, 9 Dec): no name matching of any kind. Every man printed in a 1977 line-up is a new record whose `sources` is the AFA chronicle PDF URL
with `#page=N`, N = the PDF page of his first line-up in the volume. No printed link (club page link, own article naming club and season) was read, so no man is tied to an existing id.
A man printed at two clubs is two records. Reconciliation with the other batches (same man, several ids) is left to a later link-based pass.

## Method
Identity only inside one club's line-ups: variants of one man within a club (accents, case, a first-name prefix or an initial against the fuller name, a bare surname against the full name) are one record;
**19 merges** logged in `proposed/unsure_pairs_RB3-ARG77SQR.json` as `same-club-spelling-merge` (all first-name-prefix cases, e.g. "Jorge KALISZUK" with "Jorge Néstor KALISZUK"). A short variant is merged only when exactly one fullest variant of the same surname at that club fits; none was ambiguous.
New ids are `first-names-surname-1865`; when that id is already used by any person id on develop or research (staging, incoming, core, season packs, dropped ids of dedupe merges) or by another 1977 man, the id gets `-2`, `-3`... before `-1865`
(an id is only a unique key here, not a claim of identity; develop and research already hold nearly every plain `-1865` id of these names, so almost all 1977 ids carry a number).

## Gaps
- **No births:** the PDF prints none; the 1071 men sit on the 1865 placeholder (RB3-ARGBIRTH does births). Country = argentina (nationality not printed). Positions are not printed.
- One bare printed name with no first name is not staged: "RIVADENEIRA" (San Martin Tucuman, one substitute appearance): a man needs first names to get an id.
- One line-up is split by a page break (Quilmes, PDF page 20: the tail "Angel FILARDO, Sergio Elio Angel FORTUNATO y Edgardo Luis PARUZZO" is printed later, after another match); patched by script, and the Estudiantes (La Plata) block it swallowed is read on its own.
  A "((69m." typo (Sabella, River) and one unclosed "(60m." (Racing) are read as printed intent. Bench men who never came on and coaches (DT) are not staged. Mixed-case printed names are split as "first names + last token".

## Next ideas
1. Births only from non-Wikidata pages printing a full date; link-based reconciliation of the 1977 records with the same men in other batches.
2. Same PDF method for the remaining volumes still on the old name-matching batches.

## Validator
See the line appended below after the run.
`validate_staging.py --incoming RB3-ARG77SQR --quiet` (about 15 min): 1 error, an expected fold-order artefact: unknown club `cipolletti` (staged by RB3-ARG67F in incoming, not yet folded). No unknown-person errors (every man is a new record). 113272 warnings are the usual staging ones (none on this batch's own records beyond "no position").
