# R-592 research (PACK E): Irish League, Irish Cup, League of Ireland, FAI Cup, Welsh Cup 1925-26 to 1938-39

Branch `ws/R-R-592`, 2026-12-04. Method of R-569 (Irish/FAI) and R-570 (Welsh Cup). Sources: Wikipedia season pages (raw wikitext through the fetch tool; grids read as `match_AAA_BBB` template parameters and checked against the page's own table in code) and RSSSF `wal1926`..`wal1939` (Welsh Cup). No `season.json` written.

## Files (docs/data)
- `irish_results_<s>.csv` 1925-26..1938-39: 132, 132, then 182 rows a season (12, then 14 clubs). `irishcup_<s>.csv`: 19, 13, 19, 18, 22, 16, 22, 21, 16, 19, 23, 20, 23, 17.
- `fai_results_<s>.csv`: 90 (1925-30, 1932-35), 132 (1930-32, 1935-39). `faicup_<s>.csv` 1925-26..1936-37: 16, 12, 19, 19, 22, 19, 15, 21, 23, 21, 22, 20. **1937-38 and 1938-39 not done**: the Wikipedia season pages do not exist (HTTP 404); RSSSF refused the fetch (403). The two finals stay staged from earlier lanes.
- `welshcup_<s>.csv` 1925-26..1938-39: 73, 67, 54, 49, 56, 59, 66, 78, 72, 78, 75, 86, 84, 68.
- Incoming: `clubs.json` (101 printed-name placeholders and one sourced club, `bangor-ni`), `proposed/staging_corrections.json` (46 rows dating 12 Welsh Cup final events). Tests `test_r592_*` (79 cases) at the end of `tools/data/test_pack_ready.py`.

## Table checks (grid rebuilt in code against the printed table)
- All 28 league grids reproduce the printed W D L GF GA of every club, bar two breaks pinned in the tests, both with the cell noted in the CSV and kept as printed: Irish League 1932-33 (Glenavon GA 59 and Larne GF 55 printed, 58 and 54 on the grid; `glenavon` v `larne` 4-0 read twice), League of Ireland 1935-36 (Bray Unknowns GF 23 and Sligo Rovers GA 47 printed, 21 and 45 on the grid; Bray v Sligo 0-5 read three times).
- Cells read differently on two reads were settled by a targeted third read of the raw line (not by the table): Irish League 1934-35 Cliftonville v Coleraine 1-3 and Ballymena United v Cliftonville 5-1 (first read 3-1 and 4-1); 1938-39 Newry Town v Bangor 1-2 (first read 2-3); League of Ireland 1935-36 Sligo Rovers v St James's Gate 5-0 (first read 5-3). After these fixes the tables match; the table was never used to choose a value on the two kept breaks.
- League of Ireland 1933-34: Bray Unknowns v Cork Bohemians is printed `+:-` with the footnote "rated as a goalless win for Bray": row with empty goals, the table matches with the award.
- Irish League 1937-38: Belfast Celtic and Derry City both 41 points (the table lists Belfast Celtic first); a play-off may have decided the title (a summary of the page said so: not read in the wikitext, not staged).
- Champions (first of each table): Irish League Belfast Celtic 1925-29, 1932-33, 1935-39, Linfield 1929-30, 1931-32, 1933-35, Glentoran 1930-31; League of Ireland Shelbourne 1925-26, 1928-29, 1930-31, Shamrock Rovers 1926-27, 1931-32, 1937-39, Bohemians 1927-28, 1929-30, 1933-34, 1935-36, Dundalk 1932-33, Dolphin 1934-35, Sligo Rovers 1936-37.

## Cup checks
- Irish Cup and FAI Cup: each tie winner appears in a later round and each loser does not, bar two printed breaks (Irish Cup 1934-35 and 1935-36, first round: Glenavon win but never appear again while the loser plays the quarter-finals; noted on the rows). Finals, replays, crowds and the champions are pinned in the tests; every final date equals the staged final event.
- 1933-34 Irish Cup first round: the wikitext prints `[[Portadown F.C.|Cliftonville]]` for one side (two ties show Cliftonville): read as Portadown (Portadown play the quarter-finals), noted on the row. 1929-30 `Ciftonville` as printed (noted).
- Abandoned matches have their own row (`R1a`, `R1ra`, `R2a`) and the refixture follows (FAI Cup 1929-30, 1932-33, 1935-36, 1936-37). FAI Cup dates are the printed days of each tie; Irish Cup ties are undated except the finals (as R-569).
- Welsh Cup: round codes as R-570 (`RP`, `RQ`, `RX`, `R1`..`R7`, `QF`, `SF`, `F`, replays `r`/`r2`). Walkovers, `awd`, `bt` and abandoned ties have blank goals and a note (`advance=<id>` where the page names the side that went through: withdrawals, dismissals, protests). Breaks kept as printed and noted ("inconsistency kept"): 1925-26 (Llanfairfechan, Oswestry Town), 1926-27 (Llandudno Junction, New Tredegar, Cardiff Corinthians, Pontlottyn, Buckley United, Llandudno FC), 1928-29 (Bangor City, Rhyl), 1929-30 (Barmouth, Aberystwyth Town), 1930-31 (Flint Town; Bethesda Victoria replaced Caernarvon per the page note), 1932-33 (Colwyn Bay, Oswestry Town, Llanelly, Chester), 1935-36 (Llandudno, Aberystwyth Town, Newport County), 1936-37 (Penrhiwceiber, Caerphilly United, Llanelly). Seasons 1927-28, 1931-32, 1933-34, 1934-35, 1937-38, 1938-39 are clean.
- Typos read by progression (note on the row): e.g. `Aberdare` for Aberdare Town (1934-36), `Rhyl Athletic` for Rhyl (1934-35), `Milford Haven` for Milford United (1935-37), plus slips such as Barnmouth, Llamelly, Rghl Corinthians, Shresbury, Penshiwceiber. Page oddity: 1930-31 `New Tredegar w/o Barry` is read as a walkover to Barry (Barry play round 4).
- Final replays "Oct 8" (1929-30, Rhyl v Cardiff City) and "Sep 19" (1937-38, Shrewsbury Town v Swansea Town) print no year: no date staged, and the two final events (`press-1930-welsh-cup-final-cardiff-city`, `press-1938-welsh-cup-final-shrewsbury-town`) get no correction row. The other 12 final events are dated by the deciding match (replay day where there is one) with `dateCertainty` day; `old` values copied by script from the staged events.

## Club ids
- Reused: `bangor` for Bangor City (the staged record says "later Bangor City"), `llanelli`, `llanidloes`, `rhyl-1900`, `dolgellau`, `carnarvon-athletic`, `lovells-athletic`, `burslem-port-vale` for Port Vale, `south-liverpool` (R-586 FA Cup page), `wellington-town`, `hereford-united`, `kidderminster-harriers`, `macclesfield-town`, `dundalk-gnr` for Dundalk (the Dundalk F.C. page: Dundalk G.N.R. renamed Dundalk A.F.C. in summer 1930), `fordsons` for Cork F.C. (the Cork F.C. page: Fordsons 1922-30, Cork F.C. 1930-38; one id throughout), `ballymena` (Ballymena F.C. 1928-34) and `ballymena-united-fc` (1934-), `longford-town-fc`, `ucd-afc`, `cobh-ramblers-fc`, `limerick-fc`, `waterford-fc`, `sligo-rovers-fc`, `dolphin-fc-dublin`.
- New in `clubs.json`: `bangor-ni` (Bangor, County Down: page read, founded 1918, Irish League from 1927; not the Welsh `bangor`) and 100 placeholders with the name as printed (country from the competition only; `ellesmere-port-town` and `southport-fc` England). Deliberately not linked: `distillery-fai-cup` (Dublin-cup Distillery, not the Belfast club), `cork-city-1920s` and `cork-city-1938` (not the 1984 `cork-city-fc`; `cork-city-1938` is the 1938-40 club the Cork F.C. page names as its replacement), `queens-park-fai` (not the Scottish club), `glentoran-ii` / `belfast-celtic-ii` / `linfield-swifts` (printed second-string names; the 1936-37 and 1937-38 pages link some of them to the first-team clubs), `milford-haven` v `milford-haven-united`, `southport-fc` v `southport-central`, `bala` v `bala-town-fc`, `caergwrle` v `caergwrle-wanderers`.
- No new events: the champion, final and table events 1926-39 were already staged (R-117, R-125, R-273, R-131); replay days of the Irish Cup (1928, 1933, 1935, 1936, 1938) and FAI Cup (1931, 1933) finals have no separate events.

## Gaps and next
1. FAI Cup 1937-38 and 1938-39 (no Wikipedia season page, RSSSF 403): another free source for the rounds.
2. Dates of Irish Cup ties and of Irish League matches (club season pages); Irish League 1937-38 title play-off (read the wikitext).
3. The 1932-33 Irish League and 1935-36 League of Ireland breaks (second source: Irish League Archive, RSSSF).
4. Club pages for the Welsh and Dublin placeholders (Llay, Mold Alexandra, Bethesda Victoria, Reds United, Fearon's Athletic, Edenville ...).

## Fold (R-592, 2026-12-04)
- `incoming/R-592/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 101 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
