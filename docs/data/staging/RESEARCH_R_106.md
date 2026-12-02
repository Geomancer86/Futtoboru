# R-106 research: England 1923-24 to 1925-26 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-106`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1923-24, 1924-25, 1925-26; FA Cup final pages 1924-26; Huddersfield 1923-26 and Cardiff 1923-24 season pages; Cardiff City, Doncaster Rovers, New Brighton, Ninian Park, Maine Road, Sandheys Park, Herbert Chapman, Offside pages) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool; per club: players with that club in P54, exact label + surname filter, born 1871-1907) for births. No curl, no bot check met, national-football-teams.com not used, no squad copied from another season. 404 pages (not retried): 1923-24 Leeds United, 1924-25 Leicester City, 1925-26 Sheffield Wednesday, 1923-24 Newcastle United season pages; the 1925-26 Arsenal season page has no squad table.

## Counts
- era/events.json 21: 12 champion events (First, Second, Third North, Third South for 1923-24, 1924-25, 1925-26, each with the FULL 22-club table as printed W-D-L GF-GA Pts; all 12 tables checked: W+D+L = 42, 2W+D = points per row, goals for = goals against and wins = losses per division), Cardiff City's goal-average miss (3 May 1924), the three FA Cup finals with both XIs, routes and scorers, the 1925 offside law as a rule event with no effects (core already has `ifab-1925-offside-two`; this is context) plus the 30 March 1925 Highbury trial, Chapman's move to Arsenal (June 1925), the 1923 new members (Doncaster Rovers, New Brighton), and the opening of Maine Road (25 Aug 1923).
- people.json 88 new (Herbert Chapman with his birth; 76 players with a Wikidata birth, 11 placeholders) and 26 men reused from staging/core (nine placeholders get a sourced birth as proposed corrections). seasons squads 10, all with `ground`: Huddersfield 1923-24 (21), 1924-25 (23), 1925-26 (25); Cardiff City 1923-24 (24, season-page statistics table); the six Cup-final XIs (Newcastle, Aston Villa 1924; Sheffield United, Cardiff 1925; Bolton, Manchester City 1926, marked XI only).
- clubs.json 2 (Cardiff City, New Brighton), grounds.json 3 (Ninian Park, Maine Road, Sandheys Park), places.json 3 (Cardiff, Moss Side, Kiveton Park), text/en/history.json 2 clubs + Chapman's bio. proposed/staging_corrections.json 18 (births for nine reused placeholders), proposed/officials.json 2 (Chapman at Huddersfield 1921-25 and Arsenal 1925-34).
- Manchester City is staged as `ardwick`, Arsenal as `royal-arsenal`, Leicester City as `leicester-fosse`; squads use `ardwick`.

## Flags
- The brief says Huddersfield's three titles were "under Chapman": the pages say Chapman won 1923-24 and 1924-25 and left for Arsenal in June 1925; the 1925-26 title was won under Cecil Potter (the season page's infobox), with Arsenal (Chapman) second. Events say so.
- Goal averages of 1923-24 computed from the table (60/33 = 1.818; 61/34 = 1.794); the 0.024 margin is printed on the Cardiff page.
- FA Cup final pages 1924, 1925, 1926: all line-up headings are swapped (as in R-104); XIs assigned by the scorers (Harris, Seymour; Tunstall; David Jack) and the named managers/captains. Re-check if the pages change.
- 1925 offside: the page gives the FA meeting (8 June 1925) and Highbury trial (30 March 1925), not the exact IFAB day, and does not mention McCracken or Newcastle's offside trap; core's `ifab-1925-offside-two` stays the effective event (announced 1925-06-01).
- 1923-24 League page's "new members" line lists Bournemouth & Boscombe Athletic with Doncaster and New Brighton; Bournemouth were in the Third Division South from 1920, so only the two northern clubs are staged as 1923 entrants. Doncaster replaced Stalybridge Celtic (Doncaster page); the club New Brighton replaced is not named, nor are election votes.
- 1923-24 Second Division table is marked "citation needed" on its page; it is arithmetically consistent. 1925-26 Third North page has a stray "transferred to the Third Division South" label above Wigan Borough (17th) that is ignored.
- Champion events other than the First Division have the month only (season end; 1 May 1924, 1 May 1925, 1 April 1926 as placeholders for "end of season"). Huddersfield 1925 uses 2 May (their last match), not a clinching day.
- Nationality: Scotland for Steele, Johnston, Devlin, Jackson, Lawson (printed on the pages) and Neil Harris, Jimmy McMullan (by career, not printed on the pages read); Gillespie = Ireland and Vizard = Wales as already staged / known; everyone else defaults to England, so several Welsh Cardiff men (Keenor, Blair, Nelson, Farquharson...) are probably mis-marked.
- Birth years that are Wikidata 1 January stored as the year only: Billy Mercer (1892), Harry Dennis (1903), Herbert Kneeshaw (1883), Sam Cookson (1896; new `sam-cookson-1896`).

## Unsure id pairs
- billy-watson-1865-2 (Huddersfield, from R-104) reused for the 1923-26 Huddersfield defender; billy-watson-1865 is the other (Burnley) man. Wikidata has no Huddersfield "Billy Watson" birth; both stay placeholders.
- ted-vizard-1889 ("Edward Thomas", 1889-06-07) and ted-vizard-1889-2 ("Ted", same birth) are one man already in staging; the XI uses -2.
- Cardiff's Billy Hardy reused as billy-hardy-1865 (b. 1891-04-18, staged only in a Hearts squad): birth equal to Wikidata's Cardiff man, so taken as the same man.
- Sheffield United's Tommy Boyle: Wikidata (club Sheffield United, 1901-02-21) used for the 1925 forward; a better-known Tommy Boyle (Burnley) is a different man and not staged here.
- george-blackburn-1865 (b. 1888, staged) is not the Aston Villa 1924 half-back George Blackburn (Wikidata 1899-08-03, new id george-blackburn-1899).
- Harry Johnson: staged harry-johnson-1876 is a different man; the Sheffield United 1925 forward is new harry-johnson-1899 (Wikidata 1899-01-04).
- Billy Cowan (Newcastle 1924, Wikidata 1896-08-09) also has Manchester City in his list; same man, not in the 1926 City XI.

## Gaps
- Squads: only Huddersfield, Cardiff 1923-24 and the six Cup-final XIs; no season-page squads for Leeds, Leicester, Wednesday, Newcastle (404) or the Third Division champions; no appearance or position data kept. Wolves, Portsmouth, Darlington, Swansea, Grimsby, Reading not tried.
- 11 new placeholders without a Wikidata birth: George Hobson, Albert Barnett, Elvet Collins, Alfie Hagan, Eddie Jenkins, Jimmy Jones (Cardiff), Jack Nock, Jack Page, Billy Taylor, Billy Hampson, Charles Sutcliffe (plus the reused Billy Watson).
- Grounds: no capacities or rents for the 1920s except Sandheys Park (20,000) and Ninian Park's first lease (90 pounds a year); Maine Road's opening capacity not on the page.
- League AGMs (1923, 1924, 1925, vote counts), Charity Shield 1923-25, the First Division top scorers' clubs (page does not say), Cardiff's Welsh Cup, Chapman's Leeds City years beyond the page lines.

## Next batch ideas
1. Third Division clubs' squads 1923-26 (Wolverhampton Wanderers 1923-24, Portsmouth, Darlington 1924-25, Swansea 1924-25, Grimsby and Reading 1925-26) and the Second Division champions (Leeds, Leicester, Wednesday) from "List of ... players" pages and club heritage sites.
2. England 1926-27 to 1928-29 (Cardiff's 1927 Cup, Dixie Dean's 60 goals, Wednesday and Everton titles, the 1927 Cup final broadcast, Arsenal's first Cup final).
3. Births for the 11 placeholders and Welsh/Scottish nationality checks for the Cardiff men (Wikipedia player pages, Welsh Football Data Archive).

## Fold (R-106, 2026-12-02)
- `incoming/R-106/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `people.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/officials.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 2 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `cardiff-city` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `ninian-park` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `cardiff` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `cardiff-city` differs (the longer text kept, sources unioned)
