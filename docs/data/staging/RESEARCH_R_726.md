# R-726: same-club duplicate ids in the 1892-93 / 1893-94 pilot squads (D31, D61 Q-5)

Branch `ws/R-R-726`, 2026-12-04. Method: a script listed every pair of staged ids in one club's 1892-93 or 1893-94 squad (core + staging people) whose surname matches and whose first names are equal or a short/long form (Tom/Thomas, Jack/John, Joe/Joseph...): 48 pairs, 4 already had a row (Devey certain, Russell/McLintock probable). The other 44 were read against the man's own Wikipedia article, the club season page or a club all-time table. A row is `certain` only where the page prints ONE man of that name at that club covering the season.

## Merged (certain, 39 rows) - keep id, drops
Osborne (Notts County): archie-osborne-1869 <- 1868. Bruce (Notts County): daniel-bruce-1865 <- daniel-bruce-1870 (Daniel Rodger Bruce, Notts 1892-95; 1870 id is a wrong Wikidata birth for the same article). Chatt (Villa), Banks (WBA), Fred Davis, Joe Powell, Gavin Crawford (Arsenal), Mettam, Chadburn (Lincoln; page infobox 1894, text debut Sept 1893), Livingstone (Burnley), Donaldson (Newton Heath), Tom Brandon (Sheffield Wed 1892-93 and Blackburn 1893-94, ids thomas-brandon-1869 and -1869-2 <- tom-brandon-1867), Johnny McMillan (Derby; chains with existing john-mcmillan rows, PM check), Whitehouse (Grimsby), Weir (Bolton), Teddy May (Burton Swifts), Harry Wood (Wolves), Holmes, Gordon, Ross (Preston), Hodgetts (Villa), Waddell (Queen's Park; page gives no club years, caps 1891-95), Dale (Sunderland), Parry, Williams, Jack Bell, Stewart (Everton 1893-94 season page prints one Stewart and one Bell/Williams/Parry), Lilley, Hammond, Howell (Sheffield United), Kelso (Everton), Campbell (Sunderland), Buchanan (Burnley), Cox (Derby: page John Davies Cox b. 31 Dec 1870; the 1867 id came from his 1892 England cap rows), Turner (Bolton), Brady (Sheffield Wed), Ramsay (Northwich 1892-93, Port Vale 1893-94), Joe Dewey (Burton Swifts: footballfacts all-time table prints one Dewey 1892-94).

## Probable (3 rows, not applied without --probable)
- Cullen (Celtic): joe-cullen-1868 v joseph-cullen-1865; no page readable (Wikipedia Joe Cullen 404, Celtic players list too long).
- Baker (Stoke): charles-baker-1870 v charlie-baker-1865; page Charles Henry Baker b. 1867, Stoke 1889-91 and 1893-94, Wolves 1891-93: 1892-93 not Stoke on the page, and the kept id's 1870-02-10 birth conflicts with the page.
- Alex Smith (St Mirren): no page for either id.

## Kept apart (no row)
- Russell (Preston 1892-93): david-russel-1863 is David Kennedy Russell (page: Nottingham Forest 1890-92, Ardwick 1892-94, not Preston) and davie-russell-1871 is Davie Russell (page: Preston 1892-93, Hearts 1890-92, 1893-96): two men; the staged david-russel-1863 Preston 1892-93 and 1893-94 entry looks wrong (a squad error, not a duplicate). davie-russell-1865-3 (Preston 1893-94) stays the existing probable.
- Jack Bell at Renton: the page has Dumbarton 1888-93 then Everton 1892-98, no Renton; jack-bell-1868 staged at Renton 1892-93 looks wrong, john-bell-1865-3 (Renton 1893-94) stays.
- McLintock (Burnley): existing probable row, no new page.
- Same surname, different first names (Gillespie, Hill, Lilley/Will, Henderson, Hogg, McQueen, Stewart, Anderson, Brandon/Harry, Darroch, Hughes...): different men, not touched.

## Positions and evidence
- `proposed/positions_R-726.json`: 51 rows (48 new from the man's own page = low, Everton 1893-94 season page table = medium; 3 moved from a dropped id's R-723 row). Positions left out where the page names no single one (Crawford, Chadburn, Weir, Waddell, Dewey, Kelso at Everton: mixed).
- `proposed/evidence_R-726.json`: 3 evidence rows moved from dropped ids to the kept id.

## Pilot gate (scratch copy: staging as is vs staging + R-726 dedupe applied + positions)
- G2 men with a position: 1892-93 37.8 -> 41.3%, 1893-94 34.0 -> 41.1%.
- G2 placeholder men: 1892-93 20.9 -> 21.0%, 1893-94 27.1 -> 27.9% (the merges remove men with real births from the denominator, so the share rises a little; the count of placeholder men does not).

## Dead / not used
Wikipedia Joe Cullen (404), Johnny_McMillan_(footballer) (404, the Johnny_McMillan page worked), 1893-94 Burnley season page (404), List_of_Everton_F.C._players_(25-99) (404).

## Fold (R-726, 2026-12-04)
- `incoming/R-726/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 42 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/evidence_R-726.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-726.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
