# BRIT-16: real men in 1965-66 Division Two (England) and Division One (Scotland) start squads

CSV: `brit16_squads_BRIT-16.csv`. PARTIAL: web sources for Division Two clubs were thin in this run. StatsCrew team pages for the Second Division print no player rows (Carlisle, Portsmouth, Bury checked), 11v11 returns 403, and most en Wikipedia 1965-66 club season pages do not exist or print no squad table. Only Aberdeen has a full Wikipedia squad table.

Real men per club now (non-generated person, in pack squad; staging squads give the same counts for these 25). Under 16:
- England Div 2: Carlisle 1, Portsmouth 2, Clapton Orient 2, Bury 5, Ipswich 7, Rotherham 8, Wolves 9, Crystal Palace 9, Preston 9, Charlton 10, Plymouth 12, Cardiff 12, Middlesbrough 12, Coventry 13, Norwich 13, Bristol City 14, Bolton 14.
- Scotland Div 1: Dundee United 10, Kilmarnock 10, Motherwell 10, Aberdeen 11, Falkirk 12, Dunfermline 13, St Johnstone 14, St Mirren 14.
- At 16 or more: Southampton 16, Derby 17, Ardwick 20, Huddersfield 20, Small Heath 21; Scots Clyde, Dundee, Hamilton, Morton, Partick, Stirling Albion 16, Celtic 17, Hibernian 18, Hearts 19, Rangers 19.

After (what this lane sourced, CSV rows `missing_start`):
- Aberdeen 11 to 14: Ravn (13/3, sourced, new person), Ogston (1/0, sourced, new person), McGarr (0/0, low, already in staging people). Eleven more men in the Wikipedia table (McCormick, Stewart, Burns, Mortensen, Fraser, T. White, J. Smith, Millar, Finnie, G. Scott, Noble, P. Wilson) have no birth year yet: low, not addable. One birth read each would take Aberdeen past 16.
- Bury 5 to 7: Colquhoun (35/2, low, in staging people), Pointer (19/17, sourced, in staging people).
- Portsmouth 2 to 3: Alex Wilson (37/1, sourced, in staging people). Mick Mills row on national-football-teams.com is wrong (Ipswich man), rejected.

Still under 16 and not reached: every other club in the list above (Carlisle, Clapton Orient, Ipswich, Rotherham, Wolves, Palace, Preston, Charlton, Plymouth, Cardiff, Middlesbrough, Coventry, Norwich, Bristol City, Bolton; Dundee United, Kilmarnock, Motherwell, Falkirk, Dunfermline, St Johnstone, St Mirren) plus Aberdeen, Bury, Portsmouth still short. Next sources to try: Soccerbase-style or club archives by hand (Spurs-style "stats.org" pages), Scottish FitbaStats, Wikipedia player articles of men whose infobox spans 1965-66.

Code lane: the six people named above that are already in staging people only need adding to the club `players` list in the staging squad (`docs/data/staging/seasons/1965-66/squads.json`); Ravn and Ogston need new person records first (born dates above, confidence unverified, sources Wikipedia). Then rerun `build_start_pack.py` so fewer generated men are drawn. No mid-season moves were found for these clubs (Pointer's Bury arrival is dated only to 1965).
Confidence spread: 5 sourced (Ravn, Ogston, Pointer, Wilson, plus in_pack Smith), the rest low.
