# R-67 research: Home Championship 1900-01 to 1905-06, births for the R-61 placeholders (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-67`: 0 errors (warnings only, from the existing pack).
Built on origin/develop d6ed7fc2.

## Counts
- era/events: 37 news-only events (`press-<year>-<home>-v-<away>`, kind authority/press, scope = the two countries): 36 matches of the six championships plus the voided Ibrox match of 5 Apr 1902 (`press-1902-scotland-v-england-ibrox-void`).
  Each has date, venue, score, attendance, referee, scorers, both XIs with clubs where a source printed them, and a "Sources differ" note where attendance, referee, scorers, XIs or score disagree.
  The Ibrox event carries the disaster (25 dead, some reports 26, over 500 injured, West Tribune collapse, match suspended at 51 minutes) and the replay note: 3 May 1902 at Villa Park, England 2-2 Scotland, which decided the title; the 1-1 is not counted and no caps came from it. No XI of the Ibrox match is printed in any reachable source.
- people: 258 distinct capped men in the XIs (748 cap rows); 132 reused (core + staging), 126 new men (`<name>-<born year>`, 102 with a sourced birth, 24 with the 1865 placeholder). England, Scotland, Wales and Ireland.
- seasons squads: capped men added only where the club AND the season exist in staging: 1900-01 7 clubs, 1901-02 5, 1902-03 8, 1903-04 9 (1904-05 and 1905-06 have no squad files; English and Welsh clubs mostly have no squad entry, so their men are only on person records).
- `proposed/staging_corrections.json` (plain list): 272 rows. Person notes = old note + `R-67: <team> caps in the Home Championship 1900-01 to 1905-06 (n): date v opponent (ground) for club; ...`, plus `born` / `confidence` rows for the placeholder births. `proposed/core_corrections.json`: 4 rows (core men only get the cap note; core is read-only).
- Births for the R-61 placeholders: 48 of the 91 (sourced; confidence placeholder -> unverified, born corrected). 4 more placeholders met in the XIs got births too (arthur-capes-1865, george-hedley-1865, tom-holford-1865, william-anderson-1865).

## Sources that worked (normal fetch tool only)
- Wikipedia `YYYY-YY British Home Championship` pages (small-model summary): dates, venues, scores, scorers, attendance, referee.
- londonhearts.com `scotland/games/YYYYMMDD.html` for all 18 Scotland matches of the six seasons (both XIs with clubs). The page for 5 Apr 1902 (Ibrox) holds no data.
- englandstats.com `matches.php?mid=71..88` (18 England matches: England XI with clubs, opponent names, attendance, referee; Irish and Welsh sides without clubs).
- Welsh Soccer Archive `welshsoccerarchive.co.uk/international_details.php?id=67..84` (all 18 Wales matches: Wales XI with clubs, referee, attendance).
- NI Statistics blog (nifootball.blogspot.com): match posts from the "Northern Ireland full international" index (Ireland v Wales): only 22 Feb 1902 and 2 Apr 1906 print XIs; and the player profiles (index pages per letter) for births: 63 Irish profiles read.
- Wikipedia (MediaWiki API `generator=search` / `titles=` with `prop=extracts`) for births of English, Scottish and Welsh men (about 100 pages).

## Dead or refused (not retried, not circumvented)
- englandfootballonline.com (ECONNRESET), 11v11.com, englishfootballleaguetables.co.uk and national-football-teams.com were not used (dead per the brief). A search snippet for 11v11 pages was not followed.
- `www.welsh-soccer-archive.com` does not resolve; the archive is `welshsoccerarchive.co.uk`.

## Gaps and conflicts
- Irish XIs missing in every reachable source for Ireland v Wales 23 Mar 1901, 28 Mar 1903, 21 Mar 1904 and 8 Apr 1905 (Welsh XIs with clubs are staged); the Irish men of the six England matches have names only (no club in englandstats; the NI blog lists no XIs).
- Item (3), the four missing Irish XIs of 1894-97 (Wales v Ireland 24 Feb 1894, Ireland v Wales 16 Mar 1895, Wales v Ireland 29 Feb 1896, Ireland v Wales 6 Mar 1897): not found. The NI Statistics match posts print only the captain (S. Torrans; T. H. Jordan; O. M. Stanfield; J. Ponsonby) and header data (Swansea St Helen's 7,000 referee Campbell; Solitude 6,000 referee Jope; Acton Park Wrexham 3,000 referee Cooper; Solitude 10,000 referee Robertson), plus three Welsh names with clubs for 1895 (Parry, Chapman Newtown, Edwards Oswestry). A search snippet named six Irish men of 24 Feb 1894 from a page behind a bot check (not used). Nothing staged.
- Source conflicts are in each event's "Sources differ" note. Notable: Wales v England 18 Mar 1901 (englandstats has Billy Meredith, the archive John Owen Jones), Wales v England 29 Feb 1904 (the archive header text says 2-0, Wikipedia and englandstats 2-2: 2-2 staged), Scotland v Ireland 23 Feb 1901 (goal credits), referee 28 Mar 1903 (Robertson per the archive, Kirkham per Wikipedia).
- Names: London Hearts prints "Maurice Joseph Connor" for the Brentford forward; englandstats and the NI blog say Michael Joseph O'Connor (staged `michael-joseph-oconnor-1877`). The Irish "Neeley Murphy" is John Cornelius Murphy (blog). Harry Johnson (Sheffield United) and William Harrison Johnson are one man: reused `harry-johnson-1876`; the placeholder `william-johnson-1865` is probably a duplicate.

## Births (item 2)
48 of the 91 R-61 placeholders now have a sourced birth (corrections, `born` + confidence): the NI profiles gave the Irish men (Clugston 1869-08-11, Small 1867-07-07, R. Torrans 1866-11-26, T. Scott 1873-08-09, Burnett 1871-10-13, W. K. Gibson 1876-10-01 born Glasgow, Barron, T. Gordon, H. Gordon, McKee, Sherrard, Jordan, Ponsonby 1876-05 born Dumbarton, L. Scott, Baird, Miskelly (the "Kelly" of 1896, 1870-12-01), Morrogh, J. and J. Pyper, Darling, McCashin, McShane, Maginnis, Kearns, Reilly, W. Anderson ...); Wikipedia gave Welsh men (Edwin James, Vaughan, Matthias, Price White, Darvell, T. J. Thomas, Lockley, C. Thomas, F. Kelly, Trainer, Pryce-Jones, Townsend, Rea, Brookes, Bartley, W. Butler, Sam Meredith) and Foyers, Barker, William Watson (name-only match, low confidence).
Still without birth (43): adam-turner (c.1875), bill-nock, charles-morris (Chirk, Derby County), charlie-richards, david-davies, david-pugh, edward-morris, geoffrey-wilson, george-hall, george-richards, george-sheehan, george-williams, harold-bowdler, j-lyttle, jack-butler, jack-jones (John Leonard Jones, Tottenham), jack-waring, jack-wattie, james-thompson, jim-edwards, joe-mcallen, john-edwards-1865-2, john-evans, john-fitzpatrick, john-garner, john-hanna, john-morris, john-taylor, matt-scott, oliver-taylor, patrick-callaghan, patrick-mcauley, ralph-jones, sam-brookes (the staged `sam-brookes-1865` is a second record next to `samuel-brookes`: not matched, wikipedia has Samuel Brookes b 1879-10-26 - unsure pair), samuel-swan, thomas-foreman, thomas-mcclatchey, thomas-parry (Tom Parry, brother of Maurice, no date on his page), thomas-worthington, tom-buckland, tom-chapman, william-harrison, william-parry. The NI profiles of Waring, Wattie, Hanna, Swan, Foreman, McClatchey, Lyttle, Thompson, McAuley, Fitzpatrick, Cunningham, Sheehan, McAllen and George Hall state no birth date; Wikipedia has no page (or a disambiguation page only) for most of the Welsh amateurs.
Also: the 24 new men without a birth (Iremonger, Day, Andrew Hunter, McMillan, McIlroy, J. E. Scott, J. Maxwell, Sherry (disputed 1876 or c.1886), J. Smith, Lindsay, L. Wilson, Fitchie, Oliver, Billy Davies, Hugh Jones, J. Roberts, John Owen Jones, J. R. Lewis, J. T. Morgan, Owens, the two Evans, Thomas Davies, W. H. Matthews).

## Unsure id pairs (reused by name + club + country; check before promotion)
- Resolved by tier: 27 men by an earlier cap note ("<team> caps"), 55 by the club's squad in staging, 42 by name and country only (list in the fold; e.g. Tom Baddeley, Vivian Woodward, Jimmy Settle, Walter Abbott, Johnny Darling, Hughie Maginnis, Bobby Templeton, Sandy Brown, Grenville Morris, Sam Meredith).
- Two staged ids per man left unresolved: Bernard Battles (`bernard-battles-1865` used, duplicates `barney-battles-1865`/`-2`), Tom Niblo (`tommy-niblo-1865` used, duplicate `tom-niblo-1865`), Albert Wilkes (new `albert-wilkes-1875`; staging has `tom-wilkes-1874`, a goalkeeper with the same birth day 19 May: probably a different man with the same date), Edward Hughes (`edward-hughes-1865` is reused for Ted Hughes of Tottenham; its birth 1868 is probably wrong and is not corrected here), William/Billy Jones of Bristol City (new, the staged `w-jones-1865` was not taken), George Davis of Derby (new; staging has two Villa Davises).
- Scotland's John Campbell of Rangers is `johnny-campbell-1865` (Rangers squads); `john-campbell-1865-2` (Hibernian, born 1877-10-02) may be the same man. R-61 gave `john-campbell-1872` caps for Rangers in 1899 as well as Celtic caps; the Celtic man is `john-campbell-1872`.
- Irish James Campbell reuses `james-campbell-1869` (R-61 conflated the Kilmarnock man and the Cliftonville man; birth 1869-03 is probably the Scot).
- Welsh men: `jack-jones-1865` is the Sheffield United/Tottenham John Leonard Jones; John Owen Jones (Bangor) and John Love Jones (Stoke) are new ids.

## Next batch ideas
1. Home Championship 1906-07 to 1913-14 (same method; englandstats mid 89 on, londonhearts, Welsh archive id 85 on, NI blog posts 075 on).
2. Births for the 43 R-61 placeholders and the 24 new men still without one from Welsh newspapers (Welsh Newspapers Online) or the Welsh Soccer Archive player pages (not fetched here), and for the many staged Scottish and English placeholders in the XIs (Quinn, McMenemy, Howie, McWilliam, Templeton, Walker and others).
3. Dedupe pass over the Battles/Niblo/Hughes/Campbell/Johnson pairs listed above (`proposed/dedupe.json`).

## Fold (R-67, 2026-12-01)
- `incoming/R-67/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 124 new, 0 identical, 2 differing, 0 squads unioned
- `proposed/core_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 272 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/squads.json`: 0 new, 0 identical, 7 differing, 4 squads unioned
- `seasons/1901-02/squads.json`: 0 new, 0 identical, 5 differing, 2 squads unioned
- `seasons/1902-03/squads.json`: 0 new, 0 identical, 8 differing, 4 squads unioned
- `seasons/1903-04/squads.json`: 0 new, 0 identical, 9 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `harold-hardman-1882` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `herbert-smith-1877` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
