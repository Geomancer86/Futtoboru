# R-369 (season packs 1890-91 and 1891-92 gaps), 2026-12-03

Folder is `R-369-packs` (not `R-369`) because PLAN.md has a second R-369 row (rest of the world 2026) claiming `ws/R-R-369`.
Branch `ws/R-R-369-packs`. Based on origin/develop 52ae7b801.

## What `--pack-ready` reported
- 1890-91: 3 blockers. (1) Sunderland table points 23 vs results 25: NOT a data error. Wikipedia prints the footnote
  "Sunderland were deducted two points for fielding an unregistered player" (cites Rothmans Football Yearbook 1970-71, p. 233;
  page https://en.wikipedia.org/wiki/1890%E2%80%9391_Football_League read 2026-12-03). The staged table row already says so in `note`;
  `tools/data/pack_ready.py` `division_report` compares raw points and has no deduction field, so it is a validator false
  positive. Suggest: let the tool subtract a deduction parsed from the table `note` or a new `deduction` column (tool, not mine to edit).
  (2) `sunderland` staged but not in core, (3) no `season.json`: promotion-lane work, not research.
- 1891-92: 2 blockers: `darwen`, `sunderland` staged but not in core; no `season.json`. Table reproduced.

## Added (all unverified, year spans, no appearances)
Method: Wikidata SPARQL full statements `p:P54/ps:P54` for Derby County, Bolton Wanderers, Preston North End and Sunderland, span rule
as R-282 (first year to the year before the end year, single-year spans ignored), men already in the season's squad skipped, then
matched to existing ids by name + birth date. Derby 1890-91 7 -> 12 men, 1891-92 9 -> 15; Bolton 1890-91 12 -> 16, 1891-92 13 -> 16;
Preston 1890-91 9 -> 12, 1891-92 12 -> 14; Sunderland +1 each season. New people: Charles Bunyan Sr. (Wikipedia: Derby 1889-92),
Arthur Hardy and George Ekins (Wikipedia: Derby 1891-93).

## Dead sources (bot check or refusal, not retried)
fbref.com, 11v11.com, englishfootballleaguetables.co.uk (403); wolvescompletehistory.co.uk (connection refused);
avdb.co.uk / avfchistory.co.uk game pages print no XIs through the fetch tool. statscrew.com and the Derby
Wikipedia season-list page print no players. No 1890-91 or 1891-92 Wikipedia season page exists for Derby, Bolton or Preston.

## Gaps and unsure id pairs
- No appearances or XIs for any added man; Derby 1890-91 spells by Wikidata spans only.
- Jimmy McLachlan: three staged ids (`jimmy-mclachlan-1865`, `jimmy-mclachlan-1865-2`, `james-mclachlan-1865`, all b. 1870, Wikipedia
  "Jimmy McLachlan"); used the first; a dedupe lane should merge them.
- Skipped, ambiguous: Preston William Campbell (1890-91), William Stewart (1890-93), James Sharp (1891-95), Samuel Dobson (1890-91),
  Billy Hendry (Wikidata birth 1869-06-01 vs staged 1869-06-20, a WBA/Stoke man); Sunderland John Smith (1889-92); Derby Samuel Mills
  (Wikipedia gives no Derby years).
- Accrington (10 men 1890-91) and Sunderland (10 sourced) stay under 11; Bolton 1890-91 now 16 but still shows only the sourced ones.

## Next batch ideas
1. Contemporary-press transcriptions (Preston/Bolton/Derby XIs for 1890-91) via Welsh Newspapers/British Newspaper Archive free pages, only if fetchable.
2. Darwen and Accrington club histories for 1891-92 squads.
3. Tool fix lane: deduction-aware `pack_ready` reproduce check, `season.json` for 1890-91 and 1891-92.

## Fold (R-369-packs, 2026-12-03)
- `incoming/R-369-packs/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
