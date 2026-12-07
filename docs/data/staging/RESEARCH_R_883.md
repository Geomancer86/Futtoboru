# R-883: Argentina and Uruguay 1961-1965

Sources: RSSSF `tablesa/arg61..arg65.html` (Argentina: rounds, results and printed table), es Wikipedia "Campeonato Uruguayo de Primera Division <YYYY>" (Uruguay 1961-1965: printed table and round lists; RSSSF `tablesu/uru63` is a 404 and RSSSF has no 1961 page). Primera B not staged. Uruguay round lists carry no dates. Files: `results_<YYYY>_<country>.csv`, `league_table_<YYYY>_<country>.csv`, `results_1961_uruguay_playoff.csv`, `seasons/<YYYY>/season.json` (uruguay and argentina editions, countries, countryCalendars only; Uruguay calendar bounds are placeholders as in 1960), `table_exceptions_R-883.json`. No new club ids: every id already exists (Quilmes = quilmes-cricket-club, Estudiantes = estudiantes-la-plata, Gimnasia = gimnasia-y-esgrima-la-plata, Penarol = curcc, Fenix = centro-atletico-fenix, Sud America = sud-america-montevideo, Colon = colon-montevideo), so no clubs.json.

Table check (rows vs printed table, every club, played/W/D/GF/GA and points = 2W+D): all seasons equal except the two exceptions below. The resumed 1961-1964 Argentina and 1961-1962 Uruguay rows from the first run needed no change.

## Argentina (AFA Primera Division)
- 1961: 16 clubs, 240 rows (1961-04-16 to 1961-12-03); Racing Club champions; Lanus and Los Andes relegated. Two abandoned matches kept with the score that stood (Atlanta v Gimnasia 2-1, Rosario Central v River 2-4). Table equals rows.
- 1962: 15 clubs, 210 rows; Boca Juniors champions; Quilmes relegated, Ferro Carril Oeste marked relegated. Table equals rows.
- 1963: 14 clubs, 182 rows; Independiente champions; Estudiantes marked "relegation suspended". Table equals rows.
- 1964: 16 clubs, 240 rows; Boca Juniors champions; Estudiantes v Independiente abandoned at 1-1 at half-time, continued 7 Oct, final score kept. Table equals rows.
- 1965: 18 clubs, 306 rows, 1 without goals (Independiente v Racing, 13 May, suspended at 68 minutes at 2-2, never continued); Boca Juniors champions. The printed table counts that match's goals but not the match as played: exception for Racing and Independiente. The earlier note "annulled" was replaced by the printed wording (the page does not say annulled).

## Uruguay (Primera A, es Wikipedia)
- 1961: 10 clubs, 90 rows + relegation playoff in `_playoff` (Fenix 4-0 and 3-2 Wanderers, 25 Mar and 1 Apr 1962); Penarol champions; Wanderers relegated. Table equals rows.
- 1962: 10 clubs, 90 rows; Penarol champions; Central marked out. Table equals rows.
- 1963: 10 clubs, 90 rows; Nacional champions; Liverpool marked out. Table equals rows. New this run.
- 1964: 10 clubs, 90 rows; Penarol champions, unbeaten; Defensor marked out (the page contradicts itself between Defensor and Liverpool as the relegated club). Table equals rows. New this run.
- 1965: 10 clubs (Colon in, Defensor out), 90 rows, 1 without goals (Nacional v Cerro, printed 1-1, points awarded to Nacional because Cerro left the pitch at 83 minutes); Penarol champions; Colon marked out. The printed table counts the match: exception for Nacional and Cerro. New this run.

No page printed the same club on both sides of a match. The es Wikipedia 1963-1965 pages were read through the fetch tool's summary, not copied; every row was verified by the table check above.

## Fold (R-883, 2026-12-06)
- `incoming/R-883/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1961/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1962/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1963/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1964/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
