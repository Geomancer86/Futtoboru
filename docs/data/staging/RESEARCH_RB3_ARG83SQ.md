# RB3-ARG83SQ: Primera Division 1983 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG79SQ (same source family, file shapes and identity rule). The 1983 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1983"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1983.pdf; plain GET, 200, 192 pages; the PDF's first page header misprints 1974). Every Metropolitano and Nacional match prints both XIs with full first names and surnames
  (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8`; page headers and page numbers removed, text joined, then each club heading (name + score) followed by the line-up up to "DT:" parsed with one regex over the 32 club labels.
  **1082 line-up blocks parsed (= 1082 "DT:" marks); 1081 have exactly 11 starters.** The exception is Ferro Carril Oeste v Racing Club (Nacional, replayed 15 minutes, PDF p.150): the printed line-up lists 10 men (as printed).
  Hand fixes: double-bracket substitutions "((55m. A) (60m. B))" flattened to two ordinary ones; one printed typo "VARGAS RIOS (69m. Gustavo Abel DEZOTTI) RIOS" (Newell's, p.25) read as "VARGAS RIOS".
  `#page=N` is the physical PDF page (form-feed index) of the man's first line-up.
- Clubs: 19 Metropolitano 1983 clubs + the 13 other clubs of the Nacional = 32 squads. Club ids are those of
  `league_table_1983_argentina-metropolitano_RB3-ARG81R.csv` and `league_table_1983_argentina-nacional-first-stage-a..h_RB3-ARG81R.csv`; the seven `-ar-unresolved` ids use the RB3-ARG73CL/77CL/81CL resolutions
  (altos-hornos-zapla-palpala, atletico-santa-rosa-la-pampa, renato-cesarini-rosario, atletico-concepcion-tucuman, loma-negra-olavarria, andino-la-rioja, union-san-vicente-cordoba).
  Those clubs are staged by RB3-ARG73CL/77CL/81CL.

## Counts
32 squads, 857 distinct men, **all new sourced records, 0 reused**. Ids are `<name>-<club id>-1983`; none was taken (checked on origin/develop, origin/research, origin/main and ws/RESEARCH-FOLD-1210), so no `-2`.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record. The PDF prints no club-page links, so no id is reused.
A man at two clubs in 1983 is two records. Spelling merges only inside one club, limited to case/accent/spacing and a first-name prefix (or initial) against the full name, same surname, only when exactly one fuller form exists: 7 merges:
- kimberley-mar-del-plata: "Argentino DA SILVA" = "Argentino Javier DA SILVA" (first-name prefix)
- renato-cesarini-rosario: "Victor Salvador D' AGOSTINO" = "Victor Salvador D'AGOSTINO" (accent/case/spacing)
- platense: "Eduardo HERNANDEZ" = "Eduardo Daniel HERNANDEZ" (first-name prefix)
- nueva-chicago: "Domingo Antonio D' ANDREA" = "Domingo Antonio D'ANDREA" (accent/case/spacing)
- loma-negra-olavarria: "Norberto Horacio D'ANGELO" = "Norberto Horacio D' ANGELO" (accent/case/spacing)
- loma-negra-olavarria: "Victor Hugo ARROYO" = "Víctor Hugo ARROYO" (accent/case/spacing)
- club-atletico-union-santa-fe: "Norberto Horacio D'ANGELO" = "Norberto Horacio D' ANGELO" (accent/case/spacing)
Counts of starts/substitute appearances are in each record's notes. No ambiguous prefix pair arose.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. A man at two clubs is two records; the same real man also appears as separate records in other seasons (dedupe is a later step that needs a linking source).
- No `moves` rows (no transfer dates printed). Playoff / final-stage matches are included as printed in the volume.

## Next ideas
1. Births from non-Wikidata pages printing a full date. 2. Same method for 1984. 3. Linked-source dedupe across the 1965-83 squad batches.

## Fold (RB3-ARG83SQ, 2026-12-09)
- `incoming/RB3-ARG83SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 857 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1983/squads.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
