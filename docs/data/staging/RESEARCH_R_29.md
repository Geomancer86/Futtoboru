# R-29 research: clubs without records that supplied internationals 1888-92 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-29`: 0 errors (warnings only: small squads, men in two squads, as expected for amateurs).

## Counts
- clubs 7 new: corinthians, old-etonians, oxford-university, cambridge-university, kilmarnock, mossend-swifts, queen-of-the-south-wanderers (en + es history each).
- queens-park (staged by R-26) enriched through `proposed/staging_corrections.json` (notes with grounds, honours, amateur rule; origin) + en/es history. Hampden Park 1884 was already staged.
- grounds 3 new: rugby-park-1877 (Kilmarnock), mossend-park, cresswell-park (Dumfries). Corinthians had no ground in 1888-92.
- squads (capped men only, club taken from the club printed in the R-11 XI notes, matched by cap date + surname + first name): 1888-89 six clubs (Corinthians 8, Queen's Park 5, Oxford 2, Mossend Swifts 1, Queen of the South Wanderers 1, Ulster 1), 1889-90 three (Corinthians 6, Queen's Park 3, Oxford 1), 1890-91 six (Queen's Park 10, Corinthians 7, Cambridge 2, Oxford 2, Kilmarnock 1, Mossend 1), 1891-92 five (Queen's Park 9, Corinthians 7, Kilmarnock 3, Old Etonians 2, Mossend 1). Men already in a staged/core squad of that club are not repeated. 1888-89 staged squads are accepted by the validator.
- Not added to 1888-89 because core already has the club's 1888-89 squad (core read-only): Old Carthusians (Percy and Arthur Walters, Wreford-Brown), Old Westminsters (Moon), Linfield (Peden, McVicker, Christian, Torrans). Wreford-Brown, Oxford/Old Carthusians/Corinthians, 2 Mar 1889: no staged cap note existed, added from the XI text.

## Amateur status (for later game rules)
- **Corinthians**: strictly amateur; constitution forbade any challenge cup or prize; no league, no cup (FA Cup only from 1922-23); friendlies/charity matches, avoided Saturdays, no home ground in these years. Its men also keep their own clubs, so they are in two squads (warnings expected).
- **Queen's Park**: strictly amateur (motto Ludere causa ludendi); declined the Scottish League in 1890 (joined 1900); cups and friendlies only. Old Etonians, Old Carthusians, Old Westminsters, Oxford and Cambridge University: amateur; Old Etonians left the FA Cup after 1892-93 for the Amateur Cup.
- Kilmarnock: not eligible for the Scottish League in 1890 (elected 1895). Queen of the South Wanderers: expelled by the SFA in 1889 for professionalism, dissolved.

## Not done (no capped man in 1888-92 or no source)
- Hibernian (staged by R-26), Broxburn, Battlefield, Pollokshields Athletic, Gordon Highlanders, Notts Rangers: no man of these clubs appears in the R-11 XI notes (only Pollokshields as a place); nothing staged. Casuals, Ulster, Linfield, Notts Rangers, Old Carthusians, Old Westminsters, Swifts already had club records (ulster 1888-89 Watson added; Linfield/Ulster/Old * 1889-92 men already in squads or listed above).
- Places (Oxford, Cambridge, Dumfries, Mossend, Crosshill) not staged: no census/coordinates sourced here. Corinthians and university grounds not found.
- Origins are interpretations where noted. Kilmarnock founding 1868/1869/1872 disputed (1869 staged). Queen of the South Wanderers record = the 1876-89 club of the cap source.

## Sources
Wikipedia pages: Queen's Park F.C., Corinthian F.C., Old Etonians F.C., Oxford University A.F.C., Cambridge University A.F.C., Kilmarnock F.C., Rugby Park, Mossend Swifts F.C., Queen of the South Wanderers F.C.; cap clubs from R-11 (englandfootballonline, londonhearts, RSSSF). Plain fetch tool only.

## Next
1. Partick Thistle, East Stirlingshire, Chester, Kilbirnie, Montrose, Hurlford, Builth club records and capped men (R-11 list).
2. Corinthian tours and grounds (Queen's Club, Crystal Palace) and Oxford/Cambridge grounds.

## Fold (R-29, 2026-12-01)
- `incoming/R-29/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
