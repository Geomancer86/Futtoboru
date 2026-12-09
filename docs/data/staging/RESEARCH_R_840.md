# R-840: Uruguayan Primera Division 1926-1930 (continues R-837)

Sources read: RSSSF tablesu/uruhist.html (tables 1926-1929, "No championship" for 1925 and 1930; end of page = "About this document"), es Wikipedia 'Campeonato Uruguayo de Primera División' 1927, 1928, 1929 (tables only, no results grid) and 'Torneo del Consejo Provisorio 1926' (Series A and B tables, no grid), 1891.uy `campeonatos/1/<year>/partidos` for Peñarol (two pages each for 1927-1929; 1930 prints zero rows). Dead or absent: es Wikipedia 1925, 1926 and 1930 league pages (404). No full-season results file is possible: no page read prints every match, so all results files are Peñarol-only (`_curcc`).

## Per season
- **1926:** Torneo del Consejo Provisorio, Series A (10 clubs, 253 goals; RSSSF lists it as the 1926 championship without the name, es Wikipedia says the AUF does not recognise it and the 1926 national championship was not held). Staged under `uruguayan-primera-division` with a note; Peñarol champions. RSSSF table kept; differences: es Wikipedia Peñarol 13-4-1 / 30 pts (RSSSF 13-5-0 / 31), Uruguay Onward printed 9 pts for 3-2-13 (both sources). Series B (16 clubs, Bella Vista first, includes Chaná and Fénix) not staged. 19 Peñarol rows: 15 scored (10-5-0, 27-5 = print for GF/GA), 3 walkovers (WO, row shows 0-0, no goals entered), 1 annulled 22 Aug v Nacional (printed 2-1 in note). Exception (Peñarol).
- **1927:** 20 clubs, 38 rounds; Rampla Juniors champions, Colón promoted, five relegated. RSSSF = es Wikipedia except Peñarol (63-33 vs 64-36, which is 1891.uy's count) and the name of the 11th club (RSSSF "Uruguay Club", es Wikipedia "Uruguay Onward"). 1891.uy says Uruguay Club was the fusion of Uruguay Onward and Uruguayo (FUF): new record `uruguay-club-montevideo`, no merge. 40 Peñarol rows (2 pages): 36 scored, 1 walkover (25 Feb 1928 v Universal), 1 award (6 Nov v Rosarino Central, printed 3-3 suspended at 80 min, "Peñarol ganó los puntos"), 2 void (12 Feb 1928 v Nacional, 2 Nov v Rosarino Central, printed Anulado). 25 Dec v Defensor suspended at 83 min, printed 1-2 kept. 11 Mar 1928 Nacional 1-1 shares Fecha 36 with the annulled 12 Feb row: replay link not printed, not inferred. Exception (Peñarol).
- **1928:** 16 clubs, 30 rounds; Peñarol champions (a championship was played in full), Central promoted; Uruguay Club, Racing, Lito relegated. RSSSF = es Wikipedia (es prints "Uruguay Onward" for Uruguay Club). 30 Peñarol rows equal the printed table (20-5-5, 66-22). No exception.
- **1929:** 14 clubs, 26 rounds; Peñarol champions, Racing promoted; Liverpool, Colón, Cerro relegated. RSSSF = es Wikipedia. The edition ran May 1929 to 21 Dec 1930 (first use of the Estadio Centenario). 26 Peñarol rows equal the printed table (21-4-1, 54-10). No exception.
- **1930:** no championship (RSSSF "No championship"; es Wikipedia page 404; 1891.uy 1930 has no rows): the 1929 edition ran through December 1930. No 1930 season.json.

## Records
`clubs.json`: 2 new (`uruguay-club-montevideo`, `capurro-montevideo`, sources, no founding data). All other ids exist (Peñarol = `curcc`; FUF-side duplicates untouched). No competitions added. `seasons/1926..1929/season.json` are new (no top-level season.json existed; only squads.json). Calendar bounds are Peñarol's first and last dates within the year (unverified weekdays). No ids assigned.

## Not found / next
Printed match lists for the other clubs; Series B 1926 table and clubs (Chaná, Fénix: no ids); a results source for the 1926-1929 leagues beyond Peñarol; 1930 official games (Centenario opening tournaments, if any); RSSSF 1925 FUF season finale.

## Fold (R-840, 2026-12-05)
- `incoming/R-840/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
