# R-752 research: positions by search, 1925-26 (D61 G2), men with no own-article source in staging

Branch `ws/R-R-752`, 2026-12-04. Output: `proposed/positions_R-752.json` (R-735 row shape, season 1925-26). In progress; see the end for counts.

## Method
- List rebuilt by script from origin/research plus the unmerged R-749 rows (origin/ws/R-R-749) as already done: pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no `position` on the person or in any positions sidecar, no own en.wikipedia article among the staged sources, names two staged men share at a club removed: 987 men, 565 with a full staged birth (ordered: full birth first, by club).
- Per man: the exact page title or the Wikipedia search API (name + footballer + club), then the raw wikitext (action=raw) through the fetch tool, one request at a time. Wikidata not used. No site was dead.
- Row only where the infobox (or lead, marked "(lead)") prints one position that maps to one group, the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it), the title or lead ties the name and the birth agrees (an article with a year-only birth that matches is noted). Mapping as R-735. Confidence low.
- Deviation: for a few common names the disambiguation entry did not name the club; the "(footballer)" page was fetched by title and accepted because the article itself holds the staged club years and the exact birth.

## Result (stopped on the time box)
- 42 rows for 1925-26: ardwick 3, chelsea 3, burnley 3, burslem-port-vale 3, blackburn-rovers 2, derby-county 2, doncaster-rovers 2, everton 2, cardiff-city 2, leicester-fosse 2, plymouth-argyle 2, sheffield-wednesday 2, and 1 each aston-villa, bolton-wanderers, bradford-park-avenue, brentford, leeds-united, sunderland, huddersfield-town, newcastle-united, swansea-town, nelson, tranmere-rovers, stoke, stockport-county, west-ham-united.
- About 95 articles read: list order for the first 30 men, then picked by name from the 565 full-birth men (distinctive names first). The list is far from worked: about 470 full-birth men and the 422 without a full birth were not tried.
- Read and not written: defender / centre-back only (McCloy, Milne, J. O'Donnell, Goodall, Spence); two groups (Roscamp, Storer, R. Marshall, Townsley, Baker); birth disagrees or inconsistent (H. Ferguson 1895 vs staged 1898, Farquharson 1900 vs 1899, Menzies 10 Jul vs 3 Sep 1901, Varco 1902/1904); years do not cover the season (McMullan, Man City 1926-33); name does not tie (redirects to Thomas Mort, Henry Healless, Tom Urwin); wrong person or no page (Crisp AFL, Baugh 1864, Brayshaw, Hagan guess, Thornborough, Fowler, D. Bain, A. Black, Leslie, Barrass: 404, redirect or disambiguation).
- Gate (pack_gate.measure on a scratch copy, with the unmerged R-749 rows): 1925-26 men with a position 28.5% -> 31.2% (13.3% on origin/research without R-749).

## Fold (R-752, 2026-12-04)
- `incoming/R-752/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-752.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
