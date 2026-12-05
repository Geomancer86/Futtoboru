# R-728 research: positions via Wikidata P413 (D61 Q-5, G2)

Branch `ws/R-R-728`, 2026-12-04. Output: `proposed/positions_R-728.json` (R-723 row shape).

## Method
- Missing men by script: pilot squad men of 1892-93 and 1893-94 (staged squads, core + staging people) with no `position` in any `proposed/positions_*.json` (incl. the unfolded R-726 file), none on the person, and not a certain R-726 dedupe drop: 524 men-seasons.
- Route 1 (Wikidata, query.wikidata.org through the fetch tool, CSV rows): all items with a dated `p:P54/ps:P54` statement for the staged club (label match, instance of association football club), birth 1851-1876, with `wdt:P413`. Kept a row only where: the item label equals the staged name exactly; the statement covers the season (start year <= season start year, end year >= season end year or open); the label has ONE birth value at that club; the staged birth year agrees (or the staged birth is the 1865 placeholder, noted in the row); the name is not shared by two staged men of the club-season. Mapping: forward / inside forward to `forward`, wing half to `half-back`, full-back to `full-back`, goalkeeper as is. defender / midfielder / centre-back are not written (positionClass only). Confidence low (career-long).
- Undated P54 statements were not used.

## Not done (time)
- Route 2 (printed 2-3-5 line-ups) and route 3 (men's own articles): not run in this batch. 428 of the 524 missing men have a Wikipedia source in staging, so route 3 is the next lane (per club: fetch the article, read infobox position and club years).
- Name variants (Jack/John, Tom/Thomas) were not tried against Wikidata labels; only exact labels.
- Men whose only Wikidata position is defender/midfielder/centre-back remain without `position`.

## Dead
None hit; query.wikidata.org answered through the fetch tool; some large result sets were cut at 100 000 characters and read on with `offset` (the last Wikidata group, Darwen..Rotherham, was read only to its first 100 000 characters).

## Fold (R-728, 2026-12-04)
- `incoming/R-728/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-728.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
