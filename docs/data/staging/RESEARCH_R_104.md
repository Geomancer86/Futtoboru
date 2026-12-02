# R-104 research: England 1920-21 to 1922-23, the Third Division and its split (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-104`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1920-21, 1921-22, 1922-23; FA Cup final pages 1921-23; Wembley Stadium (1923); club and season pages), and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool) for births. No curl, no bot check met, national-football-teams.com not used. No squad copied from another season. 404 pages: 1920-21 Crystal Palace, 1921-22 Stockport County, 1922-23 Bristol City season pages (not retried).

## Counts
- era/events.json 18: the Third Division formed (1920), Third Division North formed (1921, the 18 northern newcomers with their previous leagues), 12 champion events (First, Second, Third/North/South Division 1920-21 to 1922-23, each with the FULL table as printed, W-D-L GF-GA Pts; every table checked internally: W+D+L = games, 2W+D = points), Burnley with the 30-match unbeaten run (ended 26 Mar 1921 at Manchester City; title clinched 23 Apr 1921 at Everton), Stalybridge Celtic's resignation (1923), FA Cup finals 1921 (Tottenham 1-0 Wolves), 1922 (Huddersfield 1-0 Preston, the penalty), 1923 (Bolton 2-0 West Ham, the White Horse Final) with both XIs and routes, and the opening of Wembley (28 Apr 1923).
- clubs.json 16 (Accrington Stanley, Ashington, Durham City, Wigan Borough, Tranmere Rovers, Rochdale, Stalybridge Celtic, Barrow, Halifax Town, Hartlepools United, Swansea Town, Newport County, Charlton Athletic, Leeds United, South Shields, Rotherham County), grounds.json 19 (incl. Wembley Stadium 1923), places.json 18, text/en/history.json 16 clubs. Reused staged ids (no new record): nelson, southport-central (Southport = Central 1888 -> Vulcan 1918 -> Southport 1921 per the Southport page), aberdare (Aberdare Athletic), new-brompton (= Gillingham), darlington, stockport-county, grimsby-town, crewe-alexandra, walsall, wrexham, chesterfield-town, lincoln-city, and the Southern League clubs of 1920.
- people.json 118 new (96 with a Wikidata birth, 22 placeholders where no Wikidata match was found), seasons squads 11: Burnley 1920-21 (24, season-page table), Liverpool 1921-22 (22) and 1922-23 (19), Southampton 1921-22 (14), Nelson 1922-23 (19), the six FA Cup final XIs (Tottenham, Wolves, Huddersfield, Preston, Bolton, West Ham) — all with `ground`. Final-XI entries say they are XIs only.
- proposed/staging_corrections.json 4: births for the reused placeholders clem-stephenson-1865 (1890-02-06) and bert-smith-1865 (1892-03-07).

## Flags
- Final pages: all three team headings are swapped on the Wikipedia pages (1921, 1922, 1923); XIs assigned by the scorers (Dimmock, Billy Smith, Jack and David Jack) and captains. Re-check if the pages are edited. The 1923 page's positions follow its infobox, not the men's usual roles.
- Third Division North 1921: the League page says 18 newcomers; the Durham City page says "one of fourteen" automatically elected. Both stated (event and club note).
- Burnley's unbeaten run: the season page's text starts it on 4 Sep 1920, its own results table has a 0-2 defeat at Bradford City that day; start left inconsistent as printed.
- Stalybridge Celtic resignation: no date or meeting on the pages (June 1923 is a season guess). Wigan Borough's first League match and Nelson's first match are the same game (27 Aug 1921, Wigan 2-1); the venue is not stated.
- Third Division 1920: no election votes on the pages (only Leeds United's election date, 31 May 1920). Season certainty used for the formation events; month for champions.
- Countries: Scottish (and 4 Welsh) men marked from the page title ("Scottish footballer") or an all-Scottish early career; the rest default England as in R-94. Dick Johnson, John Steel, Jack Young have a year-only birth (Wikidata gives 1 Jan).
- Wembley coordinates (51 33 20 N, 0 16 47 W) are on the stadium page; no other place has coordinates or census figures here.

## Unsure id pairs
- jimmy-cantrell-1865 (Villa 1906?, b. 1882-05-07) reused for the Tottenham 1921 forward: probably the same man (he played Villa then Tottenham) but not shown by a source here.
- sid-hoad-1865 (Ardwick, b. 1890-12-27), arthur-wolstenholme-1865 (Oldham, b. 1889-05-14) and michael-mcculloch-1865 (Falkirk, b. 1891-04-26) reused for Nelson 1922-23 (clubs lists on Wikidata include Nelson).
- joe-smith-1889 (staged under Hull City) reused for Bolton's captain Joe Smith: the 1889-06-25 birth matches Wikipedia's Bolton man, but his staged club list says Hull only.
- david-wilson-1884 (Nelson player-manager, Hamilton/St Mirren/Oldham/Bradford City) kept separate from david-wilson-1865-3 (Hearts, Oldham, b. 1881). Billy Watson of Burnley (billy-watson-1865) and Huddersfield (billy-watson-1865-2) are two men.
- Tommy Roberts (Preston 1922 CF): Wikidata gives 1895-11-29 but the article title says born 1898; left a placeholder.

## Gaps
- Squads: no season page for Crystal Palace 1920-21, Stockport 1921-22, Bristol City 1922-23 (404); no squad for Swansea, Plymouth, Cardiff, Aston Villa etc. in these seasons (pages not read); Tottenham/Wolves/Preston/West Ham/Bolton/Huddersfield only the final XIs. Third Division North 1921-22 clubs' men not found.
- 22 placeholder men (no Wikidata match): Tom Brophy, Bill Taylor, Cliff Jones, Frank Checkland, Willie Cunningham, Alec Campbell, John Black, James Price, Clement Rigg, William Bennett, Tommy Clay, George Marshall, Alf Riley, Tancy Lea, Frank Burrill, Tom Hamilton, Alex Doolan, Tom Duxbury, Roland Woodhouse, Tommy Roberts, Alex Finney, Sid Bishop. Several (Clay, Marshall, Finney, Hamilton) have Wikipedia articles whose Wikidata birth was missing or ambiguous.
- Grounds: no capacities, rents or landlords for the 1920s except Wembley; Peel Park, Springfield Park, The Shay have no opening date. Places have no census figures or coordinates. Cardiff City, Plymouth, the Southern League clubs' grounds already staged were not re-researched.
- Elections and AGM votes of 1920 and 1921 (no vote counts on the pages); Charity Shield 1921-23; the Second Division table events do not name the second promoted club's goal-average rule.

## Next batch ideas
1. Squads for the 1920-23 champions and finalists from "List of X players" pages and club heritage sites (Crystal Palace 1920-21, Stockport 1921-22, Bristol City 1922-23, Plymouth, Swansea, Cardiff 1920-23, Huddersfield 1920-23); births for the 22 placeholders via the Wikipedia category method.
2. Third Division North 1921-23 clubs' squads (Darlington, Grimsby, Accrington Stanley, Wigan Borough, Walsall...) and the Football League AGMs of 1920, 1921 and 1922 with vote counts (newspaper-based sources).
3. England 1923-24 to 1925-26 (Huddersfield's three titles 1923-26, the offside law change of 1925, FA Cup finals 1924 Newcastle and 1925 Sheffield United, Cardiff City's 1923-24 goal-average near miss).

## Fold (R-104, 2026-12-02)
- `incoming/R-104/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 118 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922-23/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
