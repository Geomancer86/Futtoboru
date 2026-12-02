# R-94 research: seasons 1913-14 and 1914-15 structure (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-94`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (no curl, no bot check met, national-football-teams.com not used). No squad copied from another season. Did not touch 1911-13 (R-93).

## Counts
- era/events.json 14: Arsenal's move to Highbury (opened 6 Sep 1913); Blackburn Rovers (1914) and Everton (1915) First Division champions and Notts County (1914) and Derby County (1915) Second Division champions, each with the full 20-club table as printed; league-1914 promotion/relegation/re-election and league-1915 promotion/relegation/suspension events; FA Cup finals 1914 (Burnley 1-0 Liverpool, Crystal Palace, King George V first reigning monarch at a final) and 1915 (Sheffield United 3-0 Chelsea, Old Trafford, the Khaki Cup Final) with both XIs and routes; the decision to play 1914-15 despite the war; the suspension after 1914-15; the 2 Apr 1915 Man United 2-0 Liverpool match fix (seven named men, ids reused) and the 27 Dec 1915 life bans; the Footballers' Battalion (17th Middlesex, 12 Dec 1914).
- people.json 154 new (1865 placeholders; country England unless the page prints a code: Scots, Irish, Welsh set for Liverpool, Huddersfield and a few City men), seasons/1913-14/squads.json 9 entries, seasons/1914-15/squads.json 8 entries (all with `ground`). Club ids as staged: Manchester United = newton-heath, Manchester City = ardwick, Birmingham = small-heath. No new club or ground records (Highbury and the other grounds already staged/core).

## Squad method (R-43 rule)
- Only season-page squad tables or text-named players. Tables: Liverpool both seasons, Manchester City both seasons, Sheffield United 1914-15, Huddersfield both (start-of-season lists), Birmingham both. Text/scorers: Manchester United both, Aston Villa both. Cup XIs: Burnley 1913-14 (1914 final), Chelsea 1914-15 (1915 final), Villa 1914-15 (26 Apr 1915 XI note). Chelsea 1913-14 is Halse only (page names only the top scorer).
- Each entry's notes name the page and whether it is a table or text.

## Verified / flagged
- Tables, champions, promotion: 1913-14 and 1914-15 Football League pages. The 1914-15 page's promotion marks are inconsistent (Derby, Preston, Arsenal, Birmingham all marked, Glossop both re-elected and relegated); the page says only Tottenham relegated in the First. The match-fixing page says Chelsea were 'nominally relegated' (conflicts with the table). Both disagreements are stated in the events.
- The 1914-15 table prints Arsenal 5th, Birmingham 6th (1975 goal-average correction); the Birmingham squad note follows the original ranking (6th) with the correction named; re-check.
- FA Cup 1914: XI blocks under swapped kit labels, assigned by the scorer (Freeman). 1915: 'Chelsea' heading above Sheffield United's block, assigned by scorers and captaincy. Re-check if the pages are edited.
- The decision to continue the season and the suspension have NO sourced meeting date, vote or body on any page read: both events are dated by month (Sep 1914, May 1915) and say so. Sources describe only the effects (FA Cup rounds from 12 Sep 1914, 90+ unplayed qualifying ties, no Charity Shield 1914, Punch criticism, regional leagues 1915-19).
- Villa 1914-15: the XI note prints 'George Hampton'; treated as Harry Hampton (text name), unverified.
- Burnley 1914-15 and Sheffield United 1913-14 Wikipedia season pages are 404.

## Gaps
- 404 or no player names: Everton, Blackburn, Notts County, Derby, Sunderland, Oldham, Newcastle, Tottenham, West Brom, Wednesday, Bolton, Middlesbrough, Bradford City (no names), Arsenal (no names), Burnley 1914-15, Preston, Wolves, Barnsley, Hull, Leeds City (404 or timed out). Chelsea 1913-14 and Villa/United text-named only. City's 'Cumming' (surname only) left out.
- Birth years, positions, nationalities of the 154 new men. No meeting dates or votes for the 1914 and 1915 annual meetings or the Footballers' Battalion recruiting detail beyond the pages.
- Arsenal 1913-15 squad: season pages name no players.

## Unsure id pairs
- Same-name matches by rule (same club earlier, else a dated plausible birth, else unique id): enoch-west-1865 (Forest then United), harold-halse-1865, jimmy-harrop-1865 (Liverpool then Villa), george-travers-1865, fred-staniforth-1865, george-halley-1865 (Kilmarnock man, born 1887), billy-lacey-1865 (William, 1889), george-utley-1887, tadger-stewart-1865 (Liverpool's Jimmy Stewart), wilfred-bartrop-1865, james-croal-1885 (probably the same man as james-anderson-croal-1865), thomas-logan-1865 (and tommy-logan-1865), david-taylor-1865-3 (Burnley's Taylor, born 1889), andrew-armour-1865-2, jack-hall-1865 (Birmingham; a second Jack Hall created for City: possibly one man), sam-hardy-1865-2.
- New separate men with homonyms: George Anderson (Man United, george-anderson-1865-7), James Thomson (United), Billy Watson (Burnley v Huddersfield separate), Bob Evans (Birmingham), Joseph Smith (Birmingham; a Hull joe-smith-1889 exists), Wally Smith (Birmingham; a Bradford City one exists), Bill Hastings, William Wallace (City).
- George Hunter (United) = george-hunter-1865-2 (the Villa man, as R-92 treated).

## Next batches
1. Squads for the 1913-15 gap clubs (Everton, Blackburn, Notts County, Derby, Sunderland, Oldham, Newcastle, Tottenham, Arsenal, Burnley, Wednesday, West Brom, Bolton, Middlesbrough, Preston, Wolves, Barnsley, Hull, Leeds City, Bury, Fulham) from "List of X players" pages and club heritage sites.
2. Births via Wikipedia categories (R-71 method) for the 154 R-94 men; dedupe of the ids above (Jack Hall, Croal pair, Logan pair).
3. The 1915 AGM and the 1919 election vote (Arsenal 18, Tottenham 8) with meeting dates; the wartime regional leagues 1915-19 and the Victory-year football.

## Fold (R-94, 2026-12-02)
- `incoming/R-94/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 110 new, 0 identical, 44 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jim-goodchild-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eli-fletcher-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sid-hoad-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fred-howard-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-taylor-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-garner-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-henry-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `peter-mcguire-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-wallace-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-barber-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harold-edgley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `archie-dyke-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-mann-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-bovill-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kenny-campbell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-ferguson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-gracie-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ralph-holden-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-lowe-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-metcalf-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tom-miller-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-pursell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `elisha-scott-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jackie-sheldon-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-anderson-1865-7` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-whalley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bert-crossthwaite-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-ball-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alec-mcclure-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joe-roulson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joseph-smith-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alf-tinkler-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-ballantyne-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charlie-duncan-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `richard-gibson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-morgan-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-reed-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andy-smith-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-smith-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-hall-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wilfred-littlewood-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-weston-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-morris-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-sprigg-1865` differs from the top-level record (top-level kept, sources/notes merged)
