# RB3-SQGAP4: 1965-66 squad gaps, Division Four clubs under 16 real men, plus second read of SQGAP3 (staging)

CSV: `squads6566_RB3-SQGAP4.csv` (SQGAP3 shape plus `supersedes_lane`). 319 rows: 263 new, 56 SQGAP3 rows updated (`supersedes_lane=RB3-SQGAP3`).
`kind`: `missing_start` (not in the pack's real men) or `in_pack_apps_checked` (man already real in the pack; apps checked, id reused).
Method: Wrexham AFC Archive, both XIs (+ subs) of Wrexham's 46 league games 1965-66 (match ids from every `headtohead.php?id=<club>`),
now also Wrexham's own men. League apps/goals = those 2 games (lower bound of starts), except Rochdale and Port Vale.

Second reads (no club archive with per-match line-ups was reachable in 5 min each: Port Vale, Lincoln, Bradford City, Tranmere, Crewe, Darlington,
York all gave only fixtures; 11v11 and englandfootballleaguetables return 403; englandfootballonline not reachable):
1. Wikipedia season pages with squad tables: Rochdale (22 men, Phillipps) and Port Vale (32 men + transfers); births by each man's own article.
2. Neil Brown "UK A-Z Transfers" (newcastlefans.com/player/<name>.html): d.o.b. and club spans; used when his span for that club covers 1965-66.
`sourced` = archive plus one of these two agree on the club (birth does not conflict). Wikidata P54 (club on his record, years unchecked) fills births only: `low`.

Real men before -> after (pack real + `missing_start` rows, births blank or not): Rochdale 4->22, Wrexham 4->30, Port Vale 15->32, Chesterfield 2->16, Halifax 3->13,
Newport 2->13, Notts County 2->14, Doncaster 9->17, Bradford City 6->17, Crewe 10->17, Darlington 10->15, Lincoln 7->17, Luton 10->18, Torquay 7->15,
Colchester 8->13, Tranmere 8->14 (20-man squads keep the rest as fillers). Oldham (Div 3), Brentford, York, Exeter, Workington: not in the archive, none found.

SQGAP3 rows: 56 updated, 48 raised to `sourced`, 15 births filled (37 blank before, 22 after). Blank births overall: see rows with empty `born`.
Conflicts (kept source in note): Geoff Thomas (BPA) Neil Brown 1946-03-12 over Wikidata 1948; Sammy McMillan NB 1941-09-29 over Wikidata 09-20;
Bert Lister Wikipedia 1940-01-01 is a year placeholder, NB 1939-10-04 used.

Ids: same rule as SQGAP2/3 (reuse a staged id when name and birth year agree; `namesake_of` for a variant name: Bobby Cummings = robert-cummings-1935).
Same man at two clubs in 1965-66 (same id twice, on purpose): Alan Fox (Hartlepools, Bradford City), Albert Broadbent (Doncaster, BPA), John Nicholson (Port Vale to Doncaster, Sept 1965).
Amby/Ambrose Fogarty is one man (staged placeholder `ambrose-fogarty-1865`); SQGAP3's `amby-fogarty-1933` row stands.

George Kerr: not transferred during 1965-66. He plays for Barnsley on 8 Jan and 10 May 1966 (archive ids 3166, 1442), the last league week; Neil Brown: Barnsley 61-66,
Bury 65-67; Wikipedia infobox puts Bury in "1965-66" but the archive disproves that. The move to Bury was in summer 1966 (exact date not found). Put him at Barnsley, not Bury.
