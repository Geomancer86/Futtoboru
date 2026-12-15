# RB3-SQGAP2: 1965-66 squad gaps, England and Scotland (staging)

CSV: `squads6566_RB3-SQGAP2.csv` (BRIT-16 columns plus `namesake_of`; league_apps = STARTS in Division 2, subs not counted).
Real men = staged people not `generated`, read from staging `seasons/1965-66/squads.json`.

Real men of 20, clubs under 16 (League clubs only; non-league and nl65 sides left out):
- England: Ipswich 14, Carlisle 13, QPR 12, Bristol Rovers 13, Mansfield 12, Brighton 11, New Brompton 11, Port Vale 15, Oxford 10, Brentford 10,
  Darlington 10, Luton 10, Crewe 10, York 9, Doncaster 9, Swindon 8, Watford 8, Colchester 8, Tranmere 8, Torquay 7, Lincoln 7, Bradford C 6,
  Grimsby 6, Bournemouth 5, Rochdale 4, Wrexham 4, Reading 3, Oldham 3, Halifax 3, Peterborough 2, Southend 2, Notts C 2, Chesterfield 2,
  Shrewsbury 1, Walsall 1; Swansea 11 and Newport 2 (Wales).
- England with 0: Millwall, Scunthorpe, Workington, Exeter, Chester, Southport, Bradford PA, Barrow, Stockport, Barnsley, Aldershot, Hartlepools.
- Scotland: Falkirk 15, St Johnstone 15, Motherwell 14, Queens Park 7, Dumbarton 3; 0: Ayr, Airdrieonians, Queen of the South, East Fife, Raith,
  Arbroath, Albion R, Alloa, Montrose, Cowdenbeath, Berwick, Third Lanark, Stranraer, Brechin, East Stirling, Stenhousemuir, Forfar.
- Charlton and Greenock Morton are already 16+ in staging.

## Done: Ipswich Town (14 real -> 20 with the six top-start new men; 23 men found)
Source: Pride of Anglia 1965-66 match reports (42 Division 2 games; tooltips give birth date, place, position). One read = `low`; the 14 men
already in the pack agree on birth date with it (two reads = `sourced`). Nine rows to add: Davin (25 starts), Broadfoot (16), Crawford (12),
Trevor Smith (11), Ron Bolton (9), Colin Harper (6), Treacy (5), Mills (2), Bevis (1); the last three are overflow (squad target 20).
Namesakes (`namesake_of`, same man under a variant name): Gerard Baker = gerry-baker-1938, John Bolton = jack-bolton-1941, Bobby Kellard = robert-kellard-1943.
Crawford (ray-crawford-1936), Broadfoot (joe-broadfoot-1940), Mills (mick-mills-1949) already stand in staging people, in no Ipswich squad: reuse the id.
Trevor Smith b. 1946 is a third man beside trevor-smith-1910 and -1936 (different births, not a namesake).

## Gaps (not done: sources failed)
Carlisle, Motherwell and all other clubs: Wikipedia has no 1965-66 squad tables (Carlisle page has no players; Ipswich and Motherwell pages do not exist),
StatsCrew rosters are empty, 11v11 and worldfootball return 403, national-football-teams lists one Carlisle man (Eric Welsh). Per-match line-ups exist only
for single games (Wolves Complete History, Clyde FC for Motherwell). A club archive with per-match line-ups (like Pride of Anglia) is the method that works.
