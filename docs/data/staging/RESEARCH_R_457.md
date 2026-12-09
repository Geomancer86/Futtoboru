# R-457 research: Welsh Newspapers Online for 1888-93 cup finals and League meetings (D57)

Branch `ws/R-R-457`, 2026-12-03. Result: NOTHING STAGED. The source is dead for the fetch tool.

## Site usability
- First and only fetch, `https://newspapers.library.wales/search?query=...` (a search for "Birmingham Cup" final Villa, 1889): HTTP 403 Forbidden, no body. Per the brief a refusal makes the whole site a dead source; no second page, mirror, alternate path or header trick was tried. Search results (and so every article page, reached through them) were not readable.

## Items
1. County cup finals: no date, venue or crowd found. 48 `press-*-r442-*` events are still `dateCertainty: year` (script count): {'lancashire-senior-cup-final': 4, 'birmingham-senior-cup-final': 5, 'staffordshire-senior-cup-final': 5, 'sheffield-challenge-cup-final': 2, 'wharncliffe-charity-cup-final': 2, 'durham-challenge-cup-final': 5, 'northumberland-senior-cup-final': 5, 'nottinghamshire-senior-cup-final': 5, 'derbyshire-senior-cup-final': 5, 'cheshire-senior-cup-final': 5, 'glasgow-cup-final': 1, 'county-antrim-shield-final': 4}. Welsh Cup finals 1889-93 not re-checked.
2. Football League annual meetings 1889-93 (day, venue, chair, votes): not found (standing gaps in RESEARCH_R_415.md).
3. Other dated League rulings: not found.

## Staged
`proposed/staging_corrections.json` is an empty list; no history entries.

## Next
1. Another free newspaper-text source for the Birmingham/Staffordshire finals (HathiTrust/Google Books full text of sporting annuals, Wikisource).
2. Retry newspapers.library.wales in a later batch only if the 403 was transient (one page, no workaround).
3. Northumberland/Durham FA and club-history PDFs for the 10 northern finals.

## Fold (R-457, 2026-12-03)
- `incoming/R-457/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
