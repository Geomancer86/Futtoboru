# RB3-SQGAP6: 1965-66 squad gaps, English clubs still under 16 real men (staging)

CSV: `squads6566_RB3-SQGAP6.csv`, SQGAP4 shape. 367 rows: 229 `missing_start`, 138 `in_pack_apps_checked` (id reused); 296 `sourced`, 71 `low`.
Real men counted as in SQGAP2 (staged people not placeholder/generated filler) plus SQGAP2-5 rows. Fewest first.
Sources that worked (all by script, no club archive was reachable):
1. en.wikipedia season pages with player tables: Brentford (26 men, league starts/goals), Mansfield (25), QPR (23), Colchester (squad at 1 Jun 1965 with births; its apps are
   career totals, left blank). Every other club's 1965-66 page is missing (Carlisle, Newport have no player table). Starts only; subs not counted.
2. Wikidata P54 with start/end years (start <= 1965, end >= 1966) for 21 more clubs; births from Wikidata or the man's article.
3. Second read for every man: his own en.wikipedia article infobox (club years). `sourced` = two of season page, Wikidata span, infobox span agree; else `low`.
No Division One/Two club needed rows (all 16+). Club archives (Oldham, Brentford, Mansfield, Walsall, Swindon, Reading) not tried beyond Wikipedia: no per-match line-up source found.

Real men before -> after (pack real + new rows): Millwall 0->18, Scunthorpe 0->15, Exeter 0->11, Workington 0->9, Shrewsbury 1->13, Walsall 1->13, Peterborough 2->16,
Southend 2->12, Oldham 3->16, Reading 3->9, Bournemouth 5->12, Grimsby 6->16, Swindon 8->16, Watford 8->16, York 9->22, Brentford 10->22, Oxford 10->16,
Brighton 11->16, New Brompton (Gillingham) 11->14, Swansea 11->16, Mansfield 12->16, QPR 12->22, Bristol Rovers 13->18, Colchester 8->21, Carlisle 13->15.
Still under 16: Exeter, Workington, Scunthorpe (15), Reading, Southend, Bournemouth, Shrewsbury, Walsall, New Brompton, Carlisle (Wikidata gives few men with year spans).
Rows are capped at 22 men per club; lows are added only to reach 16.

Notes: 4 blank births; 9 rows carry a birth conflict (article vs Wikidata; article used). Same man, two clubs: Bobby Ross (Shrewsbury to Brentford during 1965-66, both `low`,
date not found). Dropped: Eamon Dunphy at Millwall (joined 1966; kept at York), Brian Bedford at QPR (left 1965; kept at Scunthorpe).
Ids: staged id reused on name + birth year; else `new (first-last-year)`. Gaps left: Division One/Two clubs not needed; every club above still wants a per-match archive for real starts.
