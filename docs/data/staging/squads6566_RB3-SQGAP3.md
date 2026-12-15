# RB3-SQGAP3: 1965-66 squad gaps, eight Division Four clubs with 0 real men (staging)

CSV: `squads6566_RB3-SQGAP3.csv` (same shape as RB3-SQGAP2). 120 rows, all `missing_start`, all `low`.
Source that worked: Wrexham AFC Archive (wrexhamafcarchive.co.uk), `matchdetails.php?id=N`: both XIs with shirt numbers for each of
Wrexham's 46 Division Four games; `headtohead.php?id=<club>` lists the two league match ids. Births: one Wikidata SPARQL query by exact English
label (footballer, born 1921-1950); where a label gave one man it is taken, where it gave several (Dave Jones, Ron Davies, George Smith,
Ron Smith, Jimmy Cooper, Brian Jackson, Ken Taylor, Geoff Thomas, John Collins, Bryn Jones) `born` is blank and the id is `new (name-?)`
(37 rows with no birth: add by hand before assign_ids). The club is not on the Wikidata record, so births are one read (hence `low`).
Limits: apps and goals are the two league games v Wrexham only (a lower bound of starts); subs counted in the note (Knox, Rodger);
position comes from shirt number (1 GK, 2-3 full back, 4/6 wing-half, 5 centre-half, 7/11 winger, 8/10 inside forward, 9 centre-forward).

Per club, real men before -> after (men seen in two games; 20-man pack squads still hold the rest as fillers):
Chester 0 -> 13, Southport 0 -> 13, Barrow 0 -> 16, Bradford PA 0 -> 16, Stockport 0 -> 16, Aldershot 0 -> 16, Hartlepools 0 -> 17, Barnsley 0 -> 13.
Pack ids: `chester`, `southport-central`, `barrow`, `bradford-park-avenue`, `stockport-county`, `aldershot`, `hartlepools-united`, `barnsley`.

Reuse of staged ids (same man, birth agrees with Wikidata; in no 1965-66 squad of these clubs): kevin-hector-1944, albert-broadbent-1934,
mick-mcgrath-1936, len-allchurch-1933, len-white-1930, alex-parker-1935 (Southport), joe-hayes-1936, brian-pilkington-1933, jimmy-mallon-1938,
george-kerr-1943 (staged at Bury in SQ6566-DATA: he is at Barnsley on 8 Jan and 10 May 1966, check Bury), freddie-goodwin-1944 (Stockport b. Stockport;
not the 1933 Brighton man).
Namesake (`namesake_of`): Peter Hauser, Chester player-manager, b. 1934-04-20 Kimberley (Wikidata) = staged manager placeholder peter-hauser-1913 (wrong birth year).
Not namesakes (different births, so new men): colin-parry (staged 1933 Torquay filler vs 1941 Stockport), ray-jones (1946 filler vs 1944 Chester),
Billy Marshall, Peter Thompson (1936, not the 1942 Liverpool man), Jimmy Mulvaney (1941 vs 1942 Southend filler); Geoff Thomas 1948 left blank (too young at 17).
No same-club clash with name_pool.same_name against the pack's current squads.

## Not covered
Millwall, Scunthorpe, Workington, Exeter (Div 3 in 1965-66, not in the Wrexham archive): no source found in 5 minutes (11v11 403, Wikipedia season
pages 404, Grecian Archive gives results and scorers only). Scotland: not started (time). The archive method works for any club that met Wrexham;
Wikipedia has season tables for Port Vale (32 men, positions, apps; 1965-66 Division Four) and QPR (23 men), both clubs already at 12-15 real men.
Other Division Four clubs with few real men (Rochdale 4, Halifax 3, Oldham 3, Newport 2, Notts C 2, Chesterfield 2, Crewe, Darlington, Doncaster, Tranmere) can be
done the same way from the same archive: two match ids per club from `headtohead.php`.
