# R-34 research: Hearts 2, londonhearts.com 1888-95 and Wikipedia births (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-34`: 0 errors (warnings only: placeholders, small squads).
Model: Sonnet. Normal fetch tool only (WebFetch of londonhearts.com and en.wikipedia.org, incl. the Wikipedia search/category API); no blocks met.

## Counts
- people.json: 296 new men (1865 placeholders, full names as printed; 234 other name hits reused existing ids of the same club).
- clubs.json: 7 minimal Scottish clubs (dundee, alloa-athletic, east-stirlingshire, raith-rovers, greenock-morton, motherwell, stenhousemuir; founding years from Wikipedia).
- squads (not full squads, only men a page prints): 1888-89 3 clubs, 1889-90 6, 1890-91 9, 1891-92 6, 1892-93 3, 1893-94 13 (Hearts + 12 opponents), 1894-95 17 (Hearts + 16). The validator accepts the season ids `1893-94` and `1894-95`.
- proposed/staging_corrections.json: 24 men, 50 rows (born, confidence placeholder to unverified, country for Atherton/McEleny), all from Wikipedia player pages.
- Pages read: the 112 londonhearts match pages of 1888-89 to 1892-93 that R-26 had not read (all with a game link except the 1890-11-01 walkover 189011012), plus about 100 pages of 1893-94 and 1894-95 (all with a game link except the postponed fixtures).
  Season indexes `/scores/sea/1893-94.html` and `/scores/sea/1894-95.html` work like the older ones.

## Rules used
- A name is reused only when the same club already has a man of that name in a staged or core squad (nickname pairs like Jimmy/James, Willie/William; single-letter middle initials ignored).
  A same-name man at another club gets a new id (`-2`, `-3`...): never merged by name alone. Hearts squads: no entry copied from another season; every man is on a page of that season.
- Surname-only, initial-only and "Team Not Available" entries are skipped. The page's `[n]` appearance counters were stripped.
- English clubs' new men carry the club's country (not sourced; may be Scots).

## Gaps
- No club record, so the men are NOT staged: Boness (Scottish Cup 1 Sep 1888: R Sneddon, G Hunter, R Grant, J Martin, D Burden, G Cowie, A Ballantyne, W Grant, R Lynch, W Campbell), Erin Rovers Bathgate (James Kelly, John Kelly), London Casuals 1892 (initials only), Broxburn Star/Shamrock, Kings Park, Champfleurie, Methlan Park, Bellstane Birds, Mossend Swifts 1894 (surnames only), Wishaw Thistle (surnames), Victoria United, Polton Vale, Dykehead ("Team Not Available"). Most minor friendlies print no opposition line-up at all.
- Many Hearts friendlies list only "R Sneddon", "A Wilson", "AC Stirling", "J Lindsay", "Phimister"/"Fimister" appears as `James Fimister` on the cup page only. Surname-only Hearts entries (Crawford, Williams, Hastie, Cullen, Warburton, Richardson, Wilson, Couper, Robb, Auld) not staged.
- 189011012 (Lochgelly walkover), the postponed 1893-94 Dumbarton league match and three postponed 1894-95 fixtures have no page.
- Births: Wikipedia pages exist for far fewer of the Hearts men than expected; no page found (or no birth date) for: Walter Bell, James Cairns, Jimmy Wood, Peter Wright, Rab Henderson, Ady Tait, George Fairweather, Richard Carruthers, Willie Gibson, Joe Ross, John Waterston, George Goodfellow, Willie Hogg, Tom Wilkie, Bob McLaren, William Nicoll. Tom Chambers' page (Burnley 1892-93, Hearts 1893-96) gives no birth date; John Hill (Hearts 1888-93) only "c. 1860" (already staged as 1860); William Cox's page is a 1901-07 man (not the 1893-95 goalkeeper). Not fetched: the Celtic/Rangers/Everton/Sunderland men beyond the 24 corrected (Joe Cassidy, Nicol Smith, Paddy Gallacher, Neilly Gibson: page not found by title).
- John Divers: Wikipedia has Hibernian 1893-97, Celtic only from 1897, while London Hearts prints him in Celtic XIs of March and May 1894, so no birth applied (conflict, left for a later pass).

## Unsure id pairs (kept apart, possibly one man)
- Same man by Wikipedia, ids still separate (a dedupe pass can merge): `harry-marshall-1865` (Hearts 1892) and `harry-marshall-1865-2` (St Bernards 1891-92); `james-blessington-1865` (Leith 1890-93, Celtic 1892-95) and `james-blessington-1865-2` (Hibernian 1890-91); `jack-earp-1865` (Forest 1890) and `jack-earp-1865-2` (Wednesday 1894).
- Probable: `alexander-mcmahon-1865` (Hibernian 1889-91) = `alexander-mcmahon-1865-2` (Celtic 1893-95), Sandy McMahon, born 16 Oct 1870 (only the Celtic id corrected); `jeremiah-reynolds-1865` vs `jerry-reynolds-1867` (Celtic); `johnny-walker-1865` (Hearts, born 24 Aug 1873) vs `john-walker-1865` (1866) and `john-walker-1865-2`.
- Same name at different clubs (62 pairs, e.g. `william-cox-1865-2` Hearts goalkeeper vs `william-cox-1865`; `john-waterston-1865-2` vs `john-waterston-1865`: Waterston prints for St Bernards 1889-90 and Hearts 1890-95; `thomas-lamb-1865`, `john-bell-1865`: also St Bernards 1889-90 and Hearts 1889-90). Likely the same men for Waterston, Lamb, Bell, George Hogg (St Bernards 1891-92 vs Hearts 1892), Harry Marshall; not merged.
- `peter-meehan-1865-2` (Sunderland 1893): Wikipedia's Peter Meehan (born 28 Feb 1872, Broxburn) was at Hibernian 1893-95 and Sunderland 1895-96, so the 1893 Sunderland man may be another Meehan; no birth applied.
- `kenneth-l-anderson-1865` (Third Lanark 1893) vs `-2` (Queen's Park 1894-95): only the Queen's Park one corrected (born 23 Jul 1875).
- `combe-hall-1865` as printed "Combe Hall" (St Bernards) is the staged `coombe-hall-1865` (spelling) and was reused.
- `david-ellis-1865` (Hearts 1892-93, born 10 Apr 1869) is also in the Mossend Swifts 1891-92 squad of an earlier lane; Wikipedia's Dave Ellis (Mossend Swifts to 1892, Hearts 1892-93) is one man.

## Next batch ideas
1. R-34b: the remaining unread londonhearts seasons 1895-96 onwards (Hearts' own pages are the best Scottish source; same URL pattern `/scores/sea/<YYYY-YY>.html`), and create club records for Boness, Erin Rovers, Broxburn Shamrock, Kings Park (needs a Wikipedia/club-history source for founding years) to stage the men listed above.
2. A Wikipedia births pass for the Celtic, Rangers, Queen's Park, Third Lanark, St Mirren, Dundee and Sunderland men staged by R-26/R-34 (search via `en.wikipedia.org/w/api.php?action=query&list=search`; direct titles like `Joe_Cassidy_(footballer,_born_1871)` often 404).
3. Dedupe pass over the same-man pairs above (use `proposed/dedupe.json`).

## Fold (R-34, 2026-12-01)
- `incoming/R-34/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- `people.json`: 293 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 47 new, 0 identical, 3 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1889-90/squads.json`: 4 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1890-91/squads.json`: 3 new, 0 identical, 6 differing, 6 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 5 differing, 4 squads unioned
- `seasons/1892-93/squads.json`: 1 new, 0 identical, 2 differing, 1 squads unioned
- `seasons/1893-94/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `east-stirlingshire` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-hendry-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-brown-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-brandon-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'abe-hartley-1865', 'born', '"1872-02-08"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'abe-hartley-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'billy-dunlop-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1888-89/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1888-89/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1888-89/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `leith-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `east-stirlingshire` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `leith-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `leith-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `leith-athletic` differs from the top-level record (top-level kept, sources/notes merged)
