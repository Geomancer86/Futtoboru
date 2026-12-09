# R-563 research: 1915-16 foundation (Pack D, wartime competitions)

Branch `ws/R-R-563`, 2026-12-04. Files: `docs/data/wartime_tables_1915-16.csv` (12 tournaments, 111 rows), `scottish_results_1915-16.csv` (379), `irish_results_1915-16.csv` (30); here `seasons/1915-16/season.json` (12 editions) + `history.json` (15), `competitions.json` (12), `clubs.json` (`belfast-united`), `era/events.json` (8). pack_ready: SEASONS to 1924-25, `WARTIME` 1915-19 reports editions. Tests: `test_r563_*`.

## Sources (fetch tool only)
- RSSSF "England 1915/16" (`rsssf.org/tablese/eng16.html`, Kungler 2003): all English tables (Lancashire Section principal + 2 subsidiary divisions, Midland principal + 3 subsidiary divisions, London Combination principal + supplementary, South-Western Combination). RSSSF prints tables only: no results grids exist for the sections on any free page read, so no `results_1915-16_*.csv` for England.
- Wikipedia "1915-16 Scottish Football League" raw (20x20 grid `match_X_Y`, 5 home clubs per call, W D L GF GA table) and "1915-16 Belfast & District League" raw (6x6 grid, table; 18 Sep to 27 Nov 1915).
- Decisions: Wikipedia "1915-16 Blackpool F.C. season" (conference Blackpool Winter Gardens 3 July 1915), leicestershirefootballarchive.com (Management Committee "formally announced on July 2, 1915"), blog.woolwicharsenal.co.uk/archives/26980 (19 July 1915: FA and League AGMs, League voted for paying footballers, FA against, League conceded; no FA Cup, regional leagues in the north-west and midlands). Wikipedia "Association football during World War I" prints no dates.
- Dead / no use: playupliverpool.com (dead source; its 1915 meeting reprints appeared only in search snippets, not read), royalsrecord.co.uk (no decisions), lcfc.com (404), Wikipedia pages "1915-16 Lancashire/Midland Section" (404).

## Table checks (in code)
- All 12 tables: P = W+D+L, Pts = 2W+D, total goals for = against, wins = losses. RSSSF prints Everton and Oldham with 25 games (Lancashire principal) and Swindon and Newport with 11 (South-Western): kept, noted in the CSV.
- Scottish: the 379-match grid reproduces all 20 printed rows exactly. The Morton v Hearts cell is blank on the page and both clubs have 37 games in the table (one short of 38): the match is not in the file; the page gives no reason, none is inferred.
- Belfast and District: the 30-match grid reproduces 4 of 6 rows. Glentoran (printed 5-4-1, 20-10; grid 5-3-2, 19-10) and Cliftonville (printed 2-4-4, 7-14; grid 3-3-4, 7-13) disagree; the cell Cliftonville 1-0 Glentoran was re-read raw, same text. Kept as printed, noted in the rows and the event; no cell changed to fit.
- Scottish page prints no played or points column: both computed (2 per win). Subsidiary ties: Burnley/Blackpool level on 16 (Burnley first), Man City/Everton level on 13 (City first), tie-break not printed.

## Ids
Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, Wednesday `sheffield-wednesday`, Millwall `millwall-athletic`, Distillery `distillery`, Morton `greenock-morton`, Queen's Park `queens-park` (Scottish). Stoke and Linfield are core ids. New: `belfast-united` (Wikipedia Belfast United F.C.: Belfast, founded 1915, dissolved 1927; only the six clubs of the 1915-16 league). One competition per tournament (the validator wants one edition per competition per season, id `<competition>-1915-16`).

## Events and history
8 events: 5 table events (Lancashire, Midland, London + South-Western, Scottish, Belfast), 2 July 1915 suspension announcement, 3 July 1915 conference, 19 July 1915 AGMs. The existing events (`league-1915-promotion-relegation-suspension`, `press-1915-football-suspended-first-world-war`, `press-1915-16-regional-leagues-champions`, guest players, Scotland continues, Irish league suspended, Celtic champions) were left alone. 15 history rows: 12 tables (year only), 3 decisions. Two sources (Leicestershire archive, Woolwich blog) are single-source and `low`.

## Gaps / next
- Players' pay in 1915-16: only "League voted in favour of paying, then conceded" is printed; amounts and the amateur-status rule (July 1915) not found on a free page.
- No dates in the Scottish grid (club season pages would date Celtic, Rangers, Hearts matches); no match dates for Belfast beyond 18 Sep to 27 Nov.
- Gold Cup / City Cup 1915-16, Lancashire Section and London Combination results, wartime squads (guest players): nothing free read.
- Next: Scottish 1915-16 dates (R-541 method); 1916-17 (Lancashire/Midland sections, London Combination, Scottish grid, Belfast and District).

## Fold (R-563, 2026-12-04)
- `incoming/R-563/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `competitions.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915-16/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915-16/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
