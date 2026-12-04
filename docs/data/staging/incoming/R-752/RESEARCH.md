# R-752 research: positions by search, 1925-26 (D61 G2), men with no own-article source in staging

Branch `ws/R-R-752`, 2026-12-04. Output: `proposed/positions_R-752.json` (R-735 row shape, season 1925-26). In progress; see the end for counts.

## Method
- List rebuilt by script from origin/research plus the unmerged R-749 rows (origin/ws/R-R-749) as already done: pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no `position` on the person or in any positions sidecar, no own en.wikipedia article among the staged sources, names two staged men share at a club removed: 987 men, 565 with a full staged birth (ordered: full birth first, by club).
- Per man: the exact page title or the Wikipedia search API (name + footballer + club), then the raw wikitext (action=raw) through the fetch tool, one request at a time. Wikidata not used. No site was dead.
- Row only where the infobox (or lead, marked "(lead)") prints one position that maps to one group, the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it), the title or lead ties the name and the birth agrees (an article with a year-only birth that matches is noted). Mapping as R-735. Confidence low.
- Deviation: for a few common names the disambiguation entry did not name the club; the "(footballer)" page was fetched by title and accepted because the article itself holds the staged club years and the exact birth.
