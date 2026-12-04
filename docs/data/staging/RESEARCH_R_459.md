# R-459 research: 1888-93 football annuals in full view (D57)

Branch `ws/R-R-459`, 2026-12-03. Result: NOTHING STAGED. No 1889-93 football annual was reachable in full view.
`proposed/staging_corrections.json` is an empty list. Fetch tool only; no web-search summary used as a source.

## Reachability
- HathiTrust: `catalog.hathitrust.org/Search/Home` and `babel.hathitrust.org/cgi/ls` both HTTP 403 -> whole site DEAD for the fetch tool; no second path tried.
- Google Books: `google.com/feeds/volumes` answered once (315 hits, no 1889-93 football annual in the first 10: only Lillywhite's *Cricketers'* Annual 1897, id yWwXuHg8ewQC, full view, a cricket book, not used); `googleapis.com/books/v1` and `google.com/books` search both HTTP 429 -> DEAD, stopped.
- archive.org advancedsearch (5 queries: title football annual 1888-1905, creator Alcock, Lillywhite, Athletic News/Football Field/cup winners, football+cup 1888-96): no Alcock/Athletic News/Lillywhite/Football Field annual of 1889-93. Only Alcock's later books (`footballassocia00alcogoog` 1906 "Football: The Association Game", `footballourwintergame` 1874), US NCAA guides, Handbook of Athletic Sports (US), Hong Kong newspapers (not British football). None printed county cup finals.
- Wikisource/others not tried (not in the brief).

## Items
1. 48 `press-*-r442-*` events still `dateCertainty: year` (script count; one fewer than the R-448 note's 49): Lancashire 4 (1889,1891,1892,1893), Birmingham 5, Staffordshire 5, Sheffield 2 (1889,1893), Wharncliffe 2 (1889,1890), Durham 5, Northumberland 5 (1888-92 ids), Notts 5, Derbyshire 5, Cheshire 5, Glasgow Cup 1 (1889), County Antrim 4 (1889,1891-93). No date, venue or score found.
2. Welsh Cup finals: 1889-92 already day-dated in staging; 1893 (`press-1893-welsh-cup-final-wrexham`) is `dateCertainty: season`; no annual to check it.
3. League table/cup-result conflicts, club secretaries, grounds: nothing read, nothing new.

## Next
1. A scan of the annuals needs a source the fetch tool can reach; British Library/Internet Archive uploads of "Football Annual" (Alcock) and "Athletic News Football Annual" were not found by title search. Retry with an exact archive.org identifier if a human supplies one.
2. Northumberland/Durham FA and club PDFs; wolvescompletehistory is dead.

## Fold (R-459, 2026-12-03)
- `incoming/R-459/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
