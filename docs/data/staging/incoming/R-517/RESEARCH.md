# R-517: lfchistory.net Liverpool game pages as an opposition-squad source (1901-02, 1902-03, 1904-05)

Branch `ws/R-R-517`, 2026-12-04. Sonnet lane.

## Method
lfchistory.net game pages `https://www.lfchistory.net/games/<id>` through the fetch tool, one page per Liverpool league match (answered, no bot check). Ids are consecutive per Liverpool season: 1901-02 = 4110-4143, 1902-03 = 4144-4177, 1904-05 = 4212-4245 (4178-4211 is 1903-04, not read). Every league match of the three seasons was read (102 pages). The page text sometimes swaps team labels (4121 prints Liverpool's XI under Newcastle): Liverpool's XI was identified by its players (Perkins, Glover, Dunlop...), the other eleven are the opposition.
A man is added only when the page prints a full first name and surname. Left out: initials only (G Magee, E Bradley, E Kirkland, E King, WG Hargreaves, H Maginnis, J Brown, T Cairns, J McIntyre, A Fellows), nickname-only or unreadable forenames (Tishy Hull, Corky Blow, Tinker Whitehouse, Bodge Mountain, Paddy Gray, "Bily Morgan"). Reuse: an exact first+last name already in that club's staged squad (that season, else any season, when exactly one man) keeps its id; otherwise a new `first-last-<club>-1865` placeholder-birth man (confidence `unverified`, birth not printed). Jack Bell (Everton) matches two staged men (`jack-bell-1868`, `jack-bell-1869`), so he is a new club-suffixed id: a dedupe for the PM. Dicky Wombwell appears at Derby 1901-02, Bristol City 1904-05 and Manchester United 1904-05 (page-printed each time): staged as separate club-suffixed men unless an id already existed; likely one man, for a dedupe pass.
Club ids: Glossop = `glossop-north-end`, Chesterfield = `chesterfield-town`, Manchester City = `ardwick`, Manchester United = `newton-heath`, Birmingham = `small-heath`.

## Files
`people.json` (new men), `seasons/1901-02|1902-03|1904-05/squads.json` (one appended entry per opposition club-season, opposition XIs only; a note lists the game pages), `proposed/staging_corrections.json` (placeholder to unverified lifts for men the pages print at that club; `old` checked against people.json).

## Men per club-season, sourced (confidence not placeholder), before to after
See the report line in the PM hand-back; short list for the target clubs, 1904-05: Doncaster 8 to 17, Burton United 0 to 10, Chesterfield 0 to 16, Burslem Port Vale 23 to 30, Lincoln 7 to 14, Gainsborough 0 to 13, Glossop 0 to 12, Leicester Fosse 3 to 15, Barnsley 0 to 15, Blackpool 5 to 12, Bradford City 7 to 19, Grimsby 2 to 14. Also Bolton 2 to 13, Bristol City 8 to 19, Burnley 7 to 16, West Brom 1 to 18, Manchester United 25 to 34.
1902-03 and 1901-02: sixteen to seventeen First Division clubs each, most from 0 to 10-19.

## Gaps and next
- 1903-04 (ids 4178-4211) not read (R-514 did scorers there); 1900-01 and earlier Liverpool seasons give First Division sides only.
- Lineups are one match per opponent home and away: players who played neither game are missing; squads are partial.
- Next: lfchistory 1903-04 (4178-4211) and 1905-06 onward; Everton/Newcastle/Villa equivalent club-history sites for Second Division clubs not met by Liverpool.
