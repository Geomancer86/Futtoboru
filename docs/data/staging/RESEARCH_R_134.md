# R-134 research: England 1939-46 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-134`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League War Cup, 1941/1942/1943/1945-final, 1944 and 1945 War Cup South final pages, season pages 1940-41 to 1945-46 "in English football", Wartime League, Football League North/South, 1945-46 FA Cup, 1946 FA Cup final, Burnden Park disaster, FC Dynamo Moscow's 1945 tour of the United Kingdom, England results (unofficial matches)), rsssf.org `eng-warvic-intres.html` (Barrie Courtney's Victory & War Time Internationals page: England XIs with clubs, captain, referee, crowd) and the Wikidata SPARQL endpoint (exact en label, footballer). No curl. Dead (404 or no page): rsssf `eng-intres-w`, `eng-intres-unoff`, `eng-warintres`, Wikipedia `1945_Moscow_Dynamo_tour_of_Britain`, `Dynamo_Moscow_tour_of_Britain`, `1945-46_Football_League_North/South`, `List_of_unofficial_England_national_football_team_matches`, `England_national_football_team_results_(unofficial_matches)` is the working list page.

## Counts
- `era/events.json` 63 new: 39 England wartime/Victory internationals 11 Nov 1939 to 24 Aug 1946, each marked UNOFFICIAL, with the full England XI (clubs as at the match), captain, referee, crowd, scorers (news only); 5 wartime champions events 1940-41 to 1944-45 (the 1939-40 winners are the R-126 event, not duplicated); the guest-player context event; War Cup finals 1941 (final + replay), 1942 (two legs + Brentford play-off), 1943 (with North/South finals), 1944 (South final with XIs; final, shared), 1945 (South final and final with XIs); Dynamo tour start + 4 match events (XIs for Chelsea, Cardiff and Arsenal; Rangers XIs not in the text read); League North and League South 1945-46 champions with the full 22-row tables; FA Cup 1945-46 two-legged-tie rule with quarter-finals and semi-finals; the 1946 final with both XIs (positions printed on the page); Burnden Park disaster (9 Mar 1946) and the Moelwyn Hughes report (25 May 1946, Cmd. 6846).
- `people.json` 91 new, every one with a sourced Wikidata birth (QID in sources); `seasons/1945-46/squads.json`: Derby County and Charlton Athletic XIs of the 1946 final (marked XI only).
- Reused ids (not duplicated): about 45 men already staged (Hapgood, Matthews, Lawton, Carter, Mercer, Cullis, Swift, Doherty, Hunt, Fielding, the managers Allison, Buckley, Seed and others).

## Tables checked in code
Both 1945-46 tables: 22 rows, W+D+L = 42, 2W+D = points, descending points: all pass. Totals DO NOT balance as printed on the page: North goals for 1693 v against 1699 (wins 375 = losses 375); South 1758 v 1764 and wins 367 v losses 371. Both fetches (League North page, League South page) returned the same numbers; the events say "not equal as printed". Birmingham City and Aston Villa are level on 61 points; Birmingham first by goal average (2.13 v 1.83), which agrees with the page.

## Conflicts and flags
- 1941 War Cup final first match: 10 May (competition page, attendance 60,000) v 4 May (dedicated page). Event is dated by the replay, 31 May.
- 1945 final attendance 35,000 (competition page) v 38,840 (dedicated page). 1944 South final date 15 April (final page; the competition page leaves it blank).
- 1944-45 League South winners: the Wartime League page says Birmingham City, the season page Tottenham Hotspur; Birmingham won 1945-46 on the league page, so the Wartime League line looks like a slip. 1943-44 League North second championship "Bath City" as printed (looks odd; unconfirmed).
- England v Scotland at Maine Road: RSSSF prints 24/04/1946, the Wikipedia list and the Burnden Park page 24 August 1946; staged 24 Aug 1946 (disaster fund match, GBP 12,000). The two Swiss games of July 1945 are footnoted on both pages as Services XI matches.
- Several crowds differ between RSSSF and Wikipedia (17 Apr 1943 105,000 v 137,363; 22 Apr 1944 133,000 v 132,835; 14 Apr 1945 133,000 v 134,479; 13 Apr 1946 139,468 v 139,642); the RSSSF figure is used and the other noted.
- The War Cup line-up pages print shirt numbers only and have misplaced headings (1942, 1943, 1944 South, 1945 South, 1945 final); each XI was assigned by scorers, captain or manager and the event says so. 1944 final (Charlton v Villa) has no scorers or XIs on any page read.
- Wikidata births with more than one value: Jack Rowley (1918-10-07 or 1920-10-07: year 1920 only), Albert Stubbins (three dates: year 1919 only), Ronnie Dix (already staged), Stan Mortensen also has Wales as a country (England used).
- Club-list test failed but name and club in the match are unique enough (marked in the person's notes): Dally Duncan, Albert Heywood, Cliff Whitelum, George Wardle, Ian Black, George Fisher, Danny Murphy, George Taylor, Joe Smith (Blackpool manager), Bill Murray (Sunderland manager), Arthur Turner (1946 Charlton), Bill Robinson. Review these if a dedupe pass finds another man.
- Not linked to a person (no unique Wikidata match or the club test failed): George Hall (Tottenham), Jimmy Smith (Millwall), Jimmy Lewis, Wally Crook, Jack Martin, Jackie Balmer, Tom Swinburne, Harry Clifton, Tom Pearson, Bernard Harper, Alf Hanson (printed Adolphe Hanson), Les Finch, Billy Elliott, Alexander Roxburgh, Albert Gibbons, George Mason, Bobby Brown (Charlton), Doug Hunt, Thomas Kinsell, Edward Fenton (West Brom, Zurich 1945; not Ted Fenton of West Ham), Willie Savage, Fred Pope, Soviet players, and the other Chelsea, Millwall and Cardiff guests. They appear by name in event notes only.

## Gaps
- 1939-40 regional league tables and the finals of the North Cup, London War Cup, Lancashire War Cup, League West cup finals: no line-ups, mostly not read.
- 1944 final scorers and XIs; 1941, 1942 (positions) and 1944-45 line-ups beyond the finals listed; North finals 1943-45 have scorers on no page.
- Rangers v Dynamo XIs (28 Nov 1945) were not in the page text read; Dynamo's full squad not read.
- The text of the Moelwyn Hughes report itself (only the Wikipedia summary); Burnden Park's capacity.

## Next batch ideas
1. England 1946-47 to 1949-50: the resumed League (Manchester United champions 1947, Portsmouth 1949 and 1950), FA Cup finals 1947-50 with XIs, England official internationals with RSSSF XIs (eng-intres40/50), the 1950 World Cup.
2. Wartime Scotland and Wales: Southern League and Scottish regional leagues, wartime internationals (Scottish and Welsh XIs from the same RSSSF page).
3. The 1945 Services XI and FA tours abroad (Paris, Brussels 1944-45) and clubs lost to bombing (grounds: Stamford Bridge, Highbury, Old Trafford damaged).

## Fold (R-134, 2026-12-02)
- `incoming/R-134/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 91 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945-46/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
