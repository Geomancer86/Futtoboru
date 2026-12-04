# R-437: player moves 1889-93 continued (lane, 2026-12-03)

Sources: Wikipedia player articles (fetch tool; infobox spans give the season boundary year, text gives a printed month), and the Blue Correspondent / Everton Chronicles monthly pages (bluecorrespondent.co.uk/<season>/<month><year>.html, newspaper quotes with dates; free, fetched OK). Nothing inferred: a date is the printed month or the printed boundary year.
Incoming rows carry only the new `moves` (the fold unions them) plus `players` only for men added to a squad.

Counts of moves: 1889-90 6, 1890-91 6, 1891-92 10, 1892-93 11, 1893-94 1 (Smillie to Walsall): 34.

## Candidates fetched
Thomson (Sammy Thomson: Preston 1888, Wolves close season 1890, Everton 1891, Accrington 1892), Kelso (Everton, Preston May 1889, Everton 1891; Blue Correspondent: Athletic News 18 May 1891 "R. Kelso, of North End" signed), Edge (Stoke to Newton Heath 1891, back to Stoke 1892), Hendry (Stoke April 1889, Preston January 1890, Sheffield United January 1891), Milarvie (Derby 1889-90, Newton Heath 1890, Ardwick 1891), Devey (Will: Small Heath to Wolves 1891 to Aston Villa 1892; Jack: Aston Villa March 1891), Brand (Accrington to Derby 1890), Siddons (William Siddons: St George's to Darwen 1891, Walsall 1892; text says St George's 1888, infobox 1889-91: conflict, infobox used).
Everton Chronicles: Everton signings July/August 1889, Kelso/Thomson May 1891, Doyle and Brady to Celtic August 1891, Bell/Boyle June-August 1892, Hannah/Wylie/McLean/McVean/Ross to the new Liverpool club June-July 1892.

## Smellie / Smillie (R-436)
Wikipedia Robert Smillie (footballer): born 9 Nov 1866 Annbank, Sunderland 1892-93 (22 apps), Walsall Town Swifts 1893-94 (14 apps, last appearance December 1893); Bob Smellie (Queen's Park) is another man. Staged `robert-smillie-1866`; `proposed/dedupe.json`: remove `robert-smellie-1867` from the Sunderland 1892-93 squad (certain); merge `robert-smellie-walsall-1865` into Smillie (probable, name + club + dates; applied only with the probable flag). `robert-smellie-1867` stays at Queen's Park.

## John McPherson (not decided)
Wikipedia (born 1863): Hearts July 1888 to June 1891 (loan back May-Aug 1892), Forest 1891-1901; it names no 1867 man, so the pair john-mcpherson-1863 / john-mcpherson-1867-2 stays undecided. Move Hearts to Forest 1891 staged for the 1863 man.

## Not staged
- Everton Chronicles: Dewar (Sunderland Albion, "said to have signed on"), McKeown (Blackburn, "arranged terms", not at Everton in staging), Collins (Cambuslang, 1891, the staged Collins is 1892-93), Groves (disputed), Brady to Sheffield United ("reported"), Hannah loan 1892 (Hearts), Gordon, Angus's death.
- Club season pages (Sunderland 1890-91, Everton 1891-92, Aston Villa 1892-93): no transfers section; "Signed From" column has no dates (Sunderland 1890-91: Campbell from Renton, Gillespie from Morton, Spence from Kilmarnock are undated: not staged).
- Bob Brand to Sunderland Albion 1891 (no 1891-92 Sunderland Albion squad); Milarvie Stoke/Port Vale/Derby 1889 (no 1889 months).

## Next
1. Blue Correspondent months other than June-August (Everton only; signings of other clubs appear as notes), 1893-94 boundary moves (Stewart Everton to Forest June 1893, Groves to Everton disputed).
2. Wikipedia pages of the 1891 and 1892 Everton/Liverpool newcomers (Boyle, Bell, Collins) for the exact month.

## Fold (R-437, 2026-12-03)
- `incoming/R-437/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
