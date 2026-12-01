# Research 1889-90 (HIST-01, D42)

Staged in this folder; `python tools/data/validate_staging.py` passes (0 errors). Era truth over volume: a thin squad
beats a guessed one.

## Counts
| File | Records |
|---|---|
| clubs.json | 2 (Darwen, Newton Heath) |
| grounds.json | 2 (Barley Bank, North Road) |
| people.json | 13 new men (birth year sourced on the player's own page) |
| places.json | 21 (4 with a census figure) |
| seasons/1889-90/squads.json | 24 clubs: 8 with players (96 player entries), 16 ground only |
| era/events.json | 6 |
| text/en/history.json | 2 clubs (the 1889-90 season text is the last `history` paragraph: core's validator knows no season 1889-90 yet) |

## Findings that matter
- The 1889-90 League is the same twelve clubs as 1888-89 (all in core). Sunderland (not Sunderland Albion) replaced Stoke
  only for 1890-91, so no new League club is needed for this season.
- Football Alliance 1889-90 (12): Birmingham St George's, Bootle, Crewe Alexandra, Darwen, Grimsby Town, Newton Heath LYR,
  Nottingham Forest, Small Heath, Sunderland Albion, The Wednesday, Walsall Town Swifts, Long Eaton Rangers. Ten are in
  core (Walsall = `walsall`, The Wednesday = `sheffield-wednesday`). Only Darwen and Newton Heath were new.
  Champions The Wednesday 32 pts; Long Eaton last, left for the Midland League.
- Grounds reuse core ids: cape-hill, hawthorne-road, alexandra-recreation-ground, abbey-park, gregory-ground,
  muntz-street, blue-house-field, chuckery-ground, olive-grove, recreation-ground. The Wikipedia Alliance page lists
  Small Heath at "Coventry Road" (that is the 1906 ground); Muntz Street (core) was kept.
- Event dates marked placeholder in `notes` (Alliance formation May 1889, 1889 and 1890 League elections, Irish league).

## Sources used
Wikipedia: 1889-90 Football Alliance / Football League / FA Cup final 1890; season pages of Preston, Everton, West Brom,
Burnley, Notts County, Stoke, Small Heath (squad tables); Aston Villa (prose only); Football Alliance; Scottish and Irish
Football League; Darwen F.C. (1870); Barley Bank; North Road; Manchester United F.C.; town pages for places; player pages
for birth data. Not reached: englandfootballonline, enfa, 11v11 (not fetched this session).

## Gaps
- No 1889-90 season page (404) for: Wolverhampton, Blackburn, Bolton, Accrington, Derby, Sheffield Wednesday, Newton Heath,
  Nottingham Forest; Alliance clubs without any squad source: Bootle, Crewe, Darwen, Grimsby, Walsall, Sunderland Albion,
  Long Eaton, Birmingham St George's. Their squad rows hold the ground only. Villa has 3 men (page has no squad table).
  Preston: 10 men (page lists a short squad).
- Men named on the season pages but left out because no birth year was found (an id needs one): Everton: Charlie Parry,
  Bob Cain, Harry Hammond, Jimmy Jamieson, Daniel Kirkwood, Willie Orr, James Weir; West Brom: James Pittaway, Sammy Nicholls,
  Seth Powell, Charles Donnachie, George Evans; Burnley: John Ashworth, Jimmy Hill, Archibald Kaye, Claude Lambie,
  William McColl, James McConnell, Alexander McLardie, Daniel Spiers, Alec Stewart, Thomas White; Notts County: Arthur Locker,
  Jimmy Oswald, James Logan; Stoke: Jack Eccles, Billy Dunn, William Locker, Bob McCormick, Len Mudie, Jimmy Owen;
  Small Heath: Francis Banks, Archibald Barton, Edward Clarke, Thomas Davenport, Jack Hallam, Frederick Heath, Wilton Lines,
  Billy Pratt, Charlie Short, Billy Walton, Ernie Watts, Dick Wilcock; Villa: Tom Clarkson, Billy Dickson, Sammy Gray,
  George Davis, Ike Moore, Arthur Hickton, James Connor, Lewis Campbell, Bill Dickie, Jim Paton, Jimmy Cowan, Tom McKnight.
- Wikipedia player pages could not be matched to the season-page man for several (Oswald is listed at Third Lanark, Donnachie at
  Dundee, Powell at Oswestry, Lambie at Glasgow Thistle, Wilcock at Oswestry): an identity check is needed first.
- Walter Cox appears on both the Burnley and the Everton page; kept at Burnley only.
- Population: only West Bromwich (1881), Bolton (1891), Burnley (1891) and Nottingham (1881, rounded) were found; the
  other town pages carried no census table. Use A Vision of Britain through Time / the census reports in a later pass.
- `kind: city` for Birmingham, Liverpool, Nottingham and Sheffield follows the later game; Sheffield got city status in 1893.
- Positions, fanTiers and ratings are not staged.

## Open questions
1. Era `authority` enum has no `football-alliance`, Scottish or Irish authority: events use `press`. Propose to BOOK3PRO.
2. History `seasons` keys must be existing seasons: the 1889-90 club text sits in `history[]` until season 1889-90 exists.
3. Event message text (en) for the six new keys is not in `BaseBundle_en_uk.properties`; draft titles: "A rival league
   forms for the left-out clubs" (Alliance), "The League keeps Burnley and Notts County, drops Stoke", "Blackburn
   Rovers win the Cup at the Oval", "A League for Scotland", "A League for Ireland", "The League re-elects its bottom four".
4. Sunderland A.F.C. (League club from 1890-91) is not staged; it belongs to the 1890-91 batch.
