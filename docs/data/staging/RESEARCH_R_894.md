# R-894: Mexico 1962-63, 1963-64, 1964-65 (continues R-890)

Every page was read through the fetch tool's summary (a small model), which will not quote a page verbatim, so a score may be misread. Each table was checked against the rows by script; all three tables equal the rows for every club on the first pass, so no club needed a re-read. Competition `campeonato-de-primera-fuerza-mexico` (`_mexico` files). Sources: RSSSF tablesm mex63, mex64, mex65 (read by rounds, every round's match count checked: 7 per round for 1962-63 and 1963-64, 8 per round for 1964-65); es Wikipedia season pages (tables, cross-check).

## Seasons
- **1962-63:** 14 clubs, 26 rounds, 182 rows, 28 Jun to 23 Dec 1962. Every round prints two or three dates, so match dates are blank and the dates are in the row notes. Table equals the rows for all 14 clubs (clean before and after). Oro champions, Tampico relegated, Zacatepec promoted (printed). Round 15 Morelia v Tampico notes the opening of Campo Independiente (row note). es Wikipedia table equals RSSSF except Morelia GF 27 (RSSSF 29, rows 29): exception filed, nothing changed.
- **1963-64:** 14 clubs, 26 rounds, 182 rows, 27 Jun 1963 to 7 Jan 1964. Table equals the rows for all 14 clubs; es Wikipedia table identical. Guadalajara champions. Three matches postponed by storm are staged once on the day played, with their own date: Monterrey v Oro (printed "postponed by storm" 21 Sep, played 22 Sep, round 11), Monterrey v Nacional (14 Dec, played 15 Dec) and Atlas v Leon (15 Dec, played 16 Dec), both round 23. Nacional (14th, 12 points) played the promotion tournament (the table row note says "promotion tournament (printed)"): 6 matches 16 Jan to 6 Feb 1964 and a 7 Feb playoff for second place, staged in `results_1963-64_mexico_playoff.csv` (7 rows; Nacional stayed up, Veracruz and second-level champions Cruz Azul promoted). es Wikipedia prints two of the tournament matches with the home side swapped (Veracruz-Nacional 1-1 and Poza Rica-Veracruz 2-3 against RSSSF's Nacional-Veracruz and Veracruz-Poza Rica); RSSSF kept as printed.
- **1964-65:** 16 clubs, 30 rounds, 240 rows, 4 Jun to 27 Dec 1964. Table equals the rows for all 16 clubs; es Wikipedia table identical. Guadalajara champions, Nacional relegated, Ciudad Madero promoted (RSSSF; the es Wikipedia page contradicts itself on who was promoted, no row affected). Round 7 prints Irapuato-Veracruz and Oro-Atlante after Jul 19 with no date line (dates blank anyway). RSSSF prints goal average and city brackets in the table, not carried.

## Clubs
- Existing ids: `cd-guadalajara`, `cd-oro-guadalajara`, `club-america-mexico-city`, `atlas-guadalajara`, `monterrey-mexico-1956`, `nacional-guadalajara`, `deportivo-toluca`, `necaxa-mexico-city`, `club-leon`, `atlante-mexico-city`, `deportivo-irapuato`, `atletico-morelia`, `tampico-mexico`, `club-atletico-zacatepec`.
- `pumas-unam` for the printed "U.N.A.M." / "UNAM" (not on the name alone: the record says Segunda Division champions 1961-62 and promoted in the 1960s, R-890 stages UNAM as promoted in 1961-62, es Wikipedia 1962-63 says promoted from the 1961-62 Segunda and links Club Universidad Nacional).
- `cruz-azul` (printed "Cruz Azul [Jasso]"; the record has the first top-flight match 6 Jun 1964, a 4-1 loss at Monterrey, which is the round 1 row). `cd-veracruz` for Veracruz: es Wikipedia links Tiburones Rojos de Veracruz, the same page the existing record cites; RSSSF prints no city. Left open: the page does not say the 1964 club is the one of 1950-51 beyond that link.
- New (clubs.json): `ciudad-madero-mexico`, `poza-rica-mexico` (promotion tournament, es Wikipedia links Club de Futbol Ciudad Madero and Club Deportivo Poza Rica); not merged with `madero-rangers`.

## Not staged / left over
- Copa Presidente, Campeon de Campeones, second division of the three seasons, topscorer lists, the 22 Oct 1962 Toluca ground-name note.
- Matches are read through summaries; no club needed a verbatim re-read because no club differed.

## Exceptions
- `table_exceptions_R-894.json`: 1 conflict, 1962-63 Atletico Morelia GF (es Wikipedia 27, RSSSF and rows 29).

## Fold (R-894, 2026-12-06)
- `incoming/R-894/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1962-63/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1963-64/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1964-65/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
