# R-520: lfchistory.net Liverpool game pages, opposition XIs for 1899-1900, 1900-01 and 1903-04

Branch `ws/R-R-520`, 2026-12-04. Method of R-517 (fetch tool, one page per league match, no bot check).

## Game id ranges (ids are not in season order)
- 1903-04: 4178-4211 (34 league matches).
- 1900-01: 4076-4109 (34); 4075 is 1919-20.
- 1899-1900: 4640-4673 (34); within these blocks ids are not strictly by date (1899-1900 mixes only inside its own block; 4636-4639 are 1898-99, 4674 is an FA Cup tie). Found by probing (4500 = Jan 1895, 4600 = Sep 1897, 4660 = Mar 1900).
All 102 league pages were read. Page text labels the XIs "Starting Lineup" and "Opposition Lineup"; in every page read, Liverpool's XI was recognised by its players (Perkins, Goldie, Dunlop, Raisbeck, Platt, Hughes...) and the other eleven are the opposition.

## Rules applied
Only a printed first name + surname is staged. Left out (initial-only): G Colville, F Lupton, W Scarratt, W Gallacher, R Beveridge, R Murray, WG McWhinnie, JH Reddish, A Smith, W Green, W Cox. Left out (nickname-only forename): Paddy Murray, Paddy Gilhooly, Di Jones, Jock Montgomery, Jock Peddie, Jock Malloch, Jock Rutherford, Jock Cameron, Jocky Wright, Oakey Field, Tinker Whitehouse. Left out: "Jack Cox" in the Derby XI of 25 Dec 1899 (game 4653), the name of a Liverpool winger and absent from that day's Liverpool XI printed on the page: a probable page glitch, not staged. Short forms the page prints as a forename (Billy, Jack, Tommy, Dicky, Teddy, Sandy...) are kept as printed and never merged with the long form.
Reuse: an exact first+last name with exactly one staged/core man in that club's squads (any season) keeps its id; otherwise `first-last-<club>-1865`. Same-name clubs with two staged men (Harry Johnson, Harry Thickett, Ernest Needham at Sheffield United; William Smith at Ardwick; Archie Goodall at Derby) therefore got or reused the club-suffixed id; a dedupe pass for the PM.
Club ids: Glossop = `glossop-north-end`, Manchester City = `ardwick`, Birmingham = `small-heath`, Sheffield Wednesday = `sheffield-wednesday`.

## Files
`people.json` (new men), `seasons/1899-1900|1900-01|1903-04/squads.json` (opposition XIs only, notes list the game pages), `proposed/staging_corrections.json` (placeholder to unverified lifts, `old` read from people.json).

## Gaps and next
- Squads are partial: one match per opponent home and away, so only the men who played those two games.
- Middlesbrough played 1903-04 only (First Division).
- Next: lfchistory 1898-99 (ids around 4603-4639, mixed with 1897-98 blocks near 4600) and 1905-06 onward (4246+); Second Division opponents of other clubs are not met by Liverpool.

## Fold (R-520, 2026-12-04)
- `incoming/R-520/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 147 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 8 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1899-1900/squads.json`: 13 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1900-01/squads.json`: 12 new, 0 identical, 5 differing, 5 squads unioned
- `seasons/1903-04/squads.json`: 0 new, 0 identical, 17 differing, 17 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'joe-bache-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `middlesbrough` differs from the top-level record (top-level kept, sources/notes merged)
