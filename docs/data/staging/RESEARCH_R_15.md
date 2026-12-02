# R-15 research: season 1892-93, first with two divisions (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-15`: 0 errors (warnings only: placeholders, no positions, men in two squads).

## Counts
clubs 1 (liverpool), grounds 3 (goodison-park, athletic-ground-cobridge, fallowfield-stadium), people 120 new (all men of the squads that had no id; 112 placeholders, 8 with a birth year from the Liverpool table), places 2 (burslem, fallowfield),
events 10 (news only), history_en 1 (liverpool), seasons/1892-93/squads.json 16 clubs (of 29 clubs of the season incl. Liverpool), `proposed/staging_corrections.json` 6 rows (5 Liverpool births, 1 event date).

## League format 1892-93 (for a later competitions.json entry)
Source: Wikipedia 1892-93 Football League, FA Cup 1892-93 (urls in the events).
- First Division 16 clubs, 30 games each (home and away), 2 points a win, 1 a draw; order by points, then goal average (goals for / against), then goals scored. New: Newton Heath, Nottingham Forest, The Wednesday (from the Alliance). Champions Sunderland 48 (22-4-4, 100-36), Preston 37, Everton 36, Aston Villa 35, Bolton 32, Burnley 30, Stoke 29, WBA 29, Blackburn 29, Forest 28, Wolves 28, Wednesday 27, Derby 27, Notts County 24, Accrington 23, Newton Heath 18.
- Second Division 12 clubs, 22 games each, same points: Small Heath 36 (17-2-3, 90-35), Sheffield United 35, Darwen 30, Grimsby 23, Ardwick 21, Burton Swifts 20, Northwich Victoria 20, Bootle 19, Lincoln City 17, Crewe 15, Burslem Port Vale 15, Walsall Town Swifts 13. The Ardwick page's own text says 20 points: conflict kept (table 21).
- Promotion and relegation by test matches (neutral grounds, no automatic moves): bottom three of the First (14th, 15th, 16th) v top three of the Second, one match each: 22 Apr 1893 Small Heath 1-1 Newton Heath (Victoria Ground), Darwen 3-2 Notts County (Hyde Road), Sheffield United 1-0 Accrington (Castle Ground); Small Heath v Newton Heath replayed 27 Apr 1893 at Olive Grove: Newton Heath 5-2. A First Division loser stayed up only by winning; a Second Division winner became eligible for election. Result: Darwen and Sheffield United elected; Newton Heath stayed; Notts County and Small Heath stayed down; Accrington resigned; Bootle resigned and folded; Lincoln City (9th) re-elected. Votes and the meeting day are not on the pages read.
- Season totals: First Division 240 matches, 936 goals; Second 132 matches, 591 goals. Top scorers Campbell (Sunderland, 31 or 32) and Wheldon (Small Heath, 24 per the League page, 25 league goals on the Small Heath page). Average First Division attendance 6,920.
- FA Cup 1892-93: 32 clubs in the first round proper (21 Jan 1893); all 16 First Division clubs plus Darwen, Small Heath and Sheffield United entered at that stage; final 25 Mar 1893 Fallowfield: Wolves 1-0 Everton (Allen 60'); semi-finals Wolves 2-1 Blackburn and Everton 2-2 / 0-0 / 2-1 Preston (dates conflict, see event).
- Core `league-1892-second-division` already exists as an event; the 4 re-election places of the old format end here (core `competitions.json` has reElectionUntil 1891).

## Squads
Sourced from Wikipedia season pages (squad tables with apps): Everton (29 men), Sunderland (15), Stoke (18), Sheffield United (23), Small Heath (19), Ardwick (24), Lincoln City (20), Burslem Port Vale (29), Liverpool (20); Wolves: the 11 of the Cup final; Aston Villa: 10 debutants named on the page. Everton's squad page also drove Alec Stewart (Burnley 1891-92 to Everton, born 1868 = staged `alec-stewart-1865`).
CARRY-OVER squads (clearly marked in each squad's notes): Aston Villa, Burnley, Blackburn, WBA, Newton Heath, Notts County are the 1891-92 staged squads (men already in a sourced 1892-93 squad removed), because no 1892-93 squad page was reachable. They are not 1892-93 facts: treat as placeholders until a source arrives. Clubs with NO 1892-93 squad: Preston, Bolton, Forest, The Wednesday, Derby, Accrington, Darwen, Grimsby, Burton Swifts, Northwich, Bootle, Crewe, Walsall (1891-92 staged squads there had under 10 men).

## Sources that worked
Wikipedia (fetch tool): 1892-93 Football League, FA Cup, 1893 FA Cup final, season pages of Everton, Sunderland, Stoke, Sheffield United, Small Heath, Ardwick, Lincoln City, Port Vale, Liverpool, Aston Villa, Newton Heath (names only), West Bromwich Albion (no squad), Goodison Park, History of Liverpool F.C. (1892-1959). The truncated pages (Ardwick, Sheffield United, Small Heath, Port Vale) were read for the squad table.

## Dead ends (404, not retried)
Wikipedia season pages for Preston, Burnley, Blackburn, Forest, Wolves, Wednesday, Derby, Notts County, Accrington, Darwen, Grimsby, Crewe, Walsall (not tried: Burton Swifts, Northwich, Bootle: no season pages expected); Derby page fetched but is the all-seasons table. londonhearts was not needed (no Scottish opponents in the League). national-football-teams.com and club-history sites (avfchistory.co.uk, named by the Villa page) were not fetched in this batch.

## Conflicts and gaps
- Liverpool founding: History of Liverpool F.C. page says 15 March 1892; the staged event (from the club article) says the page gives 3 June 1892. Proposed correction to `announced` 1892-03-15, not applied.
- Test match Small Heath v Newton Heath: League page says Victoria Ground (Stoke) then Olive Grove; the Newton Heath page says Nottingham then Sheffield. Both kept in the event notes. "Castle Ground" in the League page is probably Nottingham's, not checked.
- Everton v Preston semi: 14 March (Everton page) v 4 March (FA Cup page).
- Campbell's goals: 31 (League page) v 32 (Sunderland page); Wheldon 24 v 25.
- Nationalities: Port Vale and Lincoln pages give none for most men: guessed from the name (flagged in notes). Positions not staged. No births for new men except Liverpool's table (McQue 1873-03-11, Kelso 1869-01-08 etc.); no wikipedia player pages were fetched.
- Newton Heath season page lists only scorers (some are opponents); only men already in the 1891-92 squad were kept. Skipped scorers: Coupar, Colville, Cassidy, Fitzsimmons, Hendry, Carson.
- Villa debutants Jimmy Logan, Bob Roberts, William Devey were not added (identity unclear v `james-logan-1865`, `bob-roberts-*`, `will-devey-1866`).
- Grounds: Notts County (trent-bridge v meadow-lane-1886), Forest (town-ground-nottingham) and Newton Heath (north-road; they left in 1893) reused unchanged; Burslem Port Vale's Athletic Ground opening year unknown. Places have no census or coordinates. No effect hooks.
- Everton's chairman/manager (Dick Molyneux) and Wolves' manager (Jack Addenbrooke) appear only in event notes; no officials staged.

## Unsure id pairs
- New `james-collins-1865-2` (Everton) vs staged `james-collins-1865` (Cambuslang 1890-91); `joey-murray-1865` vs `john-murray-1865`; `richard-williams-1865` vs core `dick-williams-1866` (Wales).
- Reused by name only: `jimmy-jamieson-1865` (Everton), `john-harvey-1865`, `robert-smellie-1867` (Sunderland), `george-waller-1864`, `e-lilley-1868` (= Harry Lilley, Sheffield United), `john-angus-1867` (Ardwick; core `jack-angus-1865` is the Everton man), `tom-forrester-1865`, `wilmot-turner-1865` (Stoke then Ardwick), `joe-davies-1870` (Welsh Ardwick forward), `john-mcvicker-1865`.
- New with a name near a staged man: `davie-russell-1865` (not Hearts `davie-russell-1871`), `william-lambie-1865`, `isaac-moore-1865`, `james-kelly-1865-2`, `robert-roberts-1865-2`, `james-fleming-1865-2`, `william-graham-1865-2`, `john-smith-1866-2`, `fred-burton-1865-2`.
- Liverpool men whose staged ids are placeholders now sourced for birth (proposed in staging_corrections): `sydney-ross-1865`, `james-mcbride-1865`, `matthew-mcqueen-1865`, `hugh-mcqueen-1865`, `john-mccartney-1865`.

## Next batches (ideas)
1. 1892-93 squads for the 13 clubs with none: club-history sites (avfchistory.co.uk, burnleyfc history, Blackburn, Preston, Bolton, Forest, Wednesday, Derby, Notts County) and Wikipedia player pages for births of the 120 new men.
2. Second Division clubs and League officials 1892-93: Burton Swifts, Northwich, Bootle, Crewe, Walsall, Grimsby, Darwen squads and secretaries; the League's AGM 1893 (votes, day).
3. Everton/Liverpool 1892: Houlding, Mahon, the Everton AGM 25 Jan 1892, the Anfield rent letters, Lancashire League 1892-93 table (clubs, Blackpool, Rotherham, Higher Walton).

## Fold (R-15, 2026-12-01)
- `incoming/R-15/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 120 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - places.json: `burslem` differs from the top-level record (top-level kept, sources/notes merged)
