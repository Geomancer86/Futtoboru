# R-831: Peru 1913-1920 and Bolivia (La Paz) 1915-1917

Sources: RSSSF `tablesp/peru<YYYY>.html` (Nieto Tarazona), es Wikipedia "Campeonato Peruano de Futbol de <YYYY>", RSSSF `tablesb/bol15..17.html` and `bolchamp.html` (read through the fetch tool's summariser). No result of any match is printed in any source read, so there are NO results CSVs: every season is a table-only edition. Files: `league_table_<YYYY>_peru.csv` (1913-1920), `league_table_<YYYY>_bolivia.csv` (1915-1917), `table_exceptions_R-831.json` (1913, 1914), `clubs.json` (29 new), `seasons/<YYYY>/season.json` (1913-1915 keep every existing edition/country/calendar; 1916-1920 are new files; 1916/1917 carry both countries).

## Peru (peruvian-primera-division)
- **1913** (8 clubs, RSSSF order; Jorge Chavez 1 champions): no points. es Wikipedia has 7 clubs, 12 played, no Jose Galvez: conflict filed.
- **1914** (8, RSSSF order; Lima Cricket champions): es Wikipedia 7 clubs with points in a different order (Alianza 2nd): conflict filed, its points not staged.
- **1915** (7; Jose Galvez champions on a tie at 14 with Atletico Peruano): points as printed (14,14,12,11,6,6,0), RSSSF and es Wikipedia agree on order. Points total 63 of 84.
- **1916** (9; Jose Galvez): points 21,16,14,12,11,10,9,6,1 (es Wikipedia; total 100 of 144), same order as RSSSF.
- **1917** (13; Juan Bielovucic): points 6,5,5,4,4,3,2,2,2,2,1,1,0 (es Wikipedia, total 37), same order as RSSSF.
- **1918** (14; Sport Alianza = alianza-lima): RSSSF top 2 only; order 3-14 es Wikipedia; played 26 each; champion 19-3-4, 54-20, 41 (checks).
- **1919** (14; Sport Alianza): champion 26 17-5-4, 49-24, 39 (RSSSF and es Wikipedia agree, checks); Saenz Pena 2nd, 3-14 es Wikipedia, played 26.
- **1920** (9; Sport Inca): RSSSF top 2, 3-9 es Wikipedia, played 16 each, no W-D-L.
Table check: only the 1918 and 1919 champion rows print W-D-L/GF/GA/points (internally consistent); no table can be reproduced from rows (no rows).

## Bolivia (la-paz-football-association-championship)
- **1915** (13 clubs, numbered list; Colegio Militar champions, The Strongest runners-up per the RSSSF list of champions): order only.
- **1916** (5; two tournaments): Trofeo Buque Quinteros staged (The Strongest, Workmen, Old Boys, New Fighters, Internacional); the Campeonato 20 Octubre order (The Strongest, New Fighters, Internacional, Old Boys) is in the notes only.
- **1917** (7; The Strongest, New Fighters 2nd): order only.
- **1918, 1919, 1920**: RSSSF list of champions "1918-21 no competition"; nothing staged. es Wikipedia La Paz association page gives no per-season list (the more specific es "Competiciones oficiales del futbol paceno" was not read).

## Rules kept
No credited side, score, date or club inferred. "Sportivo Jorge Chavez" (es Wikipedia) = "Jorge Chavez No. 2" (RSSSF) is an identification from matching positions, flagged in the club record. Calendar bounds of Peru are the championship periods printed by es Wikipedia (`unverified`); 1917 close and all Bolivia bounds are `placeholder`.

## New clubs (29)
Peru 18: atletico-grau-no-1-lima, union-miraflores-lima, atletico-peruano-lima, sporting-fry-lima, jorge-chavez-no-2-lima, sport-juan-bielovucic-lima, sport-tacna-no-1-lima, union-peru-lima, sportivo-tarapaca-ferrocarril-lima, alianza-chorrillos-lima, fraternal-barranco-lima, escuela-de-artes-y-oficios-lima, sport-progreso-lima, sportivo-lima, association-alianza-lima, sport-huascar-lima, sport-calavera-lima, sport-saenz-pena-lima. Bolivia 11: workmen, old-boys, la-paz-united, tidy, union, juniors, new-runners, internacional, primero-de-mayo, ballivian, wedding-sport (all `-la-paz` except la-paz-united). No founding data beyond es Wikipedia remarks.

## Gaps
All results and dates 1913-1920 Peru and 1915-1917 Bolivia; played/W-D-L/goals/points of nearly every row; the full 1916 second tournament table; the Segunda Division of Peru (promotions listed only); Bolivian 1918-1920 (none per RSSSF, unverified elsewhere); the Copa Dewar and other cups; DeChalaca and Bolivian history sites were not searched.

## Fold (R-831, 2026-12-05)
- `incoming/R-831/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
