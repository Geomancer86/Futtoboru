# R-738 research: 1905-06 positions (D61 Q-6, G2)

Branch `ws/R-R-738`, 2026-12-04. Output: `proposed/positions_R-738.json` (R-723 row shape), 34 rows.

## Method
- Missing men by script: staged 1905-06 squad men (core + staging people, certain dedupe drops removed) with no `position` in any `proposed/positions_*.json` and none on the person: 729 men-seasons in 40 clubs. `pack_gate` G2 positions before: 0%.
- Route 1 (Wikidata, 19 rows, source = item URL): ONE query-service batch (Manchester City/Ardwick, Aston Villa, Barnsley; dated P54 with start before 1906 and end open or from 1905-07, label = staged name, birth, P413) through the fetch tool, fetched BEFORE the 429 notice reached this lane. No further Wikidata query was sent. Rules as R-728/R-736: one birth value (Frank Booth, George Livingstone dropped: two values), birth year agrees with staged, defender/midfielder dropped (Jack Windmill, Harry Hadley), unique staged name at the club.
- Route 3 (own English Wikipedia article, 15 rows, source = article URL), one article at a time: infobox or lead prints a position, the infobox club years cover 1905-06, the name ties, the birth agrees (Bill Appleyard: day differs, year agrees, noted in the row; George Livingstone's article spells the surname Livingston, noted). left-half, half back, wing half to half-back; right back, left-back to full-back; inside forward, centre forward, outside right to forward. 29 articles fetched; rejected: Chorlton (birth 1880 vs staged 1882, defender), Raisbeck/McCracken/Bartlett (defender), Howie (striker, not in mapping), Joe McCall (no start year printed), Jock Malloch (outside left, years unclear), Jack Carr (birth not tied).
- Confidence low (career-long), idMatch exact.

## Not done
Remaining ~695 men have no position yet; route 3 pace was one article at a time. The Wikidata route for the other 37 clubs was not run (429 stop).

## Dead
query.wikidata.org: 429 reported by the R-737 lane; stopped after the one batch above.

## Fold (R-738, 2026-12-04)
- `incoming/R-738/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-738.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
