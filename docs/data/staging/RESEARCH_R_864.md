# R-864: Argentina and Uruguay 1941-1945 (continues R-856, R-854)

Sources: RSSSF tablesa/arg41..arg45.html (rows; arg41 also prints its table), tablesa/arghist-pro1940s.html (final tables 1941-45; the page covers 1941-1950), tablesu/uru41..uru45.html (table + round lists, no dates; byes not staged). Fetch tool only, read through the page summariser; the two oddities below were re-read verbatim. es Wikipedia not used. Primera B of Uruguay not staged. No new clubs: every id exists (Miramar = `sportivo-miramar-montevideo`, Penarol = `curcc`, River Plate Montevideo = `ca-river-plate-montevideo`). Files: `results_<Y>_<country>.csv`, `league_table_<Y>_<country>.csv`, `results_1944_uruguay_playoff.csv`, `seasons/1941..1945/season.json` (new, Uruguay and Argentina editions, calendars from the printed dates for Argentina, placeholders for Uruguay), `table_exceptions_R-864.json`.

| season | country | clubs | rows | table check |
|---|---|---|---|---|
| 1941 | Argentina | 16 | 241 (240 + replay; 1 abandoned row without goals) | every club equal |
| 1942 | Argentina | 16 | 240 | every club equal |
| 1943 | Argentina | 16 | 240 | every club equal |
| 1944 | Argentina | 16 | 240 | every club equal |
| 1945 | Argentina | 16 | 240 | every club equal |
| 1941 | Uruguay | 11 | 109 of 110 | equal except Sud America, Liverpool (exception) |
| 1942 | Uruguay | 10 | 90 | every club equal |
| 1943 | Uruguay | 10 | 90 | equal except Racing, Rampla Juniors (exception) |
| 1944 | Uruguay | 10 | 90 + 2 playoff | every club equal |
| 1945 | Uruguay | 10 | 90 | every club equal |

Notes
- Arg 1941: Banfield was suspended 60 days for bribery (round 10) and lost 2 points a match afterwards; the printed table keeps 15 W and 17 points (printed as is). Rosario Central v Boca Juniors (round 25) abandoned at 1:0 in 70 minutes: row without goals, replayed 15 Oct (2-0, remaining 20 minutes), row note starts "replay".- Arg 1942-45: rounds numbered 1.1..1.15 and 2.1..2.15 on RSSSF; no awards, no playoffs. Arg 1944: dates in parentheses printed beside five matches used as the match date, the round date in the note. Arg 1945: three matches suspended and continued later; the printed final score is kept, the note carries the suspension line (one continued 3 Jan 1946).
- Uru 1941: round 18 prints "Sud America 1-0 Sud America"; no row, exception filed (the table fits Sud America 1-0 Liverpool; not credited, since unprinted).
- Uru 1943: round 13 prints Racing twice and Rampla Juniors not at all; both rows kept as printed, exception filed.
- Uru 1944: Penarol and Nacional level on 27; Nacional printed with "." instead of a position (staged pos 2, note says so). Playoffs 0-0 aet (10 Dec) and Penarol 3-2 (17 Dec), Estadio Centenario, attendances in the notes.
- Sub-agents and Wikidata not used.

## Fold (R-864, 2026-12-05)
- `incoming/R-864/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1941/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
