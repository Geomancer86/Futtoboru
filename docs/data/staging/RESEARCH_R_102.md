# R-102 research: Irish football 1900-01 to 1919-20 (lane, 2026-12-02)

Validated: `python tools/data/staging.py validate --incoming R-102` -> 0 errors. Built on origin/develop 5abe0b47.

## Counts
events 53 (16 Irish League champions with full tables in the notes, 17 Irish Cup finals/replays plus the 1911-12 split, the New Irish Cup final, 1919-20 expulsion, Gold Cup, wartime suspension, 1919 resumption, club arrivals/exits, Windsor Park, Leinster FA split and FAI), clubs 4 (glenavon, tritonville, st-jamess-gate, kosb-belfast), grounds 3 (windsor-park, mourneview-park, shelbourne-park), people 6 (FAI/Leinster/IFA officers, placeholders), officials 5, en histories 4 clubs. No squads, no new places.

## Sources (all Wikipedia via the fetch tool, no bot checks met)
Irish Cup list and season pages 1907-08, 1911-12, 1912-13, 1917-18, 1919-20, 1920-21; Irish League season pages 1900-01 to 1914-15 and 1919-20 (they cite rsssf.com); Irish Football League, County Antrim Shield, Gold Cup (Northern Ireland), Belfast Celtic, Linfield, Bohemian, Shelbourne, Glenavon, Tritonville, Derry Celtic, St James's Gate, Dublin University, Windsor Park, Leinster FA, FAI. Wikidata SPARQL used for Bill Lacey (b. 24 Sep 1889, Q4909807): already staged as `billy-lacey-1865` (R-79) with that birth, so nothing new.

## Brief premises not borne out
- "Belfast Celtic 1912 withdrawal / 1915 return": no source shows it. Celtic played every league match 1911-12 and 1912-13; in 1912 they won the breakaway New Irish Cup (20 Apr 1912, 2-0 v Glentoran). Their real withdrawal was after 1919-20 (fined and suspended by the IFA after the March 1920 Cup semi-final riot; back in 1924-25). The 1912 event states this.
- The 1911-12 league was not suspended; Bohemians sat out that season (Glenavon in), came back in 1912 with Tritonville.

## Irish League (Pts; 2 for a win; full GF-GA in each champion event)
1900-01 Distillery 16, Glentoran 15, Celtic 10, Cliftonville 10, Linfield 8, Derry Celtic 1 | 1901-02 Linfield 24, Glentoran 21, Distillery 19, Cliftonville 16, Celtic 12, Derry Celtic 12, Ulster 7, St Columb's Court 1 | 1902-03 Distillery 20, Linfield 19, Glentoran 17, Celtic 16, Derry 12, Cliftonville 11, Bohemians 9, Ulster 6 | 1903-04 Linfield 26, Distillery 20, Glentoran 20, Celtic 12, Cliftonville 12, Bohemians 11, Derry 8, KOSB 3 | 1904-05 Glentoran 21 (play-off 3-1 v Celtic 21), Linfield 16, Distillery 15, Cliftonville 13, Shelbourne 13, Derry 7, Bohemians 6 | 1905-06 Cliftonville 19 = Distillery 19 (shared), Linfield 17, Celtic 15, Bohemians 12, Shelbourne 12, Derry 11, Glentoran 7 | 1906-07 Linfield 23, Shelbourne 19, Distillery 16, Cliftonville 14, Bohemians 13, Celtic 11, Glentoran 9, Derry 7 | 1907-08 Linfield 22, Cliftonville 17, Glentoran 17, Distillery 14, Shelbourne 14, Celtic 13, Derry 9, Bohemians 6 | 1908-09 Linfield 21, Glentoran 19, Shelbourne 14, Distillery 13, Bohemians 13, Celtic 10, Cliftonville 10, Derry 8 | 1909-10 Cliftonville 20, Celtic 18, Linfield 15, Distillery 13, Derry 13, Bohemians 11, Glentoran 11, Shelbourne 11 | 1910-11 Linfield 22 (test match 3-2 v Glentoran 22), Celtic 15, Cliftonville 14, Derry 14, Shelbourne 10, Distillery 9, Bohemians 6 | 1911-12 Glentoran 24, Distillery 21, Celtic 20, Linfield 16, Derry 11, Shelbourne 7, Cliftonville 7, Glenavon 6 | 1912-13 (10 clubs) Glentoran 26, Distillery 24, Linfield 23, Glenavon 20, Cliftonville 19, Bohemians 18, Celtic 18, Shelbourne 18, Derry 9, Tritonville 5 | 1913-14 Linfield 24, Glentoran 19, Celtic 17, Distillery 16, Shelbourne 14, Glenavon 10, Bohemians 6, Cliftonville 6 | 1914-15 Celtic 23, Glentoran 21, Linfield 17, Distillery 15, Shelbourne 15, Glenavon 11, Cliftonville 9, Bohemians 1 | 1915-19 no league | 1919-20 Celtic 23, Distillery 20, Glentoran 19, Shelbourne 13, Linfield 12, Glenavon 10, Cliftonville 9, Bohemians 6.
Note: the Irish Football League page counts Distillery's 1905-06 as shared and Cliftonville's "first" title.

## County Antrim Shield (winner, score, runner-up, venue; Wikipedia)
1900-01 Glentoran 2-1 Cliftonville (Myrtlefield) | 1901-02 Glentoran 2-1 Distillery | 1902-03 Distillery 1-1, 4-1 Linfield | 1903-04 Linfield 4-1 Belfast Celtic | 1904-05 Distillery 2-0 Linfield | 1905-06 Linfield 1-1, 2-0 Distillery (replay Windsor Park) | 1906-07 Linfield 2-0 Glentoran | 1907-08 Linfield 3-0 Distillery | 1908-09 Glentoran II 3-0 Cliftonville (Celtic Park) | 1909-10 Belfast Celtic 3-1 Glentoran | 1910-11 Glentoran 2-0 Cliftonville | 1911-12 not held | 1912-13 Linfield 0-0, 0-0, 1-0 aet Cliftonville (Celtic Park, Grosvenor Park, Oval) | 1913-14 Linfield 3-2 Glentoran | 1914-15 Distillery 1-0 Glentoran (Windsor Park) | 1915-16 Glentoran 1-0 Distillery | 1916-17 Linfield 3-0 Glentoran | 1917-18 Glentoran 2-0 Linfield | 1918-19 Distillery 0-0, 1-0 Belfast Celtic | 1919-20 Distillery 0-0, 2-0 Belfast Celtic. Others at Solitude. (Linfield's page says the 1906-07 Shield was its first silverware at Windsor Park.)

## Gold Cup
Began 1911-12 as the New Irish Cup (Belfast Celtic 2-0 Glentoran, 20 Apr 1912), not held 1912-13, revived 1913-14 by the IFA: 1913-14 Distillery (3-2 replay v Shelbourne), 1914-15 Shelbourne 1-0 Linfield, 1915-16 Linfield, 1916-17 Glentoran, 1917-18 Linfield, 1918-19 Linfield (league format), 1919-20 Distillery 3-1 Glentoran.

## Conflicts / unsure
- Windsor Park opening: friendly v Distillery 29 Aug 1905 (Linfield page, ground note) against "v Glentoran" (Windsor Park page); first league match v Glentoran 2 Sep 1905.
- Tritonville founding 1893 (infobox) vs 1912 (category). Derry Celtic exit: "voted out" vs resigned. Tritonville withdrew after one season (1913-14 page) while the 1912-13 page says relegated.
- Dublin University Irish Cup entries "sporadic until 1912-13"; the staged `dublin-university` club untouched. St James's Gate 1912 first round survivor.
- Derry Celtic = staged `st-columbs-hall-celtic` (same club, renamed); no new club made.
- 1905-06 league ordering lists Bohemians above Shelbourne on equal points; 1908-09 Celtic above Cliftonville; 1901-02 Celtic above Derry (rounded ratios). Pts as printed.
- Tritonville: 1912 event stands as "unverified" since election date is only the season start.

## Dead / not reached
- Final XIs, referees (except 1913, 1918, 1921): none on Wikipedia; nifootball.blogspot.com not retried (R-56 found no final posts); the Belfast and District League has no Wikipedia page of its own (404 and lists only winners via Linfield/Celtic pages), 1916-17 winner and tables missing; Belfast City Cup winners not found (page 404). Wikipedia pages 404: Robert Richey, John Lumsden (physician). Dublin University, Leinster Senior Cup winner lists not printed. Irish internationals' clubs are already staged by R-79 (cap notes list the club per match); no season folders for the Irish clubs of 1900-20 exist, so no squad entries were made (only surnames in the finals: Sloan, Lacey, Owens, Hooper, Foye, Stewart, McNeill, McEwan).
- Births: Wikidata checked for Lacey (already staged), Ryder (cricketer, wrong man), Lumsden (unlinked): no new births.

## Next batch ideas
1. Leinster Senior Cup, Leinster Senior League and Irish Intermediate Cup winners 1900-21 and the League of Ireland 1921-22 first season (clubs, grounds, squads).
2. Irish internationals 1900-14 as squad entries for Linfield/Distillery/Cliftonville/Glentoran/Belfast Celtic 1900-01..1914-15 (needs season folders; clubs from R-67/R-79 cap notes).
3. Belfast Charity Cup, City Cup, Belfast and District League 1915-19 tables from nifootball.blogspot.com.

## Fold (R-102, 2026-12-02)
- `incoming/R-102/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 53 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 4 new, 0 identical, 2 differing, 0 squads unioned
- `proposed/officials.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alexander-h-thompson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugh-hegan-1865` differs from the top-level record (top-level kept, sources/notes merged)
