# R-702: ratings evidence 1892-93 and 1893-94 (D61 Q-5, G2)

File: `proposed/ratings_evidence_1892-94.json` (the row names `evidence_R-702.json`; the brief of this run named the file above). A list of rows
`{person, season, club, leagueApps, leagueGoals, cupApps, caps, honours, captain, notes, source}`:
`person` is a staged id, `source` a list of URLs, `captain` a boolean (D62: true only where the page names him captain that season),
`null` = not printed / not entered. Counts are copied as printed in the Wikipedia season-page squad tables; nothing counted by hand.
`leagueApps/leagueGoals/cupApps` are the League columns (Second Division for Div Two clubs); Test match, Northern League,
United Counties and friendly columns are not entered. `caps` and `honours` are null everywhere (not collected, see gaps).

## Men per club-season (staged squad men with a row; fields = leagueApps+leagueGoals+cupApps)
- burslem-port-vale 1892-93 29, 1893-94 22; lincoln-city 1892-93 20; liverpool 1893-94 19; newcastle-united 1893-94 24;
  notts-county 1893-94 21; royal-arsenal 1893-94 20; sheffield-united 1892-93 21; small-heath 1892-93 19, 1893-94 23;
  stoke 1892-93 18, 1893-94 20; sunderland 1892-93 14: all three fields.
- everton 1893-94 16: leagueApps only (page has league appearances, no goals, no cup). everton 1892-93 29 and liverpool 1892-93 20:
  the page prints total apps (Liverpool: apps + goals) with no competition split, so only a `notes` line, no league field.
- aston-villa 1892-93 2: captain only (Devey, Hodgetts: page says both captained).
- Captain true (8 rows): Devey and Hodgetts (Villa 1892-93), Andrew Hannah (Liverpool 1892-93, "(c)" in the squad table), Jenkyns
  (Small Heath both seasons), Hendry (Sheffield United 1892-93, squad table), Farrington (Port Vale 1892-93, "appointed captain").
- Source for all rows: Wikipedia club season pages (URL in each row). 337 rows.

## Name matching
Matched to the club-season staged squad by full name with nickname forms (Jack/John, Billy/William...). Hand picks: Smellie ->
robert-smillie-1866; Dan Bruce -> daniel-bruce-1865 (its notes say Notts 1893-94, 22 goals; daniel-bruce-1870 is a duplicate for
the dedupe list); Billy Ollis -> billy-ollis-1871; Matt McQueen -> matthew-mcqueen-1865; Denny Hodgetts -> dennis-hodgetts-1863;
Tom Wyllie -> tom-wylie-1865.

## Gaps
- Not rowed, two staged ids of one name in the same squad (no page decides): Archie Osborne (Notts 1893-94), Gavin Crawford, Frederick
  Davis, Joseph Powell (Royal Arsenal 1893-94), Richard Williams, Bob Kelso, Jack Bell, Charlie Parry, Billy Stewart (Everton 1893-94).
- Page men with no staged id (not rowed): Dunlop (Sunderland), Underwood/Meston/Proctor (Stoke 1893-94), Harry Lilley and ten
  no-appearance men (Sheffield United), Sands (Port Vale 1893-94), Whitehead/Walker/Reay (Everton 1893-94).
- No per-man table found (Wikipedia page missing, or page prints no apps): Preston, Bolton, Blackburn, Burnley, Forest, WBA, Derby,
  Wolves, Wednesday, Accrington, Darwen, Grimsby, Walsall, Burton Swifts, Crewe, Northwich, Bootle, Ardwick/Manchester City, Newton
  Heath, Sunderland 1893-94, Sheffield United 1893-94, Notts County 1892-93, Newcastle East End 1892-93, Arsenal 1892-93, Everton
  goals, Aston Villa (page has no table), and all Scottish/Irish clubs (not tried). Other sources untried for lack of time.
- Captains: Liverpool 1893-94 and every club above without a season page: unknown (not "false by evidence"; false is the default).
- caps (country, count to date): not collected. honours: not collected.
