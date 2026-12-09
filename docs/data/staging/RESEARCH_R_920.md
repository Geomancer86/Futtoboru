# R-920: Mexico 1976-77 and 1977-78, Chile 1978 (continues R-916)

Sources: RSSSF `tablesm/mex77.html`, `tablesm/mex78.html`, `tablesc/chile78.html`. Pages were read through the fetch tool's summary (a small model) in blocks of 4 to 10 rounds; every round was checked by script (each club exactly once per round, 10 matches for Mexico, 9 for Chile). Goalscorer lines not staged. Each season was compared by script with every printed table; all clubs equal, so no club needed a verbatim re-read and no row was changed. No Wikidata. Points 2-1-0. The Mexico pages print month and day only (no year), so match dates are blank and the printed day (carried down from the last bracketed date on the page, as the summary listed it) is in each row note; the Chile page prints no dates (round in each row note). Segunda/Tercera Division, Copa Mexico and the Chile Second Division were not read.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions |
|---|---|---|---|---|
| Mexico 1976-77 | 20 | 380 (+28) | 20/20 -> 20/20 | 0 |
| Mexico 1977-78 | 20 | 381 (+16) | 20/20 -> 20/20 | 0 |
| Chile 1978 | 18 | 306 (+13) | 18/18 -> 18/18 | 0 |

## Mexico 1976-77
- 20 clubs in four groups of five (printed final tables), 38 rounds of 10. Staged table = the four printed group tables as one table (group and group position in each row note), ordered by points, goal difference, goals for; no overall table is printed, the order is ours. No postponed or suspended match is listed. Round 4 U. de Curtidores v U. de G. is printed "2.3" and staged 2-3.
- Play-offs (playoff file): championship group stage (two groups of four, 6 rounds, first-listed club home as printed), final U. de G. 0-0 U.N.A.M., U.N.A.M. 1-0 U. de G.: Pumas U.N.A.M. champions; relegation play-off Zacatepec 2-2 U.A.N.L., U.A.N.L. 2-1 Zacatepec: Zacatepec relegated, Atlante promoted (page summary).
- Ids: San Luis (printed San Luis Potosi) = existing `san-luis-de-potosi` (used 1971-72 to 1973-74 in staging, same city and Primera presence; Atletico Potosino is the other club in the same season, kept apart), U.A.G. = `tecos-uag`, others as R-916.

## Mexico 1977-78
- 20 clubs, four groups of five, 38 rounds. Same table construction. Postponed matches staged once as the played match (printed new date in the note): round 1 U.N.A.M. v Toluca [Aug 3] 3-0 (first set [Jul 28]), round 4 U.A.G. v U.N.A.M. [Aug 21] 2-2 (postponed by storm), round 9 A. Espanol v Atlante [Jan 10] 1-1 (first set [Sep 24]). Round 19 Puebla v U. de N.L. was suspended with two minutes left after a pitch invasion (1-0): scoreless "not counted in the printed table" row plus a "continuation" row [Jan 30] 1-0. Round 10 U.N.A.M. 1 3 Cruz Azul and round 29 Cruz Azul 6 3 U.N.A.M. are printed without hyphen. "U.A. de G." in round 10 is read as U.A.G. (U. de G. plays Atlas that round).
- Play-offs: quarter-finals, semi-finals, final (two legs each, first-listed club home; goalscorers not staged); America 1-1 Tampico after extra time (Tampico won 4-2 on penalties, in the row note), Toluca 2-2 Cruz Azul after extra time; U. de N.L. champions (final 2-0, 1-1 v U.N.A.M.). Relegation play-off U. de Curtidores 0-0 Atlas, Atlas 2-4 U. de Curtidores [May 18] (first set [May 17], postponed for an electric failure, staged once): Atlas relegated, Zacatepec promoted. No play-off group tables are printed.
- Ids: Tampico = NEW `tampico-mexico-1977` (the 1940s-50s `tampico-mexico` is not merged on the name), Atlante = `atlante-mexico-city`, A. Espanol = `necaxa-mexico-city`.

## Chile 1978 (no dates, round in each row note)
- 18 clubs, 34 rounds of 9, 306 rows; table order is the printed order (Concepcion, Lota Schwager and Universidad Catolica level on 33; the printed order is kept). Lota Schwager 14-1 Rangers (round 21) is as printed and matches Lota GF 46 and Rangers GA 97 in the printed table.
- Playoff file: Liguilla Pre-Libertadores (round-robin, 6 lines) and a play-off O'Higgins 2-2 Union Espanola; the page names O'Higgins winners and says it is not entirely clear why (note says so, no credited method invented); Promotion/Relegation Liguilla (Nublense, Coquimbo Unido, Ovalle, Magallanes; 6 lines; both First Division clubs stay up). Palestino champions (53). Relegated Huachipato and Rangers; promoted Santiago Wanderers and Naval (not staged: not participants of these files).
- Ids: Rangers = `rangers-talca` (as the 1976 table), Concepcion = `deportes-concepcion`, Ovalle = `ovalle-chile`, Magallanes = existing `magallanes`.

## Files
- Seasons: new `seasons/1976-77`, `seasons/1977-78` (minimal, mexico, one edition each) and `seasons/1978` (chile, calendar as the 1977 chile entry, one edition; R-919 may create 1978 in parallel, the PM merges). `clubs.json`: 1 new. `table_exceptions_R-920.json`: empty list.
- Season start dates of the Mexico seasons are the first printed match day with the label's year (as 1975-76 did); placeholders.
- Not done: Mexico Segunda/Tercera Division, Copa Mexico, Chile Second Division and Copa Chile; pt/es Wikipedia cross-checks.

## Fold (R-920, 2026-12-06)
- `incoming/R-920/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1976-77/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1977-78/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1978/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
