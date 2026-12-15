# SAME-MAN-R (D108): same-man links, staging

Files: `same_man_links.json`, `same_man_candidates_SAME-MAN-R.csv`; built by `tools/data/build_same_man_links.py` (rules in its docstring;
`same_man_scan.py` lists same-name groups; `same_man_manual_reads.json` holds hand-read BIRTH-EQ links). Schema check: `validate_staging.py`.

## Format
`{"version":1,"rule":"D108","links":[{id, people:[ids...], basis, confidence, note, evidence:[{source, cite, prints, printsTie}]}]}`
- `people[0]` is the KEPT record (the one with his own article, sourced birth); the rest are per-club-season records to alias onto it.
- `basis`: `printed-tie` (a read has printsTie=true) or `two-reads` (two different documents). `id` = `same-man-<kept id>`.

## Counts
- printed-tie: 0 (no document in staging prints both ids' seasons as one man). two-reads: 38 links, 145 ids (ARG-SPAN 37, BIRTH-EQ 1 = Norberto Menendez).
- ARG-SPAN: the man's own article (full name, full birth, club span covering season Y) + the AFA Cronicas print of the same full name at that club in Y; unique name at the club.
- Held back: 1613 rows in the candidates CSV: ~1100 same-name groups of placeholder-only ids (name + adjacent year, forbidden), ~200 real man vs a print at another club,
  ~115 real men with no quoted span (only a 1965 table row or prose), spans not covering Y, birth conflicts (Poletti 1946-06-20 v 07-21),
  Veron/Pachame/Raimondo (equal birth, but the second read is Wikidata only), A.Molina v Americo Molina (RSSSF prints "A." only; no source prints Americo),
  McCloy and Lambie (no second id exists in a later pack; birth-day drift).

## SAME-MAN-B (loader) must
1. Read `same_man_links.json` from the staged/pack data; build alias map `people[1:] -> people[0]` per link (same shape as `aliases.json`).
2. Resolve ids through it wherever a start loads squads, so two starts hold one man once and a career card spans seasons; keep the dropped ids' numbers (append-only ids).
3. Refuse a link whose ids are in one club's squad in one season (error) or whose kept id is missing; ignore links outside the loaded packs.
4. Never infer links itself; promotion writes the pack alias rows from this file, then re-pins goldens that move (D31).
