# R-772: Argentina 1893 season structure (1.1 pack, calendar-year season)

## Built
- `seasons/1893/season.json`: edition `argentine-primera-division-1893` (competition `argentine-primera-division`, new), participants `lomas-athletic`, `flores-athletic`, `quilmes-club`, `buenos-aires-english-high-school`, `buenos-aires-and-rosario-railway` (all already staged; no club, ground or place records were needed). `countryCalendars` for `argentina` with `inverted: true` (MC-03, DATA_MODEL "Other countries"), league opens 23 Apr (sunday), closes 20 Aug (sunday), founding 02-21 not set as a field (in notes).
- `seasons/1893/history.json`: founding of the Argentine Association Football League (21 Feb 1893, es Wikipedia infobox; Watson Hutton first president), final table, withdrawals and the scratched third round (25 Aug).
- `competitions.json`: `argentine-primera-division`.
- `proposed/bodies_R-772.json`: `argentine-association-football-league` (R-730 row shape).

## Validator
`python tools/data/staging.py validate --incoming R-772` gives 1 error: ``season 1893: `1893` is not a season id (YYYY-YY)``. Everything else in the new files passes. The season id check (tools/data/validate.py) does not accept a calendar-year id although DATA_MODEL says a calendar-year label is `1893`. Not worked around: needs a validator change (accept `YYYY` when the season's only country calendar is `inverted`), then `season.json` passes unchanged. Fold would also be blocked until then.

## Sources (fetch tool, free)
- RSSSF https://www.rsssf.org/tablesa/arg1893.html (table, match list 23 Apr-25 Aug, withdrawals, annulments).
- en Wikipedia 1893 Argentine Primera Division (5 teams, table, format, 23 Apr-20 Aug, AFA founded that year by Watson Hutton).
- es Wikipedia Argentine_Association_Football_League (21 Feb 1893, Venezuela 1230, founding clubs, first president).

## Gaps and conflicts
- Sources differ: Flores goals against 10 (RSSSF) v 9 (en); Railway goals for 4 v 3. Points rule not stated (2/1 implied).
- The fetch tool returns summaries, not verbatim pages: the full 21-match list was not copied (history keeps the table and notes only); a `results.json` needs a verbatim read of the RSSSF page (and the Jul 2 match has a bracketed discrepancy note there).
- No midweek day, no cup edition, no per-club grounds for Railway and Quilmes in 1893. Season `start` 1 Jan is the calendar-year convention, not a printed date.
- Page last 46k characters of the es AFA page were not read (later name changes, first committee).

## Next ideas
1. Verbatim RSSSF match list into `results.json` for 1893 (needs a source read that prints each line).
2. 1894 season (Wikipedia/RSSSF arg1894; Rosario Athletic and others join) in the same shape.
3. Squads for English High School and Railway 1893 (only lomas/flores/quilmes staged).

## Fold (R-772, 2026-12-05)
- `incoming/R-772/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `competitions.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/bodies_R-772.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
