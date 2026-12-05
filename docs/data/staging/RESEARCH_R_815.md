# R-815: LATAM first-season snapshots (Paraguay 1906, Peru 1912, Bolivia 1914, Mexico 1902-03; Chile reported)

Sources: RSSSF (parahist, peru1912, bol14 + boldeptchamp, mex1903), es Wikipedia season pages (Paraguay 1906, Peru 1912, "Competiciones oficiales del futbol paceno", Challenge Cup 1896). The fetch tool summarises pages, so lines were quoted back and cross-checked against the table sums. RSSSF URLs of the brief (para1906, boli1914, chil1895) do not exist (404); the real pages are above.

## Per season
- **Paraguay 1906** (`1906`, new): six clubs (4 existing ids, new `14-de-mayo-asuncion` and `general-diaz-asuncion`; the 1906 General Diaz is an extinct Asuncion club, NOT `general-diaz-fbc` of Luque). 13 rows = 12 RSSSF results (2 dated, 10 undated) + the Olimpia 5-4 Libertad playoff. Table: Guarani's row (8-2-0, 33-4, 18) equals its ten rows; the other five rows are points only (RSSSF). Conflicts: Libertad 12 pts RSSSF vs 14 es Wikipedia. RSSSF: one Libertad match apparently not played. Home/away of the undated rows is the printed order.
- **Peru 1912** (`1912`, new): eight clubs (4 existing, 4 new: Sport Vitarte, Sport Inca, Miraflores Sporting, Escuela Militar de Chorrillos). 8 rows (all both pages print; one dated 5 May). Table is points only; es Wikipedia swaps Inca (7) and Miraflores (4), RSSSF kept (agrees with the rows). Escuela Militar withdrew, no points printed. Sport Alianza = `alianza-lima` via its record.
- **Bolivia 1914** (`1914`, new): La Paz FA championship, eight clubs (The Strongest existing, 7 new). NO results printed anywhere read: results CSV is header only. Table: played 7 each, points; W-D-L for The Strongest only (6-1-0, 13). Copa Pinto final (Law Player's 5-2 Strongest) and Segunda Division cup not staged.
- **Mexico 1902-03** (`1902-03`, England season file extended: `countries` + `mexico`, one new edition, all England editions kept): five clubs (3 existing, new `orizaba-athletic-club`, `mexico-cricket-club`). 10 rows (9 scored + the awarded Orizaba v Mexico CC without goals). Table: GF/GA of the scored rows and W-D-L (with the awarded win/loss) equal the printed table for all five. The page prints "Feb 1" with no year; 1903 follows the season.
- **Chile**: NO league season staged. The Football Association of Chile (founded 19 June 1895 in Valparaiso) ran no 1895 tournament; its first competition is the **Challenge Cup 1896** (knockout, 14 May to 15 August 1896, Valparaiso champion, no table; es Wikipedia, 8 clubs named against 6 in its infobox). Not a league, so nothing staged; a cup edition would be a separate batch.

## Gaps
Dates of most Paraguayan and Peruvian rows; all Bolivian results; Peruvian/Bolivian/Paraguayan W-D-L and goals except as above; club founding data for the 15 new clubs (no source read). Calendar `opens`/`closes`: only the dates printed are `unverified`, the rest are `placeholder` bounds (the validator requires both).

## Next
Chile Challenge Cup 1896 as a cup edition (needs the asifuch.cl / memoriachilena sources); Peru 1913 and Paraguay 1907 (second seasons); La Paz 1915.

## Fold (R-815, 2026-12-05)
- `incoming/R-815/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
