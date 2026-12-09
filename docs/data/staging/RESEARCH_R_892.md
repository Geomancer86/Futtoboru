# R-892: Colombia, Bolivia (La Paz) and Venezuela 1961-1965 (continues R-888)

Sources: es Wikipedia "Campeonato colombiano 1961..1965"; "Competiciones oficiales del futbol paceno" (table "Campeonato Profesional Paceno (1950-1976)"); "Anexo: Historial de la Primera Division de Venezuela" (section "Era profesional"). Pages read through the fetch tool's page summary in blocks of fechas; the fecha text was copied into scratch files and parsed by script (club names mapped to ids, unknown name = stop), every table compared with the rows by script. For each club that differed, that club's lines were re-read verbatim once; no row was changed (the re-read matched the staged row every time); no row was changed to fit a table. No Wikidata. Dates as printed (Colombia prints every fecha date); points 2-1-0 in every season. No page printed the same club on both sides of a match or repeated a whole round.

| Country, season | Clubs | Table | Rows | Clean before / after re-read | Gaps |
|---|---|---|---|---|---|
| Colombia 1961 | 12 | full | 264 | 12/12 -> 12/12 | none |
| Colombia 1962 | 12 | full | 264 | 10/12 -> 10/12 | none |
| Colombia 1963 | 13 | full | 312 (1 award, no goals) | 13/13 -> 13/13 | none |
| Colombia 1964 | 13 | full | 311 | 11/13 -> 11/13 | fourth Quindio v Cali meeting not printed |
| Colombia 1965 | 13 | full | 312 | 13/13 -> 13/13 | none |
| Bolivia (La Paz) 1961-1965 | 2 named each | none | none | - | champion and runner-up in notes, no CSV |
| Venezuela 1961-1965 | 2 named each (third place and club count in notes) | none | none | - | champion and runner-up in notes, no CSV |

## Colombia
- **1961:** Millonarios champions, Independiente Medellin runners-up; Once Caldas (= existing `once-caldas`, the Deportes Caldas / Once merger of 1961) debuts. Table equals the rows for all 12 clubs. The page text gives Perazzo 31 goals, the scorers table 32 (not staged).
- **1962:** Millonarios champions, Deportivo Cali runners-up. Millonarios (D 11, L 8, 61 points vs rows D 12, L 7, 62) and Deportes Quindio (D 12, L 26, 24 points vs rows D 13, L 25, 25): exception; goals equal. Fecha 44 date printed "9 of December de 1962". The infobox goals per match (3.82) does not match 893/264, not used.
- **1963:** 13 clubs (Union Magdalena back), 52 fechas, one bye per fecha. Millonarios champions (third in a row), Santa Fe runners-up. Fecha 2 Tolima v Medellin is the match awarded to Tolima after a protest (originally 0-2; the page prints 1-0): row without goals, note carries the printed score; the printed table counts it and equals the rows for all 13 clubs. The fecha 22 date carries an editor note (13 June kept, 23 June also listed).
- **1964:** Millonarios champions, Cucuta runners-up. Fecha 11 prints "1 May (partidos complementarios el 14 de mayo)" without saying which matches: dates left blank for the 6 rows, printed text in the note. Fechas 19 and 20 both print 5 June (kept). Fecha 52 prints only 5 matches and Quindio v Cali is printed 3 times: Quindio and Cali differ by one match (table 48 played, rows 47), the difference fits a 3-3 draw; not staged (no score from a table); exception.
- **1965:** Deportivo Cali champions (first title), Atletico Nacional runners-up. Table equals the rows for all 13 clubs. The page text says 48 fechas, the list has 52.
- Existing ids only. "Caldas" is only a department label (footnotes on Quindio and Pereira), not a club. No new club id for Colombia.

## Bolivia and Venezuela (champion and runner-up only, notes)
- Bolivia (La Paz): 1961 Municipal/The Strongest, 1962 Chaco Petrolero/The Strongest, 1963 The Strongest/Always Ready, 1964 The Strongest/Municipal, 1965 Municipal/The Strongest. Existing ids (`municipal-la-paz`, `the-strongest`, `chaco-petrolero`, `always-ready-la-paz`). The page was read to character 100000 of 132508 (the table is in that part).
- Venezuela (Primera Division, "Era profesional"; no other top league named): 1961 Deportivo Italia/Banco Agricola y Pecuario (third Banco Frances e Italiano, 5 clubs); 1962 Deportivo Portugues/Universidad Central (third Dos Caminos, 6); 1963 Deportivo Italia/Deportivo Portugues (third Tiquire Flores, 6); 1964 Deportivo Galicia/Tiquire Flores (third U.D. Canarias, 6); 1965 Lara F.C./Deportivo Italia (third Tiquire Flores, 8). Existing ids: `deportivo-italia-caracas`, `deportivo-portugues-venezuela`, `universidad-central-de-venezuela-fc`, `deportivo-galicia` (identical names; the existing records give founding data of the right era). New clubs in `clubs.json`: `banco-agricola-y-pecuario-venezuela`, `tiquire-flores`, `lara-fc-venezuela` (not merged with the 2009 `deportivo-lara`). Third-place clubs appear in notes only, no id. The page was read to character 100000 of 227855 (enough for the table).
- Seasons 1961-1965 gain countries colombia, bolivia, venezuela (Colombia calendars from the printed first and last fecha dates, others placeholder); every existing edition, country and calendar kept.

## Left
Ecuador (Guayaquil and any national championship) 1956-1965 still not started. Bolivia and Venezuela 1966 onward and Colombia 1966 onward not started.

## Fold (R-892, 2026-12-06)
- `incoming/R-892/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
