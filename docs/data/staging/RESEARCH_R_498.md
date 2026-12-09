# R-498 research: stevesfootballstats.uk has no Alliance or minor-league pages (1888-93)

Result: no data changed. No alliance_results_* cell filled, no <league>_results_<season>.csv written.

## What was fetched (fetch tool, one page at a time)
- `/` (home): menu lists FA Cup, League Cup, Shield, EFL Trophy, Texaco, Scottish cups, other cups, `english_league_football.html`, `scottish_league_football.html`, club records, grounds, champions. No Alliance, Combination, Midland, Northern or Lancashire link.
- `/english_league_football.html`: only Football League and Premier League pages and the champions list. No non-league link.
- `/football_league_1889-90.html` (full link list read): the Football Alliance is only named in the re-election text, not linked; no other-league links.
- Guessed `/football_alliance_1889-90.html` and `/sitemap.html`: both 302 to a freeola 404 page (not followed).

## Conclusion
The site covers the Football League, FA Cup, other cups and the Scottish League only. The 186 undated alliance_results rows and blank Alliance crowds stay as in R-474; the four minor leagues get no results CSV from this site. The staged `press-*-<league>-table-*` events are unchanged.

## Next
Dates for the 186 rows need another free source (club histories, local-paper transcriptions); not stevesfootballstats.uk.

## Fold (R-498, 2026-12-04)
- `incoming/R-498/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
