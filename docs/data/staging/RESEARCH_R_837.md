# R-837: Uruguayan Primera Division 1921-1925 (AUF and dissident FUF)

Sources read: RSSSF tablesu/uruhist.html (tables 1921-1924, FUF tables 1923-1924, "No championship" for 1925; the last 6.5k characters of the page were not read), es Wikipedia pages 1921-1924 (tables only, no results grid on any; the 1925 page does not exist, the 1924 page links "sucesor 1927"), 1891.uy `campeonatos/1/<year>/partidos` for Penarol (two pages each). Dead or absent: es Wikipedia 1925 (404). No full-season results file is possible: no page read prints every match, so all results files are Penarol-only.

## Per season and league
- **1921 AUF (12 clubs):** RSSSF = es Wikipedia table (300 goals). 24 Penarol rows: 22 counted 18-3-1, GF 55, GA 11 (table 56-12: exception), plus two void rows (14 Aug v Universal annulled by a later Tribunal ruling, printed 1-2; 15 May v Universal printed 1-1, the page note is ambiguous about which match was annulled; the 7 Aug match of the same round is staged as its replay, inferred). 13 Nov v Lito was suspended at 2-1 and finished on 15 Jan 1922 (2-1): kept as 4-2. Lito new; Reformers relegated, Rampla Juniors promoted.
- **1922 AUF (12 clubs):** RSSSF table; Penarol and Central expelled after round 16 yet shown with 22 matches (es Wikipedia says disaffiliated after the season, footnote after round 16: kept both statements). 16 Penarol rows, 12-3-1, 36-7 = print for W, D, GF, GA; 6 post-expulsion matches have no printed score. Exception (Penarol). 1891.uy prints Uruguay Onward with Penarol as home side in both rounds 4 and 16: kept as printed.
- **1923 AUF (12 clubs):** table only (Nacional champions, Racing promoted, Dublin relegated); Penarol and Central not in it. No rows.
- **1923 FUF (`uruguayan-fuf-primera-division`, 32 clubs):** RSSSF table (single source; es Wikipedia 1923 only says the FUF existed). 31 Penarol rows, 27-2-2, 99-10 (table 28-1-2, 100-10: the 23 Dec Charley match, suspended at 83 min at 0-0, kept at the printed 0-0, credited side not decided). 1891.uy dates run to 3 Feb 1924. Exception (Penarol).
- **1924 AUF (12 clubs):** table only (Nacional champions, no promotion or relegation); no rows.
- **1924 FUF (17 clubs):** RSSSF table, Penarol champions (single source); RSSSF's GA column sums to 638 against 648 GF (as printed). 33 Penarol rows: 32 counted 26-5-1, 82-13 (table 25-6-1, 80-14: exception), one void row (4 May 1924 v Uruguayo, annulled, printed 0-0 in the note) replayed 7 Jun 1925 (2-0). The season ran to 7 Jun 1925.
- **1925:** RSSSF prints "No championship." for 1925 (no AUF and no FUF table). The 1924 FUF season finished in June 1925; the FUF was dissolved for the unified 1926 season and promotion for 1927 was decided by a tournament of clubs of both leagues (RSSSF, not staged). No 1925 season.json (no edition to add).

## Records
`clubs.json`: 24 new clubs, all with sources and no founding data: `lito-montevideo` and the FUF factions `atletico-wanderers-montevideo`, `atletico-lito-montevideo`, `atletico-charley-montevideo` (Wanderers, Lito and Charley played in both leagues in 1923-24, so the FUF side cannot be the AUF club; no merge decided), and 20 FUF-only clubs (Penarol del Plata, Rosarino Central, Olimpia, Roberto Chery, Roland Moor, Las Piedras, Uruguayo, Oriental Pocitos, Solferino, Uruguay Bequelo, Sayago, San Carlos Taurino, Triumph Juniors, Treinta y Tres, Miguelete, Belvedere, Firestone, Livingstone, Sportivo Aguada, Uruguay For Ever). Existing ids reused for Penarol (`curcc`), Central, Colon, Misiones, Sud America, Defensor, Reformers, Miramar, River Plate FC and the rest (same-name only within the period; unverified identity for the older clubs). `competitions.json`: `uruguayan-fuf-primera-division`. No ids assigned.
`seasons/1921`, `1922`: existing editions, countries and calendars kept, Uruguay added; `1923`, `1924` are new files (no top-level season.json existed). Calendar bounds are Penarol's first and last dates (unverified weekdays).

## Not found / next
Any printed match list for the other clubs (Nacional database, press scans); es Wikipedia FUF page; a second source for the FUF tables; the rest of the RSSSF page (characters 100000+); 1926 unification details.

## Fold (R-837, 2026-12-05)
- `incoming/R-837/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
