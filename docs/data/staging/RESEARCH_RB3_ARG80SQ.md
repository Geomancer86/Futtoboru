# RB3-ARG80SQ: Primera Division 1980 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG79SQ (same source family, file shapes and identity rule). The 1980 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1980"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1980.pdf; plain GET, 200, 185 pages). Every Metropolitano and Nacional match prints both XIs with full first names and
  surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8` (raw order); page headers and their page number removed; the text flattened per page; a block = club heading + score + line-up up to "DT:".
  **1104 line-up blocks (1104 "DT:" marks)**; all have 11 starters except two source faults below. `#page=N` is the physical PDF page (form-feed index) where the man's first printed line-up sits.
- Repairs of the text layer: double substitutions printed "((7m. A) (80m. B))" read as two substitutes; one unclosed "(75m. Christian Juan ANGELETTI;" (Independiente) closed by hand; two blocks whose heading was swallowed by the previous block
  (Platense "...Pesoa.DT:" with no space, and Atletico Tucuman p.128) split at the next club heading.
- Source faults kept as printed: (1) Atletico Tucuman, p.128: the line-up text ends at "y Adolfo Froilán" (surname lost in the PDF, the next club's block follows); the fragment is not a full printed name and is NOT staged;
  the other 10 men of that block are. (2) San Lorenzo, p.127: the line-up prints 12 names (four forwards: LAZBAL, CORRO, RIZZI y MORANDINI); all 12 staged. One printed typo "Roberto MIguel Ángel ANDRADA" is merged (below).
- Clubs: 19 Metropolitano 1980 clubs (RB3-ARG77R `league_table_1980_argentina-metropolitano`, incl. Talleres of Cordoba) + the 11 interior clubs of the Nacional (`...-nacional-{a..d}`) = **30 squads**. Club ids are those of the 77R tables;
  the one `-ar-unresolved` id (`concepcion-tucuman-ar-unresolved`, PDF "Atl. Concepcion (Banda del Rio Sali)") uses the RB3-ARG77CL resolution `atletico-concepcion-tucuman` (a `probable` fold in 77CL).
  `racing-cordoba-1965` = PDF "Racing (Cordoba)", `san-lorenzo-mar-del-plata-1965` = "San Lorenzo (M.D.P.)", `club-sportivo-independiente-rivadavia` = "Indep'te Riv. (Mendoza)".

## Counts
30 squads, 820 squad entries = 820 distinct men, **all 820 new sourced records, 0 reused**. Ids follow the PM rule of 9 Dec (RB3-ARG67SQR scheme) `<first-names-surname>-<club id>-1980`, which cannot collide with other parallel batches (one man per name per club after the merges; checked unique).

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record (id `<name>-<club id>-1980`). The PDF prints no club-page links, so no id is reused.
A man at two clubs in 1980 is two records. Spelling merges only inside one club, limited to case/accent and a first-name prefix against the full name with the same surname: 7 merges (counts are starts+sub appearances):
- club-atletico-central-norte-salta: "Roberto MIguel Ángel ANDRADA" (0+1) = "Roberto Miguel Ángel ANDRADA" (3+5)
- club-atletico-union-santa-fe: "Roberto BATTELLINI" (0+1) = "Roberto Hugo BATTELLINI" (8+0)
- club-sportivo-independiente-rivadavia: "Jorge Iván CORTEZ" (1+0) = "Jorge Ivan CORTEZ" (12+1)
- platense: "Horacio MAGALHAES" (1+0) = "Horacio Arturo MAGALHAES" (36+4)
- racing-cordoba-1965: "Jorge MALDONADO" (0+2) = "Jorge Eduardo MALDONADO" (4+3)
- rosario-central: "Héctor CHAZARRETA" (1+0) = "Héctor Alberto CHAZARRETA" (21+5)
- san-lorenzo-mar-del-plata-1965: "Jorge DIMURO" (0+1) = "Jorge Eduardo DIMURO" (0+4)
No short form had two possible full forms (0 ambiguous). Same-surname men with different first names in one club stay two men.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. A man at two clubs is two records; the same real man also appears as separate records in the other 1965-79 batches (dedupe needs a linking source).
- No `moves` rows (no transfer dates printed). Playoff / final-stage matches are included as printed.
- Metropolitano 1980 had 19 clubs in the 77R table (Talleres joined under Resolution 1309); Instituto, Racing (Cordoba) and the other interior clubs appear in the Nacional only.

## Validator
`validate_staging.py --incoming RB3-ARG80SQ --quiet`: see the lane report line.

## Fold (RB3-ARG80SQ, 2026-12-09)
- `incoming/RB3-ARG80SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 820 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980/squads.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
