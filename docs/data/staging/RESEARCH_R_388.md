# R-388: club match databases and player lists (1.0 sweep)

Per the PM (D52 Q-1 A) Darwen 1888-89 was dropped; no Darwen men staged.

## Added (Wikipedia player pages by the category API, table rows / infobox spans)
- Accrington 1890-91: +6 (Arthur Wilkinson, John Sneddon, Robert Macbeth, Jonathan Wilkinson, Luther Pemberton by season table rows; William Shuttleworth by span 1890-93) = 10 -> 16.
- Accrington 1891-92: +4 (Joe Barr, Joseph Irvine by 1891-92 rows; Joe Clegg 1891-94 and Shuttleworth by span) = 12 -> 16.
- Derby 1890-91: +1 (Bob Brand, core id, table row 3 apps) = 12 -> 13.
- Burton Swifts 1892-93: +1 (Robert Macbeth, infobox year 1892 only) = 7 -> 8.
- Walsall 1892-93 (4) and Crewe 1892-93 (6): no further man found (Wikidata spans + categories give only men already staged).
- Event: press-1892-penalty-small-heath-bootle-missed (Alliance, 26 Mar 1892, Wheldon's penalty saved).

## Sources
Worked: en.wikipedia.org API (categorymembers, revisions), query.wikidata.org SPARQL (P54 with sitelink to the club article), Wikipedia 1891-92 season articles (Villa, Sunderland, Small Heath, Burnley, Sheffield United).
Dead or empty: avfchistory.co.uk redirects (301, by the site) to avdb.co.uk, which loads but renders match data by script (no line-ups or penalties in the page text); en.wikipedia 1891-92 Blackburn, Newton Heath, Preston season pages 404 (names differ); "List of Derby County players" gives only the 9 men already staged; `Walsall_F.C._players` 404. thestatcat.co.uk and the other club archives were not reached in this budget.

## Gaps / unsure
- John Sneddon: the Wikipedia article (1867, Accrington 1890-91, one app) was matched to staged john-sneddon-1865-2 (same article cited); it may also be the Newton Heath john-sneddon-1865: unestablished.
- William Shuttleworth: staged placeholder 1865; his page says 1868 (correction not written).
- Joe Barr (Port Vale, 1868) is kept apart from staged joe-barr-1865 (Rotherham 1893).
- Spans (Clegg, Shuttleworth) are unverified; Macbeth country guessed.
- Penalties 1891-92: Villa, Burnley season pages print none; Sheffield United page read only to char 100000.

## Next
1. Remaining 1891-92 season articles for Wolves, WBA, Stoke, Notts County, Bolton (penalties and season squads).
2. Walsall Town Swifts / Crewe 1892-93 via a club-history site that is live.

## Fold (R-388, 2026-12-03)
- `incoming/R-388/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
