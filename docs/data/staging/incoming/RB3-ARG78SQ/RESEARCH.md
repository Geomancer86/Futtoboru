# RB3-ARG78SQ: Primera Division 1978 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG74SQ / 75SQ / 76SQ / 77SQ (same source family and file shapes); identity step changed by the PM rule of 9 Dec (below). The 1978 volume was found, so no fallback to es Wikipedia was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1978"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1978.pdf; plain GET, 200, 200 pages). Every Metropolitano and Nacional match prints both XIs with
  full first names + surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: the 1978 pages are single-column; text via `pdftotext -enc UTF-8` (no two-column cut needed), page headers removed, text flattened and split at
  the printed club headings (a fixed list of 34 headings followed by the score), up to each "DT:". **1320 line-up blocks parsed, every one with exactly 11 starters** (1320 "DT:" marks, none unmatched).
  Source typos absorbed: an unclosed substitute bracket "(67m. Name y ...", "SUP:" without the second dot, a missing ";" after a substituted man.
- Clubs: the 22 Metropolitano 1978 clubs and the 12 interior clubs of the Nacional = 34 squads. Club ids are those of `league_table_1978_argentina-metropolitano_RB3-ARG77R.csv` and the Nacional A-D tables;
  where those carry an `-ar-unresolved` id the RB3-ARG73CL / 77CL resolutions are used: `atletico-ledesma-libertador-general-san-martin`, `deportivo-roca-general-roca`, `alvarado-mar-del-plata`,
  `altos-hornos-zapla-palpala` (as RB3-ARG74SQ; the older `altos-hornos-zapla` is the 1969 Copa Argentina record). Other interior clubs: `racing-cordoba-1965`, `club-atletico-tucuman`, `club-atletico-patronato`,
  `juventud-antoniana-salta`, `gimnasia-y-esgrima-de-mendoza`, `club-atletico-san-martin-mendoza`, `club-atletico-san-martin-tucuman`, `talleres-cordoba`. Every club id exists in `clubs.json` on origin/research;
  the four unresolved-id clubs were staged by RB3-ARG73CL / 77CL (not on develop): "unknown club" until those fold.

## Counts
34 squads, 1000 squad entries = 1000 distinct men, **all 1000 new sourced records, 0 reused**. 13 men printed with prefix-compatible first names inside one club
(e.g. "Roberto Marcelo SALOMONE" / "Roberto SALOMONE" at Atlanta) are one man in that club's squad.
703 of the new ids carry a `-1865-N` suffix because the plain `first-names-surname-1865` id is already taken by a staged man of the same name (a different record, not matched).

## Identity (PM rule of 9 Dec, "B3 HANDOVER" in PLAN.md on origin/research)
**No name matching of any kind.** A first version of this batch (commit d180b3bcc, on the same branch) reused 733 ids by exact/prefix/probable name; that was dropped and the step redone:
every printed man is a new record (`first-names-surname-1865`, then `-1865-2`, ... when that id exists in core, packs, staging, any incoming folder on origin/research or b3/R-RB3-ARG76SQ, any ids.json or retired list).
The PDF prints no club-page links or articles, so no man is tied to an existing id. A man at two clubs in 1978 is two records. No unsure-pairs and no ids-not-on-develop files: nothing is reused.
Each person carries the PDF URL with `#page=N` (page of his first line-up) and up to 8 pages in the note; the squad note lists starts and sub appearances per man.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all 1000 men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. A match replayed after suspension counts its starts twice (as printed).
- No `moves` rows (no transfer dates printed). The same real man appears as separate records in the 1965-77 batches and here: dedupe is a later step that needs a linking source.

## Next ideas
1. Births from non-Wikidata pages printing a full date (club history pages, BDFA player pages).
2. Same PDF method for 1979 and 1980 (same upload folder; pdftotext is enough).
3. Linked-source dedupe of the same men across the 1965-78 squad batches once a page ties them.

## Validator
`validate_staging.py --incoming RB3-ARG78SQ`: see the report line of the lane (errors expected only as fold-order cross-references: unknown club ids staged by RB3-ARG73CL/77CL).
