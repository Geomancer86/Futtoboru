# RB3-ARG16B: Argentina lower levels 2011-12 (C, D) and 2016 to 2019-20 (BN, BM, C, D)

Lane b3/R-RB3-ARG16B. Staging only; nothing validated, nothing folded.

## Sources
- 2011-12 Primera C and D: raw wikitext of the es Wikipedia season articles (RSSSF has none for that season). Tables, results, reducido, promotions, promedios, movements.
- 2016, 2016-17, 2017-18, 2018-19, 2019-20: RSSSF `https://www.rsssf.org/tablesa/arg2016.html`, `arg2017`, `arg2018`, `arg2019`, `arg2020` (cp1252). Season keys follow RB3-ARG16R (`2016`, `2016-17`, ...).
- Levels: BN Primera B Nacional (Primera Nacional from 2019-20), BM Primera B Metropolitana, C, D.

## Files (128 CSV)
- 50 league tables, 59 results files (6,749 rows), 17 promedios (`relegation_table_`), 2 movements files (9 + 52 rows). 785 table rows.
- Shapes and naming copy RB3-ARG09B / 12B. Playoff results in `*_playoff.csv` (stages reducido, championship-playoff, relegation-playoff, promotion-relegation-playoff-b-c / -c-d).
- Half-1 tables (`-half-1`) exist where RSSSF prints the first-half table (2017-18, 2018-19).
- 2019-20 is split by competition through the slug suffix: BN `group-a`, `group-b` (+ `-mid-1`), `transicion-fase-1-zona-a/b`, `transicion-fase-2-zona-a/b`, `transicion-primer-ascenso-final_playoff`, `transicion-segundo-ascenso_playoff`; BM / C / D `apertura`, `clausura`, `apertura-clausura` (table only, cumulative), `transicion-fase-1`, `transicion-fase-2[-zona-a/b]`, plus the playoffs. The Transicion 2020 is a separate competition played Jan-Feb 2021 inside the 2019-20 key.
- Every league results count equals the full round-robin count; tables re-sum from the results with 0 differences except the cases below.

## Printed faults kept as printed (each carries a note on the row)
- 2011-12 C: Villa Dalmine, Cambaceres, J. J. Urquiza, San Miguel, Sacachispas; D: Riestra, Yupanqui, Juventud Unida, Deportivo Paraguayo. D Ituzaingo v Muniz r19 stored as the awarded 0-1 (article text says it ended 4-0). Victoriano Arenas v Claypole printed "(2 - 3)(2 - 0)", stored 2-0.
- 2017-18 BN Riestra: printed 25 pts vs 35 re-summed (10-point deduction, page line "Dec 29").
- 2017-18 C: printed final table has 19 rows (CS Barracas missing) and GF/GA differ for Central Cordoba (R), Argentino de Quilmes, Lujan, J. J. Urquiza, Leandro N. Alem, Midland, Merlo. Cause unresolved.
- 2018-19 BM half-1: 4 clubs differ by one match (table printed before a postponed match).
- 2018-19 BN: the Copa Argentina Average mid table (line 1458) skipped (duplicate Gimnasia id).
- 2018-19 D: a page NB says the promedios included the awarded Juventud Unida 0-1 Lugano of 2016/7 (published 2-0).
- 2019-20 BN Group A: Nueva Chicago printed 16 pts vs 17 re-summed (page line carried in the note).
- 2019-20 C Clausura: 6 rows differ from the results (page prints Real Pilar, Dock Sud and others with different splits; page also prints the name Dock Sud twice). Kept as printed, re-sum in the note. Probably a mid-table pasted before postponed matches.
- 2019-20 D Clausura and cumulative: Liniers (+1) and Central Ballester (+1/+6) points differ; kept as printed with the difference noted.
- Two-line awarded matches (2016-17 BN Parana v All Boys, 2017-18 BM Espanol v Sacachispas): goals blank with the full printed text in the note.
- 2019-20 unplayed matches ("Not played", score "-") are rows with blank goals and a note.

## Movements method
Statuses from the table lines, promedios statuses, NB lines and playoff outcome lines, quoted in the note. A row of year Y means the move is played from Y+1. 2019-20: relegations annulled by AFA (27 Apr 2020), so only promotions (including the Feb 2021 proclamations for C and D).

## Gaps
- Movements for 2016 to 2019-20 are partial: reducido winners and relegation-by-promedios for 2016 BN/C/D, 2017-18 BM second promotion, 2017-18 BM/D relegations, 2019-20 BN second promotion, BM second and third promotions, C second promotion were not all extracted (the playoff CSVs carry the results). A second pass should read each playoff CSV and add them.
- 2011-12 reducido legs have no dates (the bracket prints ranges only); the first-listed team is assumed host of leg 1 (flagged).
- No attendances, scorers, lineups. 2016 D has no promedios.
- 2018-19 BM half-1 and 2017-18 C table anomalies above are unresolved.
- Date years chosen by weekday check preferring the rule year; mismatches noted on the row (2016 D has a few printed weekday typos, e.g. "Soun").

## Club ids (unsure pairs)
- New `real-pilar-ar-unresolved`: check whether Real Pilar FC exists as a staged club.
- `sportivo-barracas` (as 12B) used for "Sportivo Barracas Bolivar" of 2011-12 D (the es Wikipedia promedios table links it to Club Sportivo Barracas); older `barracas-bolivar-ar-unresolved` may be the same club.
- `boca-unidos-corrientes` vs an older unresolved id; Espanol pair (CD Espanol vs CSyR Espanol); `talleres-remedios-de-escalada`; Argentino de Merlo uses `argentino-de-merlo-ar-unresolved`.

## Next ideas
Movements second pass from the playoff CSVs; es Wikipedia for 2020-21 and 2021 lower levels; scorers and attendances from es Wikipedia match tables.

## Fold (RB3-ARG16B, 2026-12-09)
- `incoming/RB3-ARG16B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
