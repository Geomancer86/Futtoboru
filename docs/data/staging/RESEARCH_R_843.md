# R-843: Chile and Paraguay 1916-1930

Sources: RSSSF `tablesp/parahist.html` and `tablesc/chilevalparaiso.html` (both read through the fetch tool's summariser: no verbatim quotes, so checks are sums), es Wikipedia Paraguayan season pages 1917/1918 and the Santiago pages (Asociacion de Football de Santiago list of champions, Copa Union 1916-1923, Serie de Honor 1927, Primera Division Liga Central 1928/1929, Division de Honor 1930). Files: `results_<Y>_paraguay.csv` (+ `_playoff`), `league_table_<Y>_paraguay.csv`, `results_/league_table_<Y>_chile-santiago.csv` (+ `_playoff`), `table_exceptions_R-843.json`, `clubs.json` (28 new), `competitions.json` (1 new), `seasons/1916..1930/season.json` (every existing edition, country and calendar kept; chile and paraguay editions, countries and calendars added).

## Paraguay (paraguayan-primera-division)
- 1916: 7 clubs, 1 row, table points (Olimpia P-W-D-L printed); sum 84 = 84. Olimpia.
- 1917: 8 clubs, played+points top three; final 4 Nov Olimpia 0-1 Libertad (playoff CSV). Libertad champions.
- 1918: 9 clubs, 16 played + points; playoff rows (abandoned 1-2 at 105' as a row without goals, 2-2 continuation, 1-1, 4-2; RSSSF and es Wikipedia disagree on the shape, kept). Relegation playoff Sol de America 5-2 Vencedor (1919 file, undated).
- 1919: 10 clubs, points (Sol de America unprinted, estimate 23 not staged); 1 row. 1920: 10 clubs, points (sum 169), no rows. 1921: points (180), 1 row. 1922: no championship (civil war), nothing staged.
- 1923: points (177), 1 row. 1924: 11 clubs, Nacional P-W-D-L 26-8 equals its 10 rows; 10 rows; 8 clubs differ from the Nacional website (exception). 1925: points, Nacional unprinted.
- 1926: Nacional 18, 14-3-1, 43-13 v 17 scored rows 13-3-1, 43-13 (the 'w/o' row has no goals and no credited side; exception) + Nacional-website conflicts for five clubs; 19 rows (1 abandoned, 1 w/o). 1927: points (174). 1928: points (180), playoff 3 legs undated. 1929: half season, 2 W-D-L rows. 1930: top two only (columns unlabeled), 2 final-round rows.
- Gaps: almost all W-D-L, goals and league rows; the 1917-1930 Segunda, Liga Centenario, cups; the summariser may have mislabelled columns (1930 especially). New clubs: Mariscal Lopez, Marte Atletico, Sastre Sport, Atletico Triunfo, General Caballero (Asuncion; not the two existing General Caballero ids), Vencedor (Luque), Presidente Alvear.

## Chile
- Valparaiso (football-association-of-chile-championship): champion-only editions 1916-1925, 1927-1930 (La Cruz, Santiago Wanderers, Artilleria de Costa 1920, Ferroviarios 1927, Everton 1928). 1926: first level not played (Florida won Primera B): nothing staged. No tables or results printed anywhere.
- Santiago (santiago-football-association-league, 1916-1926 and 1930; liga-central-de-football-de-santiago new for 1927-1929, es Wikipedia names the Liga Central):
  - 1916 points (8 clubs); 1917 and 1918 played+W-D-L+points (checks on every row: 2 points a win, wins = losses); 1919 points, three co-champions.
  - 1920-1923: Copa Republica / Copa Chile series, no tables; finals staged (1920 Magallanes 2-2 Iberico Balompie, 1922 Brigada Central 0-0 Audax, 1923 Brigada Central 0-1 Internado). 1924-1926 champions only.
  - 1927: 5 clubs, 9 rows, table equals rows on every club. 1928: Serie A table (10), other series champions in notes, final round not played. 1929: 11 clubs, 55 rows (undated, no home/away), table equals rows on every club. 1930: 10 clubs, 40 of 45 rows (5 blank pairings): 3 clubs equal, 7 differ (exception).
- Colo-Colo first appears in the 1928 series F (champions) and then 1929/1930. The Argentine-style national/professional leagues start 1933 (not in scope).
- Gaps: all matches of 1916-1926; the 1928 series B-F tables (clubs without records); 1929-30 dates and home/away; a few new Santiago clubs hold only a name and years (no founding data); Liverpool (1916-19) and Liverpool Wanderers (1928-30) kept as two ids until a source says they are one.

## Fold (R-843, 2026-12-05)
- `incoming/R-843/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
