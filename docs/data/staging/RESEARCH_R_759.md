# R-759 research: 1905-06 positions round 3 (D61 G2), the unread own-article men of R-757

Branch `ws/R-R-759`, 2026-12-04. Output: `proposed/positions_R-759.json` (80 rows, season 1905-06, low).

## Method
- R-757 was not on origin/research yet; its rows and RESEARCH.md were read from `origin/ws/R-R-757`. List by script: staged 1905-06 squad men, core + staging people, certain dedupe drops (incl. billy-scott-everton-1865) removed, no `position` in any `positions_*.json` (R-754 on research, R-757 from its branch), own en.wikipedia article among the sources (no season/list/cup pages), names two staged men share at a club removed, R-754/R-757 named rejects removed: 228 men, of which the clubs R-757 had not read (Scottish clubs, VfB Leipzig, Pforzheim, and the English clubs it listed) were read: 129 articles.
- Each article fetched as raw wikitext (`action=raw`) through the fetch tool, one at a time (batches in parallel). Row only where the infobox or lead prints one group of position, the infobox years for the staged club are a RANGE covering 1905-06 (a range ending Y covers the season starting Y-1 only), the name ties (page title, infobox full name or lead; a middle name or "known as" form counts) and the birth agrees. R-749 mapping. No Wikidata. No site was dead.

## Result
- Rows per club: third-lanark 8, heart-of-midlothian 7, royal-arsenal 6, dundee 5, sheffield-united 5, st-mirren 4, queens-park 4, hibernian 3, motherwell 3, kilmarnock 3, partick-thistle 3, aberdeen 3, airdrieonians 3, falkirk 3, aston-villa 3, greenock-morton 2, newton-heath 2, blackpool 2, everton 2, blackburn-rovers 2, and 1 each port-glasgow-athletic, liverpool, chelsea, ardwick, stoke, vfb-leipzig, rangers.
- Gate: see the report line of the lane (pack_gate.measure on a scratch copy).

## Read and not written
- Defender / midfielder only, or two groups: Thomson (Hearts), Chapman, Grieve (Hibernian, midfielder), McIntosh (left back / left half), McLean (Motherwell), Higgins (centre half / right back), H. Low (wing half, forward), Livingstone, Dorsett, Boden, Watson (Chelsea), Carr (left half / left back), G. Smith (Blackburn), Scott (Blackpool, defender), Birket, Anderton (midfielder), Fleming, Gorman, Griffiths (defender), Riso (defender), Hiller (midfielder), Hancock.
- Years do not cover 1905-06: Waugh (Hearts 1906-), J. Campbell (Hibernian 1903-1905), Banks (Kilmarnock 1903-1905), Murray (Liverpool 1904-1905), Henderson (Chelsea 1906-), Duckworth, Bennett, Hancock (1905 only), Swann, Duncan (Airdrieonians no years), Reid, Schneider, Ugi, Uhle (no usable range at VfB Leipzig).
- Birth disagrees: Hagan (staged 1870, article 1879), Simpson (Falkirk, 1886 vs 1885), Mackie (1882 vs 1879), Black (Everton, 1878 vs 1882), Lawrence (Newcastle, 1885 vs 1879), McRoberts (Chelsea, day 12 July vs 29 June), Malloch (infobox 3 Nov, lead 2 Nov).
- Name does not tie: Strang (staged Thomas, article Tom), Macfarlane (Alex vs Alexander, article titled Sandy), Wilf Low (Wilfred vs Wilfrid), Eadie (Philip vs Phillips).
- Not found: James Main (Hibernian; both titles tried returned 404).
- Not read (outside this lane's list): the remaining men of clubs R-757 had already worked (derby, sunderland, ...), which it recorded as finished; Bolton, Preston, West Brom, Stockport men are R-754/R-757 named rejects.

## Where I stopped
All 129 listed articles read; the list is finished except James Main (no article found). The 1905-06 own-article route is exhausted for the staged sources; the rest of the men need a season page or squad table with positions.

## Fold (R-759, 2026-12-04)
- `incoming/R-759/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-759.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
