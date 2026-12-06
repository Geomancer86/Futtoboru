# R-904: Rio de Janeiro and Sao Paulo state leagues 1971-1972 (continues R-896 and R-899)

Sources: RSSSF Brasil `tablesr/rj1971.htm`, `rj1972.htm`, `tablessz/sp1971.htm`, `sp1972.htm`; pt Wikipedia (Campeonato Carioca 1971, 1972; Campeonato Paulista 1971, 1972) as cross-check of the tables. Every page was read through the fetch tool's summary (a small model), in blocks of about 36 matches asked as CSV lines. Rows were checked by script: every ordered or unordered pair of clubs, and the standings computed from the rows against every printed table (stage tables, group tables, final tables, overall classification). Because every printed table equals the rows, no club needed a re-read and no row was changed. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj`) and `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`); the national Campeonato Brasileiro is not staged. SP goal columns: the 1971 page heads them "GP GC" (goals for, against; confirmed by the totals); both years' values are GF then GA.

| League, season | Clubs | Rows | Clean before / after re-read | pt Wikipedia | Exceptions |
|---|---|---|---|---|---|
| Rio 1971 | 12 | 92 | 12/12 -> 12/12 (after the two awards are staged without goals) | table equals (W/D/L/GF/GA all 12) | 0 |
| Rio 1972 | 12 | 125 | 12/12 -> 12/12 | 1st turno table and final phase equal | 0 |
| SP 1971 | 12 | 132 | 12/12 -> 12/12 | table equals all 12 | 0 |
| SP 1972 | 12 | 132 | 12/12 -> 12/12 | second-turno standings equal all 12 | 0 |

- **Rio 1971:** 6 Mar to 27 Jun. 1st phase (Group A v Group B, 36 matches; the group tables equal the rows) then a final phase of the top 4 of each group, double round robin, 56 matches (final table equals the rows). Staged table = the printed final classification (PG = points of both phases), 12 rows; the four clubs that played the 1st phase only have 6 games; America and Bangu 19 (their 27 Jun match is printed without a score: both forfeited in protest at the Olaria sponsor buying all tickets; staged without goals, not counted). Awards staged without goals, printed score in the note: 7 Mar Sao Cristovao 0-0 Bonsucesso (points to Bonsucesso, eight ineligible players) and 1 May America 0-0 Fluminense (points to Fluminense, ineligible player Renato). Vasco 2-4 Botafogo and Portuguesa 0-2 Olaria (26 Mar) were interrupted and concluded 6 Apr: staged on 26 Mar with a "continuation" note, one row each. Fluminense 1-0 Botafogo (27 Jun, also the printed match report) is the last league row, staged once. The page prints no round numbers; rows are by date.
- **Rio 1972:** 23 Feb to 7 Sep. 1st turno (12 clubs, 66), 2nd turno (8, 28), 3rd turno (8, 28), final phase of the turno winners Flamengo, Fluminense, Vasco (3 matches, 7 Sep Flamengo 2-1 Fluminense the title match, one row; printed remark: Moreira sent off). All four stages are in the results file with the stage in each note; the stage tables and the final-phase table equal the rows; the staged table is the printed overall classification (TPG, all four stages, total games 27/25/11), position as printed (Fluminense 2nd on final-phase points although Vasco has 35 > 33; Portuguesa 10th on goal difference).
- **SP 1971 and 1972:** 12 clubs each, double round robin, 22 games each, no relegation. The preliminary qualifying competitions (11 and 12 clubs, points only, no matches printed) are not staged. The pages print a few ordered pairs twice with the same home side (for example Corinthians v Santos twice at home in 1971); every unordered pair is present exactly twice and every club's standing equals the page, so rows are kept as printed. Clubs: America = `america-fc-sao-jose-do-rio-preto` (printed "America-SP", as R-899), XV = `xv-de-novembro-piracicaba`, Botafogo = `botafogo-futebol-clube-ribeirao-preto`. The 1971 "Paulista (JUN)" is the new club `paulista-jun-1971` (the page prints no city; pt Wikipedia places the 1971 Paulista in Jundiai); not merged with `paulista-futebol-clube-1969` or the others on the name alone. The 1972 Paulista (qualifying only) is not a participant.

## Seasons and exceptions
- `seasons/1971` and `seasons/1972` (none existed in staging besides squads): created with `countries` brazil, the Brazil calendar (open/close = first and last printed date) and both editions (Rio and Sao Paulo) with participants, sources and notes. If R-903 adds the same season files in parallel, the fold must union the editions.
- `clubs.json`: 1 new record (`paulista-jun-1971`).
- `table_exceptions_R-904.json`: empty (no differences between printed tables and rows).
- Left over: none. pt Wikipedia was used for the tables only (not for every score).

## Fold (R-904, 2026-12-06)
- `incoming/R-904/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
