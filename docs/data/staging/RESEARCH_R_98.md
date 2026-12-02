# R-98 research: wartime football 1915-19 and the 1919-20 resumption (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-98`: 0 errors. Model: Sonnet. Sources: en.wikipedia.org (season, "in English football", Scottish Division One, Leeds City, Port Vale, Arsenal history pages), rsssf.org/tablese/eng16.html (via search snippet only), the Wolverhampton football-and-war blog (Fulham), the Woolwich Arsenal history blog and Sky Sports (1919 vote). All through the fetch tool; no curl. IWM page returned 403: dead, not retried. No squad copied from another season.

## Counts
- era/events.json 23: four regional-league champion events (1915-16 to 1918-19: Lancashire and Midland Section principal and subsidiary winners, London Combination, other leagues, playoffs); guest-player system; deaths of Lintott (1 Jul 1916), Donald Bell (10 Jul 1916), Tull (25 Mar 1918) and a war-dead summary; League expansion to 22 (10 Mar 1919); Arsenal elected (18-8-5-4-3-2-1); Leeds City expelled, Port Vale takes the fixtures (4 Oct 1919), the 17 Oct 1919 auction; West Brom and Tottenham champions with both full 22-club tables; FA Cup final 1920 with both XIs and routes; Scotland (League continues, Cup suspended; champions 1915-16 Celtic, 1916-17 Celtic, 1917-18 Rangers, 1918-19 Celtic, 1919-20 Rangers).
- people.json 10 (Tull, Bell with sourced births; 8 placeholders from the 1920 final XIs); seasons/1919-20/squads.json 2 (Villa and Huddersfield final XIs only, with grounds). Lintott = evelyn-lintott-1883-2, Hardy = sam-hardy-1865, Ducat = andy-ducat-1886, McKenna = john-mckenna-1855 reused.

## Flags
- Arsenal vote: Wikipedia's Arsenal page calls it an AGM; the Woolwich Arsenal blog and Sky Sports say a special meeting on 10 March 1919, Manchester. Vote counts for all seven come from Sky Sports only. The 1919-20 League page says "nine applicants" (seven named). McKenna collusion: unproven, stated so.
- The 1919-20 League page is inconsistent about Chelsea (table 3rd, text 19th and re-elected) and loose about "Leeds United and Cardiff City elected" (not used as fact beyond what the page prints).
- Season-certainty events carry the season start or end, not a sourced day. Leeds City's expulsion day is not sourced (month October; Port Vale from 4 Oct).
- Guest-player rules (who may guest, amateur status July 1915) are not sourced beyond "the guest system"; Fulham 66 players in 40 matches 1916-17 is the only figure.
- Villa 1920 XI: the Villa season page says its headings are mislabelled; XI taken from the match page and matched by position. Wikipedia says the 1920 final was "the first to need extra time"; not repeated (doubtful).
- Tommy Smart may equal herby-smart-1865 (Villa 1913-14); Billy Walker (Villa) kept apart from the Birmingham billy-walker-1865; Sam Taylor / Tom Wilson / Jack Swann new ids.

## Gaps
- Regional-league tables, line-ups and club squads for 1915-19 (season pages for Chelsea, Everton, Liverpool, City, Leeds City would name men; not read). Scottish wartime squads: no source naming a club's men for a season was found, so none staged. Scottish Cup 1919-20 not confirmed. Births of the 8 placeholders. Leeds City's 16 auctioned men (only 4 named). West Brom 1919-20 players and manager.

## Next batch ideas
1. 1915-19 wartime club seasons (Chelsea, Leeds City, Liverpool, Everton, Man City season pages) for guest-heavy squads, with RSSSF Midland and Lancashire tables.
2. Season 1919-20 squads (West Brom, Tottenham, Burnley, Arsenal) and 1920-21 / Third Division formation (Southern League clubs 1920).
3. Scottish 1919-20 Scottish Cup (Kilmarnock) and Scottish clubs' wartime squads.

## Fold (R-98, 2026-12-02)
- `incoming/R-98/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
