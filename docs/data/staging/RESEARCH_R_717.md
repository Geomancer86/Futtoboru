# R-717: start squads by the gate count, 1919-20 and 1925-26 (D61 Q-5)

Branch ws/R-R-717. Count: `pack_ready.season_report` (sourced, non-placeholder), before and after on a folded copy. Method: Wikipedia API `generator=search` with a CirrusSearch regex over the same infobox row (`years = a-b ... clubs = [[Club`, a <= season start, b >= season end) plus `rvsection=0` (lead and infobox) in one call; open rows and `1925` single-year rows were not counted. Everything printed (bold lead name, infobox birth, career row) was read from the article.

Gate, before -> after (11 needed): 1919-20 Notts County 3 -> 5, Derby 7 -> 10, Preston 7 -> 11, Oldham 9 -> 11, Bradford PA 9 -> 10, Everton 10 -> 11, Sheffield Wednesday 10 -> 10; clubs under 11: 7 -> 4 of 44. 1925-26 Aberdare 4 -> 7, Merthyr 10 -> 11, Newport 10 -> 11, QPR 8 -> 9, Coventry 5 -> 6, Barrow 3 -> 3, Norwich 10 -> 10, Northampton 7 -> 7; clubs under 11: 27 -> 25 of 88.

New men (14, unverified, birth as printed, rows cover the season, span not extended): Hoten (Notts), F. J. Howard and Blakey Martin (Derby), James Miller, Arthur Rosbotham, George Daniels (Preston), George Lisle Crowther (Bradford PA), David James, John Richard Smith, William Taylor (Aberdare), Thomas Potter Smith (Merthyr, birth July 1901 printed as month only: year written), Francis Edward Taylor (Newport), John Paterson (QPR), Norman Findlay (Coventry). Reused staged men (exactly one of that exact name): Horace Cope (Notts), James Moore 1889 (Derby), William Clifton, Elliot Pilkington (Oldham), Joseph Donnachie (Everton); Peter Bell (Oldham, one staged placeholder of that exact name): birth 1898-10-08 + placeholder to unverified (2 corrections).

Not added (staged short form of the same man at that club, page prints a longer name; listed): Derby William Edward Baker (staged Billy Baker); Preston John William Lees (Jack Lees), George Speak (two staged placeholders of that name); Oldham Joseph Walters (Joe Walters); Bradford PA Joseph Crozier (Joe Crozier); Notts Alfred Widdowson (Alf Widdowson, 1925-26 placeholder), William Ashurst, Joseph Daly (staged short forms); Northampton Ralph Vincent Hoten (staged Ralph Hoten, placeholder; the Notts man above is the same player: possible later merge), Frank Bernard Brett, Thomas Edmond Jeffs, William Curfield Lockett, Leonard Hammond, Willie Pease (staged Billy Pease: different first name, not treated as one man); QPR George Horace Robert Hebden, Joseph Dominic Spottiswood, Adam Gordon T. B. Plunkett; Coventry James Hendry Dougall, Joseph Rowley, Frederick Herbert, John Edward Bellas; Norwich James Herbert Jackson, Walter Leonard Featherby, John Flett Duthie, Joseph Walter Clark; Sheffield Wednesday William Henry Harvey (Bill Harvey). Not added for other reasons: Coventry William Brown (page title says born 1902, infobox 1895); Derby James Kidd (no birth printed); Bradford PA Thomas E. Brown (open row `1919-`); Notts Jimmy Daws (row `1919` only); John Stanley Greenhalgh at Barrow (row `1925` only).

Still short: Notts 1919-20 (16 of 19 staged men are short-form placeholders; no other printed article found), Barrow 1925-26 (only Hutchinson and Roberts print a 1925-26 Barrow row), Norwich, Northampton, Coventry, QPR, Aberdare, Derby, Bradford PA, Sheffield Wednesday.

## Fold (R-717, 2026-12-04)
- `incoming/R-717/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 0 new, 0 identical, 0 differing, 6 squads unioned
- `seasons/1925-26/squads.json`: 0 new, 0 identical, 0 differing, 5 squads unioned
- No conflicts.
