# RB3-ARG82SQ: Primera Division 1982 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG79SQ (same source family, file shapes and identity rule). The 1982 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1982"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1982.pdf; plain GET, 200, 2.7 MB). Every Nacional and Metropolitano match prints both XIs with full first names and
  surnames (surname in capitals), substitutes as "(NNm. Name)" (once "(75' Name)"; four double changes as "((18m. A) (64m. B))"), the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8` per page, page headers and their page numbers removed, all text joined into one stream; a block starts at a club heading
  (name + optional score) followed by a ";"-separated line-up and ends at "SUP.:". Some pages print whole matches on one long text line, so the parse is over the joined stream, not per line.
  **1229 line-up blocks parsed, every one with exactly 11 starters.** `#page=N` is the physical PDF page (form-feed index) of the block where the man first appears.
- Clubs: 19 Metropolitano 1982 clubs + the 13 interior clubs of the Nacional = 32 squads. Club ids are those of
  `league_table_1982_argentina-metropolitano_RB3-ARG81R.csv` and `league_table_1982_argentina-nacional-{a..d}_RB3-ARG81R.csv`; the unresolved ids (`-ar-unresolved`) and
  `san-lorenzo-mar-del-plata-1965` are as written there (resolutions by RB3-ARG81CL).

## Counts
32 squads, 895 printed names, **887 distinct men after 8 same-club merges; all 887 new sourced records, 0 reused.**
Ids follow the RB3-ARG67SQR scheme `<full-name-slug>-<club id>-1982`; each was checked against every `"...-1982"` id on origin/develop and origin/research (no origin/b3/R-* branch exists), no clash, and unique inside the batch.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record. The PDF prints no club-page links, so no id is reused.
A man at two clubs in 1982 is two records (club id is in the id). Spelling merges only inside one club, limited to accent difference or a first-name prefix against the full name, same surname: 8 merges
(counts are starts+substitute appearances of each variant):
- nueva-chicago: "Claudio José LARRAMENDI" (50+0) = "Claudio LARRAMENDI" (1+0)
- estudiantes-santiago-del-estero-ar-unresolved: "Rafael Guido GARNICA" (1+3) = "Rafael GARNICA" (1+0)
- estudiantes-santiago-del-estero-ar-unresolved: "Carlos Alberto ALMARAS" (1+0) = "Carlos ALMARAS" (5+0)
- club-atletico-independiente: "Alejandro Esteban BARBERON" (2+0) = "Alejandro BARBERON" (1+0)
- club-atletico-union-santa-fe: "Ricardo Santos LOGIACONO" (35+7) = "Ricardo LOGIACONO" (0+1)
- club-atletico-union-santa-fe: "Osvaldo Salvador ESCUDERO" (36+4) = "Osvaldo ESCUDERO" (1+0)
- estudiantes-la-plata: "Miguel Ángel LEMME" (28+9) = "Miguel Angel LEMME" (0+1)
- racing-cordoba-1965: "Osvaldo Inre COLOCCINI" (46+0) = "Osvaldo COLOCCINI" (1+0)

Each merged record repeats its variants in its notes. Same-surname men with different first names in one club stay two men.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. No `moves` rows. Playoff / final-stage matches are included as printed.
- The same real man appears as separate records in other seasons' batches (dedupe is a later step that needs a linking source).

## Validator
`validate_staging.py --incoming RB3-ARG82SQ --quiet`: see the lane report line (errors expected only as fold-order cross-references to clubs staged by RB3-ARG81CL).

## Fold (RB3-ARG82SQ, 2026-12-09)
- `incoming/RB3-ARG82SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 620 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/squads.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
