# R-757 research: 1905-06 positions round 2 (D61 G2) and the Scott duplicate

Branch `ws/R-R-757`, 2026-12-04. Output: `proposed/positions_R-757.json` (80 rows, season 1905-06, low), `proposed/dedupe.json` (1 certain row).

## Method
- List by script from origin/research (R-754 was not folded yet: its 192 rows were read from `origin/ws/R-R-754` and excluded): staged 1905-06 squad men, core + staging people, certain dedupe drops removed, no position in any `positions_*.json`, names two staged men share at a club removed, R-754's named rejects removed, an own Wikipedia article among the sources (title holds the surname, no season/list/cup pages): 211 men.
- Each article fetched as raw wikitext (`action=raw`) through the fetch tool, one at a time. Row only where the infobox or lead prints one group of position, the infobox years for the staged club are a RANGE covering 1905-06 (a range ending Y covers the season starting Y-1 only), the name ties (page title or lead) and the birth agrees (year at least). R-749 mapping. No Wikidata. No site was dead.
- Club season pages: none new tried (the remaining time went to articles).

## Result
- Rows per club: rangers 10, bristol-city 9, celtic 9, sunderland 6, bradford-city 6, grimsby-town 5, burnley 4, lincoln-city 4, bury 3, middlesbrough 3, nottingham-forest 3, derby-county 2, wolverhampton-wanderers 2, notts-county 2, gainsborough-trinity 2, hibernian 3 (Rennie, Glen, Breslin), leeds-city 1, west-bromwich-albion 1, leicester-fosse 1, clapton-orient 1, glossop-north-end 1, burton-united 1, stockport-county 1.
- Gate (pack_gate.measure, scratch copy of staging + R-754 rows): 1905-06 men with a position 30.3% -> 38.1%. L1 60 not reached.

## Read and not written
- Defender / midfielder only: C. Morris, Aitken, Agnew, Betteley, Pheasant, Bannister, W. Orr, Garry, Maconnachie.
- Two position groups: Wooldridge, Moffat, Hood, Juggins (infobox and lead differ).
- Years do not cover 1905-06: Hegarty (1905 only), Hardcastle (1905), Ernie Rhodes (1907-), Monteith (Bury to 1905), A. Jones (Middlesbrough to 1905), Blow (Lincoln to 1905), Westwood (Gainsborough 1904-1905), Schofield (no years).
- Birth disagrees: Farquhar, Proudfoot, Gilson, Haig-Brown, Annan, Hilton, Wield, Drain, T. McKenzie (circa 1884). Placeholder birth (1865): Parnell, Singleton, Lavery not written. O'Donnell (no birth printed). Callaghan (redirect).

## Scott (Everton)
`william-scott-1882` and `billy-scott-everton-1865`: the page Billy_Scott_(footballer,_born_1882) shows one goalkeeper, b. 17 May 1882, Everton 1904-1912 (covers 1905-06) and names no other Billy Scott; both ids carry birth 1882-05-17. Certain `dedupe.json` row: keep `william-scott-1882`, drop `billy-scott-everton-1865` (Everton 1905-06 squad).

## Where I stopped
About 120 of the 211 articles are unread. Read: all of derby-county, sunderland, bury, middlesbrough, leeds-city (named ones), nottingham-forest, wolverhampton-wanderers, burnley, west-bromwich-albion, bristol-city, lincoln-city, grimsby-town, notts-county, bradford-city, leicester-fosse, gainsborough-trinity, clapton-orient, glossop, burton-united, stockport, celtic, rangers, and Hibernian down to Breslin. Not started: rest of hibernian (Hagan, Main, Grieve), third-lanark, hearts, aberdeen, dundee, partick, queens-park, st-mirren, motherwell, airdrie, falkirk, morton, kilmarnock, port-glasgow, VfB Leipzig, Pforzheim, and the English article men of chelsea, blackpool, ardwick, aston-villa, everton, arsenal, sheffield-united, liverpool, newton-heath, blackburn. Rebuild the list by script as above, excluding the rows of R-754 and R-757.

## Fold (R-757, 2026-12-04)
- `incoming/R-757/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/positions_R-757.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'william-scott-1882', 'billy-scott-everton-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
