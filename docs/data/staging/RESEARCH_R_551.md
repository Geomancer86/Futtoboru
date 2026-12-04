# R-551 research (PACK C): open conflicts, second sources

Branch `ws/R-R-551`, 2026-12-04. Rule: R-471/R-493 (a printed source whose own figures reproduce, or two independent printed sources agreeing). Corrections: `proposed/staging_corrections.json` (5 event-note rows, `old` copied by script). CSV edits: 4 rows (named below). Test: `test_r551_*` and the R-544 Falkirk pin in `tools/data/test_pack_ready.py`.

## 1. Irish League
Sources: RSSSF `tablesn/nilhist.html` (Northern Ireland final tables, free, fetched), Wikipedia season pages, Wikipedia "List of Shelbourne F.C. seasons".
- **1914-15 Glentoran v Linfield: decided (table).** RSSSF prints 2 Glentoran P14 W9 D3 L2 27-10 21 and 3 Linfield W6 D5 L3 27-18 17, equal to the Wikipedia table and the staged event; Glentoran were runners-up. The Wikipedia results grid gives the two clubs' W/D/L/goals the other way round. The staged results file is left as printed: no match-level source (RSSSF has tables only), and swapping labels because it makes the table fit is not allowed. Pin in the test stays.
- **1911-12 Shelbourne/Cliftonville: decided (table).** RSSSF prints Shelbourne W2 D3 L9 12-33 7 and Cliftonville W3 D1 L10 14-36 7; Wikipedia's Shelbourne season list prints 2 3 9 12 33 7. Wikipedia's grid gives W3 D3 L8 12-30 and W2 D1 L11 14-39. Results file left as printed (no match-level source); pin stays.
- Searched for match-level pages (nifootball, club sites): none found. Irish League results files stay "grid as printed, table decided".

## 2. Scottish
- **1908-09 Partick Thistle v Motherwell (12 Dec 1908, Partick home): decided 0-2.** Statto prints "PARTICK THISTLE 0 2 MOTHERWELL" (Scottish Division One (old), 12 Dec 1908); Wikipedia's grid cell read 2-0. RSSSF's tables (Motherwell W11 L17 47-73; Partick W2 L28 38-102) equal Wikipedia's table. CSV row changed 2-0 to 0-2; the date was not staged (Statto's date is printed but the other rows of this season are undated, kept as is).
- **1911-12 Falkirk GA: decided 43.** RSSSF `tabless/scothist.html` prints Falkirk home 10 3 4 30-17, away 5 3 9 16-26 (GA 43, GF 46), the page's columns balance (815/815), and the Wikipedia grid gives 43; the Wikipedia table's 33 was the error. Event note corrected (46-33 to 46-43); test pin removed (gap now none).
- **1907-08 Clyde GF: decided 36.** RSSSF prints Clyde home 21-34, away 15-41 (GF 36, GA 75), equal to the Wikipedia grid; the Wikipedia table's 38 was the error. Event note corrected (38-75 to 36-75; Division One GF total 1006, equal to GA 1006). The RSSSF 1907-08 columns as I read them sum to GF 1006 and GA 1009 (a fetch-summary reading; not used for the decision, which rests on RSSSF's Clyde row plus the grid).

## 3. English
- **1912-13 Second Division Hull City GA 56 / Leicester Fosse GF 50: decided.** RSSSF `engpaul/FLA/1912-13.html` prints Hull home 42-19, away 18-37 (GF 60, GA 56) and Leicester home 34-20, away 16-45 (GF 50, GA 65); the RSSSF columns balance (1123/1123). Wikipedia's lists of Hull City seasons (F 60 A 56) and Leicester City seasons (F 50 A 65) agree. `league_table_1912-13_second.csv`: Hull GA 55 to 56, Leicester GF 49 to 50 (sources appended to the rows); the Football League page raw printed 55 and 49.
- **1914-15 Derby v Grimsby 1-1: decided.** Both club results pages of footballandthefirstworldwar.org print "Sat 27 Mar 1915 Derby County 1 - 1 Grimsby Town" (and the reverse 21 Nov 1914 Grimsby 1-2 Derby); the Wikipedia raw grid cell reads 1-1. The "derived" note on the CSV row is replaced by the sources. Date left out of the date column (the other 1914-15 Second rows are dated only from footballsite).

## 4. 1913 Welsh Cup final replay ground: decided (one ground)
RSSSF "Athletic Ground, Tonypandy"; Wikipedia list "Mid-Rhondda Ground, Tonypandy"; Swansea history page (swans100.com) and FCHD print only "Tonypandy" (replay 24 Apr 1913, FCHD "@ Tonypandy"); the Swansea season page prints no ground. Wikipedia's Mid Rhondda F.C. page prints the ground as "Mid Rhondda Athletic Ground", Tonypandy ("the Mid Rhondda Ground" in the text), opened 13 April 1913. Event note records the reading; the event text is unchanged. Not touched: welshcup CSVs and club ids (R-550).

## Checks
`python tools/data/validate.py`, `staging.py validate --incoming R-551`, pytest `-k "r551 or r544 or r543 or r541 or r540 or csv or pack_ready"`: 104 passed.

## Still open
- Irish grids (1911-12 two clubs, 1914-15 two clubs) differ from the decided tables at match level; needs a match-level source (Irish League Archive, newspapers).
- 1907-08 RSSSF GA column sum (1009) against GF 1006: re-read the page by other means if a second look is wanted.

## Fold (R-551, 2026-12-04)
- `incoming/R-551/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
