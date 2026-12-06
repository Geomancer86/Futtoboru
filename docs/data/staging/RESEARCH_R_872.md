# R-872: Chile and Peru 1946-1950, Mexico 1945-46 and 1946-47 (partial)

Sources: RSSSF tablesc/chile46..50.html, es Wikipedia "Campeonato Peruano de Futbol de 1946..1950", RSSSF tablesm/mex46.html and mex47.html. Pages read through the fetch tool (a summarising tool: scores could be misread; every table difference below is filed in `table_exceptions_R-872.json`, none was "fixed"). Files: `results_<Y>_<comp>.csv`, `league_table_<Y>_<comp>.csv`, `seasons/<Y>/season.json` (existing editions kept, Chile/Peru editions added), `table_exceptions_R-872.json` (7 conflicts).

## Done
| Country, season | Clubs | Rows | Table check | Gaps |
|---|---|---|---|---|
| Chile 1946 | 13 | 192 (156 first stage, 15 championship group, 21 relegation group) | equals rows except Santiago Morning and Santiago National (exception) | no dates; aggregate table staged |
| Chile 1947 | 13 | 156 | equals rows except Univ. Catolica GF, Green Cross GA (exception) | no dates; Apertura (Union Espanola) not staged |
| Chile 1948 | 13 | 156 (1 awarded, no goals) | differs only by that award (exception) | no dates |
| Chile 1949 | 12 | 132 | equals rows | no dates |
| Chile 1950 | 12 | 132 + 1 playoff (1951-01-14, printed) | equals rows | no dates; Ferrobadminton = existing id club-deportivo-ferrobadminton |
| Peru 1946 | 8 | 84 | equals rows | matrices: no round or date per match |
| Peru 1947 | 8 | 84 | equals rows | same; Tabaco v Universitario tie-break only mentioned in a controversy section, not staged |
| Peru 1948 | 9 | 108 | Tabaco GA, Ciclista GF off by 1 (exception) | same; reserve tournament not staged |
| Peru 1949 | 8 | 84 | Sucre GF, Tabaco GA off by 2 (exception) | same |
| Peru 1950 | 10 | 90 (1 W.O., no goals) | differs only by the W.O. (exception) | rounds print two dates (Sat+Sun), so no match date staged; round 13 prints year 1943 |
| Mexico 1945-46 | 16 | 240 (1 awarded, no goals) | differs only by that award (exception) | see dates |
| Mexico 1946-47 | 15 | 210 | equals rows | see dates |

Peru points: 2 for a win, 1 for a draw (printed points fit exactly in all five years; the page's own text claiming 3-2-1 was ignored).

## Dates
Chile and Peru 1946-49: none printed (Chile) or none per match (Peru matrices): date blank. Peru 1950 prints two dates per round: not applied, listed in the row note. Mexico: rounds that print ONE date apply it to their matches (1945-46 rounds 1-10; 1946-47 single-date rounds); rounds with several printed dates (e.g. 1945-46 round 11 onward) carry no match date, the dates are in the row note. Matches the page marks "rescheduled" keep their own printed date. Years are derived from the season (not printed), said in the note.

## Special rows
- Mexico: suspended or postponed matches with no result (Oro v Monterrey 1945-46 round 5 after the bus fire, Atlante v A.D.O., Monterrey v Espana, Veracruz v Espana, Leon v Moctezuma, Moctezuma v America, Leon v Atlante 1946-47) are staged once, as the later played match with the explanation in the note; the page does not call them replays. The Oro v Monterrey match is the page label "R4 (rescheduled)"; that it is the round-5 match is my reading, said in the note.
- No match prints the same club on both sides.

## New club ids (no club record staged, PM to decide)
iberia-santiago (Chile "Iberia"; not the older iberico-balompie-santiago), moctezuma-orizaba, ado-orizaba, san-sebastian-leon-mexico, tampico-mexico, monterrey-mexico-1945 (dissolved before 1946-47; probable pair with cf-monterrey, founded 1945, not merged on name). Existing ids reused: cd-veracruz, puebla-fc, club-leon, cd-oro-guadalajara, jorge-chavez-callao (Peru 1948 and 1950: the page says Callao), club-deportivo-ferrobadminton.

## Not done (stopped at the time limit)
Mexico 1947-48, 1948-49, 1949-50 (RSSSF mex48/mex49/mex50.html) and the Mexico season records for them; Paraguay 1946-1950 tables (RSSSF tablesp/parahist.html, points-only). Mexico season files for 1945-46 and 1946-47 were created minimal (none existed).

## Fold (R-872, 2026-12-06)
- `incoming/R-872/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945-46/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946-47/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
