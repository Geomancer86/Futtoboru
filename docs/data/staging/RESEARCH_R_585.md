# R-585 research: Pack E, 1934-35 and 1935-36

Branch `ws/R-R-585`, 2026-12-04. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (8 files, 462 rows each), `league_table_<s>_<div>.csv` (8), `facup_1934-35.csv` (141 rows), `facup_1935-36.csv` (147); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (8 table-only records). No `table_exceptions.json` entry needed. Method of R-581/R-583.

## Sources (fetch tool only)
- Wikipedia "1934-35 / 1935-36 Football League", raw `action=raw&section=N`. 1934-35: tables 2, 5, 8, 11; grids 3, 6, 9, 12. 1935-36 numbering differs: First table 1, grid 2; Second grid 5 (table in 4); Third North table 7, grid 8; Third South table 10, grid 11. Every division was rebuilt from the grid in code and compared with the printed table (88 of 88 rows per season): all 8 divisions reproduce P W D L GF GA exactly. Grid goals: 1934-35 First 1,677 (page text 1,677), Second 1,502, Third North 1,593, Third South 1,534; 1935-36 First 1,556, Second 1,533, Third North 1,533, Third South 1,497.
- Cells where the bulk read disagreed with the table were re-read by quoting the `|match_XXX_YYY=` lines (not chosen by fit; the quoted line decided, a second quote confirmed where noted): 1934-35 Second NTC v SWA 4-0 (bulk read 2-1; two quotes) and PTV v SHU 2-0 (bulk 3-0; two quotes); 1935-36 First WOL v WBA 2-0 (bulk 2-1) and DER v PNE 2-0 (bulk 1-0); 1935-36 Third South MIL v QPR 2-0 (bulk 2-3). A 1935-36 Second WHU v SOU read as 2-0 in one pass; the quoted line is 0-0 (the grid and the table agree).
- Dates: Wikipedia Manchester City season pages (City in the First both seasons), Manchester United season pages (Second both seasons; club first), thevillablog.co.uk/results/<s>/ (Villa first), dailyafc.com/results/<s>/ (home first). Each page row was checked in code against the grid (opponent, venue, score) before a date was taken: 100% of rows agree except one, below. No date conflicts between pages. Dated: 1934-35 First 120 of 462, Second 42; 1935-36 First 119, Second 42; Third Divisions none. The source column carries ` date:<url>`. The 1935-36 Man Utd page's first row reads `2035-08-31` in a model reading; the quoted wikitext prints 31 August 1935.
- One page vs grid disagreement, left undated and not an exception (grid = table): 1935-36 City v West Bromwich Albion 31 Aug 1935 — the City page quotes `1 - 1` (wikitext row verbatim); the League grid quotes `|match_MCI_WBA=1-0`, and the table reproduces only with 1-0. No second page prints that score. Recheck item.
- Wikipedia "1934-35 / 1935-36 FA Cup" by section (rounds 1-6, semi-finals, final). 1934-35: R1 34 ties (68 clubs) + 7 replays (Southport v New Brighton needed a second replay), R2 17 + 2, R3 32 + 8 (Bristol City v Bury a second replay), R4 16 + 5, R5 8 + 4 (Tottenham v Bolton a second replay; Blackburn v Birmingham played 21 Feb), R6 4, SF 2 + replay (West Bromwich Albion v Bolton, Elland Road 52,605 and Victoria Ground, Stoke 49,110), final Sheffield Wednesday 4-2 West Bromwich Albion (27 April 1935, Wembley, 93,204). 1935-36: R1 34 + 6, R2 17 + 7 (Halifax v Hartlepools a second replay), R3 32 + 12, R4 16 + 5 (Bradford PA v WBA a second replay; four ties played on non-Saturday dates as printed), R5 8 + 3, R6 4, SF 2 (Molineux, Leeds Road), final Arsenal 1-0 Sheffield United (25 April 1936, Wembley, 93,384, Drake 74'). Progression checked in code: every winner is a club of the next round, rounds 4 to the final are exact, no replay without a draw.
- thecityground.com/re_election.php: 1935 (Southport, Carlisle United; Southend United, Newport County) and 1936 (Southport, New Brighton; Newport County, Exeter City) all Pass; no votes, replacements or meeting days printed.
- Era events: grepped staged events first; already staged: Arsenal champions 1935, Drake's seven goals at Villa Park 14 Dec 1935, both cup finals, both Charity Shields, Sunderland 1936, Cardiff re-election 1934. None added.

## Ids and decisions
- League ids as R-581: Gateshead = `south-shields`, Man City `ardwick`, Man Utd `newton-heath`, Arsenal `royal-arsenal`, Birmingham `small-heath`, Leicester City `leicester-fosse`, Stoke City `stoke`, Gillingham `new-brompton`, Southport `southport-central`, Port Vale `burslem-port-vale`, Chesterfield `chesterfield-fc`.
- FA Cup non-league ids: existing placeholders reused (never a second placeholder for a staged name): `barry-1929` (Barry), `romford`, `dartford`, `shildon`, `southall`, `nunhead`, `walthamstow-avenue`, `leyton`, `margate`, `folkestone`, `scarborough`, `darwen`, `workington`, `blyth-spartans`, `harwich-and-parkeston`. Article-backed records reused where the staged notes tie name, town and era: `boston-united` (founded 1933), `wigan-athletic` (1932), `cheltenham-town`, `stalybridge-celtic`, `ashford-united` (the staged nameHistory has Ashford 1930-2010), `grantham-town` (founded 1874 as Grantham FC), `scunthorpe-united` (Scunthorpe & Lindsey United 1910-58), `wimbledon-old-centrals`, `corinthians`, `guildford-city`, `yeovil-and-petters-united`, `burton-town`, `dulwich-hamlet`, `bath-city`, `bishop-auckland`, `kidderminster-harriers`, `gainsborough-trinity`. New table-only records in `clubs.json`: bedford-town, birmingham-corporation-tramways, dinnington-athletic, golders-green, spennymoor-united (the staged `spennymoor` is the 1890 Spennymoor Town), ferryhill-athletic, kells-united, newport-iow (the staged `newport` is the Welsh Cup placeholder). R-583/R-584 may create some of the same ids: the fold handles identical/differing.
- Walsall in Third North 1934-36 and Oldham Athletic in Third North 1935-36 as the tables print.

## Gaps
- Dates: Third Divisions undated (Wrexham archive not read); 342 of 462 First 1934-35 and 343 of 1935-36, 420 Second rows undated per season.
- Meeting days of the 1935 and 1936 re-election meetings; FA Cup qualifying rounds and proper-round crowds except semi-finals and finals.
- Third Division byes into round 3 are not named by the pages.

## Next
1. Pack E 1936-37 onwards (same method; quote `match_XXX_YYY` lines for any cell two reads disagree on; section numbers shift by season).
2. Third Division dates from club pages (Wrexham archive for Third North); Second Division dates from more club pages.
3. Tranmere 13-4 Oldham (26 Dec 1935) and Chester 12-0 York City (1935-36 grid) as era records if a page prints their dates.

## Fold (R-585, 2026-12-04)
- `incoming/R-585/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1934-35/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935-36/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935-36/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `spennymoor-united` differs from the top-level record (top-level kept, sources/notes merged)
