# R-26 research: londonhearts.com mining (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-26`: 0 errors (warnings only: placeholders, small squads).
Model: Sonnet, about 1.5 hours. Normal fetch tool only; no blocks met.

## Counts
- people 204 new (all 1865 placeholders; full names as printed on the match pages).
- clubs 3 new, minimal records: hibernian, queens-park, royal-arsenal (checked: not in core or staging; R-29 is still `todo`).
- squads: 1888-89 8 clubs (84 men; Scottish clubs accepted by the validator, no core squad needed), 1889-90 9 clubs, 1890-91 4 clubs
  (Hearts, Hibernian, Nottingham Forest, Royal Arsenal), 1892-93 16 clubs (Hearts and 15 opponents). Fold unions these with the existing squads.
- `proposed/core_squad_additions_1888-89.json`: Blackburn Rovers, Sheffield Wednesday and Everton men for the core 1888-89 squads (core read-only).
- About 95 match pages read (Hearts v League clubs, English tour sides, Charity/Shield finals, 1892-93 league and cup). Existing ids reused whenever one
  name matched (Hearts: Adams, Begbie, Hill, McPherson 1863, Baird, Scott, Taylor, Jenkinson, Fairbairn, Goodfellow ...; Celtic, Third Lanark, Leith,
  Newton Heath, Wednesday, Everton, Blackburn, Sunderland men from staging/core).

## URL patterns
- Season index: `https://londonhearts.com/scores/sea/<YYYY-YY>.html` (1888-89, 1889-90, 1892-93 worked; lists every match with
  `../games/<YYYYMMDD><n>.html`, n = 1 or 2 for a second game that day). Match page = `/scores/games/<YYYYMMDD>1.html` (the R-09 pattern); the old
  `/scores/a1890/<date>.html` pages are fixture lists without line-ups. 1891-92 pages `/scores/games/189109151.html` and `189204081.html` returned 404
  (the EoSS / friendly ones live under another path); not retried.
- Opposition line-ups are often "Team Not Available" (Cowlairs, Mossend Swifts, Dumbarton 1889, Abercorn 1890, Rangers 1890, Blackburn 1890).

## Not covered (gaps)
- Hearts 1888-89 (48 matches), 1889-90 (45) and 1892-93 (46) are only partly read: league and notable matches first. Not read: most 1888-89/89-90
  friendlies against minor clubs (Boness, Erin Rovers, Broxburn Star, Polton Vale, Dundee Wanderers, Edinburgh Northern, Crown Inverness, Northern,
  Queen of the South Wanderers, Dykebar, Rugby Rovers, Dalry Albert, Wishaw Thistle, Kirkcaldy Wanderers, Clydebank, Muirhouse Rovers, Champfleurie,
  Bellstane Birds, Penicuik, Caldercruix, Bonnyrigg, Stenhousemuir, Broxburn, Polton Vale) and the 1888-89/89-90 Scottish Cup and Edinburgh Shield
  ties, Cowlairs/Mossend Swifts/Campsie/Motherwell/Bury have no club record (no full names, or not a League/Alliance side); the Hearts squads are
  therefore not full squads. Campsie 1888 (John Quigley, James Quigley) and Motherwell 1892 (William Sneddon, James Mathie, James Gray, James Gavin,
  James Watson, Walter G Cowan, Robert S Steel, William Galloway, Alexander Denholm) are unstaged for lack of a club record.
- 1890-91 and 1891-92 matches against non-League clubs not read (R-09 did the League clubs); Canadian FA XI 1888 and Edinburgh University skipped.
- No births: nothing in the 204 men has a sourced birth (only the reused ones do). A Wikipedia pass for the Hearts men (Mackay, Cairns, Fairbairn
  exists, Hogg, Marshall, Waterston, Ellis, Ross, McLaren, Walker, Michael) and the Celtic/Queen's Park newcomers is the obvious follow-up.
- Irish: Wikipedia's County Antrim Shield and 1892-93 Irish Cup pages give only winners/scores and surnames of scorers (T. Torrans, Milne, McKeown,
  Turley, J. Williamson); no Linfield/Distillery/Belfast Charity Cup line-ups reached. Same ceiling as R-09; not retried.
- Positions are not staged (shirt order only).

## Unsure id pairs (kept apart, possible one man)
- `james-mcghee-1865-2` (Hibernian 1888-90, Abercorn 1892) vs `james-mcghee-1865` (Celtic 1891-92); `george-smith-1865-2` (Hibernian) vs `george-smith-1865` (Cambuslang).
- `john-sneddon-1865-2` (Hearts 1888) vs `john-sneddon-1865`; `robert-mcfarlane-1865-3` (Clyde 1889); `johnny-walker-1865` (Hearts 1893) vs `john-walker-1865`.
- Jamie Low (St Bernard's 1888) not merged with `james-low-1865` (Cambuslang); James Hill (St Mirren 1889) vs `jimmy-hill-1865`;
  `john-gillespie-1865-2` (Queen's Park 1893, printed twice in the 4 Feb 1893 XI) vs `john-gillespie-1865`; `bernard-crossan-1865-2` (St Bernard's 1893).
- `hugh-clifford-1865` (Hibernian 1889) kept apart from `hughie-clifford-1873` (Celtic/Stoke, too young for 1889).
- `joe-davies-1864` used for "Joseph E. Davies" of Newton Heath (R-29 is to check the 1864/1870 split).
- `matthew-mcqueen-1865`: "Matt McQueen" in the Hearts XIs of 1888-89 is taken as the Leith Athletic man (same id).
- `andrew-mitchell-1865` at Newton Heath on 1 Jan 1889 (R-19 says he joined Newton Heath in Sep 1892; the Hearts page prints "Andrew [1889] Mitchell"
  which may be the page's own count, so the name could be a different Andrew Mitchell): `andrew-mitchell-1865-2` may exist; check in a dedupe pass.
- Everton 1892 "Allan Maxwell" taken as the staged `alan-maxwell-1865`.

## Next batch ideas
1. R-26b: the unread Hearts pages of 1888-89, 1889-90, 1892-93 (minor clubs, cup ties) plus 1890-92 non-League opponents; Wikipedia births for the Hearts regulars.
2. Hearts 1893-94 onward (the club's own seasons are the best-documented source found for Scotland).
3. Irish pass via Linfield and Distillery club-history sites in another lane when the fetch tool reaches them (R-09 and R-26 found none).

## Fold (R-26, 2026-12-01)
- `incoming/R-26/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 204 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_squad_additions_1888-89.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 1 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1890-91/squads.json`: 2 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1892-93/squads.json`: 14 new, 0 identical, 2 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `vale-of-leven` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `leith-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
