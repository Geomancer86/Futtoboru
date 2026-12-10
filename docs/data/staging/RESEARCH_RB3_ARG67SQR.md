# RB3-ARG67SQR: Primera 1967 and 1968 squads, redo of the held RB3-ARG67SQ (Argentina)

Rule applied (WS, B3 HANDOVER in PLAN.md): every man printed in a line-up, per season and club, is a NEW sourced record.
No existing id is reused (no club page link or own-article link was used, so reused-by-printed-link = 0). No name matching of any
kind, across clubs, across seasons, or against core/staging. No Wikidata. No births: every man carries the staging placeholder
1865-01-01 (confidence `placeholder`), exactly as 67SQ did for men without a birth.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division", 1967 and 1968 (historical-lineups.com PDFs,
https://www.historical-lineups.com/wp-content/uploads/2019/11/1967.pdf and .../1968.pdf). Text read with PyMuPDF; the parser
finds each club header, then the printed paragraph up to "DT:". Covers the Metropolitano, Nacional, Reclasificatorio and Promocional
of the year. 1967: 1008 line-ups, 33 clubs; 1968: 1028 line-ups, 34 clubs printed, 33 staged. Each person record cites the PDF with `#page=N` of the
first printed page; the note lists up to six pages and how often the man was printed as starter / bench keeper (A.S.) / suplente
(SUP., 1968) / substitute "(minute name)".

## Identity
- One record per distinct printed name (accents and case folded, same club, same season only). A name printed two ways
  ("Zucca" and "Mario Da Silva ZUCCA") stays two records: expect duplicates for a later, sourced merge.
- The same man in 1967 and 1968, or at two clubs, is two records (no printed link).
- Ids: `<name>-<club id>-<year>`; the first-name field is empty for men printed with a surname only; initials stay as printed.
- Country = the club's country (nationality not printed).

## Gaps
- One printed line-up lists only 10 men (1967 Chaco For Ever, p.69), kept as printed (noted in the squad).
- Huracan (Corrientes) 1968 (14 line-ups, ~27 men printed): NOT staged. Its RB3-ARG67R id `huracan-cnq-ar-unresolved` is no club record on develop, so the squad cannot validate (first run: 1 error). Needs a resolved club id (held 67F has `huracan-corrientes`), then re-run from the PDF.
- Positions, coaches (DT), referees not staged. No mid-season `moves`.

## Fold (RB3-ARG67SQR, 2026-12-09)
- `incoming/RB3-ARG67SQR/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 952 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1967/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1968/squads.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
