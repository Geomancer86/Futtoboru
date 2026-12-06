# R-911: Mexico 1972-73 and 1973-74, Colombia 1973 (Ecuador national 1973 not reached)

Sources: RSSSF `tablesm/mex73.html` and `mex74.html`; es Wikipedia `Campeonato_colombiano_1973` (all read through the fetch tool's page summary, by rounds/fechas, every round's match count checked). Goalscorer lines not staged. No Wikidata. Points 2-1-0. Mexico dates: the RSSSF round lists print month and day only, so match dates are blank (years not printed). Colombia dates: printed dd/mm/yyyy per fecha, staged.

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Mexico 1972-73 | 18 | two printed group tables as one table | 308 (+15) | 18/18 -> 18/18 | 0 |
| Mexico 1973-74 | 18 | two printed group tables as one table | 306 (+8) | 16/18 -> 16/18 | 1 entry (Atletico Espanol, Atlante) |
| Colombia 1973 | 14 | sum of the two printed tournament tables (no aggregate printed) | 338 (+8) | 24/27 tournament rows -> 24/27 | 3 entries (6 clubs) |
| Ecuador national 1973 | - | not reached (time limit) | - | - | - |

## Mexico
- 1972-73: groups "Pirata Fuente" and "Juan Carreno" (nine clubs each), 34 rounds x 9. Round 22 Puebla v America was "suspended by incidents at 89 (3-2)" and replayed ("Replay match Round 22", Puebla 3-2 America): the original is a scoreless row with "not counted in the printed table", the replay row starts "replay:". Round 33 Torreon v Laguna was suspended by rain at 62 (Laguna winning 2-1) and continued ("Continuation Round 33", 2-2): the original is a scoreless row, the continuation row carries the printed 2-2. Round 6 U.N.A.M. v Cruz Azul (postponed [Nov 2]) staged as the rescheduled [Jan 18] 1-0; round 7 Cruz Azul v San Luis as the rescheduled [Mar 21] 4-0; round 21 Atletico Espanol v U.N.A.M. printed postponed [Feb 15], staged as the [Feb 17] match; round 33 U.N.A.M. v Puebla (postponed [May 10]) staged as the [May 15] 3-0 listed under round 33 (the page does not label it "rescheduled"). Matches suspended with the result standing (round 4 Puebla-Monterrey, round 6 Monterrey-America and Atlante-Torreon, round 10 America-Atletico Espanol, 1973-74 round 24 U.N.A.M.-Guadalajara) are in the source note. Every computed row equals the printed row for all 18 clubs.
- 1972-73 play-offs: Cruz Azul champions (semi-final v Atlas 3-2, 1-0; final v Leon 1-1, 0-0, then a play-off 2-1 aet); Leon beat Atletico Espanol in the semi-final play-off (0-0, 3-3, 1-1 aet, 5-4 pen). Relegation: Laguna v Zacatepec (1-0, 0-1, play-off 3-0), Torreon v Pachuca (0-0, 3-1); final Pachuca v Zacatepec 0-0, play-off 0-1: Pachuca relegated, Ciudad Madero promoted (as printed). Home sides are the first-listed clubs.
- 1973-74: groups "Group A" and "Group 1", 34 rounds. Eight clubs refused to play round 1 (matches first recorded 0-1, revoked on [Jul 17]); the seven postponed pairings and the round 7 Veracruz v Zacatepec match (suspended by storm) are staged once, as the rescheduled matches. Cruz Azul champions; Atletico Espanol runners-up; San Luis Potosi relegated (lost to Laguna 0-0, 0-2). Copa Mexico tables not staged. Round 28 Cruz Azul v Guadalajara is printed "0 0" (no hyphen) and staged 0-0; the computed rows confirm it.
- 1973-74 exception: Atletico Espanol and Atlante compute W/D/L differently from the printed rows (goals and points equal); all their 34 lines were re-read verbatim once and match the staged rows; the staged table rows are the printed ones.
- Club ids, none new: Atletico Espanol = `necaxa-mexico-city`, Jalisco = `cd-oro-guadalajara`, Atlas = `atlas-guadalajara`, Ciudad Madero = `ciudad-madero-mexico`, Monterrey = `monterrey-mexico-1956`, Laguna = `cd-laguna-torreon`, Torreon = `cd-torreon-mexico`. Table order within equal points is points, goal difference, goals for (no overall table printed); the group and group position are in each row note.

## Colombia 1973
- Apertura 14 clubs x 26 fechas (182 matches), Finalizacion 13 clubs (Cucuta out; 26 fechas, one club resting each, 156 matches), each fecha with a printed date; triangular final (Nacional, Millonarios, Cali; 6 matches) and the second-place desempate (2 matches) have no dates and equal their printed tables. Atletico Nacional champions (6 points), Millonarios runners-up. 
- The Apertura fecha 4 (printed 05/04/1973) and fecha 5 (printed 04/03/1973) dates are out of order with their neighbours: not staged (blank date, said in the row note).
- Table rows are the sum of the printed tournament rows (Cucuta Apertura only). The fecha lists compute differently from the printed tournament tables for Cali, Nacional, Pereira, Santa Fe (Apertura) and Medellin, Bucaramanga (Finalizacion). The page's results matrix prints a different score than the fecha list for exactly three matches that explain every difference (Pereira v Cali 0-1, Santa Fe v Nacional 2-1, Medellin v Bucaramanga 1-0). The fecha-list rows are kept (the page prints both), the matrix value is in each row's note, and an exception per pair is filed.
- Club ids as in the 1972 files; no new club.

## Not done
- Ecuador national 1973 (es Wikipedia season page): not started (time limit). No Ecuador edition, calendar entry or files are in this batch.

## Files
- Seasons: `seasons/1972-73`, `seasons/1973-74` (new, minimal, edition each); `seasons/1973/season.json` (all existing content kept; country colombia added with a countryCalendars entry and one edition). No new clubs, so no `clubs.json`. `table_exceptions_R-911.json`: 4 entries, kind conflict.

## Fold (R-911, 2026-12-06)
- `incoming/R-911/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1972-73/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973-74/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
