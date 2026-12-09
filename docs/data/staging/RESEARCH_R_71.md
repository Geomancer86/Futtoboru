# R-71: births for the English-club placeholders of the season batches R-54..R-69 (lane, 2026-12-01)

Model: Sonnet. Normal fetch tool only (WebFetch on the en.wikipedia.org MediaWiki API; no bot check or refusal met). Method as R-49/R-53: `list=categorymembers` with `cmstartsortkeyprefix`/`cmendsortkeyprefix` ranges, filtered to the surnames of the staged 1865 placeholders in that club's 1893-1900 squads, then `prop=extracts&exintro` in batches of 20 titles. Match = surname + first name or diminutive + the club category (or the extract naming the club).

## Output
- `proposed/staging_corrections.json`: 256 men, 543 rows (born, confidence placeholder -> unverified, country where the page differs, e.g. Scots staged as england). Birthplace is in the notes only where the extract states it (the page intro often gives none). Year-only and year-month births kept as such.
- `proposed/dedupe.json`: 20 pairs (13 certain: a page shows the man at both clubs or under two spellings at one club; 7 probable).

## Clubs covered (placeholders in 1893-1900 squads)
Newcastle United, Manchester City (Ardwick), Port Vale, Stoke, Small Heath, Blackpool, Liverpool, Everton, Royal Arsenal, Notts County, plus the few placeholders of Sheffield United, Sheffield Wednesday, Aston Villa, Derby (by title lookup, not category ranges). Barnsley, Glossop North End, Chesterfield, Middlesbrough, Bury and West Bromwich (1 man) have no staged 1865 placeholder in 1893-1900 squads except Jack Banks (WBA, no page); Wolves: three men, pages missing.
Category ranges were truncated by the fetch tool several times (the response stops near 500 titles); gaps were refilled with extra ranges, but a few surnames may still have been missed (Man City: Ferguson/Foster/Maley/McBride/McCabe/Millar/Moffatt/Tonge/Platt/Paterson/McConnell/Munn/Gunn/Tompkinson not found in the category).

## Unsure, not applied
- Frank Hesham (b. 1879) is applied but was 17 in 1896-97 (flagged in the note); Charlie Bannister (b. 1879, Burton; also 17) is NOT applied.
- Alex Gardner (b. 1877, no clubs) vs Newcastle 1900-01: not applied. John Harvey (Scottish, no date), Jimmy Ross (b. 1866, Edinburgh; no Man City in the extract), Tom Bradshaw (b. 1879, no clubs), Elijah Allsopp (b. 1877, 16 in 1893-94), Alf Wood (b. 1876, 17 in 1893-94 Vale; applied only to the Stoke 1895-96 record), James Smith (Port Vale, two candidate pages), Harry Brandon, Abel Hughes (Liverpool 1893-94: Wales caps, no club on the extract), Lewis Vaughan Lodge (page is the England amateur/cricketer, no Small Heath link), Dennis Hodgetts (Villa man, no Small Heath), Thomas Chapman Ardwick id not found as thomas-chapman (tommy-chapman applied).
- Charlie Williams (b. 19 Nov 1873): applied to the Royal Arsenal id from the Man City category; the extract names no clubs.
- john-bell-1865-4 and thomas-mcinness-1865 (Everton 1894-95): probably Jack Bell (b. 1868) and Tom McInnes (b. 1869), both already staged under other ids; no page shows it, so not in dedupe.
- Patrick O'Brien (Arsenal): title says 1875, text says June 1873; 1873-06 used.

## Pages found, no birth date (nothing to correct)
William Douglas (Dundee, Ardwick, Blackpool), John Clarke (Bury/Blackpool), Jim Lockley, Archie Mowatt, Fred Heywood, Jim Littlefair (no page), Bill Allan, George Hedley, Harry Johnson, Jack Jones, Tommy Dunn, Billy Owen, Charlie Henderson, Jack Banks, Walter Shaw, Duncan Gemmell, Billy Heath, Frank Kirk (missing pages), Willie Michael (Hearts/Liverpool, no date), John Whitehead (Bootle, Everton, Liverpool), Bert Read, Buxton Smith.

## Gaps
The WebFetch summariser reads only the intro: birthplaces are mostly absent and some answers were summarised loosely, so every row stays `unverified`. Per-man verification of the 7 Man City/Small Heath men who were 17-18 at their first staged season is advisable.

## Next
1. Remaining placeholders of Sheffield United, Wednesday, Villa, Derby, Wolves, WBA via full category ranges (this batch used title lookups for them).
2. Blackburn, Bolton, Burnley, Preston, Sunderland, Forest, Leicester Fosse, Grimsby, Lincoln categories for the same 1893-1900 placeholders.
3. Heritage-site pass (Vale Park Beautiful, Small Heath Alliance, Toon1892) for the men with pages but no date.

## Fold (R-71, 2026-12-01)
- `incoming/R-71/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 539 new, 0 identical, 4 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'robert-foyers-1865', 'born', '"1868-06-22"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'robert-foyers-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'tom-holford-1865', 'born', '"1878-02-22"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'tom-holford-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
