# R-755 research: positions by exact title, 1925-26 (D61 G2), men with no own-article source in staging

Branch `ws/R-R-755`, 2026-12-04. Output: `proposed/positions_R-755.json` (R-749 row shape, season 1925-26). In progress; see the end.

## Method
- List rebuilt by script from origin/research plus the unmerged R-752 rows (origin/ws/R-R-752): pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no position on the person or in any positions sidecar, no own en.wikipedia article among the staged sources, names two staged men share at a club removed: 941 men, 519 with a full staged birth (full birth first, club order).
- Per man: exact title "First Last (footballer[, born YYYY])" / "First Last"; a disambiguation entry followed only when the article held the staged club years and the exact birth. Wikidata not used; no site was dead. The Wikipedia search API returned only unrelated hits for the tried names and was dropped.
- Row only where the infobox (or lead, marked "(lead)") prints one position that maps to one group, the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it, starting 1926 does not), the title ties the name and the exact birth agrees with the staged one (checked by script). R-749 mapping. Confidence low.
