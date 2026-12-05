# R-422 research: playupliverpool.com retry (D57)

Branch `ws/R-R-422`, 2026-12-03.

## Read
- `https://www.playupliverpool.com/` (home): HTTP 200. Printed no Football League annual-meeting page and no Everton season match tables; only the categories "Annual General Meeting" (Liverpool FC), "Everton F.C. A to Z" and the article "A new article found on 'The 1892 Split'" (2017-05-30). Nothing staged from it.

## Stopped
- `https://playupliverpool.com/category/football-league/` (second fetch): HTTP 429, Retry-After 60. Per the brief the site is dead for the rest of this run: no further fetch, no workaround.

## Result
- No meeting facts (1889-93), no Everton 1891-92 table, no Everton away crowds read. No history.json entries, no corrections, no CSV changes.

## Next
1. Retry playupliverpool.com in a later run with a longer gap before the second page; start from the category URL above (list the posts).
2. R-415 "Next" items 2 and 3 (Inglis vote phrases, Football in Sheffield 20 Apr 1891).

## Fold (R-422, 2026-12-04)
- `incoming/R-422/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
