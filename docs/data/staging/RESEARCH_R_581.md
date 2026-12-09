# R-581 research: Pack E, 1930-31 and 1931-32

Branch `ws/R-R-581`, 2026-12-04. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (8 files), `league_table_<s>_<div>.csv` (8), `facup_1930-31.csv` (139 rows), `facup_1931-32.csv` (144); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (14 table-only records). `docs/data/table_exceptions.json` gets one 1930-31 `conflict` entry (pinned in `test_r571_pack_ready.py`). Method of R-577.

## Sources (fetch tool only)
- Wikipedia "1930-31 / 1931-32 Football League" by `&section=N` (tables 2, 5, 8, 11; grids 3, 6, 9, 12). The fetch tool returns a model reading and misreads cells; every division was rebuilt from the grid in code and compared with the printed table (88 of 88 rows per season to reproduce). Grid cells that two reads gave differently were re-read by quoting the `|match_XXX_YYY=` lines: 1930-31 First CHE v MID (4-0 twice, 2-2 once; the quote gave 4-0) and the GRI row (the row read three times agreed on the reproducing version; one quote gave GRI v HUD 2-2, a second quote of the whole `match_GRI_` set 2-1); 1930-31 Third South FUL v TOR (3-1 in the bulk row reads, 3-0 in three targeted reads including the rendered page). The chosen values reproduce the printed tables and the printed infobox totals (First 1,823, Second 1,608, Third South 1,669 in 1930-31); this is a read-stability decision, not a pick by fit, and it is the item to recheck if a second printed source turns up.
- Results: 1930-31 First, Second and Third South reproduce fully; Third North keeps one grid cell that disagrees with the printed table (TRA v NWB 3-3, read raw four times; the table implies 3-2), declared in `table_exceptions.json`; grid total 1,715 vs infobox 1,714. 1931-32: First (1,727), Second (1,567), Third South (1,694) reproduce fully; Third North reproduces for the 21 clubs on 420 matches (1,510 goals) and the 12 expunged Wigan Borough results add 45 goals = the infobox 1,555.
- Dates (First Division 1930-31 and 1931-32, Second 1931-32 only): Wikipedia Manchester City season pages (City were in the First Division in both seasons; club first), Manchester United season pages (First 1930-31; Second 1931-32; club first), thevillablog.co.uk/results/<s>/ (Villa first), dailyafc.com/results/<s>/ (home first). Each page row was checked in code against the grid (opponent, venue, score) before a date was taken; the 1930-31 City page has 3 rows that disagree with the grid (22 Nov v Birmingham City 3-0, 29 Nov Huddersfield Town 1-1, 31 Jan Derby County 4-2): left undated; no date conflicts between pages. Dated: 1930-31 First 153, Second 0; 1931-32 First 120, Second 42; Third Divisions none. The source column carries ` date:<url>`.
- Wikipedia "1930-31 / 1931-32 FA Cup" by section (rounds 1-5, round 6, semi-finals, final). 1930-31: R1 34 ties (68 clubs) + 7 replays, R2 17 ties, R3 32 ties (three second replays: WBA-Charlton, Crystal Palace-Reading, Stoke-Manchester United, recorded as a second `R3R`), R4 16, R5 8 (no replays), R6 4 + 3 replays, SF 2, final West Bromwich Albion 2-1 Birmingham (25 April 1931, Wembley, 92,406). 1931-32: R1 34 ties (Burton Town v Wigan Borough a walkover, home win as printed, no score or date), R2 17, R3 32 (11 replays in the table; the page text says twelve), R4 16 (two second replays), R5 8 + replay, R6 4 (27 February; the calendar table prints 27 March), SF 2, final Newcastle United 2-1 Arsenal (23 April 1932, Wembley, 92,298). Progression checked in code (every winner is a club of the next round; semi-final winners are the finalists).
- thecityground.com/re_election.php: 1931 (Rochdale passes, Nelson fails and Chester replaces; Newport County fails and Mansfield Town replaces, Norwich City passes) and 1932 (New Brighton, Rochdale, Gillingham pass); no dates or votes printed. Wikipedia Nelson F.C. (vote "after a second vote following a tie", last League game 4-0 v Hull City 2 May 1931) and Wigan Borough F.C. ("went out of business on 26 October 1931", liabilities 30,000 pounds).
- Era events: grepped staged events first; everything of the two seasons is already staged (cup finals, Thames, Chester, Mansfield, Newport/Nelson, Wigan collapse, Thames fold, Charity Shields): none added.

## Ids and decisions
- Gateshead (Third North 1930-31 and 1931-32) is `south-shields`: the staged record says the club moved to Gateshead in 1930 and was renamed Gateshead AFC (page Gateshead A.F.C.); `gateshead-ner` is the 1888-1903 works side. The Third North participants of 1931-32 include `chester` (the staged 1885 club), `mansfield-town`, `thames-afc`.
- FA Cup non-league ids: reused where the staged record was already used in the 1925-28 CSVs (kept by R-577/R-578: folkestone, sittingbourne, gainsborough-trinity, wellington-town, northfleet-united, kingstonian, aldershot, peterborough-and-fletton-united, dulwich-hamlet, ilford, merthyr-town, bath-city, nunhead, crook-town, blyth-spartans, west-stanley, workington, corinthians, barnet-fc) or where the staged article-backed record covers the era (scarborough, darwen, chester, chelmsford, rhyl-athletic, gresley-rovers, enfield, scunthorpe-united = Scunthorpe & Lindsey United 1910-58, wimbledon-old-centrals = the club later Wimbledon FC). Still by name only (no page read ties them): enfield, chelmsford, gresley-rovers, darwen, scarborough. 14 sides get new table-only records in `clubs.json` (burton-town, guildford-city, hayes, jarrow-fc, lancaster-town, manchester-central, metropolitan-police, newark-town, taunton-town, tunbridge-wells-rangers-fc, walthamstow-avenue, wombwell, yeovil-and-petters-united, yorkshire-amateur). R-579 may create some of the same ids for 1928-30 (guildford-city, walthamstow-avenue ...): the fold handles identical/differing.
- 1931-32 round 2 prints "New Brighton Athletic" for the round 1 winner New Brighton (the League club): mapped to `new-brighton`, the only club that fits the progression; the printed name differs.
- Wigan Borough's 12 expunged results are not in the results CSV (precedent: an expunged record has no row); they are in `history.json` with the totals P12 W3 D1 L8 F12 A33 from the grid. A read of the page's note gave A32: not settled.

## Gaps
- Dates: Third Divisions undated; 1930-31 Second Division undated (no Second Division club page read); 309 of 462 First 1930-31, 342 of 462 First 1931-32 and 420 of 462 Second 1931-32 rows undated.
- Meeting days for the 1931 and 1932 re-election meetings, votes; the date of Wigan Borough's formal resignation (26 October 1931 is the date the page prints for the end of the club).
- FA Cup qualifying rounds, proper-round crowds and replay venues except finals/semis/quarter-finals of 1930-31.
- Third Division byes into round 3 are not named by the pages.

## Next
1. Pack E 1932-33 onwards (same method; quote `match_XXX_YYY` lines for any cell two reads disagree on).
2. Second Division dates 1930-31 from club season pages (Everton, West Bromwich Albion, Tottenham, Wolves...), Third Division dates from club pages.
3. FA Cup qualifying rounds 1930-31 and 1931-32.

## Fold (R-581, 2026-12-04)
- `incoming/R-581/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1930-31/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `guildford-city` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `lancaster-town` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `manchester-central` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `newark-town` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `yeovil-and-petters-united` differs from the top-level record (top-level kept, sources/notes merged)
