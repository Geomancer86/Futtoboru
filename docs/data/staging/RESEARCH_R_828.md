# R-828: Argentina 1916-1920 (AFA, and the dissident Asociacion Amateurs from 1919)

Sources: RSSSF arg16.html to arg20.html (Ciullini; Gorgazzi for the 1919 Amateurs; Wally for 1920). es Wikipedia was NOT read (time), so no cross-check against it; every table was cross-checked against the rows instead, club by club (P, W-D-L, GF, GA, points). Files: `results_*` and `league_table_*` for 1916, 1917, 1918, 1919 (AFA and `-aam`), 1920 (AFA Copa Campeonato and `-aam`), `seasons/1916..1920/season.json` (new: no staged file existed for these calendar years), `competitions.json` (argentine-aam-primera-division), `clubs.json` (6 new), `table_exceptions_R-828.json`.

## Per season
- 1916: 22 clubs, 231 rows = 229 scored + 2 awards (Quilmes withdrew). Table equals rows for all 22 once the awards are added. Exception (3 clubs).
- 1917: 21 clubs, 212 rows = 210 scored + 2 suspended (no goals, replayed 30 Dec and 9 Dec). Table equals rows for all 21. No exception.
- 1918: 20 clubs, 193 rows = 189 scored (incl. 2 suspended-not-continued whose scores the table counts, and 3 continuation rows) + 3 suspended rows without goals + 1 award (Argentino de Quilmes withdrew). Table equals rows for all 20. Exception (2 clubs).
- 1919 AFA: 19 clubs; 83 rows = 64 annulled first-stage rows (no goals, printed score in the note; they reproduce RSSSF's interim table for all 19 clubs) + 1 abandoned first-stage row without goals (River Plate v Atletico Estudiantes) + 17 scored rows and 1 award of the restarted six-club championship. Final table (6 clubs) equals rows. Exception (2 clubs). Unplayed fixtures are not rows.
- 1919 AAm: 14 clubs, 92 rows = 88 scored + 3 awards + 1 annulled (River Plate v Tigre 26 Oct; replay staged 1-1, see Notes). Table equals rows for 12 clubs; Platense and San Isidro differ by one goal (Platense 1:0 San Isidro, table counts it without the goal): recorded, not decided. Exception (7 clubs).
- 1920 AFA Copa Campeonato: 13 clubs, 156 rows = 111 scored + 45 awards (3 of them lp-lp). Table equals rows once the awards are added and the three lp-lp rows count as a loss for both clubs. Exception (13 clubs).
- 1920 AAm: 19 clubs, 306 rows = 294 scored + 12 awards; table equals rows for all 19 once the awards are added. Exception (15 clubs). Rows run to 9 Jan 1921.

## Notes
- Disagreements: (1) 1919 AAm River Plate v Tigre replay (7 Dec) score is not in the match list; 1-1 is the only score the printed table allows, staged with that said in the note. (2) 1919 AAm Platense v San Isidro as above. (3) River Plate v Atletico Estudiantes (AFA 1919, abandoned) is printed 1:2 at abandonment and 1:3 in the interim table note; no goals staged.
- Undated rows (1920: 5 AAm awards, 42 AFA rows, mostly point awards, plus four scored rows whose date the page does not print: Lanus v Sportivo Barracas round 6, Sportivo Palermo v Sportivo del Norte, Estudiantes LP v Nueva Chicago, Sportivo del Norte v Banfield) have an empty date, as printed.
- Mapping: Columbian = Sportivo de Almagro = hispano-argentino (RSSSF: "Hispano Argentino was renamed Columbian"; name Sportivo de Almagro from 15 July 1919). Quilmes = quilmes-cricket-club (as R-821, R-826). Riachuelo merged into Sportivo Barracas in 1914 (RSSSF). New clubs with no id: Eureka, Atletico Estudiantes, Estudiantes (C), Sportivo Buenos Aires, Sportivo del Norte, Palermo (identity with estudiantes-buenos-aires and palermo-athletic-club not decided).
- Page text came through a summarising fetch tool in round chunks; two chunks (1920 AFA rounds 11 onwards) came back as a restated list rather than a quote.

## Fold (R-828, 2026-12-05)
- `incoming/R-828/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
