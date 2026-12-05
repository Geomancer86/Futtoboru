# R-825: Campeonato Paulista 1911-1915 (LPF and, from 1913, APEA)

Sources read: pt Wikipedia season pages (1911, 1912; 1913-1915 as `_(LPF)` and `_(APEA)`), RSSSF Brasil `rsssfbrasil.com/tablessz/sp<YYYY>.htm` (1911-1915, LPF and APEA on one page from 1913). Both print the same rows in every season (checked line by line). en Wikipedia not read (not needed: two sources agree). Dead: `tablesp/` paths (404). Pages were read through a summarising fetch tool.

## Rules applied
Rows follow the printed order of home and away. Unplayed matches: row without date or score (1912: four, 1915: one with its printed date). Annulled-for-classification matches (Santos 1913, Germania and Hydecroft 1914) keep the printed score (it was printed and played) with the note; the table check leaves them out. Award 1915: the 1-1 stays as printed, the note names Sao Bento. Corinthians = `sport-club-corinthians-paulista` (the 1910 Sao Paulo club). New clubs: `maranhao-sao-paulo`, `vicentino-sao-paulo` (`clubs.json`). New competition `campeonato-paulista-apea` (`competitions.json`), files `_sao-paulo-apea`.

## Per season (clubs / rows / table check / exceptions)
- 1911 LPF: 6 clubs; 24 rows; table (pt Wikipedia, RSSSF omits Palmeiras who left) equals the rows for every club; one date disagrees (12/12 on pt Wikipedia, Oct 12 on RSSSF; RSSSF followed, position in the list agrees); none.
- 1912 LPF: 7 clubs; 42 rows (38 scored, 4 not played); table equals the rows (pt = RSSSF); none.
- 1913 LPF: 6 clubs (Corinthians, Santos new); 24 rows (4 Santos rows annulled); RSSSF table equals the rows except Germania 4 v 5 points; pt table differs (counts Santos games); exception.
- 1913 APEA: 3 clubs; 9 rows; table equals the rows (pt = RSSSF); none.
- 1914 LPF: 7 clubs; 32 rows (14 annulled for classification: Germania, Hydecroft); RSSSF table equals the 18 other rows; exception. The second Campos Eliseos-Minas Gerais match (RSSSF "not realized") has no row.
- 1914 APEA: 6 clubs; 30 rows; W-D-L, points and most goals equal; Paulistano GF, Mackenzie GA, Scottish Wanderers GA differ from the rows (pt = RSSSF); exception.
- 1915 LPF: 7 clubs (Maranhao, Vicentino new); 42 rows; RSSSF table equals the rows except the goals of Maranhao and Vicentino (as if swapped), pt Wikipedia also Germania 30-13; exception.
- 1915 APEA: 6 clubs; 30 rows (1 not played, 1 award); pt table (counts the award as a win) vs rows; exception.

## Files
`seasons/1911..1915/season.json`: existing editions (Uruguay, Peru, Bolivia) and calendars kept; Brazil added to `countries`, one Brazil calendar (first and last printed date across both leagues of the year; weekdays computed, unverified); older Brazilian paulista editions of those years did not exist.

## Fold (R-825, 2026-12-05)
- `incoming/R-825/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
