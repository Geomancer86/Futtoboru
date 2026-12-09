# R-429: Pack A start state 1893-94, Wikipedia season pages not yet read

Branch `ws/R-R-429`, 2026-12-03. Sonnet lane.

## Pages read (squad/appearance tables, full names as printed)
Everton, Liverpool, Notts County, Burslem Port Vale, Small Heath, Woolwich Arsenal (all `https://en.wikipedia.org/wiki/1893%E2%80%9394_<club>_F.C._season`), Northwich Victoria (squad table of 11, surnames mostly; only Finnerhan and Meredith full).
Player articles read: Tommy McCairns, Jack Jones (born 1869), Eric Regan (footballer), Percy Watson (English footballer), David Storrier.

## 404 (no page): Sunderland, Sheffield United, Blackburn Rovers, Burnley, Preston North End, Wolverhampton, Sheffield Wednesday, Forest, Darwen, Bury, Bolton, Lincoln City, Grimsby Town, Walsall, Burton Swifts, Crewe, Rotherham, Ironopolis, Arsenal (title "Arsenal F.C." form; the Woolwich Arsenal title exists).
Page exists without a squad table: Newton Heath (only top scorers Farman, Donaldson), West Bromwich Albion (only top scorer McLeod); Derby's title redirects to the "List of Derby County seasons".

## Result (squad men before -> after; sourced = not placeholder)
| club | before | after | how |
|---|---|---|---|
| Everton | 29 | 36 | Maxwell, Elliott, McMillan, Storrier reused (same club in the staged record); Whitehead, Walker, Reay new club-suffixed |
| Liverpool | 19 | 19 | all 19 printed men already staged; Abel Hughes lifted |
| Notts County | 26 | 26 | all printed full-name men already staged; 8 placeholders lifted |
| Burslem Port Vale | 21 | 23 | Clutton reused, Alex Sands new (SCO printed); 3 lifts |
| Small Heath | 24 | 25 | Percy Watson reused (his article: Small Heath 1894); Purves already staged |
| Woolwich Arsenal | 31 | 31 | all staged; 4 lifts |
| Northwich Victoria | 11 | 11 | no further full names (page is surnames only) |

## Decisions (proposed/dedupe.json, certain)
- McCairns: thomas-mccairns-1865 and tommy-mccairns-1873 cite the same article (Thomas McCairns b. 22 Dec 1873, Grimsby 1893-98): one man, keep -1873.
- Jones: jack-jones-1869 and jack-l-jones-1869 cite the same article (John Leonard Jones, Grimsby 1893-94 ever-present): keep jack-l-jones-1869.
- Regan: the Eric J. Regan article lists Ardwick 1893-94 and Port Vale 1894-95: keep eric-regan-1865, drop eric-regan-ardwick-1865.
- Pumfrey: both ids cite Bernard_Pumfrey: keep -1873.
Dedupe and lifts are written but not applied (the fold/`staging.py dedupe`/`corrections` run applies them).

## Cautions
- Notts County Arthur Henfrey placeholder (arthur-henfrey-1865) is kept apart from the England amateur arthur-henfrey-1867 (no page ties them).
- Initial-only/surname-only table rows skipped (Askew, Dean, I. Gadsby, W.L. Murray, Cook, Watson, McGahey, Mortimer, Muir, Hornby ...). Robert Buchanan (Arsenal, no apps printed) skipped.
- Arsenal page marks goalkeeper figures as unexplained; used names only.
- Duplicate-looking pairs already in squads (Crawford, Davis, Powell, Chadwick, Milward, Kelso) not touched: no page decides them.

## Next
1. Newton Heath and West Brom pages have no table; try the clubs' own histories for full-name XIs.
2. Everton/Notts pages carry apps: a future `apps` field would hold them.
3. Sunderland, Sheffield United, Preston, Burnley, Blackburn, Wolves, Wednesday have no Wikipedia season page: a club-history source is needed.

## Fold (R-429, 2026-12-03)
- `incoming/R-429/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 7 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burslem-port-vale` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
