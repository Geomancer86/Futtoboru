<!-- develop-side run of R-495 by the D60 PM session, 2026-12-04, folded directly into develop; kept for reference at the research reconcile. Not the research R-495. -->
# R-495 (1888-93 FACTS + PACK A): Wrexham AFC Archive walk

Sources read: wrexhamafcarchive.co.uk headtohead.php ids 380-450 (all fetched, no bot check). newspapers.library.wales search: HTTP 403, dead source, not retried.

## Result
- `clubs.json` +1: `caergwrle-wanderers` (Formed 1892, Ceased 1899, no town printed; was a no-record slug in R-491).
- Confirmed, no change: `gresford` 1886-1923 (R-493 already staged), `rhosllanerchrugog` 1889-1896 (matches staged), `druids` 1872-1927 (staged founded 1872).

## Gaps
Ids 380-450 are mostly English and 20th-century opponents; none of the other no-record slugs (knighton, welshpool-united, wem, mold-alyn-stars, towyn-rovers, buckley-town, portmadoc, denbigh, st-asaph) appear, and no page prints a town. Most pages print no Formed/Ceased.

## Next
1. Walk ids 1-379 and 451+ for Welsh Cup opponents; low yield expected.

## Fold (R-495, 2026-12-04)
- `incoming/R-495/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `caergwrle-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
