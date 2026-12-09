# R-09 research: Scotland + Ireland squads, 1890-91 and 1891-92 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-09`: 0 errors (warnings only: placeholders, small squads).

## Counts
- people 180 new (25 with a sourced birth year or date, 155 placeholders with the 1865 estimate); no new clubs, grounds, places or events.
- squads: 1890-91 12 entries, 1891-92 13 entries (25 club-seasons): Hearts, Celtic, Third Lanark, St Mirren, Abercorn, Vale of Leven,
  Cambuslang (both seasons); Cowlairs 1890-91; Renton, Clyde, Leith Athletic 1891-92; Linfield, Distillery, Ulster (both seasons);
  Glentoran 1890-91. Squad sizes are the men a source places there, not full squads (3 to 21 men each).
- existing staged/core men reused, not duplicated: dan-doyle-1864, alec-brady-1865, neil-mccallum-1868, willie-groves-1865, john-mcpherson-1863,
  andrew-hannah-1864, andrew-whitelaw-1865, claude-lambie-1868, alex-lochhead-1863, john-lindsay-1862, jack-reynolds-1865, john-mcvicker-1868,
  and the core Linfield men samuel-torrans-1869, george-gaffikin-1868, william-dalton-1864, jack-peden-1863.
- `proposed/staging_corrections.json`: 1 entry (john-mcpherson-1863 born 1863-02-28 -> 1863-03-01, his Wikipedia page; the staged date came from
  national-football-teams.com).

## Sources that worked
- **London Hearts Supporters Club match pages** `https://londonhearts.com/scores/games/<YYYYMMDD>1.html` (date list at
  `/scores/a1890/heartofmidlothian1891.htm` and `/scores/allg/heartofmidlothian1892.htm`): every Hearts game of the two seasons prints both
  line-ups with full names (a bracketed number after a name is the page's own count, dropped). This is the main source for Hearts and for the
  opposition of every League club that met Hearts (Celtic, 3rd Lanark, St Mirren, Abercorn, Vale of Leven, Cambuslang, Cowlairs, Renton,
  Clyde, Leith Athletic). Surname-only or initial-only entries (Hastie, Fowler, Sinclair, Faulds, A Wilson...) were skipped. About 60 pages read.
- Wikipedia: the 1891 and 1892 Scottish Cup final pages (Hearts and Celtic line-ups), the Hearts, Celtic and Third Lanark players lists (career
  spans), category pages for Renton and Vale of Leven, and each notable man's own page for birth date and place.
- Wikipedia player pages for the Irish men (Stanfield, Crone, Forbes, Taggart, Reynolds, McVicker, Torrans, Gaffikin, Dalton, Peden); the
  Northern Ireland internationals list gave names to look up (clubs came from the players' own pages).

## Dead ends (not retried)
- national-football-teams.com: not used (bot check, as told). Search-engine snippets that quoted it were not cited.
- thecelticwiki.com: every page returns 403 to the fetch tool, so only what a search result quoted was used (Joe Cullen's birth date; the 1890
  Celtic line-up was cross-checked on the London Hearts pages instead).
- Wikipedia club season pages and the Irish Cup 1890-91/1891-92 pages name no players beyond goalscorers' surnames; Irish Cup final line-ups,
  Irish Cup semi-finals and the 1890-92 Ireland international line-ups are not online in the sources reachable (nifootball.blogspot.com lists the
  Welsh side but not the Irish one; the 7 Feb and 7 Mar 1891 posts name only the captain A. Crawford).
- fitbastats, scottishsporthistory, Linfield and Distillery history pages: not reached (no hit in search).
- londonhearts.com `/scores/allg/` index: 403. 1890-91 and 1891-92 index pages for Hearts worked.

## Gaps
- No squad at all for Cliftonville, Oldpark, Milford, Clarence, Belfast YMCA, Lancashire Fusiliers, St Bernard's (no sourced man for those
  seasons). Wikipedia places James Wilton at Cliftonville only in 1889-90 and William Kennedy Gibson from 1892.
- Linfield has four men a season (cup-final scorers Hill, R Torrans and others are surname-only); Distillery 3-4; Ulster 1-2; Glentoran 1.
  Alex Crawford, Dave Brisby, Bob McIlvenny, Billy Galbraith, Joe Loyal, Jack Clugston, Willie Gordon, Thanny McKeown, Sam Johnston II (Irish
  internationals 1890-92) have no Wikipedia page that gives club and years, so they are not staged.
- Renton 1890-91 not staged (record expunged; no line-up source). Cowlairs and Third Lanark thin; St Bernard's none (not met by Hearts in the League).
- Births: only men with their own Wikipedia page got a date; the other 155 are placeholders (id year 1865). First names are as printed on the
  match pages ("Jimmy", "Jock", "Davie" kept; full first names where the page gives them).
- Positions are not staged (the pages give shirt numbers only, which are not reliable slots in 1890-91).

## Unsure id pairs / flags
- `robert-mcfarlane-1865` (Third Lanark) vs `robert-mcfarlane-1865-2` (St Mirren): same name; kept apart.
- `andrew-johnstone-1865`: Third Lanark 1890-91 and Clyde 1891-92 may be two men.
- `bob-brand-1865-2` (Hearts Jan 1892) vs core `bob-brand-1865` (Accrington 1888-89): maybe one man.
- `william-johnstone-1864`: the 1891-92 page prints "William Johnston"; taken as William Johnstone (Wikipedia list: Third Lanark 1884-94).
- `davie-russell-1871`: the Wikipedia article gives Broxburn 1890-92 and Hearts from 1892, but the London Hearts pages put a Davie Russell in
  Hearts' 1890-91 line-ups and the Hearts list says 1890-96; one man assumed (born 1871-01-09, Shotts).
- `john-lindsay-1862`: Renton's John A Lindsay (1891-92 pages) matched to the staged Accrington man; the Renton category has a John Lindsay b. 1862.
- `thomas-mcinnes-1865` (Clyde) vs staged `tom-mcinnes-1869` (Notts County): not established; `allan-maxwell-1865` (Cambuslang) vs
  `alan-maxwell-1865` (Everton 1891-92): kept apart; `tom-nicol` (Burnley) vs `thomas-nicol-1865` (Abercorn): kept apart.
- `willie-groves-1865` is staged as West Bromwich Albion 1891-92 (a placeholder id); the London Hearts page puts a William Groves at Celtic in
  August 1890, and Wikipedia's Celtic spans are 1889-92: the WBA squad entry may be a different or misplaced man (not changed here).
- Celtic 1890-91 and Mick McKeown, James McLaren, Michael Dunbar, Bernard Crossan, James Bell, James Boyle, Patrick Gallacher have no birth
  found (no Wikipedia page by the titles tried): placeholders.

## Next batches (ideas)
1. Celtic and Hearts player pages by Wikipedia title discovery (search each placeholder) and `thecelticwiki` once it is reachable, to fill the 155 births.
2. londonhearts.com also holds Scottish Cup, Charity Cup and friendly line-ups: Hearts' 1889-90 and 1892-93 seasons would give the same
   opposition rosters for those years (Dumbarton, Rangers and Third Lanark also fill from the pages for 1890-92).
3. Irish squads: `nifootball.blogspot.com` match posts for Linfield/Cliftonville cup finals and Irish League club pages (Linfield, Distillery
   club histories) once a reachable source with line-ups is found; Belfast Charity Cup pages.

## Fold (R-09, 2026-12-01)
- `incoming/R-09/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 180 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
