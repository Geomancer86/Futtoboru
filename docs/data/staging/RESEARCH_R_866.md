# R-866: 1891-92 evidence, 11 clubs (continues R-861)

25 evidence rows in `proposed/evidence_R-866.json`: Everton 11, Aston Villa 5, Accrington 4, Derby 2, West Bromwich 1, Blackburn 1, Notts County 1. Preston, Wolves, Bolton: 0 (no usable source).

Sources, one request at a time, no Wikidata: the Everton 1891-92 season page (first-team list with appearance counts printed in the list; League only, no goals per man, no cup), and the men's own en.wikipedia articles read through the Wikipedia API (wikitext, 6-12 titles per request) for their per-season tables (League apps/goals, FA Cup apps; cup goals go in the note, there is no field). Joe Lofthouse cup cells print "-": cupApps null. John Goodall: only the "goalscoring record" table (22 matches, 15 goals, Derby, First Division). Harry Daft: prose "13 league goals", apps not printed (null). Latta's 17 goals (Everton infobox, competition unstated) not written. Nothing summed from line-ups.

Year mismatches between staged id and article birth (tied on exact name and club, noted in the row): Joe Lofthouse, George Haworth, John McLellan (article b.1867 vs id 1863; weakest tie), James Tattersall, John Stevenson.

Dead or useless: bluecorrespondent.co.uk (Everton 1891-92 has monthly match pages only, no stats page); englandfootballonline.com (ECONNRESET twice); 11v11.com (403); avdb.co.uk (JS-loaded, no data); evertonresults.com (404). About 100 other staged men's articles checked: no per-season table (most print club career totals only), page missing, or a disambiguation page (Toone, Forrest, Brandon, Fletcher, Hendry, McInnes...). Skipped: Percy Hislop (staged id 1865, article b.1870, no table).

## Ratings (`python tools/data/ratings_from_evidence.py --all`, run with the file copied into proposed/, then copy and outputs reverted)
1891-92 men rated: 88 -> 112; with c >= 0.5: 60 -> 84. Of the 233 men: 25.8% -> 36.1% by the script's count (the brief's 23.6% baseline uses its own definition).

## Fold (R-866, 2026-12-05)
- `incoming/R-866/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-866.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
