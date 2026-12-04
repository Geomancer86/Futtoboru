# R-533 research: Pack C 1905-06 foundation (D56)

Branch `ws/R-R-533`, 2026-12-04. Files: `docs/data/results_1905-06_first/second.csv`, `league_table_1905-06_first/second.csv`, `facup_1905-06.csv`; staged `seasons/1905-06/season.json` + `history.json`, `era/events.json` (3 events), `clubs.json` (2 minimal clubs); `tools/data/pack_ready.py` SEASONS to 1914-15 (+ tests).

## Sources (fetch tool only)
- Wikipedia "1905-06 Football League" (`action=raw`): both final tables (the sports-table template, points = 2W+D) and both 20x19 results grids, read row by row (5 home clubs per call). Every division was rebuilt from the grid and compared with the printed table in code: all 40 clubs exact (P W D L GF GA Pts), 380 fixtures per division, each pairing once. No cell had to be re-read.
- Wikipedia "1905-06 FA Cup" (raw): calendar, all 32 + 16 + 8 + 4 ties with replays and second replays, semi-finals, final (75,609; F. Kirkham; Alex Young 77).
- footballsite.co.uk club pages `Statistics/Seasons/1905-06/ClubResults/1905-06.<Club>.html` (weekday, month, day, H/A, opponent, score): 17 pages exist, read: First Liverpool, Newcastle United, Manchester City, Aston Villa, Sunderland, Everton, Nottingham Forest, Wolves, Woolwich Arsenal; Second Manchester United, Leicester Fosse, Burnley, Glossop, Gainsborough, Bristol City, Chelsea, Leeds City. Year from the season; every weekday checked in code (0 mismatches). A row is dated only when a page prints the same home, away and score and all pages that print it agree (0 conflicts); cup/friendly rows on those pages were not used as league dates. 404 (no page under the tried names): Preston, Sheffield Wednesday, Bolton, Birmingham, Blackburn, Derby, Bury, Middlesbrough, Stoke, Sheffield United, Notts County, Hull, Stockport, West Bromwich Albion, Burton United; later tries on other name forms hit ECONNREFUSED (site stopped answering) and were dropped.
- Wikipedia 1905-06 in English football, Chelsea F.C., History of Chelsea F.C. (1905-1952), Hull City, Leeds City, Leyton Orient (elections), 1905 / 1906 in association football, Laws of the Game (nothing printed for 1905 or 1906).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1905-06_first | 380 | 270 | reproduces all 20 rows |
| results_1905-06_second | 380 | 246 | reproduces all 20 rows |
| league_table_1905-06_first / second | 20 each | | P=W+D+L, points 2W+D, GF total = GA total (test) |
| facup_1905-06 | 79 (32 R1, 7 R1R, 16 R2, 7 R2R, 8 R3, 1 R3R, 4 R4, 1 R4R, 2 SF, 1 F) | | |

FA Cup codes: R1 = first round proper (32 ties, 64 clubs), R4 = fourth round (quarter-finals); second replays reuse the replay code (R1R Blackpool v Crystal Palace 22 Jan at Villa Park; R2R Brighton v Middlesbrough 12 Feb at Bramall Lane, venues in the venue column). Qualifying rounds are not in the CSV (the pages print the calendar but not the ties here).

## Ids
Manchester City `ardwick`, The Wednesday `sheffield-wednesday`, Woolwich Arsenal `royal-arsenal`, Birmingham `small-heath`, Manchester United `newton-heath`, Glossop `glossop-north-end`, Chesterfield `chesterfield-town`, Burslem Port Vale `burslem-port-vale`. New minimal clubs: `new-crusaders`, `worcester-city` (only the FA Cup page names them).

## What is printed / not
- AGM: only 29 May 1905 has a printed day (Chelsea history page). Hull City, Leeds City, Leyton Orient and the 1905-06 English football page print the year only. No page read prints a vote count, venue or proposer. The staged event press-1905-clapton-orient-elected-football-league carries vote counts (Leeds City 25, Port Vale 21, Chelsea 20, Hull City 18, Stockport 3, Clapton Orient 1) that could not be re-read on any page here; they are not repeated in history.json (the 1906 season-end re-election has no day either).
- Conflicts: the 1905-06 League page infobox says "relegated = none" while the First Division section names Nottingham Forest and Wolverhampton Wanderers (section used); it lists Clapton Orient as a new club and as re-elected; the page prints the Second Division biggest home win as "Barnsley 8-1 Chesterfield on 20 Jan 1905" (a year before the season; the grid cell BAR-CHF 8-1 agrees on the score, the row is left undated). No first or last day of the season is printed on Wikipedia; calendar opens/closes are placeholders taken from the club pages.
- Era events staged (news only): fa-1905-cup-strongest-side (year certainty, day not printed), fa-1905-cup-qualifying-cut (intermediate round abolished; year certainty), press-1905-chelsea-founded (10 March 1905). Laws of the Game: nothing printed for 1905-06. Already staged: Alf Common 1,000 pound (19 Feb 1905), league-1905-twenty-clubs, FA joins FIFA.
- Christmas Day 1905 was a league match day (footballsite pages), so the staged 12-25 bar is dropped for this season.

## Gaps
- 110 of 380 First and 134 of 380 Second Division rows undated: matches between clubs without a footballsite page found (11 First, 12 Second Division clubs among themselves).
- FA Cup qualifying ties, attendances (none printed except the final), first-round-proper draw date.

## Next
1. Dates for the 15 clubs without a page (other date source, e.g. club season pages on a free archive).
2. Pack C 1906-07: same method; clubs Bristol City and Manchester United promoted.
3. Squads and stadium capacities for the 1905-06 newcomers (Chelsea, Hull, Leeds, Orient).

## Fold (R-533, 2026-12-04)
- `incoming/R-533/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
