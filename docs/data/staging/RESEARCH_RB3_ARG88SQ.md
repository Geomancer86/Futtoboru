# RB3-ARG88SQ: Primera Division 1988-89 (league and Liguilla 1989) squads and men

Sister batch of RB3-ARG83SQ (same source family, file shapes and identity rule).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1988-89 - Liguilla 1989"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1988-89.pdf; plain GET, 200, 158 pages). Every league match (pp.3-77) and every Liguilla match
  (pp.127-140) prints both XIs with full first names and surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT.).
- Reading: `pdftotext -enc UTF-8`; page headers and page numbers removed, text joined, then each of the 21 club labels followed by an optional score and the line-up up to "DT.:" parsed with one regex.
  **858 line-up blocks parsed (= 858 "DT.:" marks: 760 league + 98 Liguilla); every block has exactly 11 starters.**
  Fixes by rule: double-bracket substitutions "((55m. A) (60m. B))" flattened; a printed missing comma ("CORTEZ (62m. X) Ricardo Daniel KUZEMKA", Instituto) separated at the substitution; "(88m Name)" without the dot accepted; Newell's blocks where the score is not printed read all the same.
  `#page=N` is the physical PDF page of the man's first line-up (the printed page number is the same).
- Clubs (21): the 20 clubs of the 1988-89 Primera plus Chaco For Ever (Liguilla only, 4 line-ups). Ids are those of `league_table_1988-89_argentina-primera_RB3-ARG88R.csv` and the Liguilla `results_1988-89_*_RB3-ARG88R.csv`.
  One `-ar-unresolved` id appears there and is mapped by RB3-ARG85CL: `deportivo-armenio-ar-unresolved` -> `deportivo-armenio` (85CL "new club", unverified). All other 20 ids are not unresolved.
  Label -> id: Argentinos Juniors argentinos-juniors; Boca Juniors boca-juniors; Chaco For Ever chaco-for-ever; Dep. Mandiyu deportivo-mandiyu; Deportivo Armenio deportivo-armenio; Deportivo Espanol deportivo-espanol-buenos-aires; Estudiantes estudiantes-la-plata; Ferro ferro-carril-oeste; Gimnasia gimnasia-y-esgrima-la-plata; Independiente club-atletico-independiente; Instituto instituto-atletico-central-cordoba; Newell's newells-old-boys; Platense platense; Racing (Cordoba) racing-cordoba-1965; Racing Club racing-club-avellaneda; River river-plate-buenos-aires; Rosario Central rosario-central; San Lorenzo san-lorenzo-de-almagro; San Martin (Tucuman) club-atletico-san-martin-tucuman; Talleres talleres-cordoba; Velez velez-sarsfield.
- Season folder: `seasons/1988-89` (the season key of RB3-ARG88R's CSVs).

## Counts
21 squads, 562 distinct men, **all new sourced records, 0 reused**. Ids are `<name>-<club id>-1988-89`; no `-2` was needed. Starts add up to 9438 = 858 x 11.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record; the PDF prints no club-page links, so no id is reused. A man at two clubs in 1988-89 is two records
(the PDF's own "procedencia" tables show a few moves, none is a printed link to an id). Spelling merges only inside one club, limited to case/accent/spacing and a first-name prefix (or initial) against the full name, same surname, only when exactly one fuller form exists: **1 merge**:
- boca-juniors: "Carlos NAVARRO MONTOYA" = "Carlos Fernando NAVARRO MONTOYA" (first-name prefix)
No accent/case/spacing variants and no ambiguous prefix pair arose. Starts/substitute appearances are in each record's notes.

## Gaps
- **No births:** the line-ups print none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged (bench names print without capitalised surnames, so first name and surname cannot be split by rule). The PDF's closing per-club tables (JUGADOR, PJ, GC, EXP, PROCEDENCIA, pp.86-125 and 144-157, two interleaved columns) list further men who never played; not parsed (layout too mixed to read without guessing).
- A man at two clubs is two records; the same real man also appears as separate records in other seasons (dedupe is a later step that needs a linking source). No `moves` rows (no transfer dates printed).

## Next ideas
1. Parse the closing JUGADOR tables (`pdftotext -layout`) for men with 0 appearances and "procedencia" (previous club, a printed link for moves). 2. Births from non-Wikidata pages printing a full date. 3. Same method for 1989-90 and 1990-91.

## Fold (RB3-ARG88SQ, 2026-12-09)
- `incoming/RB3-ARG88SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 562 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1988-89/squads.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
