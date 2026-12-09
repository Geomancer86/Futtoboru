# R-458: player moves 1893-98 (lane, 2026-12-03)

Method of R-434/R-437: Wikipedia player articles (fetch tool; infobox spans give the single season boundary year, text gives a printed month), Blue Correspondent (bluecorrespondent.co.uk/<season>/<month><year>.html; season folder = the season the month falls in). Nothing inferred: `date` is the printed month (`YYYY-MM`) or the boundary year. Each move sits on the arriving club's squad of the season in which the staged squad already holds the man; incoming rows carry only `moves` (empty `players`), the fold unions them.

Existing moves before this lane: 1893-94 1 (Smillie), 1894-95 to 1897-98 0. Added: 1893-94 8, 1894-95 17, 1895-96 15, 1896-97 15, 1897-98 6 = 61 moves.

## Conflicts and cautions
- 10 staged men carry the 1865 placeholder while Wikipedia gives another birth year (Haynes 1873, Jack Reynolds 1869, Rowan 1867, Draycott 1869, Stott 1870, Flewitt 1872, Goldie 1874, Clawley 1875, Beats 1871, Neil 1875); the club path in staging matches the article in each case, so the move is staged on the existing id; the birth is not changed here (named in each squad row's notes). Identity of these ids with the articles rests on the club path, not on the name alone: worth a birth-fix batch.
- Haynes to Wolves is February 1893 (season 1892-93), placed on the 1893-94 Wolves squad that holds him.
- Not staged (ambiguous or no clean boundary): Jerry Reynolds (Celtic/Burnley years unclear), Tom McInnes Notts County to Third Lanark (1892 Rangers spell between), Turnbull (Bolton 1895 between Burnley and Blackburn), McVean (Burnley 1897 between Liverpool and Dundee), Meredith (Wrexham/Chirk 1894 between Northwich and Man City), Davie Russell (article puts Hearts to 1898), Bob Blyth (garbled infobox), Jack Reynolds Celtic to Southampton 1898 (year only). Don Lees to Darwen 1895 is staged on the infobox boundary although Barnsley St Peter's is listed between without years (noted).
- Everton Chronicles (June 1895, June 1896): Geary to Liverpool "it is said" for 60 pounds (Lancashire Evening Post 22 Jun 1895; Wikipedia says signed May 1895, kept); Hillman and Kelso Everton to Dundee June 1896 (Dundee Courier 5 Jun 1896) not staged: not in the staged Dundee 1896-97 squad. Other Blue Correspondent months tried (May/June 1894, June 1897) answered 404.
- 404 on Wikipedia guesses (disambiguated titles needed): Alec Stewart, Tom Brandon, Billy Egan, Harry Boyd, Bob Hill, Jimmy Hartley, Bernard Battles, Tom Bayley, Jimmy Turner, Harry Edwards; Jimmy Millar is a disambiguation page.

## Next
1. Wikipedia articles under disambiguated titles for the 404 list above; Scottish-club men (Dundee, Rangers, Celtic) 1896-98.
2. Birth fixes for the placeholder men listed above (proposed corrections with article source).

## Fold (R-458, 2026-12-03)
- `incoming/R-458/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 8 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 13 differing, 0 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 12 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 11 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 5 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `southampton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `gainsborough-trinity` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `southampton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `millwall-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `southampton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `southampton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
