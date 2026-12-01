# R-20: Argentina deepening (1891, 1893-95 first names; 1895 census; seasons 1896-1900)

Sources read: RSSSF Argentina pages arg1891, 1893-1900 (Gorgazzi; results, tables, a few line-ups; fetched at www.rsssf.org/tablesa/), English Wikipedia season pages 1891 and 1896-1900, club pages (Belgrano Athletic, Alumni, Lanus Athletic, Banfield), Spanish pages (Lomas Athletic, Lobos Athletic, Flores Athletic, Quilmes Atletico, partido pages for the census). The Spanish "Campeonato de Primera Division 1893 (Argentina)" page loaded this time and agrees with RSSSF (table identical, no players).

## Counts (incoming/R-20)
people 99 (all 1865 placeholders, sourced to RSSSF line-ups), clubs 5, grounds 6, places 2, events 9, squads 12 (1891 +2, 1896 x2, 1897 x2, 1898 x2, 1899 x2, 1900 x2), en + es histories for the 5 new clubs, 11 corrections (staging_corrections.json: 9 first-name upgrades, 4 place populations, 2 club nameHistory).

## League facts for the competitions entry (all seasons: 2 pts win, 1 draw inferred; no relegation)
- 1896 (10 May-15 Aug): Lomas Academy 12, Flores 10, Lomas 9, Belgrano A.C. 8, Retiro 1; 8 games each (RSSSF's results run to 16 rounds, table does not reconcile). Top scorers T. F. Allen (Flores) and Juan Anderson (Lomas) 7.
- 1897: 7 clubs, 12 games: Lomas 20 (55-9), Lanus 20, Belgrano 19, Flores 13, Palermo 8, Belgrano B 3, Banfield 1; playoffs 8/12/19 Sep (1-1, 0-0, 1-0). Top scorer W. Stirling 20.
- 1898: Lomas 20, Lobos 20, Belgrano 17, Lanus 13, United Banks 10, Palermo 4, Banfield 0; playoff 28 Aug (annulled) and 11 Sep 2-1. Flores and Belgrano B left. Top scorer T. F. Allen (Lanus) 11.
- 1899 (14 May-9 Sep): 4 clubs, 6 games: Belgrano A.C. 11, Lobos 9, Lomas 3, Lanus 1 (two Lanus games played, the rest forfeits). Segunda Division created (Banfield champion 1899, 1900). Top scorer Percy Hooton 3.
- 1900 (20 May-8 Sep): English High School 11 (18-3), Lomas 5, Belgrano 4, Quilmes 4 (goal difference not used: both on 4 are placed by RSSSF order). Top scorer S. Leonard 8. Wikipedia says 11 matches, RSSSF lists 12.
- 1894/1895 RSSSF tables (provisional goals): 1894 Lomas 18, Rosario 16 (Wikipedia: 14, conflict), Flores 10 (Wikipedia 12), Lobos 9, St. Andrew's 6, Retiro 1; B&AR withdrew. 1895: Lomas Athletic 18, Lomas Academicals 13, Flores 12, English High School 7, Retiro 5, Quilmes Rovers 5; seven results missing. Differences with the R-16 staged notes are RSSSF's.

## Census 1895
Partido totals (not towns): Lomas de Zamora 17,232, Quilmes 15,232 (incl. Berazategui), Lobos 12,562; Rosario about 91,000 (La Capital, rounded). Flores and Belgrano were annexed to the Capital in 1887-88: no separate 1895 figure found (only police-section tables in the census volume, not reached). Buenos Aires 663,854 already staged.

## Gaps and conflicts
- Full-name upgrades only where the same initial and surname recur (assumed one man; flagged in notes): Bridge, Bridger, Jacobs, Reynolds, H. Anderson, Nobili, Rath. `frederick-henry-jacobs-1865` and `jacobs-lomas-1865` are probably one man (merge in review); `frank-john-chevallier-boutell-1865` vs `fh-chevallier-boutell-1865` (club president) unsure; `carlos-gibson-1865` vs `james-gibson-1865`; `mcewen-1865` (1891 umpire = 1898 referee) assumed; Barrington B. Syer probably the Syer of Flores 1893 and "B. Syers" of the 1893 board.
- Line-ups found: 1891 final two, 1896 title clincher (Lomas Academy, Retiro), 1897 third playoff, 1898 playoff (RSSSF does not say which side is which; Lomas first assumed), 1899 decider, 1900 English High-Quilmes. Nothing for 1894, 1895, 1893 beyond R-16, Flores 1896-97, Belgrano 1896-98 or Lomas/Belgrano 1900.
- Wikipedia names Lanus's Bridge/Nobili/Buchanan men in the 1893 Spanish Lomas list; the 1893 squad may be a later reconstruction (those men are Lanus players in 1897): not changed.
- Lomas 1893-98 title count: Spanish Lomas page says five consecutive titles after 1893, Wikipedia 1893 says titles to 1898; RSSSF gives 1893-98 (six). Event text uses RSSSF.
- Palermo AC, United Banks: no page found (es Wikipedia 404); no founding data.
- Grounds: only venues named in RSSSF results; Belgrano's first grounds (Pampa and Melian) not staged.
- Flores' ground and 1896-97 squad sources: the Flores page names only the 1893 debut XI.
- Origin enums for Lanus ('works' from the railway workshops) and Belgrano Athletic ('merger') are from the pages' own wording.

## Next
1. Spanish Wikipedia/Historia y Futbol season pages 1894-96 (line-ups, scorers), Iwanczuk-based club pages for Flores and Retiro.
2. Segunda Division 1899-1900 (Banfield, Espanol High School) and the 1900 Tie Cup / Copa de Competencia.
3. Barrios (Flores, Belgrano) population via the 1895 census Tomo II (Capital sections).

## Fold (R-20, 2026-12-01)
- `incoming/R-20/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 98 new, 0 identical, 1 differing, 0 squads unioned
- `places.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1896/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `james-buchanan-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891/squads.json: `st-andrews-athletic-ar` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891/squads.json: `old-caledonians` differs from the top-level record (top-level kept, sources/notes merged)
