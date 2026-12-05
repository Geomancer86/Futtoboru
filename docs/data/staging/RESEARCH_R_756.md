# R-756 research: 1919-20 positions by search, remainders and Stoke/Small Heath (D61 G2)

Branch `ws/R-R-756`, 2026-12-04. Output: `proposed/positions_R-756.json` (75 rows, season 1919-20, R-743 row shape, confidence low).

## Method
- R-753 was not folded yet; its rows (branch `origin/ws/R-R-753`) and R-750's were read as done (merged into the worktree).
- List by script (pack_gate members, 1919-20 squads, core + staging people, no `position` in any positions sidecar incl. incoming, certain dedupe drops removed, same-name pairs at one club removed): 509 men, 292 with a full staged birth. Worked the full-birth men first: Stoke, Small Heath, Sheffield Wednesday, Sunderland, Newton Heath, Coventry, Blackpool, then the remainders (Fulham, Arsenal, Huddersfield, Leicester, Oldham, Hull, Barnsley, Liverpool), Port Vale, Lincoln, Bradford City, Rotherham, Clapton Orient.
- en.wikipedia search API (name + footballer + club), lead section of the top two or three hits in one request, one request at a time (about 120). The fetch tool summarises the page, so infobox fields and clubs/years were read from its extract. No Wikidata. No site dead.
- Row only where infobox/lead prints a position (or several of one group), the article holds the staged club with a year RANGE covering 1919-20 (end year Y covers season Y-1 only), the title ties the name (lead gives the long form) and the birth agrees. Where the staged birth is a year fill (YYYY-01-01) or month fill and the article gives only the year or month, the row notes it. Mapping as R-743; "half-back/defender" (Joe Jones) mapped half-back.
- Small Heath and Newton Heath rows: the article names the club Birmingham / Manchester United; same club as the staged one.

## Rows by club (75)
stoke 17, small-heath 12, burslem-port-vale 7, sunderland 6, fulham 5, coventry-city 4, lincoln-city 4, rotherham-county 4, blackpool 3, bradford-city 3, sheffield-wednesday 2, barnsley 2, newton-heath 1, royal-arsenal 1, huddersfield-town 1, oldham-athletic 1, hull-city 1, clapton-orient 1.
Notes: Brooke (staged day 01 v article 12 May), Shore (staged 1897-01-01 v 11 Feb), Cock (infobox 8 July matches staged, lead says 10 July). Sunderland Dick Parker is the 1865 placeholder; the staged Coventry Dick Parker (1894-09-14) is the same man, so a same-man dedupe is likely.

## Read, not written
- Defender / midfielder only: Wootton (Stoke), Albert Kay, Tulloch, Peter Quinn, Jimmy Jones (Blackpool), George Richardson, James Wood, Jim Baker (Huddersfield).
- Two groups: Elkes, Millard, Len Armitage, Bertram.
- Birth disagrees: Burkinshaw, Percy Barton (1893 v staged 1895), Broadhouse, Bourne, Peter Logan, Spratt; Hodges (article infobox 20 Jan, lead 26 Jan).
- No years or no Wikipedia position: Arthur Gee (no Oldham years), Duckett (blank), Harry Lewis, Harry Lowe, Albinson, Dick Parker (Coventry: single year 1920).
- Not found by search: Whitehouse, Forrester, Billy Taylor (not tried again), Norton, Seed hit only.

## Where I stopped
Time box. Untried: Stoke George Smart; Sheffield Wednesday (Taylor, George Wilson, the 1865 men); Sunderland 1865 men; Middlesbrough, Newcastle, Wolves, West Ham, Chelsea and other clubs with 3-6 men each; the rest of Port Vale (Pursell read), Lincoln (Ashurst read), Bradford City 1865 men, Rotherham Chambers/Bailey, Clapton Orient (Williams, Tonner, Nicholson, Parker, Townrow, Bowyer, Forrest, Leggett), Barnsley (Cooper, Bethune, Fletcher read, Dobson, Fell, Arthur Cooper), Hull (Charlesworth, Edelston read, Mercer, Stephenson, Morrall), Oldham 1865 men, Liverpool (Campbell read, Jenkinson). Rebuild: same filter minus the three sidecars.

## Gate (pack_gate.measure on a scratch copy)
- 1919-20 men with a position: 26.2% (origin/research) -> 31.8% with R-753 -> 41.4% with R-753 and R-756.

## Fold (R-756, 2026-12-04)
- `incoming/R-756/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-756.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
