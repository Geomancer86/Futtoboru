# R-482 Southern League 1894-98 results (PACK A): source ceiling, partial Division One rows

Files: `docs/data/southern_results_1894-95_first.csv` (38 rows), `_1895-96_first.csv` (18), `_1896-97_first.csv` (38), `_1897-98_first.csv` (41). Division Two: no file (no fixture source found). Ids: staged slugs only, no clubs created (`royal-ordnance-factories`, `chatham-town`, `wolverton-lnwr`, `new-brompton`, `southampton`, `millwall-athletic`, `luton-town`, `swindon-town`, `tottenham-hotspur`, `sheppey-united`, `gravesend-united`, `northfleet`, `bristol-city`, `reading`, `ilford`, `clapton`).

## Sources reached
- RSSSF https://www.rsssf.org/tablese/engsouthernleaghist.html: final tables only, no fixture lists (other guessed RSSSF URLs 404).
- Wikipedia "18xx-yy Southern Football League" (1894-95, 1895-96, 1896-97, 1897-98): tables and the test matches only; no results grid. Not usable for the league fixtures.
- Wikipedia club season pages with a full league results list (fetched, read through the fetch tool's summary): Southampton 1894-95 .. 1897-98, Swindon Town 1894-95, Tottenham 1896-97 and 1897-98. Hatters Heritage (hattersheritage.co.uk, Luton) 1894-95: 10 matches (page 1 only, "Load more" not followed; home/away from the match URLs).
- 404: Swindon 1896-97/1897-98, Bristol City, Reading, Millwall, Gillingham season pages. Swindon 1895-96 page prints one league match without orientation (not used). englishfootballstats.co.uk: connection reset (not read).

## Coverage (rows are only matches printed by at least one club page; the rest of each division is not reconstructable from free sources reached)
Division One matches: 72 (1894-95), 90 (1895-96), 110 (1896-97 incl. 12 clubs, partial), 132 (1897-98). Rows written: 38, 18, 38, 41. Dates as printed; no scores inferred; attendance empty.

## Checks in code (club rows summed against the staged table)
- Exact: Southampton 1894-95 (16 9-2-5 34-25), 1896-97 (20 15-5-0 63-18), 1897-98 (22 P 18-1-3 53-18 summed over the page's 22 rows including both Sheppey rows; the CSV holds 21 of them), Tottenham 1897-98 (22 12-4-6 52-31).
- Page totals off (kept as printed, listed): Southampton 1895-96 goals against 22 v table 23; Swindon 1894-95 for/against 26-46 v 24-48 (record W 5 v 4, L 10 v 11); Tottenham 1896-97 44-32 v 43-29 (W-D-L equal).
- Cross-source agreement: all matches printed by two pages agree on score and date (Southampton v Swindon, Luton, Tottenham; Swindon v Luton; Luton v Millwall).
- Not reproducible: any full division table (no full fixture list).

## Conflicts / gaps kept
- 1897-98 Southampton page prints both Sheppey United matches (2 Oct 1897, 8 Jan 1898) as away; one row (2 Oct, 1-0 away) is written, the 8 Jan 4-0 row is left out (venue unknown).
- 1896-97 Southampton page lists its Millwall home 1-1 at the end, dated 8 Apr 1897 like the Tottenham match; row written with an empty date.
- 1896-97 Spurs v Royal Ordnance 17 Oct 1896 2-1 marked void on the Spurs page: not written.
- Spurs 1897-98 match 16 (Reading) was played at Millwall's ground: written as printed (home Tottenham).

## Next
Full fixture lists need a source not reached (English Non League Archive, Michael Robinson's book, newspapers); Division Two has none free.

## Fold (R-482, 2026-12-03)
- `incoming/R-482/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
