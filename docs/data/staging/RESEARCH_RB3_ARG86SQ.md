# RB3-ARG86SQ: Primera Division 1986-87 squads and men

Sister batch of RB3-ARG82SQ (same source family, file shapes and identity rule).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1986-87"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1986-87.pdf; plain GET, 200, 1.7 MB, 117 pages; 1987.pdf, 1986.pdf, 1986-1987.pdf are 404).
  Pages 3-78 print the 1986-87 championship match by match, pp. 78 the relegation tie-break (Platense v Temperley), pp. 106-112 the Liguilla Pre-Libertadores 1987.
  Every match prints both XIs with full first names and surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8` per page, page header and number removed; a block starts at a known club heading (name + score) and ends at "SUP.:" (or "DT:" where SUP. is not printed).
  **794 line-up blocks parsed, every one with exactly 11 starters.** `#page=N` is the physical PDF page where the man first appears.
- Two suspended matches (Estudiantes-Boca p44, "39 m. Suspendido por agresion al arbitro"; Talleres-Union p74, "77 m. Suspendido por un corte de energia electrica") print line-ups again for the replay, hence 397 printed matches, not 380 + 14 + 1.
- One print error repaired in parsing: p19 Argentinos Juniors "(83m. Armando Javier DELY VALDES, Armando Daniel MARTINEZ" has no closing bracket; read as the substitution plus the next starter (pages 18 and 27 print the same XI order with Dely Valdes as a starter).
- Clubs: the 20 clubs of the 1986-87 Primera (ids of `league_table_1986-87_argentina-primera_RB3-ARG85R.csv`) plus the three Liguilla quarter-finalists outside it, with the ids of
  `results_1986-87_argentina-primera-liguilla-pre-libertadores_RB3-ARG85R.csv`: `banfield-athletic-club`, `club-atletico-belgrano`, `deportivo-armenio-ar-unresolved` (resolution by RB3-ARG85CL). 23 squads.
- The season folder key is `1986-87` (the key RB3-ARG85R uses).

## Counts
23 squads, **599 distinct men after 1 same-club merge; all 599 new sourced records, 0 reused.**
Ids are `<full-name-slug>-<club id>-1986-87`, unique inside the batch.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record; a man at two clubs in the season would be two records (club id is in the id).
Spelling merges only inside one club (accent/case, or first-name prefix against the full name, same surname, only when exactly one longer form exists): 1 merge
(also in proposed/unsure_pairs_RB3-ARG86SQ.json):
- racing-club-avellaneda: "Enrique Washington OLIVERA" = "Enrique OLIVERA"

Same-surname men with different first names in one club stay two men.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. The per-club roster pages (pp. 87-105, 113-116: surname, first names, PJ/goals, previous club "procedencia") list more men than played in the line-ups
  (players with 0 games); they were not staged (method of RB3-ARG82SQ). No `moves` rows. Relegation tie-break and Liguilla line-ups are included as printed.
- The same real man appears as separate records in other seasons' batches (dedupe is a later step that needs a linking source).

## Fold (RB3-ARG86SQ, 2026-12-09)
- `incoming/RB3-ARG86SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 599 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG86SQ.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1986-87/squads.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
