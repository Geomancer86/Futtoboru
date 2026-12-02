# R-55 research: season 1894-95 structure (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-55`: 0 errors. Normal fetch tool only (WebFetch on en.wikipedia.org); no bot checks met; national-football-teams.com not used. R-54 (1893-94) not touched.

## Counts
people 63 new (1 thomas-hutchinson birth + confidence as correction), grounds 1 (bank-street-clayton), places 2 (loughborough, sydenham), events 9 (all news-only), `seasons/1894-95/squads.json` 6 entries (Villa and WBA cup-final XIs, Ardwick/Manchester City 23, Newcastle United 19, Burslem Port Vale 27, Newton Heath 13 scorers), `proposed/staging_corrections.json` 2 rows.

## League format 1894-95 (for competitions.json; same model as RESEARCH_R_15.md)
Source: Wikipedia 1894-95 Football League (also `season` pages below).
- First Division 16 clubs, 30 games each, 2 points a win, 1 a draw; order by points, ties by goal average (goals for / goals against; the page calls it a ratio). Test matches: 14th and 15th of the First v 2nd and 3rd of the Second Division, plus the Second Division champions v the First Division's 16th (3 ties on one day, 27 Apr 1895). Winners of each tie play in the First Division, losers in the Second; the champions of the Second Division are not promoted automatically (Bury won their test).
- First Division table: Sunderland 47 (21-5-4, 80-37), Everton 42, Aston Villa 39, Preston 35, Blackburn 32 (GAv 1.204), Sheffield United 32 (1.036), Forest 31, Wednesday 28, Burnley 26, Bolton 25 (0.984), Wolves 25 (0.683), Small Heath 25 (0.676), West Bromwich Albion 24 (0.773), Stoke 24 (0.746; test), Derby 23 (test), Liverpool 22 (R). 240 matches, 917 goals, average attendance 7,431; top scorer John Campbell (Sunderland) 22. Average attendances by club on the page (Everton 17,420 to Stoke 3,875; European Football Statistics).
- Second Division 16 clubs, 30 games: Bury 48 (23-2-5, 78-33), Notts County 39, Newton Heath 38 (GAv 1.773), Leicester Fosse 38 (1.358), Grimsby 37, Darwen 36, Burton Wanderers 35, Woolwich Arsenal 34, Manchester City 31, Newcastle United 27, Burton Swifts 25, Rotherham Town 24, Lincoln City 20, Walsall Town Swifts 20 (both on 20; table puts Lincoln 13th by goal average), Burslem Port Vale 18, Crewe Alexandra 10. 240 matches, 1,023 goals; top scorer David Skea 22. New clubs: Bury, Burton Wanderers, Leicester Fosse. The Second Division table is marked citation-needed on the page.
- Test matches, all 27 Apr 1895: Bury 1-0 Liverpool (Ewood Park, 5,000); Derby 2-1 Notts County (Filbert Street, 8,000); Stoke 3-0 Newton Heath (venue conflict, see below). Bury, Derby and Stoke played in the First Division in 1895-96; Liverpool, Notts County and Newton Heath in the Second. Staged as news events.
- Champions: Sunderland (First), Bury (Second).

## Membership and the 1895 meeting
- 1894-95 First Division (16): Sunderland, Everton, Aston Villa, Preston, Blackburn, Sheffield United, Nottingham Forest, The Wednesday, Burnley, Bolton, Wolves, Small Heath, West Bromwich Albion, Stoke, Derby, Liverpool. Second Division (16): see table. New members this season: Bury, Burton Wanderers, Leicester Fosse (staged clubs; grounds gigg-lane, derby-turn-burton, filbert-street already staged, not touched). Middlesbrough Ironopolis (dissolved 1894) and the other 1893-94 departures belong to R-54; I did not check them.
- 1895 meeting (staged as `league-1895-loughborough-elected-walsall-out`, date not found, certainty year): Loughborough elected after Millwall Athletic declined an invitation (Loughborough page); Walsall Town Swifts out (the 1894-95 League page says they resigned; the Walsall page says failed re-election after finishing "14th out of 16"); Lincoln City and Burslem Port Vale re-elected (League page table notes). Votes, delegates and the meeting day are on no page read.
- The brief's list was wrong on one point: Blackpool and Gainsborough Trinity were elected in 1896, not 1895 (Blackpool applied 13 May 1896 as a limited company; Gainsborough finished third in the vote ahead of Port Vale and Crewe, per their pages), so no 1895 event for them. 1895-96 membership change for the record: in Loughborough; out Walsall Town Swifts; Rotherham Town resigned in 1896 (1895-96 League page). Crewe and Port Vale were again in the re-election in 1896 (outside this batch).

## FA Cup 1894-95
- Final: Aston Villa 1-0 West Bromwich Albion, Crystal Palace, 20 Apr 1895, 42,560, referee J. Lewis; Bob Chatt after ~30 seconds (fastest Cup-final goal; Ward and Griffin's book credits John Devey after a ricochet, the FA credits Chatt). Villa's second Cup. XIs and managers in the event and in the two squads (men reused where staged: Spencer, Welford, Reynolds, Cowan, Athersmith, Chatt, Devey, Hodgetts, S. Smith; Reader, Horton, Perry, Taggart, Bassett, McLeod; new: Wilkes, Williams, Higgins, Richards, Hutchinson reused as `thomas-hutchinson-1865` with a proposed birth, Banks and Russell placeholders). Wikipedia names no Villa or Albion captain for Albion.
- Semi-finals 16 Mar 1895: Villa 2-1 Sunderland (Ewood Park); Albion 2-0 Wednesday (Racecourse Ground, Derby). Third round proper 2 Mar: Villa 6-2 Forest, Wednesday 2-0 Everton, Albion 1-0 Wolves, Sunderland 2-1 Bolton. The page has no entrant total; first round proper = 16 First Division + 6 Second Division clubs + 8 qualifiers. Earlier rounds and scorers not staged.
- The Cup was stolen from William Shillcock's Birmingham shop (a football fitter in Newton Row per the 1894-95 FA Cup page; "a shoe shop window" per the FA Cup trophy page) overnight 11-12 Sep 1895, never found; Villa fined 25 pounds; Howard Vaughton's copy used until 1911; Harry Burge's 1958 confession (Sunday Pictorial, 23 Feb 1958). Staged as one event dated 11 Sep 1895.

## Squads (clubs with no 1894-95 squad before this batch)
Manchester City (staged id `ardwick`, renamed 16 Apr 1894), Newcastle United, Burslem Port Vale, Newton Heath (13 goalscorers only, the page has no table). Wikipedia season pages carry names and nationality but no first names for most; the men are 1865 placeholders except Meredith (b. 30 Jul 1874, Chirk), Finnerhan (b. Mar 1872), Charlie Williams (b. 19 Nov 1873, Welling), plus the cup-final men above (Wilkes 19 May 1874, Williams 20 Jan 1876, Higgins 1874, Richards 6 Oct 1874). Initial-only and '?' entries on the Newcastle page skipped (W Lowery, W. A. Ward, J Laverick, T Cambell, Haynes, Donaldson).
No source found for Bolton, Notts County, Grimsby, Darwen, Burton Wanderers, Burton Swifts, Leicester Fosse, Arsenal, Rotherham, Lincoln, Walsall, Crewe 1894-95 (Wikipedia season pages are 404 or stubs without names: Arsenal's has none; Bolton, Notts County, Grimsby, Crewe, Darwen, Lincoln, Leicester pages do not exist). Liverpool (5 staged men) and Bury (6) already had a 1894-95 entry, so their season pages (Liverpool squad table of 26 with apps) were not staged, see "next".

## Sources that worked
Wikipedia: 1894-95 Football League, 1894-95 FA Cup, 1895 FA Cup final, FA Cup trophy, 1894-95 seasons of Manchester City, Newcastle United, Port Vale, Newton Heath, Woolwich Arsenal (stub), Liverpool; player pages of Wilkes, Williams, Higgins, Richards, T. Hutchinson, Meredith, Finnerhan, C. Williams, Roddy McLeod; Bank Street, Loughborough (town and club), Gainsborough Trinity, Blackpool, Walsall, Sydenham. Dead (404): 1894-95 seasons of Notts County, Bolton, Lincoln City, Grimsby, Crewe, Darwen, Leicester Fosse, Sunderland, West Bromwich Albion; pages for Jack Banks, Tom Hutchinson (English), Billy Richards (other births).

## Conflicts and gaps
- Stoke v Newton Heath test venue: League page "Athletic Ground", Newton Heath page "Vale Park" (not open until 1950): unresolved. Which Athletic Ground (Cobridge, Port Vale's, staged `athletic-ground-cobridge`?) is not stated; event keeps both.
- Notts County 39 / Newton Heath 38 / Leicester 38: the table shows Leicester level with Newton Heath on points, so the test-match place went by goal average (Newton Heath 1.773 v 1.358).
- Port Vale: the 1894-95 page lists James Smith as Scottish; staged `james-smith-1865-2` (1892-93 Port Vale) is `england` (R-15 guess): country fix not proposed (same man by club only). Same for the Newcastle East End men (Crielly, W. Graham, McKane, Crate, J. Wallace: staged england, page Scotland for all five): country corrections not proposed because the id link is by club continuity only.
- Villa 1895 Banks / Russell and the WBA Banks: no player page found; placeholders.
- No grounds capacity or rent for gigg-lane, derby-turn-burton, filbert-street (staged, left alone). Loughborough's League ground in 1895 not stated (infobox Athletic Ground).
- Walsall 0-14 Newton Heath at Bank Street, ordered replayed, then 0-9 (1895, Bank Street page): dates and the Second Division round not found; not staged as an event. Possible next lookup: Newton Heath season page match tables (names only) or RSSSF.
- No 1891 census for Loughborough or Sydenham.

## Unsure id pairs
- New v staged: `frank-dyer-1865` v `frank-dyer-1867` (Bolton 1888-89, Scottish); `robert-jones-1865` (Welsh, Man City) v `robert-jones-1868` (Welsh, Everton); `george-mann-1865-2` v `george-mann-1865` (Leith 1893-94); `james-mcbride-1865-2` v `james-mcbride-1865`; `robert-mcdermid-1865-3` v `robert-mcdermid-1865` (Lincoln 1892-93); `john-mcnee-1865-2` v `john-mcnee-1865` (Renton); `charles-dickson-1865-2` v `charles-dickson-1865` (Dundee); `john-clarkin-1865-2` v `john-clarkin-1865` (Bootle); `john-dow-1865` v `john-m-dow-1865` (Dundee); `george-russell-1865-2` v `george-russell-1865` (Rangers 1895-96); `patrick-o-brien-1865-2`, `jack-smith-1865-2`, `charlie-mason-1865`, `walter-wilson-1865`, `george-millar-1865-2`, `john-mccartney-1865-2`, `john-walker-1865-5`.
- Reused by name only: `wally-mcreddie-1871` (Stoke 1889-90, Scottish forward), `alexander-rowan-1865` (Forest 1890-91; "Sandy Rowan") in the Manchester City squad.
- core `john-devey-1866` and `jack-devey-1866` are two core records for one man (Villa captain); the Villa XI uses john-devey-1866.

## Next batches (ideas)
1. 1894-95 depth: Liverpool's 26-man squad table (apps, Scots) and Bury's, plus births via Wikipedia categories for the new Manchester City / Newcastle / Port Vale placeholders (R-53 method), and the Newton Heath match tables.
2. 1895 League AGM details and 1894-95 Second Division clubs' squads with no Wikipedia page (Burton Wanderers, Leicester Fosse, Grimsby, Darwen, Notts County, Arsenal): the Leicestershire Football Archive PDFs for Fosse 1894-95, Burton club-history sites.
3. 1895-96 structure (Loughborough in, Walsall out, the 1896 election of Blackpool and Gainsborough, Rotherham's resignation) with the 1896 test matches.

## Fold (R-55, 2026-12-01)
- `incoming/R-55/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 57 new, 0 identical, 6 differing, 0 squads unioned
- `places.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 4 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `joe-ryder-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `willie-thompson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-willis-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tom-baddeley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joseph-boughey-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-edwards-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
