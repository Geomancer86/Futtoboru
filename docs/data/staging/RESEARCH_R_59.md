# R-59 research: Hearts 1901-02 to 1903-04 via londonhearts, news events, births at 11 clubs (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-59`: 0 errors (warnings only). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org incl. its MediaWiki API); no bot checks or refusals met. Method as R-50 (full names only; an id is reused only when the same club already has that man in a staged or core squad, nickname forms ignored, single-letter initials dropped) and R-49 (category members, cmlimit + cmcontinue, extracts of candidate pages).

## Counts
- Pages read: the three season indexes and every match page with a link: 60 of 60 in 1901-02 (the 21 Dec 1901 Dundee match was postponed, no page), 59 of 59 in 1902-03, 56 of 56 in 1903-04 (175 pages).
- people.json: 338 new men (all at the 1865 placeholder except 52 whose Wikipedia page gives a birth, set on the record, confidence unverified).
- seasons/1901-02/squads.json: 14 clubs (Hearts 27 men, then Celtic, Rangers, St Bernard's, Dundee, Hibernian, Queen's Park, Third Lanark, Morton, Kilmarnock, St Mirren, Leith, Arbroath, Clyde). seasons/1902-03: 16 clubs (Hearts 33; adds Partick Thistle, Port Glasgow, Sheffield United). seasons/1903-04: 17 clubs (Hearts 34; adds Falkirk, Motherwell, Newcastle United). Not full squads: only men a match page prints; no entry copied from another season.
- era/events.json: 12 news-only events, none staged before: Scottish champions Rangers 1901-02, Hibernian 1902-03, Third Lanark 1903-04; Scottish Cup finals 1902 (Hibernian 1-0 Celtic), 1903 (Rangers beat Hearts 2-0 in the second replay, 25 Apr), 1904 (Celtic 3-2 Rangers); FA Cup finals 1902 (Sheffield United, replay 26 Apr), 1903 (Bury 6-0 Derby), 1904 (Manchester City 1-0 Bolton); English champions Sunderland 1901-02, The Wednesday 1902-03 and 1903-04. League title dates are month-only (1 April), as in R-50.
- proposed/staging_corrections.json (plain list): 136 rows for 67 staged men (born, confidence placeholder -> unverified, country england where the page says so: Howes, Lloyd, Whitehouse, Atherton, Woodward). Year-only births kept as the year. Seven further staged men found were already dated by earlier batches (McWattie, Divers, Storrier, Baird, Leiper, Pray, Hughie Wilson): no row.

## Births method
Wikipedia player categories (Heart of Midlothian, Hibernian, St Bernard's [`St_Bernard%27s_F.C._players`], Leith Athletic, Queen's Park, Kilmarnock, Third Lanark A.C., Dundee, Partick Thistle, Greenock Morton, Motherwell) paged with cmlimit=500 + cmcontinue, filtered to the staged surnames, then `prop=extracts&exintro` for the candidates. A man is matched only when surname, first name or diminutive and category membership (the club he is staged at) agree and the birth year fits; extracts that name only other clubs were left alone.

## Same-man id merges done inside R-59 squads (page names both clubs, or the same category pair)
george-mcwattie-1865 (Hibernian/Queen's Park/Hearts), martin-moran-1865, andrew-easton-1865 (Hearts and Leith), davie-baird-1869 (Motherwell), joe-leiper-1873, sandy Main = alex-main-1865 (Hibernian and Motherwell), alex-walker-1865 (Hearts and Motherwell), alex-menzies-1865 (Hearts and Motherwell), george-livingstone-1865 (Hearts, Celtic, Rangers), david-storrier-1865, thomas-henry-atherton-1865, john-pray-1865, leslie-skene-1865 (St Bernard's and Queen's Park), abraham-wales-1865 (Third Lanark and Morton), robert-graham-1865 (Queen's Park and Third Lanark), donald-mccallum-1865, andrew-mcpherson-1865 (Hibernian and Morton), bill-white-1865 (Hearts and Dundee), sandy-macfarlane-1865, john-divers-1865, hughie-wilson-1869, samuel-gilligan-1865, william-lennie-1865.

## Unsure pairs (not merged; for a dedupe pass)
- Staged ids that the pages show to be one man: walter-fairgrieve-1865, -2 and -3 (1874-08-30); george-philip-1865 and george-philip-1865-2 (1878-07-29); william-blair-1865 and -2 (1872-03-11, Morton/Third Lanark); alexander-jack-christie-1865 and -2 (1873-09-28); thomas-henry-atherton-1865 and -2 (1879-01-08, England; the -2 id is the Partick Thistle one; both dated); isaac-begbie-1865 (Leith, dated 1868-06-04) and isaac-begbie-1868; robert-boyd-1865 and robert-boyd-1867; charles-thompson-leckie-1865 and charles-leckie-1865; james-howie-1865 and jimmy-howie-1865; david-willocks-1865 and david-willocks-1871.
- Probably one man, evidence thin: hugh-morgan-1865-3 (Dundee, 1869-09-20) with hugh-morgan-1865 and -2; john-hunter-1865-2 (Hearts, b. 1878-04-06 per the page, which names Hearts in its category) with john-hunter-1865; george-wilson-1865-2 (Hearts, 1883-09-08, Newcastle/Hearts/Everton page) with george-wilson-1865 (St Bernard's); Celtic's Thomas McDermott and Andrew McPherson with the Dundee/Hibernian men of the same name; John Campbell at Hibernian (b. 1877-10-02) is a different man from Third Lanark's (b. 1872-08-19).
- John Hogg (Hearts, 1879-08-25): the page's extract names Middlesbrough only, Hearts is by category.

## Gaps
- Clubs with no staged record, so their printed XIs were not staged: Tottenham Hotspur (Sept 1901 and 2 Jan 1902 World Championship matches), Aberdeen (2), Airdrieonians (2), Cowdenbeath (1: only three full names). Rest of Edinburgh (4 Aug 1902), Bathgate, Dunfermline, Raith Rovers, Middlesbrough, Edinburgh University, Black Watch, Seventeenth Lancers, St Cuthbert's Co-operative, Duns, Ayr (initials only), St Johnstone and the 1903 Hibernian benefit page printed no usable XI.
- Skipped as not full names: surname-only and initial-only entries (T Lambert, Waring, Don, Jamieson, J Reid, McLeod, Greenshields, Smith, Johnstone, Fleming, Cutch, Kemp and so on), RS McColl (every Queen's Park XI), L McDougal, TF Campbell, and nicknames (Fatty Foulke, Nudger Needham, "Jacky' Robertson").
- Births not found for most of the 338 men; Wikipedia pages with no birth date: Bob Brand, Thomas Chambers, Alex McNeill, William McCartney, David Reid, Henry White, William Smith, Robert Clements, John Proudfoot (disambiguation, b. 1874 only), Harry Wilson, Andrew Wilson, Robert Stewart, William Kennedy, Archie Swann, James Eadie, James McGregor, James Templeton, John Wyllie (year only 1884 used), Robert Johnstone, Thomas McKenzie, Robert Barr, James Burke, James Johnston. Not matched: Hugh Morton's page (b. 1902, a different man), Vivian Woodward's id is the St Bernard's guest (Spurs amateur).
- The category listings were read through a summarising fetch tool, so a few pages in long lists may have been missed (Hearts, Hibernian, Third Lanark, Queen's Park and Partick Thistle lists were read in full, filtered by surname).

## Next batch ideas
1. Hearts 1904-05 to 1905-06 by the same method (`/scores/sea/1904-05.html`), plus Celtic, Rangers, Aberdeen, Tottenham as minimal clubs if wanted.
2. Births for the remaining ~800 placeholders at Rangers, Celtic, Clyde, St Mirren, Port Glasgow, Arbroath, Raith, Falkirk and the English clubs (Sheffield United, Newcastle United) via their category pages, using a surname-filtered prompt per page.
3. Dedupe pass for the unsure pairs above and the cross-club same-name pairs (~150).

## Fold (R-59, 2026-12-01)
- `incoming/R-59/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 333 new, 0 identical, 5 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 136 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1901-02/squads.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1902-03/squads.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `john-cameron-1865-5` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-robertson-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-mcdonald-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-campbell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-logan-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
