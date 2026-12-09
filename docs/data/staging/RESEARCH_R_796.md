# R-796 research: 1905-06 season apps from player articles

Branch `ws/R-R-796`, 2026-12-05. Output: `proposed/evidence_R-796.json` (11 rows, R-790 shape).

## Method
- Candidates by script: staged 1905-06 squad men at the 18 clubs of the brief with no leagueApps in any `proposed/evidence_R-*.json` (299 men; about 190 have their own article link in their sources).
- Raw wikitext (`action=raw`) of 55 articles through the fetch tool (it summarises, so the numbers are the table as relayed). A row is written only where the career-statistics table prints the 1905-06 season row for the staged club and the season rows sum to the printed totals (checked by hand for League apps, League goals, FA Cup apps).
- 44 of the 55 articles have no season table (infobox spells over many seasons only); no infobox spell was exactly 1905-06 at the staged club.

## Rows (11)
Sunderland 4 (Dusty Rhodes, Jimmy Gemmell, David Willis, Thomas McKenzie), Sheffield Wednesday 3 (Tom Brittleton, Frank Bradshaw, Vivian Simpson), Nottingham Forest 2 (Grenville Morris, Enoch West), Sheffield United 1 (Ernest Needham), Aston Villa 1 (Harry Hampton).
- Enoch West: season goals sum to 95, printed Forest total 94: goals left null, apps kept (they agree).
- Harry Hampton: League columns agree; FA Cup season apps sum 31 / goals 22 against printed 34 / 27: cup left null.
- Grenville Morris: FA Cup goals 3 printed, no field in the shape.
- Frank Bradshaw: 1 app, 2 goals exactly as printed.
- Thomas McKenzie also played 6 League apps for Third Lanark that season (not written).

## No season table (44 articles read)
Everton: Jack Taylor, Jimmy Settle, Tom Booth, Bob Balmer. Newcastle: Colin Veitch, Bill Appleyard, Andy Aitken, Peter McWilliam, James Howie, Alex Gardner. Sheffield United: Bob Benson, Harry Johnson, Joe Lievesley, Alonzo Drake. Arsenal: Jimmy Ashcroft, Tim Coleman, Andy Ducat, Archie Gray. Bristol City: Billy Wedlock, Harry Clay, Billy Tuft, Peter Chambers, Andy Burton. Sunderland: George Holley, James Farquhar, Jimmy Watson, Ernie Rhodes. Wednesday: Harry Chapman, Willie Layton, William Bartlett, Jack Lyall, Jock Malloch, Harry Burton, Andrew Wilson, Bill Hemmingfield. Derby: Jimmy Methven, Charlie Morris, George Richards, Harry Maskrey, Ben Hall. Forest: Alf Spouncer. Notts County: Albert Iremonger. Villa: Billy Garraty, Bert Hall, Alex Leake, Billy Matthews. Blackburn: Arnie Whittaker, Sam Wolstenholme. Bolton: Bob Struthers. Wolves: Jackery Jones. Middlesbrough: Joe Cassidy, Charlie Hewitt. Preston: Joe McCall.

## Not reached
About 135 articles (Bury, Preston, Bolton, Blackburn, Wolves, Middlesbrough, Villa, Arsenal, Bristol City remainders) were not read; the hit rate outside Sunderland, Wednesday and Forest articles was nil. Everton, Newcastle, Sheffield United and Bristol City men have only infobox totals. Skipped for shared names: Harry Makepeace (Everton), Jimmy Lawrence (Newcastle), Bill McCracken, Charlie Morris (Derby, two staged ids), William Bartlett (Wednesday, two ids).

## Fold (R-796, 2026-12-05)
- `incoming/R-796/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-796.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
