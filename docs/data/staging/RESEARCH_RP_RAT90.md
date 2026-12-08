# RP-RAT90: evidence rows for the 1890s follow-on packs (RAT-E1 input)

Output: `proposed/ratings_RP-RAT90.json` holds **evidence rows** (the R-790/R-795 shape: person, season, club, leagueApps, leagueGoals, cupApps, caps, honours, captain, notes, source), which is the input `ratings_from_evidence.py` reads; it is not a computed-rating file. If the fold wants the usual name, rename it to `evidence_RP-RAT90.json` (the loader globs `evidence_R-*.json`, so the prefix may need a check). 242 rows, 14 club-season tables, 5 seasons.

## Method
Wikipedia club season pages, one request per page (WebFetch with a "print every table row, with link targets" prompt), League and FA Cup columns only. Each page's man maps to a staged person **only** when the page links to an article that the staged person's record already cites AND that person is in the staged squad of that club and season (script `.scratch`-side lookup, never name + year). Men with no such link, or whose link is cited only by a person outside that club's squad, are listed unlinked below and get no row. Value check (the "verbatim re-read" stand-in, since a second fetch returns the cached copy): League apps summed over all printed rows (mapped and unmapped) equal 11 x games for the page where the full table was read: Small Heath 1895-96 330, Stoke 1895-96 330, 1896-97 330, Man City 1894-95 330, 1895-96 330, Liverpool 1895-96 330, 1897-98 330. Not summed: Everton, Southampton, Blackpool (page cut off), 1899-1900 Liverpool (374 for 34 games, checks), Stoke 1897-98. League goal sums: Man City 1894-95 79 against the printed goal-record total 80 (no own-goal row in the table; not decided).
Disagreements kept as nulls: Everton 1895-96 prints Boyle League goals 3 against Total goals 1 and Hartley FA Cup goals 7 against Total goals 7 with League goals 7; for both `leagueGoals` is null (Hartley `cupApps` 1 kept).

## Not covered
- **Caps and honours: null everywhere.** The British Home Championship pages for 1894-95 (fetched) print goal scorers and attendance only, no line-ups; the other seasons' pages were not fetched. A cap count to date needs the international line-up pages or each man's article table (not read).
- No man's own career-statistics table was read (time); only club season pages.
- 1894-95: only Man City (as Ardwick) and Newcastle (1 mapped man; the page links just two names) were read. Swindon, Port Vale, Southampton St Mary's, Bury, Newton Heath, Dumbarton, Dundee pages exist (staged men cite them) but were not fetched. 1895-96 not read: Newcastle, Southampton, Port Vale, Newton Heath, Dundee, Dumbarton, Rangers. 1896-97 not read: Small Heath, Liverpool, Newcastle, Dumbarton, Dundee, Rangers. 1897-98 not read: Small Heath, Man City, Newcastle, Blackpool, Southampton, Tottenham, Dundee. 1899-1900 not read: Small Heath, Port Vale, Newcastle, Rangers, Dundee.
- Spurs 1896-97 page prints a squad list without any apps or goals (nothing to take). Scottish club pages (Celtic, Hearts, Hibernian) and every club without a Wikipedia season page: not reached.
- Dead sources not tried: Wikidata (banned), englandfootballonline (dead per earlier notes, not requested), 11v11 and enfa (403 per earlier notes, not requested). No request this batch was refused or failed.

## Men with evidence rows, per pack
| Pack | Rows | Clubs (rows) |
|---|---|---|
| season-1894-95 | 14 | ardwick/Man City 13, newcastle-united 1 |
| season-1895-96 | 86 | small-heath 27, ardwick/Man City 18, stoke 16, liverpool 14, everton 11 |
| season-1896-97 | 65 | stoke 24, ardwick/Man City 12, southampton 11, everton 10, blackpool 8 |
| season-1897-98 | 44 | stoke 22, liverpool 22 |
| season-1899-1900 | 33 | liverpool 19, southampton 14 |

Pack season-1896-97, -1897-98 and -1899-1900 have no pack folder on this branch (staged squads used). Southampton rows carry the page's Southern League "League" columns, not Football League counts (noted per row). Captains printed: Jack Farrell (Southampton 1896-97), Billy Stewart (Everton 1896-97, "{Capt}" on the page); `captain` is false elsewhere only because no page printed one.

## Searched pages (all read once, none retried)
1894-95: Manchester City season, Newcastle United season, British Home Championship (no line-ups). 1895-96: Small Heath, Stoke, Manchester City, Everton, Liverpool. 1896-97: Blackpool (table cut off after 15 rows), Tottenham Hotspur (no stats), Stoke, Manchester City, Southampton St. Mary's, Everton. 1897-98: Stoke, Liverpool. 1899-1900: Southampton, Liverpool. URLs are in each row's `source`.

## Unlinked (page rows with no staged man via a cited link; no row written)
- 1894-95 Newcastle: 24 men, only McDermid (link not cited by any staged record) and McNee had links. Man City: Archibald Ferguson, James McBride, Bob Milarvie (links not cited).
- 1895-96 Small Heath: Partridge, Pratt, Devey, D. Bruce, J. Jones (link cited only by a person outside the club squad). Stoke: Rowley, Clare, Eccles, McDonald, T. Robertson, Sanderson, J. Turner, W. Dickson, Schofield. Man City: Davies, Maley, McBride, Milarvie, Read. Everton: Kelso, Boyle, W. Stewart, Holt, J. Robertson, Milward, Chadwick, J. Bell, McInnes. Liverpool: Bradshaw, Geary, Keech, McCartney, McQue, McQueen, McVean, J. Ross.
- 1896-97 Blackpool: Douglas, J. Clarke. Stoke: Rowley, Clare, Eccles, Simpson, Cole, Schofield. Man City: Gillespie, Lewis, McBride, Read, G. Robinson, Townley. Southampton: Buchanan, Hamer, McMillan. Everton: Meechan, Boyle, Holt, W. Stewart, J. Robertson, Bell, J. Taylor, Chadwick, Milward, Banks.
- 1897-98 Stoke: Eccles, T. Robertson, Schofield. Liverpool: Bradshaw, Geary, Howell, McCartney, McQue, McQueen.
- 1899-1900 Southampton: Crabbe, French, McLeod, Meechan, Milward, J. Robinson, V. Smith, H. Wood. Liverpool: Parkinson, T. Robertson.
- Rows left out by choice: Southampton 1896-97 James McKie (the extract printed 6 League + 6 FA Cup = 12 total, implausible, not checked) and men on pages with no stats columns.

## Fold (RP-RAT90, 2026-12-08)
- `incoming/RP-RAT90/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/ratings_RP-RAT90.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
