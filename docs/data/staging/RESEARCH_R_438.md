# R-438 (1888-93 FACTS, placeholder lift in Football League clubs)

Placeholder men (squad slots, Football League members of the season: 1889-90 12 clubs, 1890-91 12, 1891-92 14, 1892-93 First + Second Division 28) before -> after, by script:

| Season | Before | After |
|---|---|---|
| 1889-90 | 11 | 11 |
| 1890-91 | 5 | 3 |
| 1891-92 | 9 | 3 |
| 1892-93 | 42 | 31 |

Before by club: 1889-90 Aston Villa 5, Everton 2, Burnley 2, WBA 1, Notts County 1; 1890-91 Sunderland 4, Accrington 1; 1891-92 Burnley 4, Accrington 2, Derby 1, Sunderland 1, Darwen 1; 1892-93 Port Vale 9, Everton 8, Sheffield United 5, Newton Heath 4, Ardwick 4, Aston Villa 3, Bolton 2, Sunderland 2, Sheffield Wednesday 2, Blackburn 1, Burnley 1, Burton Swifts 1.

## Done
- `proposed/staging_corrections.json`: 13 confidence lifts (placeholder -> unverified) where a Wikipedia article prints the man's club span holding that season (Bowes, Irvine, Hardy, Nightingale, Powell, McAlpine, W. Jones, J. Davies, Place, J. Scott, J. Harvey, Tannahill, Hadley), 4 born fixes (Place 1869, Harvey c. 1867, Tannahill 1872-03-29), birthplace notes (people have no birthplace field).
- `proposed/dedupe.json`: Chippendale (certain), Willocks x2 (certain, probable); keep the dated id.

## Gaps
- Most residue men have no Wikipedia article or only a season-page mention (Port Vale, Sheffield United, Everton 1892-93, Villa 1889-90 and 1892-93); club lists are truncated by the fetch tool.
- james-weir-1865 (Everton 1889-90): birth 1865-01-10 already matches John Weir (Wikipedia), but the first name James is unresolved, so not lifted.
- johnny-darroch-1865 (Sheffield Wednesday 1892-93 / Bury): Wikipedia Jack Darroch shows Vale of Leven 1892-93, Wednesday 1894-96; not the same record, not lifted.
- Wikipedia Bruce Chalmers is a physicist; the staged Wednesday man has no article.
- J. Brown / J. Hendry (Newton Heath 1892-93): articles print no years, not lifted.

## Fold (R-438, 2026-12-03)
- `incoming/R-438/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
