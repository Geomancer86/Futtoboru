# Research 1889-90 (HIST-01, D42)

Staged in this folder; `python tools/data/validate_staging.py` passes (0 errors). Era truth over volume: a thin squad
beats a guessed one.

## Counts
| File | Records |
|---|---|
| clubs.json | 2 (Darwen, Newton Heath) |
| grounds.json | 2 (Barley Bank, North Road) |
| people.json | 96 new men: 13 HIST-01, 83 HIST-01b (34 unverified with a sourced birth, 49 placeholder with an estimated 1865) |
| places.json | 21 (4 with a census figure) |
| seasons/1889-90/squads.json | 24 clubs: 19 with players (232 player entries), 5 ground only (Bootle, Darwen, Sunderland Albion, Long Eaton Rangers, Birmingham St George's) |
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

## HIST-01b (second batch)
New sources that worked: national-football-teams.com club-season pages (`/club/<id>/1889/<Name>.html`, birth dates,
sparse squads: Blackburn 661, Bolton 662, Everton 665, Wolves 677, Crewe 681, Derby 683, Forest 694, Preston 695,
West Brom 699, Notts 715, Grimsby 712, Stoke 13251, Villa 659, Accrington 18974); Wikipedia 1890 FA Cup final line-ups
(Blackburn XI and The Wednesday XI); the 1889-90 Newton Heath LYR season page (18 rows, 3 skipped); player pages for birth
years. Failed: englandfootballonline, 11v11 and wolvescompletehistory (blocked or refused), avfchistory/avdb (404), no season
pages for the other clubs.

Squad sizes now: Preston 12, Everton 20, West Brom 20, Burnley 21, Notts 17, Stoke 25, Villa 18, Small Heath 22, Wolves 8,
Blackburn 14, Bolton 7, Accrington 3, Derby 3, Wednesday 11, Crewe 6, Grimsby 2, Newton Heath 16, Forest 3, Walsall 3.
Clubs with fewer than 11 hold only the men a source names (NFT lists are partial), not a squad.

Rules applied: a man the season page names with no findable birth year is staged `placeholder`, born "1865" (id year 1865),
the naming page in `sources`. A man already in core keeps his core id (Blackburn, Wolves, Bolton, Wednesday, Crewe etc.
were already in core from 1888-89). Short was left out: Wikipedia puts him at Birmingham Excelsior in 1889-90.

Remaining gaps and flags:
- No names at all: Bootle, Darwen, Sunderland Albion, Long Eaton Rangers, Birmingham St George's.
- Initial-only names, not staged: G. Felton, T. Craig (Newton Heath), W. Flitcroft (Bolton), Sawers (Sunderland Albion).
- Blackburn, Wolves, Bolton, Derby, Forest, Accrington, Crewe, Grimsby, Walsall rely on partial secondary lists; the full
  1889-90 squads need Joyce's Football League Players' Records or the Football Alliance Match by Match book.
- Possible identity or date conflicts (not changed): Everton `robert-jones-1864` vs NFT Bob Jones b. 1868 (Wales);
  `james-weir-1865` placeholder vs NFT "John Weir" b. 1865-01-10; West Brom Woodhall 1864 vs NFT 5 Sep 1863; Seth Powell is
  the core man (b. 1862 in core vs NFT 1861-11-30); Newton Heath Stewart 1870 vs 1872, Burke 1863 vs 1862 (Wikipedia
  conflicts); Jim Smith (Wednesday goalkeeper) is `jim-smith-1863`, real surname Clarke; Woolhouse is in the Cup final XI
  though his Wikipedia career table starts 1891.
- Everton (20), West Brom (20), Burnley (21) and Small Heath (22) count the placeholders, so they overstate the real squad.

## RS-89 (gap fill, 2026-12-02)
Reference data: `docs/data/results_1889-90.csv` (132 League rows, table recomputed equal to the published one),
`docs/data/facup_1889-90.csv` (152 rows: 4 qualifying rounds + proper rounds; entry/exemptions) and
`docs/data/RESULTS_1889-90.md` (cup entry, exempt clubs, 1889 and 1890 League meetings with the 1889 votes).
Squads: Accrington 3 -> 13 men (core ids reused for 9, 1 new man `thomas-pendergast-1870`, unverified, Wikipedia),
Derby County +3 (all core ids), Sunderland Albion +1 (Bob Brand). Every man sourced on a Wikipedia player page, birth data
as there; core birth years left alone where Wikipedia differs (Arthur Wilkinson 1865/1868, Jonathan Wilkinson 1864/Q2 1859).
Gaps left (no source reached; 11v11 and footballfacts squad pages are 403/empty): Darwen and Long Eaton Rangers (no
named man for 1889-90), Bootle (2), Birmingham St George's (2), Bolton (7) and Wolves (8) squads, Derby and Accrington
full squads (Joyce's Players' Records needed). Named but not staged (no birth data): Sawers, McKechnie, Bob Roberts
(Sunderland Albion). League meeting dates, attendances other than Burnley's, cup scratchings and
semi-final venues unknown. Cup clubs without a staged club record (proposed slugs in the CSV): most qualifying-round
clubs; promotion of those is for the PACK lane.
