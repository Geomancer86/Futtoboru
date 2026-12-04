# R-749 research: positions from own Wikipedia articles, 1925-26 (D61 G2), second half of the R-746 list

Branch `ws/R-R-749`, 2026-12-04. Output: `proposed/positions_R-749.json` (R-735 row shape, 235 rows, all season 1925-26).

## Method
- List rebuilt by script from origin/research: pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no `position` on the person or in any `proposed/positions_*.json`, exact birth, staged sources with a person page (list/cup/season/championship pages dropped), names two staged men share at a club removed, last names R-746/R-743 already read and rejected removed. 273 men.
- Worked in list order, one raw-wikitext article at a time through the fetch tool (action=raw). Wikidata not used. No site was dead.
- Row only where the infobox or lead prints a position (or several that map to one group), the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it), the name ties and the birth agrees. R-735 mapping. Confidence low.

## Result
- All 273 articles read (list complete). 235 rows. Rows per club: preston-north-end 10, hull-city 9, bradford-city 8, northampton-town 8, swansea-town 7, oldham-athletic 7, fulham 7, brentford 7, middlesbrough 6, portsmouth 6, southampton 6, barnsley 6, hartlepools-united 6, durham-city 6, rotherham-united 6, wigan-borough 6, millwall-athletic 6, luton-town 6, queens-park-rangers 6, nelson 5, coventry-city 5, wrexham 5, norwich-city 5, exeter-city 5, wolverhampton-wanderers 4, clapton-orient 4, stoke 4, reading 4, afc-bournemouth 4, south-shields 3, stockport-county 3, bradford-park-avenue 3, halifax-town 3, new-brighton 3, lincoln-city 3, accrington-stanley 3, bristol-city 3, aberdare-athletic 3, crystal-palace 3, newport-county 3, charlton-athletic 3, chesterfield-fc 2, crewe-alexandra 2, walsall 2, plymouth-argyle 2, southend-united 2, bristol-rovers 2, and 1 each newcastle-united, tottenham-hotspur, nottingham-forest, rochdale, tranmere-rovers, ashington, doncaster-rovers, southport-central, brighton-and-hove-albion, swindon-town, merthyr-town, watford, cardiff-city.
- Gate (pack_gate.measure on a scratch copy): 1925-26 men with a position 13.3% -> 28.5%.
- Two articles have no infobox position and the lead names one (Hebden goalkeeper, Plunkett left back); both written with `printedAs` marked "(lead)".

## Read and not written
- Defender / midfielder / centre-back only: Keenor, Blair, Hole, Richardson, Dawson, Pursell, Broadhead, Chadwick, Gomm, Charlton, Barber.
- Two positions of different groups: Jennings, McPherson, Moffatt, Mills, Belton, Fletcher, Phoenix, Wolfe, Broadbent (utility), James (Aberdare), Bowser, Hale, Andrews, Marshall (Lincoln), James (Stockport), Eggo, Papworth, Potter, Biswell.
- No infobox position: Burns (blank).
- Years do not cover 1925-26 for the staged club: Braidwood (Rochdale 1926-1930 only), Ball (Southport 1926-1927), Ellis (article Gillingham, staged new-brompton).
- Birth disagrees or infobox/lead inconsistent: Whalley (infobox 9 Oct, lead 8 Oct), Landells (infobox 20 Nov, lead 11 Nov), Paterson (Coventry, article 1897, staged 1898), McCafferty (article gives month only).

## Fold (R-749, 2026-12-04)
- `incoming/R-749/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-749.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
