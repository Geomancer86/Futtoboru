# R-547 (PACK C, D56): Southern League tables 1905-06 .. 1914-15 and Welsh Cup 1905-06 .. 1914-15

Branch `ws/R-R-547`. Staged: `era/events.json` (10 press table events), `proposed/staging_corrections.json` (40 rows dating the ten Welsh Cup final events). Files: `docs/data/welshcup_1905-06.csv .. welshcup_1914-15.csv` (24, 24, 37, 47, 63, 49, 66, 74, 74, 45 rows).

## Southern League (events `press-<end year>-southern-league-tables-<season>`, shape of R-529)
- Source: the Wikipedia season page per season (summarising fetch tool; the raw wikitext of every page was also read and shows the tables are built by the sports-table module from W/D/L/GF/GA only: P and Pts are computed by the page, no per-club override and no printed deduction, so both are "derived"). Rows `pos club [id] P W D L GF-GA pts`; 30 April of the end year, `dateCertainty` season.
- Checks in code, per division (and per section for 1909-10 Division Two A/B): P = W+D+L, Pts = 2W+D on every row; wins = losses; GF = GA. All 21 tables pass P, Pts and wins = losses. GF v GA differ only where the page itself says goals are inaccurate: 1909-10 Division Two A (102 v 101) and B (131 v 130), 1911-12 Division Two (645 v 644). Kept as printed, no row changed. Division One goal totals equal the page's totals where printed (1906-07 1,035; 1907-08 1,045; 1914-15 1,131).
- Printed oddities kept: 1909-10 Division Two sections with unequal games; 1911-12 relegation (table: Luton Town, Leyton to the South Essex League; infobox: Croydon Common and Reading); 1914-15 Stalybridge Celtic promoted in the table, "relegated (resigned)" in the summary box, and 1,131 goals printed for both divisions (Division Two rows give 503); 1912-13 Mardy GF = GA = 38.
- Ids: staged ids by name, town and era where the staged R-76/R-105 notes name the same Southern League tables (Ton Pentre, Merthyr Town, Mardy, Salisbury City, Hastings & St Leonards, Barry, Llanelly = `llanelli`); core `stoke` and `walsall`; Millwall = `millwall-athletic` and Gillingham = `new-brompton` (R-529 precedent); Aberdare = `aberdare-athletic` (R-110: same club); St Leonards United 1905-06 = `hastings-and-st-leonards` (its staged note says the 1905 election and the rename). No id: reserve sides (II), Cwm Albions (no staged record), none created.
- Not staged: test matches (none printed); Football League election vote tables (only mentioned).

## Welsh Cup (RSSSF wal1906 .. wal1915)
- Round codes: `RP0` extra preliminary, `RP1` (first) preliminary, `RP2` second preliminary, then R1, R2, R3, QF, SF, F, with `r`/`r2` for replays. Byes have no row. Walkovers: blank score, note "printed w/o / o/w (walkover); X advance" (w/o: first named advances; o/w: second, as in R-516). Abandoned games with no kept score: blank score, note with the printed score. Venue goes in the venue column (the older CSVs put non-final venues in the attendance column; not changed here).
- Final dates (RSSSF): 16 Apr 1906, 1 Apr 1907, 20 Apr 1908, 12 Apr 1909, 28 Mar 1910, 17 Apr 1911, 8 and 18 Apr 1912, 19 and 24 Apr 1913, 28 Mar and 25 Apr 1914, 10 and 25 Apr 1915. RSSSF prints crowds for 1911-15 (equal to the staged events); for 1906-10 the final crowd is copied from the staged final events (List of Welsh Cup finals) and says so. Finals match the staged events on teams, score and venue (1913 replay: RSSSF "Athletic Ground, Tonypandy", event "Mid-Rhondda Ground").
- Checks in code (winner of every tie must appear in the next printed round, loser must not): clean for 1905-06 to 1909-10, 1912-13 and 1914-15 (printed disqualifications, withdrawals and "?!" results forced by the printed note: 1907-08 Llanbradach out; 1909-10 Johnstown Amateurs out; 1911-12 Eclusham advance, Summerhill and Chirk advance after disqualifications; 1913-14 Llandudno progressed, Bala Press, both Caerphilly and Gilfach out; 1914-15 Gilfach progressed).
- Printed inconsistencies kept and noted on the rows: 1910-11 Merthyr Town and Cardiff City skip a round; 1911-12 Rhyl (lose R1, win R3), Rhos (win R2, absent from R3) and Chester (lose QF, play SF); 1913-14 Aberdare w/o Mardy yet Mardy play R3, Rhayader lose R1 replay to Builth Wells yet play R2.
- Typos read as the club by progression (note on the row): Ton Prente, Aberysthwyth Town, Llanidloes Rown, Swansea Rown, Johnston Amateurs, Abderdare Town, Holyhead S, Oswestry Town (read as Oswestry United; unsure), Llanberis (as Llanberis United), Ragillt United (Bagillt United).
- Ids: staged ids as in R-516 (`rhyl-1900`, `whitchurch` for 1905-07 and later, `wellington-town`, `welshpool`, `aberdare-athletic`, `chester`, `cardiff-city`, `llanelli`); no record, slug of the printed name (none created): 85 of the 143 ids used, e.g. llanbradach, merthyr-vale, cwm-parc, pontlottyn, johnstown, summerhill, northern-nomads, hadley-castle-cw, troedyrhiw-stars, cardiff-corinthians, connahs-quay-and-shotton, buckley-engineers, rhos-rangers, eclusham-white-star, bargoed-town, milford-haven-united (full list: the home_id/away_id values of the ten CSVs not in clubs.json).
- Not tied by any page, so kept as separate ids: `johnstown` v `johnstown-amateurs`, `mardy` v `mardy-corinthians`, `summerhill` v `summerhill-victoria`, `aberdare-athletic` (printed Aberdare) v `aberdare-town` (printed Aberdare Town, 1908-09), `denbigh` v `denbigh-town`, `llanidloes` (Llanidloes, Llanidloes Town) v `llanidloes-united`, `ironbridge` v `ironbridge-united`, `llandudno-fc` (Llandudno, Llandudno FC) v `llandudno-amateurs`.

## Corrections
`proposed/staging_corrections.json`: for each of the ten Welsh Cup final events 1906-1915: `announced`, `effective` (deciding match date, equal), `dateCertainty` day, `notes` (appended), the RSSSF source unioned. `old` values copied by script. 1905 was dated by R-516.

## Next
1. Southern League Welsh Section 1920-21 and the 1919-20 table events.
2. Club records for the Welsh slugs above (Llanbradach, Merthyr Vale, Pontlottyn, Troedyrhiw Stars, Hadley Castle CW, Northern Nomads).
3. A second table source for the three Southern Division Two goal mismatches (RSSSF Southern League final tables).

## Fold (R-547, 2026-12-04)
- `incoming/R-547/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
