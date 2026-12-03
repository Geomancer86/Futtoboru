# R-282 research: squad depth of the 1.0 seasons (1888-89 to 1892-93), lane 2026-12-02

`python tools/data/staging.py validate --incoming R-282`: 0 errors. Model: Sonnet. Fetch tool only. Nothing was copied across seasons: a man is placed in a season only where a fetched page gives a span of years at that club that covers the season.

## Result (before / after)
- Club-seasons below 11 named men (staging + core, union per club and season; includes League, Alliance and division clubs with no squad row at all, listed in the table): **210 before, 197 after**.
- Named men in those club-seasons: **674 before, 841 after** (+167). 13 club-seasons reach 11 or more: Accrington 1889-90 and 1891-92, Bolton 1889-90, 1890-91, 1891-92 and 1892-93, Burnley 1890-91, Royal Arsenal 1890-91, Stoke 1890-91, Sunderland 1890-91, Notts County 1891-92, Sheffield United 1891-92, West Bromwich Albion 1892-93. 49 club-seasons improved, 9 of them are new squad rows for clubs that had none (Royal Arsenal 1889-90 and 1891-92, Sheffield United 1889-91, Lincoln City, Burslem Port Vale, Doncaster Rovers, Crewe, Darwen, Bootle and others).
- `people.json`: 38 new men (6 from the lists with a Wikidata birth, 8 placeholders, 24 from the Wikidata sweep with a Wikidata birth). `seasons/<s>/squads.json`: 60 squad rows, 187 squad places, 0 errors. The 5 seasons' older entries are untouched (the fold unions).

## Method and the year rule
1. Sweep script (scratch only) lists every club-season below 11 men, union of `docs/data/staging/seasons/*/squads.json` and core `gamedata/core/seasons/*/squads.json`. Clubs that played the League, the Football Alliance or the 1892-93 divisions but have no squad row are added by hand from the season's membership (table below).
2. Wikipedia "List of <club> F.C. players" pages (and their 1-24 / 25-99 appearance sub-lists, where they exist): the fetch tool prints their rows (it truncates at 100,000 characters, so late rows of alphabetic lists were read by offset where it mattered). A row gives "years at club". Rule: first year to the year before the last year (so "1888-1889" is season 1888-89 only; "1889-1891" is 1889-90 and 1890-91). A single-year span ("1890") is ignored, a span over 5 years is used only if apps/years >= 15 (so a long career of few games does not place a man in every year). A man is added only to a club-season that is still below 11 and does not already hold him. Initials-only rows (P.A. Bullough, W. Robertson, F. Dyer...) are never staged.
3. Wikidata SPARQL (query.wikidata.org, `p:P54/ps:P54` full statements with start `P580` and end `P582` years, born 1846-1879): used as a finder for the clubs that have no players list (Accrington, Darwen, Bootle, Crewe, Grimsby, Lincoln, Walsall, Nottingham Forest, Notts County, Sheffield Wednesday) and for the sub-25-apps men of Stoke, Bolton, WBA, Burnley. The start/end years are the infobox years of the man's Wikipedia article; the same year rule. Rows with start = end year are ignored. Each such man cites his Wikidata item (the article is its sitelink).
4. Matching to existing ids: unique name match with a plausible birth, or a placeholder/near-year id already placed at the same club in some season; several same-name candidates = skipped (Robert Roberts, John Murray, William Stewart, Jimmy Hill duplicates resolved to the staged one).
5. Births: Wikidata (club list holds the club) for James Parkinson, Harry Lilley, Harry Offer (two values: 1869-07-15 kept, 1871-01-01 also in the item), Johnny McMillan, William Calder, Jimmy Massey; 01-01 dates are taken as year only. No page: 1865 placeholders (Davie Willocks - Wikidata holds Dundee only, not Bolton, so placeholder by the brief's rule - Edward Cross, Ned Stringer, Jack McBean, James Meggs, Harry Chippendale, Tom Kisbey, Jack Shields). The 24 men of the Wikidata sweep carry the Wikidata birth.
6. Squad rows are `unverified`-grade: a span of years is weaker than a line-up.

## Dead and unusable sources (this lane; add to the R-03/R-19/R-25/R-33/R-128 lists, never retry)
- From the earlier lists: national-football-teams.com (bot check), 11v11.com (403), southportcentral.co.uk (403), newspapers.library.wales (403), playupliverpool.com Rotherham page (429), Football Alliance SoccerData book (not online), weareimps.com and darwenfc.co.uk (no line-ups), Wikipedia club pages without season detail (Darwen F.C. current page names no 1888-93 men; Accrington F.C. names five men without seasons).
- New: avdb.co.uk (Aston Villa database, redirect from avfchistory.co.uk; the squads page loads its data by script: "Loading squad", nothing readable), wolvescompletehistory.co.uk (connection refused), claretsmad.co.uk (certificate error), neilbrown.newcastlefans.com (TLS error), fitbastats.com (Scottish results only, no player lists for 1888-93), wolvesheroes.com (cast list by debut, no seasons; not read further), playupliverpool.com category pages (HTTP 429 on the one try; not retried).
- Wikipedia "1888-89 / 1890-91 Scottish Cup" pages print no line-ups; the 1889-90, 1891-92 and 1892-93 Scottish Cup pages print finals line-ups for Queen's Park, Vale of Leven and Celtic whose clubs already hold 12+ men in those seasons, so nothing was needed.

## Counts

- people.json: 38 (6 + 8 + 24, see method 5).
- Squad rows by season: see `seasons/*/squads.json` (each entry notes the men and the list page).

## Unsure id pairs / flags
- Country of the 24 Wikidata-sweep men: the source gives none (Wikidata says "United Kingdom"); `country` is set from the club (England) except Thomas Brandon (Scotland). Scots among them (David Alexander, Bob McFarlane, Joe Darroch, Daniel Bruce...) need a check on their Wikipedia pages.
- Harry Offer: two Wikidata births (1869-07-15 and 1871-01-01).
- Jimmy Massey = "Jim Massey" on the Doncaster players list.
- Skipped as same-name: Robert Roberts (4 ids), John Murray (3), William Stewart (4), Billy Wooldridge (id born 1878, age impossible in 1889), Harry Bailey (Fosse list 1884-89 vs id b. 1870), John Davies / Charlie Davies (Port Vale).
- Bethell Robinson (Darwen/Bolton/WBA 1889-91 in Wikidata with three overlapping spans): staged at Darwen only where his span covers a short season; check.
- Sheffield Wednesday and Birmingham list blocks could not be attributed to their page by the fetch summary (header missing): not staged from those pages; Sheffield Wednesday men come from Wikidata only.
- Lists count Wikipedia-recorded appearances (League and Cup); a man with few games can have been at the club in a season of the span without playing in it.

## Gaps and the offline source that would close each (input for the paid-archive decision)
Closing a club-season to 11 needs a line-up or a squad list; Wikipedia, Wikidata and the free club sites give spans or scorers, not squads. Nothing online that the fetch tool can read lists the 1888-93 Alliance, Midland League, Scottish, Irish, Welsh and amateur squads. The paid or offline candidates, by group:

- **English** - English club: match reports and team lines in the British Newspaper Archive (local weeklies, Athletic News, Sporting Life); club handbooks and Football Annuals; for League clubs Michael Joyce, Football League Players Records 1888-1939 (club and years per man); for Alliance and Midland clubs the SoccerData Football Alliance match-by-match book.
- **Scottish** - Scottish club: Glasgow Herald / Scottish Referee / Dundee Courier line-ups (BNA); Scottish Football Historical Archive and fitbastats match pages (fitbastats lists results only for these years); club histories.
- **Irish** - Irish club: Belfast News-Letter, Northern Whig, Freeman's Journal line-ups (BNA / Irish Newspaper Archives); Irish Football Association handbooks; Irish Cup final programmes.
- **Welsh** - Welsh club: Welsh Newspapers Online (newspapers.library.wales answered 403 to the fetch tool, so a reading-room or licensed copy is needed); Welsh Football Archive match records.
- **Amateur/university** - Amateur or university side: The Corinthian and Casuals histories (Corinthian match lists), Oxford and Cambridge University football club records, school-old-boys club records; The Field and Pastime line-ups (BNA).

Rough order of value for the producer: (1) British Newspaper Archive (subscription): covers every group, match reports with full line-ups for League, Alliance, Cup and Scottish/Irish/Welsh clubs; one season of one club needs 10-15 match reports. (2) Michael Joyce, "Football League Players' Records 1888-1939" (book, club and years per man for every League player; closes all 12 League clubs' squads with first names and births). (3) Welsh Newspapers Online via a library copy. (4) SoccerData Football Alliance book (the only Alliance line-up source). (5) Club handbooks and the Corinthian histories for amateur sides.

## Club-season table (named men before / after this lane; below 11 = still short)
Offline source letter: E English, S Scottish, I Irish, W Welsh, A amateur/university (see above).

| Season | Club | before | after | offline source |
|---|---|---|---|---|
| 1888-89 | arbroath | 1 | 1 | S |
| 1888-89 | boness | 10 | 10 | S |
| 1888-89 | clyde | 10 | 10 | S |
| 1888-89 | corinthians | 8 | 8 | A |
| 1888-89 | dublin-university | 1 | 1 | I |
| 1888-89 | dumbarton-athletic | 1 | 1 | S |
| 1888-89 | east-stirlingshire | 1 | 1 | S |
| 1888-89 | erin-rovers | 2 | 2 | I |
| 1888-89 | hurlford | 1 | 1 | S |
| 1888-89 | kilbirnie | 1 | 1 | S |
| 1888-89 | lancing-old-boys | 1 | 1 | A |
| 1888-89 | leith-athletic | 10 | 10 | S |
| 1888-89 | magherafelt | 1 | 1 | I |
| 1888-89 | mossend-swifts | 1 | 1 | S |
| 1888-89 | newton-heath | 9 | 9 | E |
| 1888-89 | oxford-university | 2 | 2 | A |
| 1888-89 | partick-thistle | 1 | 1 | S |
| 1888-89 | queen-of-the-south-wanderers | 1 | 1 | S |
| 1888-89 | queens-park | 5 | 5 | S |
| 1888-89 | renton | 0 | 0 | S |
| 1888-89 | rhostyllen-victoria | 1 | 1 | W |
| 1888-89 | st-columbs-court | 1 | 1 | S |
| 1888-89 | st-mirren | 10 | 10 | S |
| 1888-89 | ulster | 1 | 1 | I |
| 1888-89 | wellington-park | 1 | 1 | I |
| 1889-90 | accrington | 3 | 11 closed | E |
| 1889-90 | alloa-athletic | 10 | 10 | S |
| 1889-90 | bangor | 2 | 2 | W |
| 1889-90 | belfast-ymca | 2 | 2 | I |
| 1889-90 | birmingham-st-georges | 2 | 2 | E |
| 1889-90 | bolton-wanderers | 7 | 11 closed | E |
| 1889-90 | bootle | 2 | 6 | E |
| 1889-90 | builth | 1 | 1 | W |
| 1889-90 | cambuslang | 2 | 2 | S |
| 1889-90 | chester | 2 | 2 | E |
| 1889-90 | chirk | 2 | 2 | W |
| 1889-90 | cliftonville | 5 | 5 | I |
| 1889-90 | corinthians | 6 | 6 | A |
| 1889-90 | cowlairs | 1 | 1 | S |
| 1889-90 | crewe-alexandra | 6 | 6 | E |
| 1889-90 | darwen | 0 | 1 | E |
| 1889-90 | derby-county | 3 | 4 | E |
| 1889-90 | distillery | 5 | 5 | I |
| 1889-90 | druids | 1 | 1 | W |
| 1889-90 | dumbarton | 3 | 3 | S |
| 1889-90 | east-stirlingshire | 1 | 1 | S |
| 1889-90 | grimsby-town | 3 | 3 | E |
| 1889-90 | hibernian | 9 | 9 | S |
| 1889-90 | kilbirnie | 1 | 1 | S |
| 1889-90 | leicester-fosse | 5 | 5 | E |
| 1889-90 | linfield | 3 | 3 | I |
| 1889-90 | long-eaton-rangers | 1 | 1 | E |
| 1889-90 | motherwell | 5 | 5 | S |
| 1889-90 | newcastle-west-end | 1 | 1 | E |
| 1889-90 | newmilns | 1 | 1 | S |
| 1889-90 | nottingham-forest | 3 | 3 | E |
| 1889-90 | old-carthusians | 3 | 3 | A |
| 1889-90 | old-westminsters | 1 | 1 | A |
| 1889-90 | oswestry | 1 | 1 | W |
| 1889-90 | oxford-university | 1 | 1 | A |
| 1889-90 | partick-thistle | 2 | 2 | S |
| 1889-90 | rangers | 3 | 3 | S |
| 1889-90 | renton | 1 | 1 | S |
| 1889-90 | rotherham-town | 2 | 2 | E |
| 1889-90 | royal-arsenal | 0 | 6 | E |
| 1889-90 | ruthin | 1 | 1 | W |
| 1889-90 | sheffield-united | 0 | 3 | E |
| 1889-90 | shrewsbury-town | 1 | 1 | E |
| 1889-90 | st-columbs-court | 2 | 2 | S |
| 1889-90 | st-mirren | 9 | 9 | S |
| 1889-90 | sunderland-albion | 1 | 1 | E |
| 1889-90 | ulster | 1 | 1 | I |
| 1889-90 | walsall | 3 | 3 | E |
| 1889-90 | wellingborough-grammar-school | 1 | 1 | A |
| 1889-90 | wolverhampton-wanderers | 8 | 8 | E |
| 1889-90 | wrexham | 4 | 4 | W |
| 1889-90 | wynnstay | 1 | 1 | W |
| 1890-91 | accrington | 3 | 10 | E |
| 1890-91 | alloa-athletic | 1 | 1 | S |
| 1890-91 | ardwick | 9 | 9 | E |
| 1890-91 | aston-villa | 8 | 9 | E |
| 1890-91 | ayr | 1 | 1 | S |
| 1890-91 | belfast-ymca | 1 | 1 | I |
| 1890-91 | birmingham-st-georges | 7 | 7 | E |
| 1890-91 | bolton-wanderers | 6 | 12 closed | E |
| 1890-91 | bootle | 2 | 3 | E |
| 1890-91 | builth | 1 | 1 | W |
| 1890-91 | burnley | 9 | 11 closed | E |
| 1890-91 | burton-swifts | 0 | 0 | E |
| 1890-91 | cambridge-university | 2 | 2 | A |
| 1890-91 | chester | 1 | 1 | E |
| 1890-91 | chirk | 4 | 4 | W |
| 1890-91 | clarence | 1 | 1 | I |
| 1890-91 | cliftonville | 1 | 1 | I |
| 1890-91 | corinthians | 7 | 7 | A |
| 1890-91 | cowlairs | 10 | 10 | S |
| 1890-91 | crewe-alexandra | 6 | 7 | E |
| 1890-91 | darwen | 1 | 3 | E |
| 1890-91 | derby-county | 4 | 6 | E |
| 1890-91 | distillery | 8 | 8 | I |
| 1890-91 | dykebar | 1 | 1 | S |
| 1890-91 | east-stirlingshire | 6 | 6 | S |
| 1890-91 | glentoran | 1 | 1 | I |
| 1890-91 | greenock-morton | 3 | 3 | S |
| 1890-91 | grimsby-town | 2 | 2 | E |
| 1890-91 | hibernian | 8 | 8 | S |
| 1890-91 | hurlford | 1 | 1 | S |
| 1890-91 | kilbirnie | 1 | 1 | S |
| 1890-91 | kilmarnock | 1 | 1 | S |
| 1890-91 | leicester-fosse | 4 | 4 | E |
| 1890-91 | limavady-united | 1 | 1 | I |
| 1890-91 | lincoln-city | 0 | 5 | E |
| 1890-91 | linfield | 7 | 7 | I |
| 1890-91 | linthouse | 1 | 1 | S |
| 1890-91 | long-eaton-rangers | 1 | 1 | E |
| 1890-91 | loughborough-town | 5 | 5 | E |
| 1890-91 | moffat | 1 | 1 | S |
| 1890-91 | montrose | 1 | 1 | S |
| 1890-91 | mossend-swifts | 1 | 1 | S |
| 1890-91 | motherwell | 5 | 5 | S |
| 1890-91 | old-brightonians | 1 | 1 | A |
| 1890-91 | old-westminsters | 1 | 1 | A |
| 1890-91 | oswestry | 1 | 1 | W |
| 1890-91 | oxford-university | 2 | 2 | A |
| 1890-91 | partick-thistle | 2 | 2 | S |
| 1890-91 | preston-north-end | 5 | 7 | E |
| 1890-91 | queens-park | 10 | 10 | S |
| 1890-91 | raith-rovers | 4 | 4 | S |
| 1890-91 | rhos | 1 | 1 | W |
| 1890-91 | rotherham-town | 1 | 1 | E |
| 1890-91 | royal-albert | 1 | 1 | S |
| 1890-91 | royal-arsenal | 8 | 11 closed | E |
| 1890-91 | ruthin | 1 | 1 | W |
| 1890-91 | sheffield-united | 0 | 5 | E |
| 1890-91 | sheffield-wednesday | 0 | 1 | E |
| 1890-91 | shrewsbury-town | 2 | 2 | E |
| 1890-91 | stoke | 7 | 11 closed | E |
| 1890-91 | sunderland | 8 | 11 closed | E |
| 1890-91 | sunderland-albion | 2 | 2 | E |
| 1890-91 | swifts | 1 | 1 | A |
| 1890-91 | ulster | 2 | 2 | I |
| 1890-91 | walsall | 1 | 1 | E |
| 1890-91 | wrexham | 3 | 3 | W |
| 1891-92 | accrington | 5 | 11 closed | E |
| 1891-92 | belfast-ymca | 1 | 1 | I |
| 1891-92 | birmingham-st-georges | 3 | 3 | E |
| 1891-92 | bolton-wanderers | 5 | 13 closed | E |
| 1891-92 | bootle | 2 | 3 | E |
| 1891-92 | broxburn-shamrock | 2 | 2 | S |
| 1891-92 | burton-swifts | 0 | 0 | E |
| 1891-92 | bury | 8 | 8 | E |
| 1891-92 | chirk | 2 | 2 | W |
| 1891-92 | cliftonville | 3 | 3 | I |
| 1891-92 | corinthians | 7 | 7 | A |
| 1891-92 | crewe-alexandra | 3 | 4 | E |
| 1891-92 | darwen | 1 | 7 | E |
| 1891-92 | derby-county | 5 | 8 | E |
| 1891-92 | distillery | 4 | 4 | I |
| 1891-92 | falkirk | 1 | 1 | S |
| 1891-92 | grimsby-town | 2 | 3 | E |
| 1891-92 | kilmarnock | 3 | 3 | S |
| 1891-92 | leicester-fosse | 8 | 8 | E |
| 1891-92 | lincoln-city | 0 | 4 | E |
| 1891-92 | linfield | 6 | 6 | I |
| 1891-92 | llanberis | 1 | 1 | W |
| 1891-92 | long-eaton-rangers | 1 | 1 | E |
| 1891-92 | loughborough-town | 5 | 5 | E |
| 1891-92 | middlesbrough-ironopolis | 1 | 1 | E |
| 1891-92 | montrose | 2 | 2 | S |
| 1891-92 | mossend-swifts | 1 | 1 | S |
| 1891-92 | nottingham-forest | 7 | 8 | E |
| 1891-92 | notts-county | 10 | 11 closed | E |
| 1891-92 | old-brightonians | 1 | 1 | A |
| 1891-92 | old-etonians | 2 | 2 | A |
| 1891-92 | old-westminsters | 2 | 2 | A |
| 1891-92 | oswestry | 1 | 1 | W |
| 1891-92 | preston-north-end | 6 | 9 | E |
| 1891-92 | rotherham-town | 3 | 3 | E |
| 1891-92 | royal-arsenal | 0 | 3 | E |
| 1891-92 | sheffield-united | 2 | 12 closed | E |
| 1891-92 | sheffield-wednesday | 1 | 1 | E |
| 1891-92 | shrewsbury-town | 2 | 2 | E |
| 1891-92 | st-mirren | 10 | 10 | S |
| 1891-92 | sunderland-albion | 0 | 0 | E |
| 1891-92 | ulster | 1 | 1 | I |
| 1891-92 | walsall | 1 | 1 | E |
| 1891-92 | wrexham | 5 | 5 | W |
| 1892-93 | accrington | 2 | 8 | E |
| 1892-93 | blackburn-rovers | 8 | 9 | E |
| 1892-93 | bolton-wanderers | 5 | 15 closed | E |
| 1892-93 | bootle | 8 | 9 | E |
| 1892-93 | burnley | 5 | 10 | E |
| 1892-93 | burton-swifts | 1 | 1 | E |
| 1892-93 | burton-wanderers | 1 | 1 | E |
| 1892-93 | crewe-alexandra | 0 | 3 | E |
| 1892-93 | darwen | 1 | 4 | E |
| 1892-93 | derby-county | 7 | 8 | E |
| 1892-93 | doncaster-rovers | 1 | 4 | E |
| 1892-93 | grimsby-town | 2 | 3 | E |
| 1892-93 | hibernian | 9 | 9 | S |
| 1892-93 | leicester-fosse | 6 | 6 | E |
| 1892-93 | loughborough-town | 8 | 8 | E |
| 1892-93 | northwich-victoria | 0 | 0 | E |
| 1892-93 | nottingham-forest | 6 | 9 | E |
| 1892-93 | notts-county | 5 | 10 | E |
| 1892-93 | preston-north-end | 9 | 9 | E |
| 1892-93 | sheffield-wednesday | 8 | 10 | E |
| 1892-93 | stenhousemuir | 4 | 4 | S |
| 1892-93 | wednesbury-old-athletic | 1 | 1 | E |
| 1892-93 | west-bromwich-albion | 8 | 11 closed | E |

## Next batch ideas
1. Wikidata sweep (same query as here) for the clubs not queried: Newton Heath, Royal Arsenal, Small Heath, Everton, Sunderland, Aston Villa, Wolves, Blackburn, Sheffield United, Hibernian, Queen's Park, St Mirren, Clyde and the Scottish, Irish and Welsh sides; plus a P27 (nationality) pass and Wikipedia-page birth checks for the 24 Wikidata-sweep men.
2. A licensed British Newspaper Archive pass (producer decision): Football Alliance 1889-92 and the 1892-93 Second Division clubs first (the clubs with the most empty squads).
3. Wikipedia player pages of men with Football Alliance careers whose infobox lists a club the squads lack (Accrington, Darwen, Bootle, Crewe): read the pages to confirm years and fill nationality.

## Fold (R-282, 2026-12-02)
- `incoming/R-282/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 38 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 4 new, 0 identical, 5 differing, 4 squads unioned
- `seasons/1890-91/squads.json`: 5 new, 0 identical, 12 differing, 12 squads unioned
- `seasons/1891-92/squads.json`: 4 new, 0 identical, 11 differing, 11 squads unioned
- `seasons/1892-93/squads.json`: 2 new, 0 identical, 13 differing, 13 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `doncaster-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
