# RB3-ARG87SQ: Primera Division 1987-88 squads and men

Sister batch of RB3-ARG83SQ (same source family, file shapes and identity rule).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1987-88 - Liguilla 1988"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1987-88.pdf; plain GET, 200; the first page header misprints 1974; `1988.pdf` and `1987.pdf` do not exist, 404).
  Every match of the Campeonato (38 rounds), the Liguilla Pre-Libertadores and the playoffs prints both XIs with full first names and surnames (surname in capitals),
  substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8`; page headers and page numbers removed, text joined; each "DT:" mark is tied to the nearest preceding club heading (club label + score),
  and the line-up before "SUP.:" is split on commas, semicolons and " y ". **828 line-up blocks parsed (= 828 "DT:" marks), every one with exactly 11 starters.**
  Hand fixes (by rule): double-bracket substitutions "((41m. A) (75m. B))" flattened to two ordinary ones; line-ups printing ";" between lines read as commas.
  `#page=N` is the physical PDF page of the man's first line-up.
- Clubs: the 20 clubs of `league_table_1987-88_argentina-primera_RB3-ARG85R.csv` plus `deportivo-mandiyu` (Corrientes), which plays the Liguilla Pre-Libertadores quarter-final (8 June 1988, two legs) and prints two line-ups.
  Club ids are those of RB3-ARG85R; `deportivo-armenio` is the RB3-ARG85CL resolution of `deportivo-armenio-ar-unresolved`. Instituto v San Lorenzo (round 35) was not played (printed: awarded to San Lorenzo), so it has no line-up. Season key `1987-88` as in RB3-ARG85R.

## Counts
21 squads, 549 distinct men, **all new sourced records, 0 reused**. Ids are `<name>-<club id>-1987-88`.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record; a man at two clubs would be two records.
Spelling merges only inside one club, limited to case/accent/spacing and a first-name prefix (or initial) against the full name, same surname, only when exactly one fuller form exists: 1 merge:
- racing-club-avellaneda: "Marcelo ASTEGGIANO" = "Marcelo Fabián ASTEGGIANO" (first-name prefix)

Same-surname pairs inside one club with different first names (Diaz, Rodriguez, Godoy, Russo, Costas...) are kept as different men. Starts and substitute appearances are in each record's notes.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina). Positions not staged.
- Bench men who never came on and coaches (DT) are not staged. No `moves` rows (no transfer dates printed).

## Fold (RB3-ARG87SQ, 2026-12-09)
- `incoming/RB3-ARG87SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 549 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1987-88/squads.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
