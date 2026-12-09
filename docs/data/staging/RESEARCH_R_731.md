# R-731: 1892-93 short clubs (D61 Q-6 pilot L2 blocker)

Branch ws/R-R-731. 1893-94 has no club under 11 (below11 empty). 1892-93 below11: walsall 4, crewe-alexandra 6, accrington 9, bootle 10, northwich-victoria 10.
Count rule read in `pack_ready.season_report`: a squad man counts when `confidence != placeholder` and `sources` is non-empty; birth is not tested. So new unverified men with a source and a placeholder birth year count.

Method: Wikipedia API CirrusSearch regex over the infobox row (`years = a-b ... clubs = [[Club`, a <= 1892, b >= 1893, 4- and 2-digit end years) for Crewe, Walsall, Accrington, Northwich, Bootle; `rvsection=0` of every hit; Wikipedia "List of Walsall F.C. seasons" top-goalscorer cell. Lead (bold) name and infobox birth as printed; short form vs long form not merged (R-716).

Before -> after (counted on the staged data plus this batch, same rule as pack_ready):
- accrington 9 -> 17 (listed 17)
- bootle 10 -> 12 (William Hughes placeholder -> unverified; Hope Robertson reused)
- northwich-victoria 10 -> 12
- walsall 4 -> 10 (still 1 short of 11)
- crewe-alexandra 6 -> 6 (still 5 short; no printed Crewe 1892-93 man found beyond the staged six)

Reused staged men (only staged man of the exact name, page ties club and years): hope-robertson-1868 (Bootle row `1892`, only League season 1892-93), william-almond-tottenham-hotspur-1865 (Accrington 1892-93; birth, Northwich 1893-94 and Tottenham rows tie), joseph-tonks-1872 (Walsall Town Swifts 1890-94), norman-forsyth-1865 and sammy-holmes-1865 (named in the 1892-93 top-goalscorer cell of List of Walsall F.C. seasons; staged at Walsall 1893-94). Corrections (4 rows): william-shuttleworth-1865 born 1868 + unverified (Accrington 1890-93); william-hughes-1865 born 1865 + unverified (Bootle 1892-93).

New men (11, unverified): Accrington John Charles Ditchfield, John Kay Horne, Joseph Clegg, John Stevenson (b. 1861), Harry Lea, Thomas Lea; Northwich Joseph Hilrick Barr, William Longden; Walsall Charles Richard Shaw, Harry Richard Yates, Joe Turner. Harry Lea, Thomas Lea and Joe Turner print no birth (year 1865 is a placeholder; they count under the rule).
Possible later merges (not merged): charlie-ditchfield-1865-2 / john-charles-ditchfield-1870; joe-clegg-1869 / joseph-clegg-1869; joe-barr-1868 and joe-barr-1865 / joseph-hilrick-barr-1868; billie-hughes-1865 / william-hughes-1865 (both Bootle 1892-93); harry-lea-1865 / harry-lea-accrington-1865; Northwich bob-ramsay-1863 / bob-ramsay-1865 (same squad; if folded, Northwich stays 11).

Checked, not added: Billy Dunn (row `1893` Walsall, table says 1893-94), Robert Smillie, Jimmy Warner, Charlie Leatherbarrow, Joe Lofthouse, David Copeland, Tom Bayley (Walsall 1893-); Arthur Griffin, Arthur Stokes, George Burton, Harry Wood, Jem Bayliss (Walsall to 1892 only); Alf Edge, Willie Almond at Northwich 1893-94; Joseph Sandham, George Clawley, Fred Latham, Harry Simpson, Duncan McDonald (Crewe from 1893); Matthew Gillespie (Accrington 1893-94); James Matthew (Accrington `1892`, staged placeholder at Burnley 1891-92, birth not printed: left).

Sites live: en.wikipedia.org API (search, section 0), footballfacts.co.uk (Walsall, Bootle, Crewe pages: no 1892-93 names for Walsall and Crewe), national-football-teams.com Northwich 1892-93 (Harry Bradshaw only), statscrew.com Walsall roster and statistics 1892 (empty). Not fetched: national-football-teams.com Accrington and Crewe pages (the fetch tool refused the call). Dead list not used.

## Fold (R-731, 2026-12-04)
- `incoming/R-731/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1892-93/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
