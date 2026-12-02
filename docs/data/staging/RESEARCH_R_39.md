# R-39: Scottish births and dedupe (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-39`: 0 errors. Model: Sonnet. Normal fetch tool only (en.wikipedia.org API `prop=extracts` over batches of titles, category member lists, search API); no blocks met.

## Output
- `proposed/staging_corrections.json`: 60 rows (30 men: born + confidence; 4 country fixes: Jock Smith england->scotland, Willie Donnelly scotland->ireland, James Dalton england->ireland; Joe Cassidy conflict row). Birthplaces are in the notes (no field).
- `proposed/dedupe.json`: 25 pairs, 6 certain (Marshall, Earp, Blessington, McMahon, Brash, Bowman: a Wikipedia page shows the one man at both clubs in those seasons) and 19 probable. Not merged by name alone: every other R-34 pair (Cox x3, Anderson x4, Gibson, Hamilton, Henderson, Robertson, Sneddon, Scott, Smith, Stewart, Walker...) has no page or clubs that do not fit.

## Method and ceiling
Batch title lookups (`Name_(footballer)` guesses) and Third Lanark/Hibernian category lists. About 415 staged 1865 placeholders belong to the target clubs; most of the obscure 1888-95 men have no Wikipedia page, so only about 30 were found. Hit rate was best for Dundee 1893 internationals and Third Lanark (category list).

## Notes and doubts
- Bernard Breslin: Wikipedia names Hibernian seasons 1901-03; staged 1888-89 entry (age 14) looks wrong.
- Peter Meehan (Hibernian): page says Hibernian 1893-95, staged 1892-93.
- Joe Cassidy: Wikipedia birth 30 Jul 1872 differs from staged 17 Jul 1872; correction row for review.
- Willie Groves: page has Celtic from Aug 1888, so the Hibernian 1889-90 squad entry conflicts.
- John Divers (Hibernian, Celtic, Everton, b. 1874): page found only as a disambiguation line with no date; not applied.
- Not found (no page or no date): Crossan, McKeown, Duff, Towie, Thom, Davidson, Gray, Steel, McNeish, Hearts regulars (Common, Stirling, Moyes, Fairbairn, Chambers), Ferrier, Barrett, George, McInroy, Hamilton, McPhee, McAulay, Shaw, Rangers Hodge/McIntyre/Henderson/Muir/White.
- Everton/Sunderland/Leith/St Bernard's men: only Maxwell, Smith, Dale, Dalton found; Leith and St Bernard's none.
- Country fixes for Scots at English clubs: only Jock Smith (Kilmarnock-born) had a source; Jimmy Dale kept england (born Audley).

## Next
1. Wikipedia category lists (Everton, Sunderland, Hearts, Celtic, Rangers) with a name filter for the remaining placeholders; the first 500 members per category only were not paged.
2. Ask a Scottish-football site for John Divers' birth.

## Fold (R-39, 2026-12-01)
- `incoming/R-39/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `proposed/dedupe.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 60 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
