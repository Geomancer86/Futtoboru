# R-829: Paraguayan Primera Division 1907-1915

Sources: RSSSF `tablesp/parahist.html` (K. Stokkermans; read through the fetch tool's summariser, which refuses verbatim quotes, so tables were cross-checked against sums: Nacional 1911 28-16 and the 1909/1912 points all add up) and es Wikipedia "Campeonato Paraguayo de Futbol <YYYY>". Files: `results_<YYYY>_paraguay.csv` (+ `_playoff`), `league_table_<YYYY>_paraguay.csv`, `table_exceptions_R-829.json`, `clubs.json` (2 new), `seasons/<YYYY>/season.json` (all existing editions, countries and calendars kept; paraguay edition, country and calendar added). Dates have no year in RSSSF: the year of its section is used (every date falls on a Sunday, which fits). Home/away is the printed order.

## Per season
- **1907** (5 clubs: Guarani unbeaten, Olimpia, Libertad, Nacional, Atlantida): NO results, points or dates in any source read. Results CSV header only; table = order only (4-5 from es Wikipedia). General Diaz and 14 de Mayo did not return.
- **1908**: NO championship ("No championship due to a coup", RSSSF). es Wikipedia has no 1908 page (404). Nothing staged, no season file touched.
- **1909** (6 clubs): 10 rows (Nacional's ten matches; one awarded win to Nacional, one draw without score) + playoff Nacional 3-1 Libertad (21 Nov). Table P-W-D-L-Pts, no goals; Nacional 6-3-1 equals the rows, the other five do not (only Nacional matches printed). es Wikipedia agrees on the table.
- **1910** (6 clubs): no results; playoff Libertad 2-1 Atlantida (9 Oct). No table numbers; positions 3-6 are listing order.
- **1911** (6 clubs): 10 rows (9 played + Libertad v Nacional 20 Aug not played). Table check: Nacional 9-6-3-0 28-16 15 equals its rows exactly; others played + points. Libertad relegated (RSSSF) v es Wikipedia withdrew/disaffiliated: kept.
- **1912** (4 clubs): no results printed; table played + points, Olimpia 4-1-1 9. Nacional no-show for the last match.
- **1913** (5 clubs): 6 rows (2 walkovers without score). Conflicts: Cerro Porteno 15 v 13 points, Guarani 3 v 4, Cerro v Olimpia 2-2 v 3-1. Qualifying tournament (Cerro Porteno first, 10 de Agosto, El Porvenir, River Plate) not staged (no results read).
- **1914** (6 clubs): 33 rows from El Nacional via RSSSF, many unscored (walkover, drw, abd, n/p, awd, lt, annulled); playoff 2-2, 1-1, 3-2 (unconfirmed by newspapers). Table position + points only.
- **1915** (6 clubs): 14 rows + playoff 1-1 (25 Nov) and 7-3 aet (5 Dec; es Wikipedia 7-4, 3-0 in extra time). Table played + points.

## New clubs (clubs.json)
`mbigua-asuncion` (Mbigua), `river-plate-asuncion` (River Plate of Asuncion). No founding data read. All other ids exist (Olimpia, Guarani, Libertad, Nacional, Atlantida = `atlantida-sport-club-asuncion`, Sol de America, Presidente Hayes, Cerro Porteno).

## Gaps
Almost all W-D-L and goals for 1907-1915 (points-only tables), results of 1907, 1910, 1912, most of 1909/1911/1913/1915, dates of 1907/1910/1912; the unscored rows (undefined `w/o`, `lt`, `drw`: the side credited is not decided); calendar `opens`/`closes` of 1907, 1910, 1912, 1913, 1914 are `placeholder`; the Liga Centenario (dissident league 1911-17, not staged), the Segunda Division and the 1913 qualifying tournament; club data of the two new clubs.

## Fold (R-829, 2026-12-05)
- `incoming/R-829/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
