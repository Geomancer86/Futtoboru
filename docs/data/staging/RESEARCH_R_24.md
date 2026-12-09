# R-24: Argentina 3 (1894-96 line-ups, Retiro, Segunda 1899-1900, Tie Cup 1900, league officials, dedupes)

## Sources read
CIHF (Centro de Investigacion de la Historia del Futbol), Ricardo O. Mase, "Aproximaciones sobre el Retiro Athletic Club" (PDF, cihf.com.ar; census/civil-record births, 1894-96 players, ground, colours; cites The Standard, Buenos Aires Herald, Yametti). Spanish Wikipedia: Primera 1894 and 1895, Segunda 1899 and 1900, Flores Athletic, Asociacion del Futbol Argentino (first board). English Wikipedia: Argentine Football Association (presidents), Tie Cup. RSSSF arg1894, arg1895, arg1900.

## Counts (incoming/R-24)
people 24 (22 CIHF Retiro men with births, H. J. Reeves, Alfredo P. Boyd), clubs 6 (Port Works, Madero Rangers, Central AC, Porteno AC, Maldonado AC, Barker Memorial School), grounds 1 (Retiro ground), events 6, squads 3 (Retiro 1894 floor of 3, 1895 14 men, 1896 24 men; unions with the staged 1896 XI), officials 10 rows, en+es histories (3 clubs, McCarthy), 39 corrections (births and names for 9 staged Lomas/Retiro men, identity notes, Retiro origin/notes).

## Findings
- 1894-95: no line-ups exist online (RSSSF and Wikipedia give tables and results only; 1894 has 3 results missing, 1895 seven). Flores' only list stays the 22 Apr 1893 XI. Retiro is the one club with names for 1894-96 (CIHF). Flores, Quilmes Rovers, English High School, B&AR, Rosario Athletic, Lomas Academy and Belgrano: no player list found (es Quilmes/Retiro club pages 404; Flores page has only the 1893 XI and a 1896 rugby XV).
- Retiro: port-works employees (Thomas Walker and Co.), white and black, 28 league games 2W 3D 23L 13-74, field at the foot of calle Paraguay beyond the Catalinas mole (strong link to Port Works A.C. of 1893). English Wikipedia's "fourth in 1895" disagrees with its own table (shared last).
- Segunda 1899: Banfield 27 pts; table and 72 matches, no line-ups. Wikipedia's club count is inconsistent (10, 9, 5). Segunda 1900: five clubs, Banfield 14. Tie Cup 1900: only "Belgrano AC beat Rosario AC 2-0 at Flores Old Ground" on the English Tie Cup list, one source, no date; es "Copa de Competencia" starts in 1907; 1900 Tie Cup page 404. Treated as unverified.
- League officials 1893-1900: Watson Hutton president 1893-96 (board of 1893: B. Guy vice-president, F. Webb treasurer, A. Lamont secretary, members Syngleton, Reynolds, Morgan, Bridges, Rudd, Syers); H. J. Reeves treasurer 1895; Green and Hart vocales 1896 (CIHF); Boyd 1897-98, Wibberley 1899, Frank Chevallier Boutell 1900-05 (en AFA page). No secretaries 1894-1900 online. The rows' `club` is the league id `argentine-association-football-league` (no such club record; promotion would need an authority/body kind).
- Census 1895 Tomo II: the Buenos Aires statistics office article only cites it (Capital in 28/29 police sections); no figure for Flores or Belgrano found. Not done.

## Dedupe decisions (corrections of field "notes"; no records deleted)
- Same man: `jacobs-lomas-1865` = `frederick-henry-jacobs-1865`; `fh-chevallier-boutell-1865` = `frank-john-chevallier-boutell-1865` (probable); `h-monroe-1865` = `hector-munro-1865`.
- Squad rewrites needed on promotion: seasons/1893 lomas-athletic `jacobs-lomas-1865` -> `frederick-henry-jacobs-1865`; seasons/1896 retiro `h-monroe-1865` -> `hector-munro-1865`; if confirmed also `j-pendergast-1865` -> `richard-prendergast-1868`.
- NOT the same: `carlos-gibson-1865` vs `james-gibson-1865` (the latter is Diego/James Gibson, stockbroker, father of Lola Gibson; Carlos probably a son).
- McEwen: only one id exists, nothing to merge. Syer: `syer-flores-1865` vs `barrington-bloomfield-syer-1865` unproven, kept apart.
- Unsure Retiro pairs: `f-clark-retiro-1865` / Abel James Clark, `j-mccarthy-1865` / Patrick McCarthy, `j-dunn-retiro-1865` / Michael or William Dunne.

## Next
1. Spanish Wikipedia/CIHF pieces for Flores, Quilmes (CIHF Quilmes bulletin, Gallego), Lobos and Rosario Athletic ("Cuando el Rosario Athletic salio campeon", CIHF) for 1894-95 names; Yametti's "Historia del Futbol de AFA 1891-1899" if any extract is online.
2. Wayback/INDEC copy of the 1895 census Tomo II (Capital sections) for Flores and Belgrano.
3. Banfield/Lanus/Belgrano Athletic CIHF studies of the same type (Mase's method yields births via port-worker records).

## Fold (R-24, 2026-12-01)
- `incoming/R-24/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1896/squads.json: `retiro-athletic-club` differs from the top-level record (top-level kept, sources/notes merged)
