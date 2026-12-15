# RB3-SQGAP5: 1965-66 Scottish clubs under 16 real men (staging)

CSV: `squads6566_RB3-SQGAP5.csv`, SQGAP4 shape (kind, namesake_of, supersedes_lane blank). 97 rows: 72 `missing_start`, 25 `in_pack_apps_checked`; 15 `sourced`, 82 `low`.
Real men = staging people not `generated` (list of 21 clubs under 16 taken from `seasons/1965-66/squads.json`; 17 had 0).

**No Scottish club archive with both XIs per match was found** (5 min each): londonhearts.com (results and attendances only), FitbaStats East Fife
(game pages carry no line-ups), Aberdeen "Family/DNA" site (a few matches only: Morton, Celtic), Dundee Dee Archive (not reachable via search; Wikipedia copies only),
Queen's Park, Third Lanark, Division Two clubs (no archive found), worldfootball and national-football-teams (Cloudflare/Anubis block), Neil Brown's site
(newcastlefans.com certificate error). Clydebank FC archive (same software as the Wrexham archive) lists only Combined Reserve League games, with one useful line-up:
East Fife Reserves v Clydebank 26 Feb 1966 (matchdetails.php?id=4316; Rutherford, McLeish, Guild).
What did work: (1) the Wikipedia season page "1965-66 Dumbarton F.C. season" with a full 21-man table and league apps (the only Scottish club with one);
(2) Wikidata P54 with start/end years, kept only where start <= 1965 and end >= 1966 (a man who joined in 1966 is left out); (3) Evan Williams' Wolves move (March 1966).
`sourced` = two reads agree: Dumbarton table + Wikidata span (11 men), East Fife Reserves line-up + span (3), Wikipedia + Wolves history (Evan Williams).
Dropped as ambiguous (two or three clubs in 1965-66 in Wikidata): George Tulloch, Don Bowie, John Lawlor; Allan/Alan McKay (Third Lanark) is one man listed twice, kept as Alan McKay.
Wikidata births are wrong or year-only for some (Bobby Johnstone of Dumbarton 1953 placeholder, not used: birth blank, id `bobby-johnstone-?`; check by hand).

Real men before -> after (pack real + `missing_start`): Ayr 0->2, Airdrieonians 0->0, Queen of the South 0->6, East Fife 0->3, Raith 0->7, Arbroath 0->3,
Albion Rovers 0->4, Alloa 0->3, Montrose 0->4, Cowdenbeath 0->4, Berwick 0->3, Third Lanark 0->3, Brechin 0->1, East Stirlingshire 0->4, Forfar 0->2,
Stenhousemuir 0->0, Dumbarton 3->21, Queen's Park 7->9, Falkirk 15->16, Motherwell 14->16, St Johnstone 15->15 (all still short of 16 except Dumbarton).
`league_apps` and `league_goals` are blank except Dumbarton (Division Two apps from the table); positions come from Wikidata (P413) and are rough.

Ids: staged id reused when name (`name_pool.same_name`) and birth year agree (`james-kerray-1865`, `willie-hunter-1940` for William Hunter, `william-murdoch-morrison-whigham-1865`
for Willie Whigham, both with `namesake_of`); a man with a blank birth gets `new (first-last-?)`.

Gaps (still thin): all of Division Two. Only a per-match archive (like the Wrexham AFC Archive) would fill them; none exists online for the Scottish clubs of this
season in the reachable sources. Next tries: club history books on archive.org, the Scottish Football Museum (Hampden) database, the British Newspaper Archive line-ups,
Wikipedia player articles found by text search ("Ayr United" 1965-1966 in an infobox) instead of Wikidata P54.
