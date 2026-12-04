# R-468 (PACK A, placeholder lift in Football League clubs 1894-95 to 1897-98)

Placeholder men in Football League clubs' staged squad slots (unique men per season), by script, before -> after (lifts plus the dropped side of dedupe rows):

| Season | Before | After |
|---|---|---|
| 1894-95 | 51 | 15 |
| 1895-96 | 41 | 14 |
| 1896-97 | 38 | 5 |
| 1897-98 | 26 | 6 |

Before by club: 1894-95 Bury 10, Ardwick 8, Newcastle 7, Burnley 4, Port Vale 4, Everton 3, Newton Heath 3, Lincoln 3, Rotherham 3, Preston 2, Wednesday/Sheffield United/Blackburn/Leicester Fosse 1 each; 1895-96 Newcastle 8, Ardwick 6, Loughborough 6, Port Vale 5, Lincoln 4, Newton Heath 3, Burnley 3, others 1; 1896-97 Ardwick 13, Newcastle 7, Burnley 5, Everton 4, Lincoln 3, others 1; 1897-98 Newcastle 7, Lincoln 5, Ardwick 4, Blackpool 4, Burnley 2, others 1.

## Done
- `proposed/staging_corrections.json`: 73 placeholder -> unverified lifts. 66 come from Wikipedia club-season squad tables (Newcastle 1894-98, Manchester City/Ardwick 1894-98, Bury 1894-95, Everton 1896-97, Port Vale 1894-96, Liverpool 1895-97, Blackpool 1897-98), lifted only where first name and surname match the staged man exactly; 7 from player articles (Hill, McLintock, Tatham, McInnes, Hargreaves, D. Smith). Births are never set (no table prints one); 1 country fix (McInnes England -> Scotland, article).
- `proposed/dedupe.json`: 9 rows (Anderson, Blyth, Petrie, Darroch x2, Dunn, Keech, McLintock, Tatham); keep the dated id.

## Gaps and notes
- Burnley, Everton 1894-95, Lincoln City, Loughborough, Rotherham Town, Newton Heath (season pages have no squad table) have no usable free squad page: season pages 404 or print no players; the Wikipedia list pages are truncated by the fetch tool.
- Bill Keech: the article puts him at Blackpool 1897-98 (infobox) and Leicester Fosse 1897-98 (stats table); after the dedupe he sits in both squads that season (PM to check).
- Manchester City tables print Harper, Mann, Foster, Gunn, Platt etc. without nationality; staged country kept.
- Geordie Anderson: the article has him at New Brighton Tower 1896-97, so the staged Blackburn 1896-97 slot is doubtful.
- Dick Smith: the article and the Manchester United list disagree (Heywood Central 1894-98 vs Newton Heath 1894-98); lifted on the club list.
- Not lifted (first names differ): Archie vs Archibald Ferguson, Johnny vs John Harvey, Tommy/Thomas, Will/William.

## Next
- Burnley 1894-98 and Lincoln City/Loughborough/Rotherham squads from a free club-history source.
- The remaining 31 placeholder men (Everton 1894-95, Lincoln, Loughborough, Burnley, Newton Heath, Rotherham).

## Fold (R-468, 2026-12-03)
- `incoming/R-468/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 73 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'george-adams-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
