# R-582: PACK E start state 1925-26, the 28 short clubs

Branch ws/R-R-582, 2026-12-04. Method of R-580 (RESEARCH_R_580.md). Fetch tool only.

## Sources
- wrexhamafcarchive.co.uk `matchdetails.php?id=5463-5506` (1925-26 Wrexham matches; prints both XIs, first list = home side per the match title): Wrexham and the Third Division North opponents Barrow, Southport, New Brighton, Rotherham, Wigan Borough, Coventry, Ashington, Halifax, Accrington, Bradford PA, Hartlepools, Crewe, Walsall, Durham City, Rochdale (ids 5460-5462 and 5507+ not read; 5484 postponed).
- Wikipedia '1925-26 Rochdale A.F.C. season' (squad table of 25), '1925-26 Queens Park Rangers F.C. season' (42 names; Jock Collier and Jock Paterson left out as nicknames).
- mufcinfo.com/manupag/season/1925-1926 (Manchester United appearances table; statscrew roster page agrees).
- Wikipedia infobox rows (action=query rvsection=0), found by a CirrusSearch regex on `years = a-b | clubs = [[Club` with a <= 1925 and b >= 1926 (Exeter, Bournemouth, Newport, Norwich, Reading, Millwall, Northampton, Watford, Merthyr); Aberdare Athletic via Category:Aberdare_Athletic_F.C._players infoboxes (+ national-football-teams.com club/11624/1925_1: Arthur Brown, Joe Miller). A span a-b counts only when both years are printed.
- Dead or no page: Wikipedia season pages for Millwall, Norwich, Coventry, Reading (404); Newport and Man Utd season pages print only surnames/no squad; worldfootball.net 402; royalsrecord.co.uk and grecianarchive.exeter.ac.uk print results/surnames only.

## Counts
278 new men, rest reused from staging. Men per club-season before>after: barrow 1>18, aberdare-athletic 1>6, durham-city 2>13, bradford-park-avenue 4>15, halifax-town 4>14, hartlepools-united 4>16, new-brighton 4>13, rotherham-united 4>18, walsall 4>18, afc-bournemouth 5>11, merthyr-town 5>10, exeter-city 5>13, ashington 6>16, southport-central 6>19, newport-county 6>10, queens-park-rangers 6>41, coventry-city 8>17, accrington-stanley 8>18, reading 8>13, millwall-athletic 8>17, rochdale 9>23, crewe-alexandra 9>19, wigan-borough 9>20, norwich-city 9>13, newton-heath 10>24, wrexham 10>30, northampton-town 10>15, watford 10>12.

## Still short (under 11 after this batch)
aberdare-athletic 6, merthyr-town 10, newport-county 10

## Gaps
- Aberdare Athletic (the 1925-26 Wikipedia category gave 5 men + staged Jack Walsh) and Merthyr Town/Newport County have no free line-up page; the CirrusSearch regex stopped answering (too busy) before Aberdare/other multi-line variants could be run.
- Wrexham ids 5460-5462, 5507+ (Welsh Cup, friendlies) not read. Frank Taylor (Newport 1923-1936, Bournemouth 1926-1928) left out as a gapped spell. Potter Smith (Merthyr 1925-26) left out: first name Potter is a middle name, not checked.
- Third Division South clubs have no opposition line-up source found (englishfootballleaguetables is dead).

## Listed, not merged
- barrow: Bobby Hutchinson ~ staged ['bob-hutchinson-1894'] at this club (short/long form or other first name): not added
- new-brighton: Jimmy Jones ~ several staged ['jimmy-jones-1889', 'jimmy-jones-new-brighton-1889'] at this club: not added
- ashington: Jimmy Price ~ staged ['james-price-1896'] at this club (short/long form or other first name): not added
- halifax-town: Don Duckett ~ staged ['donald-duckett-1894'] at this club (short/long form or other first name): not added
- halifax-town: Ernie Dixon ~ several staged ['ernie-dixon-1901', 'ernie-dixon-halifax-town-1901'] at this club: not added
- accrington-stanley: John Jepson ~ staged ['jimmy-jepson-1899'] at this club (short/long form or other first name): not added
- bradford-park-avenue: Harold Peel ~ staged ['harry-peel-1900'] at this club (short/long form or other first name): not added
- wrexham: Alf Jones ~ staged ['alfred-jones-1900'] at this club (short/long form or other first name): not added
- wrexham: Bert Goode ~ staged ['bertram-goode-wrexham-1865'] at this club (short/long form or other first name): not added
- rochdale: David Parkes ~ several staged ['david-parkes-1892', 'david-parkes-rochdale-1892'] at this club: not added
- newton-heath: Thomas Jones ~ staged ['tom-jones-newton-heath-1865'] at this club (short/long form or other first name): not added
- newton-heath: John Grimwood ~ staged ['jack-grimwood-1865', 'jack-grimwood-newton-heath-1865'] at this club (short/long form or other first name): not added
- queens-park-rangers: Sid Sweetman ~ staged ['sydney-sweetman-queens-park-rangers-1865'] at this club (short/long form or other first name): not added
- queens-park-rangers: Harry Johnson ~ staged ['henry-johnson-1897'] at this club (short/long form or other first name): not added
- Nicknames/short words left out: Fergie Aitken (Southport), Sandy McGinn (Halifax), Dai Hopkins (Rochdale), Dai Evans (Reading), Jock Aitken (Crewe), T.P. Griffiths (initials, Wrexham), Potter Smith (Merthyr)
- Bert Whitehurst, Harry Martin (Rochdale, 27 Mar 1926): other first names than Albert Whitehurst / Henry Martin, not added

## Next
- Wrexham archive ids outside 5463-5506; Aberdare/Merthyr/Newport from a club history page; Wikipedia 'List of X players' multi-line spans.

## Fold (R-582, 2026-12-04)
- `incoming/R-582/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 278 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 0 new, 0 identical, 0 differing, 28 squads unioned
- No conflicts.
