# R-851: Paraguay and Chile 1931-1935 (continues R-843)

Sources: RSSSF `tablesp/parahist.html`, `tablesc/chile34.html`, `chile35.html`, `chilevalparaiso.html`; es Wikipedia Paraguayan season pages (1931, 1935, Primera Division list of champions) and Chilean pages (Division de Honor AFS 1931 and 1932, Primera Division de Chile 1933 + results page, 1934 + results page). All read through the fetch tool's summariser, one request at a time; every table was checked against the rows club by club. Rules as R-843/R-847 (awards and void rows without goals, replay notes, no score taken from a table). New: competition `chilean-primera-division` (files `_chile-pro`), 12 clubs, `table_exceptions_R-851.json` (5), `seasons/1931..1935/season.json` (every existing edition, country and calendar kept).

## Paraguay (paraguayan-primera-division)
- 1931: champion only (Olimpia; es Wikipedia, RSSSF lists Olimpia first, Libertad second), no table or result printed; 14 participants; ran 3 May 1931 to 26 June 1932 after a long interruption.
- 1932: no official championship (Chaco War); RSSSF prints the top of the Torneo pro Hospital del Chaco table (Cerro Porteno and Sol de America 7 played, 11 points, middle columns blank): staged as printed, no champion.
- 1933, 1934: no championship (es Wikipedia: 1932-1934 'torneos no disputados por la Guerra del Chaco'; RSSSF has no section): nothing staged.
- 1935: half championship, 10 clubs, points table (played 9, points; W-D-L only for Cerro Porteno 8-0-1, 16 points: check ok), 3 rows (1 void: abandoned, Nacional walked off). Cerro Porteno champions.
- Gaps: all other W-D-L, goals and matches; Segunda; the 1932 field's other clubs; C.A.L.T. (RSSSF 1935 table) v Atletico Corrales (es Wikipedia 1935 list) not reconciled.

## Chile
- Santiago AFS Division de Honor 1931: 8 clubs, 29 rows (28 matches + 1 void replay original); table equals rows for 6/8, Colo-Colo and Liverpool Wanderers differ by the award row (exception). 1932: 8 clubs, 56 rows (decisive Audax-Colo-Colo void); table equals rows for 7/8, Union Espanola played/losses typo in the page's table (exception); the round-1 matrix of the summary had 4 cells inconsistent between rows (upper triangle used, table matches).
- Professional league (chilean-primera-division): 1933 8 clubs, 28 rows with dates + playoff row; equals rows 5/8 (the two award rows; exception). 1934 12 clubs, 66 rows (RSSSF, 37 dated from es Wikipedia, 3 es Wikipedia matches with differing scores unused); W-D-L and goals equal for all 12, points adjusted for 4 (exception); Morning Star 2 points (es Wikipedia) v 3 (RSSSF as read). 1935 6 clubs, 30 rows undated; W-D-L and goals equal, points adjusted for 4 (exception).
- Valparaiso: champions only 1931-1934 (Everton; Societa Sportiva Italiana; Santiago Wanderers; Santiago Wanderers); 1935 table 10 clubs (P W D L Pts, all rows check, no results).
- Gaps: AFS amateur Division de Honor 1933-35, Apertura 1934, Serie B 1934-35 (1935 table printed, not staged), 1931 Valparaiso runner-up only in notes, match dates for 1931-32 and 1934-35, home/away in 1931-32 (not printed), 1935 es Wikipedia results page (404). New clubs: C.A.L.T., Atletico Corrales, Universo (Paraguay); Carlos Walker, Ferroviarios, Deportivo Aleman (Santiago); Las Zorras, Societa Sportiva Italiana, Vina del Mar, Florida, UED, Jorge V (Valparaiso); none merged on name.

## Fold (R-851, 2026-12-05)
- `incoming/R-851/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
