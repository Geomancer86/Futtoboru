# R-25: Non-League depth (squads) + census/coordinates for R-08/R-10 places

## Result
- `people.json` 15 new men (3 unverified with a sourced birth year, 12 placeholders b. 1865).
- Squads: 1889-90 (Rotherham Town 2, Leicester Fosse 5, Newcastle West End 1), 1890-91 (Rotherham Town 1), 1891-92 (Rotherham Town 3, Ironopolis 1, Bury 8, Leicester Fosse 2). A man appears only in a season a source places him.
- `proposed/staging_corrections.json`: 35 place rows: 1891 population for 16 places, lat/lon for 9 places (the fold keeps top-level values; the PM applies them).

## Sources that worked
Wikipedia player pages (Arthur Wharton, Bob Herrod, Billy Bridgewater, Ambrose Langley, William McKay), playupliverpool.com
(Lancashire Cup final 23 Apr 1892: full Bury XI; Lancashire Cup final 27 Apr 1889 Accrington v Higher Walton), Leicestershire Football Archive PDFs
(Senior Cup 1889-90 final, FA Cup 1891-92; text extracted with PyMuPDF), Vision of Britain mirror test.visionofbritain.org.uk (unit cube TOT_POP pages; 1911 Table 9), MediaWiki coordinates API.

## Census method notes
- Table 9 (1891 column) gave Darlington, Stockton, Middlesbrough, Rotherham, Bury, Leicester, Swindon, Ipswich (only towns over 50,000 in 1911).
- Smaller towns: Doncaster USD (Ages Table 3); Gainsborough, Luton, Watford, Holywell are civil-parish figures of 1891 Table 2; Bishop Auckland, Leek, Rhyl, Mold are the "10 years earlier" 1891 figure on the 1901 County Report row (1901 boundaries). Parish figures understate the built-up town where the town spilled over (Luton, Watford); each note says parish.
- Not found: Burslem, Higher Walton, South Bank, Birtley, Kidderminster, Shrewsbury, Aldershot, Newtown, Aberystwyth, Ruthin, Builth Wells, Ruabon, Rhos, Rhostyllen, Johnstown, Brymbo, Chirk, Cefn Mawr, Bishop Auckland USD (parish used), Leicester Fosse's Mill Lane. Vision of Britain unit ids are hard to find by search (USD pages exist but are not indexed by name); Newtown search returned the Northumberland parish, not Powys.
- Not reached: R-08 Newton Heath, Small Heath etc. districts (no census units; R-06 gap).

## Gaps (source ceiling)
- Darlington St Augustine's, Newcastle East End, Sunderland Albion, Gainsborough Trinity, Lincoln City, Burton Wanderers, Higher Walton, Blackpool, Middlesbrough: no 1889-92 XI online. Wikipedia club and category pages name no seasons; fchd.info lists no players; national-football-teams.com is behind an Anubis bot check (dead source, not retried); southportcentral.co.uk returned 403 (not retried); playupliverpool.com Rotherham page returned 429 once.
- Higher Walton XI of the 1889 Lancashire Cup final (1888-89, outside the 1889-92 window): Chapman, Ross, Daly, T. Naylor, Spencer, Baldwin, J. Mather, Tom Iddon, Billy Mather, J. Naylor, E. Naylor (surnames/initials only, apart from Iddon and Mather): not staged.
- Surname-only men not staged: Bury Jobson, Spence, Bourn (1892); Sunderland Albion Sawers and McKechnie (1889-90 FA Cup), McLellan (1889 Durham Cup); Leicester Fosse Murdoch, Webb, Perry, Bentley, Thompson, Davis, Flint (1889-91 cups; first names not given).
- Bob Roberts (core bob-roberts-1859) made his Sunderland Albion debut v Preston in "1890": the season (1889-90 or 1890-91) is not stated, so not staged.
- Ironopolis 1893-94 squad (Watts, Elliott, Bach, Seymour, Chatt, Nicholson, Hill, Hughes, McCairns, Coupar, McReddie) is on Wikipedia but outside 1889-92.
- Rotherham Town: Charlie Leatherbarrow joined by Sept 1892 (not 1891-92).

## Unsure id pairs
- `arthur-mccabe-1865` (staged placeholder, Sheffield United 1892-93) = Wikipedia's Arthur McCabe (b. 1871 Sheffield, Rotherham then Sheffield United July 1892): same man, likely; R-01b may fill his birth.
- `luther-pemberton-1864`, `arthur-wilkinson-1865` (Accrington 1888-89) as the Bury players of 1892: by name only. Wikipedia: Pemberton b. 21 Feb 1866 Oswaldtwistle, Wilkinson b. 1868.
- `jack-plant-1871` = the England international Jack Plant (Bury): by name.
- Fosse's "Herrod" (FA Cup 3 Oct 1891) = Bob Herrod, signed Sept 1891 per Wikipedia.
- `william-mckay-1865` (staged, Scotland) = Willie McKay, Newcastle West End 1889.
- `charles-walker-1865-2` is not the Sao Paulo Athletic Charles Walker.

## Next
1. Leicestershire Football Archive "Results & Match Details" PDFs 1889-90, 1890-91, 1891-92 (friendlies, Fosse line-ups; URLs on the season-summary pages /1889-90-season-summary-3/, /1890-91-season-summary-2/, /1891-92-season-summary-3/ and `wp-content/uploads/2026/06/...`) and the Kettering Cup / 1892-93 Midland League PDFs.
2. 1893-94 Ironopolis squad (11 names on Wikipedia) and the 1892-93 Newcastle United/Lincoln City season pages for men who came from East End/Midland clubs; Gainsborough Trinity and Burton Wanderers via Football League 1892-93 season pages (previous clubs on player pages).
3. Vision of Britain USD units for Burslem, Kidderminster, Shrewsbury, Aldershot and the Welsh towns by trying the USD list page `types/status/USD` on the mirror.

## Fold (R-25, 2026-12-01)
- `incoming/R-25/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 35 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
