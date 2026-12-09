# R-477 1888-93 FACTS: FA Cup crowds from Wikipedia season pages: nothing to fill, no CSV changed

Result: 0 cells filled in every facup file. No CSV, table or source cell was touched.

## Empty attendance cells before starting (rows / empty, same as RESEARCH_R_476)
facup_1888-89 168 / 147; facup_1889-90 152 / 147; facup_1890-91 170 / 158; facup_1891-92 181 / 167; facup_1892-93 198 / 189.

## Why nothing could be filled (raw wikitext, `action=raw`)
- "1888-89", "1889-90", "1890-91" FA Cup pages: no football box templates, no attendance field; tables list date, teams, score only.
- "1891-92 FA Cup": one attendance (final, 19 Mar 1892, 32,810); the CSV already has a crowd for it (R-421 conflict list: WBA page 32,710 v 32,810).
- "1892-93 FA Cup": one attendance (final, 25 Mar 1893, 45,000); CSV already filled (R-421: Everton page 45,067 v 45,000).
- Qualifying-rounds pages 1888-89, 1889-90, 1890-91, 1891-92: tables of teams and score (some dates) only, no attendance. The 1892-93 qualifying page title returned 404.
- No cell was written from these pages.

## Next
- Early-round crowds exist only on club season pages (R-421 listed which 404) or in newspaper archives (dead or paywalled).

## Fold (R-477, 2026-12-03)
- `incoming/R-477/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
