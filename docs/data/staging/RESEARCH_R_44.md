# R-44: births via Wikipedia category pages (lane, 2026-12-01)

Model: Sonnet. Normal fetch tool only (WebFetch on en.wikipedia.org MediaWiki API: `list=categorymembers` with `cmlimit=500` and `cmcontinue` paging, then `prop=extracts&exintro` batches of 20 titles). The fetch tool summarises pages, so every row is matched on the page title plus the extract it returned; birth dates are as that extract stated them.

## Output
- `proposed/staging_corrections.json`: 79 men matched (born, confidence placeholder -> unverified, country where the page states it and it differs). Birthplaces and career notes are in the notes (only a few pages state a birthplace).
- Categories paged to the end: Everton, Sunderland, Hearts, Celtic, Rangers, Third Lanark, Dumbarton, Aston Villa, Stoke City, Burnley, Notts County, West Bromwich Albion, Bolton, Blackburn, Accrington. Blackburn and Bolton: first page only filtered for the staged names. Preston, Wolves, Derby: no staged 1865 placeholder is in those squads (0), nothing to match.
- Year-only births ("1868") are kept as the year; they still lift the placeholder.

## Unsure (not in corrections)
- Everton: `william-seymour-stewart-1865` (1894-95) has two Wikipedia candidates, William Stewart (b. 1868, Everton and Preston) and Alec Stewart (b. 1868, wing half).
- Hearts: `james-fairbairn-1865` vs Jock (John) Fairbairn b. 3 Mar 1871 (first name differs); `adam-fraser-1865` (Hearts 1895-96) vs Adam Fraser b. 1871 (Small Heath Nov 1895 to 1896, Hearts only after); `tom-chambers-1865` page has no birth date; `bob-mccartney-1865` no date; `andrew-foyers-1865` vs Bob (Robert) Foyers b. 22 Jun 1868 (Newcastle).
- Celtic: `patrick-gallacher-1865` / `patrick-gallagher-1865` vs Hugh "Paddy" Gallacher b. 11 May 1870 (Celtic, Leicester Fosse, Preston); first name differs, two staged candidates; `james-davidson-1865` (Celtic 1892-93) vs Jimmy Davidson b. 25 Oct 1873 or Robert Davidson b. 1876, no club years stated; `james-mclaren-1865` and `william-ferguson-1865` pages have no birth date.
- Rangers: `matthew-dickie-1865` staged 1895-96 but the page has his Rangers debut on 15 Aug 1896 (b. 19 Aug 1873); `david-boyd-1865` (Rangers 1893-95) vs David Boyd b. 7 Nov 1870 (extract names Preston only); `archibald-mckenzie-1865` (Rangers 1890-92) probably Archibald Denny McKenzie b. 1 May 1863 (matched to `archie-mckenzie-1865`, Sunderland): the same man or two; `william-gibson-1865` (Rangers 1894-95) probably = `will-gibson-1865` (b. 16 Feb 1868).
- Third Lanark: `robert-mcfarlane-1865` (1889-92) vs Rab Macfarlane b. 1876 (conflicting years); `james-burke`, `hugh-henderson` pages have no birth date.
- Dumbarton: `thomas-keir-1865` vs Leitch Keir b. 22 Jun 1861 (first name differs); `alex-lang-1865` vs Archie Lang c. 1860; `hugh-mair`, `alf-smith`, `daniel-watson`, `james-galbraith`, `robert-johnstone` pages without dates.
- Aston Villa: `jim-paton-1865` (1889-90) vs Daniel Paton b. 3 Dec 1871 (first name differs; Daniel is also staged for Vale of Leven).
- Burnley: John Ashworth, James McConnell, Billy Bowes, James Matthew, Thomas White, William Graham pages have no birth date; `walter-place-1865` has two Wikipedia men (b. 1869 and b. 1872), the staged note says the senior one.
- Notts County: `arthur-locker-1865` vs William Locker b. 16 Feb 1866, born Long Eaton (first name differs; R-01b treated arthur/william Locker as one man).

## Likely same-man pairs (dedupe candidates, not applied)
`richard-boyle-1865` (Everton) = `richard-hill-boyle-1865` (Dumbarton 1890-92); `jimmy-jamieson-1865` (Everton) = `james-jamieson-1865` (Cambuslang); `will-gibson-1865` = `william-gibson-1865`; `robert-ferrier-1865` (Dumbarton) = `bob-ferrier-1865` (Sheffield Wednesday 1894-95); `duncan-mclean-1865` (St Bernard's) = the Everton Duncan McLean; `jack-hendry`/`james-hendry` (Notts / Newton Heath, Alloa) unclear.

## Matches with a doubt (kept, flagged in notes)
`jimmy-jamieson` (Everton years not on the page), `mick-mckeown` (Thomas Michael McKeown; first-name variant), `john-cunningham` (name + Hearts only), `thomas-towie` (page says Irish in the extract; country left as staged), `alec-smith`, `john-h-peddie`, `robert-beveridge`, `james-hartley` (young for the staged season). Country fixes (england to scotland and the reverse) follow each page.

## Gaps
No Wikipedia page or no birth date for most 1888-95 men of these clubs; about 280 placeholders belong to the 18 clubs, 79 were matched. Not reached: Preston, Wolves, Derby (no placeholders), Bolton/Blackburn/WBA second pages (page filter found only the names above).

## Next
1. The remaining categories for St Bernard's, Leith Athletic, Clyde, St Mirren, Hibernian, Dundee, Newton Heath, Ardwick and Burslem Port Vale (placeholders there: 20-60 each) by the same method.
2. Search the Scottish Football Museum / Scottish football sites for the Hearts regulars with no page (Common, Stirling, Moyes, Chambers).
3. A dedupe pass for the likely pairs above.

## Fold (R-44, 2026-12-01)
- `incoming/R-44/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `proposed/staging_corrections.json`: 178 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
