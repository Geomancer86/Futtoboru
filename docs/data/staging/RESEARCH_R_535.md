# R-535 research: Pack C reference data and season files, 1906-07 and 1907-08

Branch `ws/R-R-535`, 2026-12-04. Files: `docs/data/results_<s>_first/second.csv`, `league_table_<s>_first/second.csv`, `facup_<s>.csv` (s = 1906-07, 1907-08); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (woking), `era/events.json` (4 news events). Method of R-501/R-507.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): final tables (20 clubs per division) and the full home/away grids (380 cells per division), read 5 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (P W D L GF GA Pts): the first read matched all rows except 1906-07 First (Woolwich Arsenal, The Wednesday) and Second (Leicester, West Brom, Wolves, Gainsborough, Glossop); four cells (WED v WOO 1-1, WBA v WOL 1-1, LEI v WBA 3-0, GAI v GLP 2-1) were misread by the summary and re-read raw and the printed value used. After that all four divisions reproduce every row. 1907-08: all four exact on the first read.
- Wikipedia "<s> FA Cup": rounds 1-4 proper (R1..R4, replays R1R..R4R, second replays reuse the code), semi-final and final venues, final crowd. Progression checked in code (winners of each round = clubs of the next round, 32/16/8/4/2).
- footballsite.co.uk club season pages (`Statistics/Seasons/<s>/ClubResults/`, links from `Div1<s>.htm` / `Div2<s>.htm`): dates only. Pages exist for 7 First and 8 Second Division clubs (1906-07; the index lists 8 Second Division links, Sheffield United and Bolton returned 404) and 10 First and 7 Second Division clubs (1907-08, as listed on the index pages). Each page row checked in code: weekday against the year (Sep-Dec first year), and home/away/score against the grid: 0 weekday errors, 0 pair/score mismatches, 0 date conflicts. A row is dated only when a page prints it; the source column carries ` date:<url>`.
- thecityground.com/re_election.php (re-election, replaced-by notes for 1906-07 and 1907-08); Wikipedia Professional Footballers' Association and FA Community Shield for the two press events.

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1906-07_first | 380 | 224 | reproduces all 20 rows |
| results_1906-07_second | 380 | 248 | reproduces all 20 rows |
| results_1907-08_first | 380 | 290 | reproduces all 20 rows |
| results_1907-08_second | 380 | 224 | reproduces all 20 rows |
| league_table_* (4) | 20 each | | notes as printed |
| facup_1906-07 | 90 (32 R1, 17 R1R, 16 R2, 6 R2R, 8 R3, 3 R3R, 4 R4, 1 R4R, 2 SF, 1 F) | | progression exact |
| facup_1907-08 | 81 (32 R1, 9 R1R, 16 R2, 6 R2R, 8 R3, 2 R3R, 4 R4, 1 R4R, 2 SF, 1 F) | | progression exact |

No crowds (footballsite prints none). Qualifying rounds are not staged (the pages print dates and clubs for the fifth qualifying round only).

## Ids and notes
- Manchester City `ardwick`, Manchester United `newton-heath`, Birmingham `small-heath`, Woolwich Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Glossop `glossop-north-end`, Chesterfield `chesterfield-town`, Millwall `millwall-athletic`, Hastings & St Leonards United `hastings-and-st-leonards`. New record: `woking` (table-only; the only 1907-08 R1 club with none).
- 1906-07 Second Division: Burslem Port Vale (16th) is marked relegated in one field and resigned in another on the Wikipedia page, "Fail, replaced with Oldham Athletic" on City Ground: the table CSV carries no note for Port Vale, history keeps both readings. Burton United failed re-election (replaced by Fulham); Chesterfield and Lincoln City re-elected.
- 1907-08 Second Division: Lincoln City failed re-election; Grimsby Town and Chesterfield re-elected; Stoke (10th) left the League (Wikipedia: resigned; City Ground: "also left the league"); Bradford Park Avenue and Tottenham Hotspur replaced Lincoln and Stoke. CSV note for Stoke: `resigned`.
- 1907-08 First Division: Woolwich Arsenal and Blackburn Rovers finished with identical records (14th/15th as printed, Blackburn first).
- 1906-07 FA Cup round 1: "1st round replay 2" rows are `R1R` (Stoke v West Brom, Derby v Chesterfield, Tottenham v Hull, New Brompton v Burton). 1907-08 R1: Preston v Brighton 2nd replay, R2: Stoke v Gainsborough.

## Gaps
- AGM days, votes, venues for 1907 and 1908: not printed on any page read (history entries are year-only). The elections of Oldham Athletic, Fulham (1907), Bradford Park Avenue, Tottenham Hotspur (1908) are stated without a day.
- Undated rows: 156, 132, 90, 156 (matches between clubs with no footballsite page). Crowds none.
- `staging.py validate --incoming R-535`: the only error is the pack contiguity check (1905-06 is R-533's lane, not folded yet). The calendar closing days are the latest dated match (placeholder).

## Era events (new, news only)
`fa-1906-fifth-qualifying-round`, `fa-1906-amateur-cup-holders-bye`, `press-1907-players-union-formed` (2 Dec 1907), `press-1908-first-charity-shield` (year only). Rule changes 1907-1912 (offside own half, keeper colour, penalty-area handling), transfer fee cap 1908 and the annual re-election events were already staged.

## Next
1. Remaining dates from stevesfootballstats.uk or club pages once found (undated rows).
2. 1908-09 and 1909-10 (Pack C continues); qualifying rounds and crowds of the proper rounds.
3. AGM days/votes from a free printed source (newspaper transcriptions).

## Fold (R-535, 2026-12-04)
- `incoming/R-535/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907-08/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907-08/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
