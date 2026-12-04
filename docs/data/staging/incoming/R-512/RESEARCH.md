# R-512: goalscorers 1902-03..1904-05 (Football League, both divisions, and FA Cup proper rounds)

File: `proposed/scorers_1902-05.json`, 1,066 rows (one per goal) in 437 matches, R-464 row shape (season, competition `football-league` / `fa-cup`, round, date, homeId, awayId, teamId = side credited, personId null, nameAsPrinted, minute null, ownGoal, source = the club season page, note).

| Season | League matches | FA Cup proper matches | Rows |
|---|---|---|---|
| 1902-03 | 162 | 6 | 445 |
| 1903-04 | 124 | 8 | 311 |
| 1904-05 | 133 | 4 | 310 |

## Method and caveat
Source: Wikipedia season pages, `index.php?title=<page>&action=raw`, through the fetch tool. As in R-472/R-480 the tool runs a small model and returns a rebuilt list, not raw text; home/away and the order of the two scorer lists were re-asked from the venue column / template parameters, and the CSV decides orientation and score. A match is entered only when both clubs and the score (per team) match one CSV row (date within 7 days League / 14 days Cup; same home/away orientation preferred, a flipped page orientation is accepted only when no same-orientation row exists), the CSV date is used. A side whose names exceed its CSV goals drops the whole match (none triggered). Fewer names than goals keeps them with the note "page lists n of m goals" (7 sides). Undated CSV rows (e.g. Stoke v Small Heath April 1905) are matched on pair + orientation + score when exactly one row fits; the row carries the page date and the note "date from the page, the CSV row has no date" (see rows with that note). No minutes: the pages' counts are not minutes and no minute was taken (the Liverpool 1902-03 page prints minutes for a few goals, not entered). Own goals (17 rows): teamId = the side the page credits, name as printed (the opponent) or "own goal" when unnamed; "(pen.)" markers dropped (not in the row shape). Names as printed (surnames or full names per page; "Arkseden" misprint kept). Counts `Name (2)` / `Name 2` entered as that many rows. One page per club-season; where two pages list the same side of a match the first read stays (name form only: Liverpool page "Bache"/"Garraty" v Aston Villa page "Joe Bache"/"Billy Garraty", Villa 13 Dec 1902 and 11 Apr 1903).

## Pages used (matches with scorer rows, rows)
- 1902-03: Liverpool 34 (117), Manchester City 31 (96), Manchester United 29 (54), Small Heath 30 (72), Stoke 23 (49), Aston Villa 23 (57)
- 1903-04: Manchester City 32 (80), Manchester United 29 (70), Small Heath 26 (39), Stoke 22 (56), Aston Villa 28 (66)
- 1904-05: Manchester City 31 (69), Manchester United 28 (81), Small Heath 29 (54), Stoke 27 (42), Aston Villa 28 (64)
(Counts include matches that reach the opponent's list through another page; every match is one CSV row.) Pages print scorers only for the club's own side except Liverpool and Aston Villa 1902-03 (both sides on some rows).

## Pages that 404, are redirects, or give no scorers
- 404: 1902-03 Everton, Newcastle United; 1903-04 Sunderland, Bolton Wanderers, Sheffield Wednesday, Bury, Notts County, Preston North End, Everton, Newcastle United, Burnley, Bristol City, Nottingham Forest, West Bromwich Albion, Wolverhampton Wanderers, Sheffield United; 1904-05 Blackburn Rovers, Middlesbrough, Grimsby Town, Bolton, Sunderland, Newcastle United, Everton, Sheffield United, Leicester Fosse, Preston North End, Southampton, Arsenal (`1904–05 Arsenal F.C. season`). Most of the other clubs' seasons were not tried (only these titles were probed; Derby 1903-04 is a redirect to the list of seasons).
- Exist with no scorers: Woolwich Arsenal 1902-03 and 1903-04 (scorer column blank), Liverpool 1903-04 and 1904-05 (no match table, only a transcluded league table and squad totals), Bradford City 1904-05 (overview only), Blackpool 1904-05 (season totals only).
- Not tried: Burnley/Blackburn/Middlesbrough etc. for 1902-03, Newcastle, Barnsley, Glossop, Lincoln, Leicester Fosse, Burton United, Gainsborough, Chesterfield, Doncaster, Stockport, Port Vale 1902-03..1904-05 beyond the probes above; Division Two matches are covered only through the Man United, Man City (1902-03), Small Heath (1902-03) and Liverpool (1904-05 page empty) pages.

## Conflicts and dropped matches (CSV decides)
- Manchester City 1903-04 page: "Sheffield United 3-5 Manchester City" 28 Dec 1903; CSV Sheffield United 5-3 Ardwick: dropped.
- Small Heath 1902-03 page: v Glossop 8 Nov 1902 "3-2"; CSV 3-1: dropped.
- Qualifying/early-round Cup ties on the Man United page (Accrington Stanley, Oswaldtwistle, Southport Central, Burton United R1 and replays 1902-03, Small Heath R1 and replays Dec 1903 on the Man United and Small Heath pages, Fulham R1 1905): not in the proper-rounds CSV (the CSV has no row for those pairs), not entered.
- Liverpool 1902-03 v Middlesbrough 1 Nov 1902 (5-0): the rebuilt page text printed "Raybould (2, 15, 53), Chadwick (50), Cox (67)" and the counts could not be told from minutes; only Chadwick and Cox are entered (note "page lists 2 of 5 goals").
- Sheffield United v Liverpool 29 Nov 1902 and similar: the rebuilt text printed the pair in the page's own order and the side in the first list was kept where the CSV score and orientation agree; every other tool-rebuilt row is one a CSV row confirms by teams and per-team score, but the scorer lists themselves rest on the tool's rebuild (not a raw-text read), so a spot-check against the raw wikitext is the next step.
- Aston Villa 1902-03 page prints "Own Goal" twice (22 Nov 1902, 29 Nov 1902): entered as "own goal". Man City pages print "? (o.g.)" for unnamed own goals: "own goal".
- Villa 19 Dec 1903 (Forest 3-7 Villa) names 5 scorers for 7 goals, Villa 27 Feb 1904 (6-1 Sheffield United) 4 for 6: entered with the "page lists n of m" note.
- The Villa 1904-05 page lists Villa scorers under the home field on two away games (Wednesday 24 Sep 1904): entered for Villa as the scorers' side.

## Next
1. Raw spot-check (20 matches) of this file against the raw wikitext, as R-480 did.
2. Try the remaining 1902-05 club-season titles (e.g. `Sunderland A.F.C.`, Everton `1902-03 Everton F.C. season` redirect, Newcastle) under alternate titles and the Bury/Notts County/Blackburn pages.
3. Southampton FA Cup run pages (non-League opponents of League clubs) for 1902-05.
