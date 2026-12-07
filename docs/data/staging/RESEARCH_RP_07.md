# RP-07: Scotland 1965-66 squads (Division One first), partial

Result: 7 of 37 clubs have a squad, all Division One. 30 clubs left (11 Division One, 19 Division Two). The brief's time limit was reached: the sources are thin, not the clock alone.

## Sources tried (one request at a time)
- StatsCrew `l-SCOPRE/y-1965` lists the 18 Division One clubs (no Division Two page tried). The club `stats/` pages are empty for every club read (Celtic, Rangers: "Stats Crew is seeking more information"), so **no apps or goals from StatsCrew**. The `roster/` pages hold men with full birth dates and hometowns for only 5 of 17 clubs read: Celtic 15, Hearts 14, Kilmarnock 13, Dunfermline 14, Hibernian 12. Empty rosters: Aberdeen, Rangers, Clyde, Dundee, Dundee United, Falkirk, Greenock Morton, Hamilton, Motherwell, Partick, St Johnstone, St Mirren, Stirling Albion. The rosters are partial (Hearts 14 men, none for example from the keeper-reserve list), so a roster is membership, not a full squad.
- Wikipedia "1965-66 <Club> F.C. season": squad table with apps and goals only on **Aberdeen** and **Dundee** (Dee Archive credited). No squad table: Celtic, Hearts, Rangers, Dundee United, Hibernian, Kilmarnock (Brien McIlroy named top scorer, 28). 404: Dunfermline Athletic. Other clubs' season pages not tried.
- fitbastats.com/celtic: season player stats sit behind a form (From/To season selects); the fetch tool returned only 1888-89 whatever query string was tried (`season=`, `seasonFrom=`). Dead for this tool. Other fitbastats clubs not tried.
- londonhearts.com `scores/a1960/<club>1966.htm` pages print results only (RP-06), no line-ups; the Hearts 1966 match line-up pages were not found (two guessed URLs 404). Not mined further.
- neilbrown.newcastlefans.com: SSL error on fetch (dead).
- Wikipedia player articles: used for the births of the Aberdeen and Dundee men only (see below).

## Clubs done: men / evidence rows / positions / new people / reused ids
- celtic 13 / 0 / 7 / 1 / 12 (membership only: StatsCrew roster; Bertie Auld and Jim Craig left out, see leads)
- heart-of-midlothian 13 / 0 / 8 / 0 / 13 (membership only; Don Kerrigan left out, see leads)
- kilmarnock 10 / 0 / 7 / 5 / 5 (membership only; Brian McIlroy, Eric Murray, Patrick O'Connor have no birth on the page: not staged)
- dunfermline-athletic 13 / 0 / 4 / 5 / 8 (membership only)
- hibernian 12 / 0 / 5 / 2 / 10 (membership only)
- aberdeen 3 / 3 / 3 / 0 / 3 (apps from the Wikipedia season page; Bobby Clark, Ally Shewan, Harry Melrose)
- dundee 6 / 6 / 6 / 0 / 6 (Cooke, Penman, Cousin, Houston, Murray, Stuart)

Totals: 13 new people (all births as printed, none guessed), 9 evidence rows, 40 position rows, 70 men in squads .

## Method and rules kept
- Reuse an existing id only on exact name + the same full birth date (a different first-name form with the same surname and date counts as a nickname form; none beyond exact matched here). New id `first-last-YYYY`.
- Evidence rows exist only where apps are printed (Aberdeen, Dundee). `cupApps` is the Scottish Cup + League Cup apps added from the printed columns; the table does not say if substitutes (not allowed in Scotland until later) are counted. `caps` and `honours` null.
- Membership-only men have no evidence row. The StatsCrew roster page does not say a man played; it lists the club's 1965-66 roster, so these entries are low confidence.
- Positions only where printed: StatsCrew one-letter G/D/M/F (two-letter lines such as "D, M" skipped), Wikipedia table position column. All `low`.
- Aberdeen and Dundee men whose own Wikipedia article was not found by a plain title or has no matching staged birth are not staged (births not verified): Aberdeen John Ogston, Tommy McMillan, Jim Whyte, Jens Petersen, Dave Bennett, Jimmy Wilson, Dave Smith, Billy Little, Ernie Winchester, Jorgen Ravn, Tommy White, George Scott, Ian Burns, John McCormick, Dave Millar, Jimmy Smith, Sandy Finnie, Tony Fraser, Leif Mortensen, Hugh Stewart, Ernie McGarr, Jimmy Noble, Pat Wilson; Dundee John Arrol, Norrie Beattie, Carl Bertelsen, Alex Hamilton, Ally Donaldson, Jim Easton, Tony Harvey, Alex Kinninmonth, Jocky Scott, Davie Swan, Bobby Wilson, George Ryden, Sammy Wilson. Staged candidates with a plausible birth exist for several (tommy-mcmillan-1944, jim-whyte-1944, jens-petersen-1941, jimmy-wilson-1942, dave-smith-1943, alex-hamilton-1936, bobby-wilson-1943, jocky-scott-1948, george-ryden-1940) but no page fetched printed the date, so none was reused. A next lane can fetch each man's article and stage the rows (full Aberdeen and Dundee tables are on the season pages above).

## Leads: same man, different birth date (not merged, not staged)
- Bertie Auld: StatsCrew 1938-04-23; staged `bertie-auld-1938` 1938-03-23.
- Jim Craig (Celtic): StatsCrew 1943-05-07; staged `jim-craig-1943` 1943-04-30.
- Don Kerrigan (Hearts): StatsCrew 1942-05-07; staged `don-kerrigan-1941` 1941-05-07. None of the staged men is put in a 1965-66 squad.
- Kenny Cameron (Dundee, 36 apps 18 goals): Wikipedia article 1943-07-15; staged `kenny-cameron-1943` 1943-07-02. Not staged for Dundee.
- Jim McLean (Dundee, 29 apps 8 goals): Wikipedia article 1937-08-02; staged `jim-mclean-1937` 1937-04-21. Not staged.
- Tommy Gemmell: StatsCrew 1943-10-16 (the Celtic full-back); staged `tommy-gemmell-1930` 1930-07-02 is another record; new `tommy-gemmell-1943` created, fold may flag the pair.
- Alan Cousin is staged for Dundee (9 apps, 6 in the League Cup, he joined Hibernian in 1965 per his article).

## Gaps and next
1. Division One without a squad: Rangers, Clyde, Dundee United, Falkirk, Greenock Morton, Hamilton Academical, Motherwell, Partick Thistle, St Johnstone, St Mirren, Stirling Albion. Division Two (19 clubs): not started. Possible sources: per-club history sites (not tested), `List of <Club> F.C. players` pages for membership as RP-04B did, club season pages for the clubs not tried.
2. Stage the unstaged Aberdeen and Dundee men from the table (births from their own articles).
3. Hearts match line-ups on londonhearts.com (URL of the line-up pages not found).

## Fold (RP-07, 2026-12-06)
- `incoming/RP-07/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/evidence_RP-07.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-07.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
