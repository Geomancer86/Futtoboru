# R-408 (PACK A, D56): squads for the new competitions

Branch `ws/R-R-408`. Sources read with the fetch tool: English Wikipedia season pages (Southampton St Mary's 1894-95 to 1897-98,
Swindon Town 1894-95, Tottenham Hotspur 1896-97 and 1897-98, New Brompton 1894-95), Wikidata SPARQL (full club statements
`p:P54/ps:P54`, club must be in the man's list; start/end years for the span rows), Wikipedia articles cited per man, London Hearts match page
(Hearts v Sunderland 16 Sep 1895), Wikipedia Football World Championship page.

## Staged
- `people.json`: 100 new men. Dated births (Wikidata + his Wikipedia article, year-only where Wikidata says 1 January): 31.
  Placeholders `<name>-<club>-1865`: 69 (no Wikidata row for the club, or two conflicting birth values: Furby, Hamer, Offer, Rogers, Thomson,
  W. McMillan at Southampton; Donaldson at Luton). Existing men reused (name + birth year, or a placeholder already in a squad of the same club): 49 entries.
- `seasons/<s>/squads.json` (clubs: southampton, swindon-town, tottenham-hotspur, new-brompton, millwall-athletic, luton-town, reading):
  - 1894-95: Southampton 18, Swindon Town 29, New Brompton 8, Millwall Athletic 1, Luton Town 2
  - 1895-96: Southampton 22, Millwall 3, Luton 3, Reading 1, Swindon 2, New Brompton 1
  - 1896-97: Southampton 21, Tottenham 17, Millwall 2, Luton 3, Reading 3, Swindon 2, New Brompton 2
  - 1897-98: Southampton 18, Tottenham 16, Millwall 2, Luton 6, Reading 4, Swindon 4, New Brompton 5
  Table rows are the player-statistics / squad tables of the season pages (not match squads). Span rows (Wikidata P54 start and end years,
  seasons start..end-1 clipped to 1894-98, single-year spans skipped) are unverified and nationality is not read for them (club country used).
  The squad rows have no `from` field in the shape; no origin club is printed on these pages, so none is staged.
- `era/events.json`: 1 press event, Hearts 1-2 Sunderland friendly at Tynecastle, 16 Sep 1895 (press date 17 Sep: Glasgow Herald, Scotsman per Wikipedia), scorers and both XIs.

## Skipped on purpose
Surname-only, initial-only and nickname-only table entries (A. Ward, Sergt. Inglis, Gunner Phillips, Babe Andrews, Binky Shaw, Ginger Ross, A. Dodd, Rogers,
W. Webb, E Markham, Robertson, and the initial-only New Brompton men); Tottenham's "William Crump" (the page links Harry Crump) and "Jack Montgomary" (link text Montgomery).

## Gaps
- Argentina 1893-97: no page prints a squad beyond what is staged. English and Spanish Wikipedia club pages (Alumni, Lomas, Belgrano, Lanus, Rosario Athletic,
  Quilmes) name no 1893-97 players; the Spanish 1896 season page prints the Lomas Academy XI (already staged) and initial-only Retiro/Belgrano names; top scorers
  (James Anderson, Thomas Fearnley Allen 1896; William Stirling 1897) are given with no club. Nothing added.
- Southern League: Chatham, Clapton, Ilford, Royal Ordnance, Gravesend, Northfleet, Sheppey, Wolverton, Reading and Luton table squads have no season article
  (red links); Millwall, Luton, Reading rows are Wikidata spans only. Swindon 1895-96 and Tottenham 1895-96 pages print surname-only line-ups or do not exist.
- The second of the two Sunderland v Hearts games of autumn 1895 is not printed anywhere read.

## Next
1. Clapton, Ilford, Chatham, Royal Ordnance squads from club history sites; Millwall Athletic from a club history page.
2. Southampton 1894-98 men's origins (previous clubs) from the players' articles.
3. Argentina: CIHF-style studies for Lomas/Belgrano/Alumni if a page prints names.

## Fold (R-408, 2026-12-03)
- `incoming/R-408/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 98 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alf-littlehales-1867` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-buchanan-1867` differs from the top-level record (top-level kept, sources/notes merged)
