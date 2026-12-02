# R-81: births for the placeholders of 19 English clubs, 1888-1904 (lane, 2026-12-02)

Model: Sonnet. Normal fetch tool only (WebFetch on the en.wikipedia.org MediaWiki API; no bot check or refusal met). Method as R-71: `list=categorymembers` ranges (cmlimit=500, `cmstartsortkeyprefix` ranges, continued by prefix) per club category, filtered to the surnames of the staged 1865 placeholders still without a born correction; then `prop=extracts&exintro` in batches of 20. Match = surname + first name or diminutive + the club category.

## Output
- `proposed/staging_corrections.json`: 147 men, 319 rows (born, confidence placeholder -> unverified, country where the page states a different nationality: about 50 Scots/Irish/Welsh staged as england). Birthplace only in the notes where the extract states it. Year-only and month-only births kept as such.
- `proposed/dedupe.json`: 2 pairs (Jasper McLuckie, certain: one page shows Bury and Villa; Johnny Darroch / Jack Darroch, probable).

## Clubs and coverage (placeholders left, of those listed at start)
Villa 37 of 49, Southampton 35 of 42, Tottenham 18 of 24, Sheffield United 11 of 23, Lincoln 14 of 20 (some 1892-93 men), Bury 12 of 18, Derby 12 of 13, Bolton 4 of 7, Forest 6 of 13, Wednesday 5 of 8, Sunderland 2 of 6, Burnley 3 of 11, WBA 1 of 2, Notts County 1 of 13.
Blackburn Rovers and Grimsby Town: no staged 1865 placeholder in their squads (nothing to do). Preston (Hugh Dunn: no page), Wolves (Dunn, Owen, Henderson, Black: no pages, as R-71), Leicester Fosse (only Billy Dorrell's year found; most Fosse men were amateurs with no page).

## Unsure, not applied
- Age under 17 at first staged season: Elijah Allsopp (Notts County, b. 1877; 16 in 1893-94), James Moles (Spurs 1900-01; the Moles page is b. 1884, Birmingham: probably another man), Will Lilley (Sheffield United 1892-93; page b. 1885: wrong man).
- Name differs: Tom Gilson vs Alf Gilson (b. 1881-07-01, Villa), Jim Paton (Villa 1889-90) vs Daniel Paton (b. 1871), Samuel Meston vs Sammy Meston (b. 1902), Bill Crabbe vs John Crabbe (b. 1954).
- Two candidate pages: Walter Place (Burnley, b. 1869 or 1872), Robert Roberts (Lincoln, b. 1864/1865), Harry Howard (Sheffield United: title 1871, text 1875), Tom Pangborn year only.
- Applied with a caveat: John Cowan (Villa; Jimmy Cowan b. 1868 also a Villa man), Bob Hill (Sheffield United; extract names Glentoran/Linfield only), Tommy Bowman (Villa/Southampton, one id), Edgar Chadwick and Alf Common (extract names other clubs, the category is the club link), John Joyce (no clubs in the extract), George Harris (Villa; a second man b. 1875 exists), Jack Pray (nationality not stated, left as staged).
- Pages with no birth date: Bill Allan (no page), Billy Bowes, James Matthew, Tom McLintock, James McConnell, John Ashworth, John Harvey, John Scott (Sunderland), Joe Brady, Samuel Dobson, Walter Hill, William Mellor, Sandy Wallace, Joe French, William Whiting, Robert McDermid, James Kelly, A. Jackson, George Brammer, James Gresham, Charles Coulton, Frank Gardner, Robert Paterson.
- Not reached: category ranges for Notts County (Henfrey, Kerr, King, Mabbott, Sissons, Shepperson, Wilkinson), Lincoln (Shaw, Smallman, Raby, Richardson, Buxton), Burnley 1891-92 men, Leicester Fosse (Rowson, Nuttall, Atter...), Bury 1891-92, Villa 1889-93 men (Hickton, Dickie, Gray, Davis, Ramsay, Burton).

## Gaps
The WebFetch summariser reads only the intro: birthplaces are mostly absent, so every row stays `unverified`.

## Next
1. A second pass for the "not reached" lists above (title lookups with the exact page names).
2. Heritage-site pass (club-history sites) for the men with pages but no date.

## Fold (R-81, 2026-12-02)
- `incoming/R-81/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 318 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'william-mccoll-1865', 'born', '"1865-02-19"')` differs from the top-level record (top-level kept, sources/notes merged)
