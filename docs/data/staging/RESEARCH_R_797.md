# R-797 research: 1919-20 evidence rows (D61 G2) and positions

Branch `ws/R-R-797`, 2026-12-05. Output: `proposed/evidence_R-797.json` (183 rows, R-790 shape), `proposed/positions_R-797.json` (84 rows).

## Method
- Staged 1919-20 squad men listed by script (core + staging people, certain dedupe drops removed): 67 clubs, 1118 men; none had a 1919-20 evidence row before. 750 had no position row.
- Wikipedia raw wikitext (`action=raw`) through the fetch tool, one page at a time; the tool summarises, so numbers are the page's table as relayed (QPR blanks checked against the raw cells: blank = not printed = null). Match: exact printed name to the staged name; names two staged men share at one club skipped.
- Season pages with a squad table: Liverpool, Manchester City (ardwick), Huddersfield Town, Stoke, Burslem Port Vale, Birmingham (small-heath), Brentford (Patsy Hendren (c)), Queens Park Rangers and Gillingham (new-brompton; both Southern League apps, noted per row). Cardiff City prints a squad list with positions only (used for positions). Newport County prints no player data. Manchester United, Chelsea, Arsenal, Derby (redirect) and Bradford City have no squad table. Blackpool prints surnames only (not matchable, skipped).
- 404 season pages: Everton, West Bromwich Albion, Burnley, Sunderland, Newcastle United, Blackburn Rovers, Bolton Wanderers, Sheffield United, Preston, Notts County, Oldham, Middlesbrough, Sheffield Wednesday, Tottenham, Fulham, Leicester City, Barnsley, Bury, Hull City, West Ham, Bristol City, Coventry, Stockport, Grimsby, Nottingham Forest, Wolves, Southampton, Plymouth, Reading, Crystal Palace, Portsmouth, Millwall, Luton, Swindon, Leyton Orient, Bradford Park Avenue, Bristol Rovers, South Shields, Lincoln City, Southend United. Not tried: Rotherham County, Darlington. Port Vale page prints FB/HB labels.
- 1920 FA Cup final (Aston Villa winners, Huddersfield Town finalists): cup-winner / cup-finalist honours (year 1920), Fred Bullock (Huddersfield) captain; the page prints RB/LB/RH/CH/LH and forward-line labels, used for positions. Not written: Andy Ducat (captain of Villa): two staged Villa ids (andy-ducat-1886 "Andrew", andy-ducat-fulham-1886 "Andy"), skipped; Sam Hardy (staged "Samuel Hardy"), Sandy Mutch (staged Alex Mutch), Tommy Weston etc. only where matched. Sam Taylor (final) = Sammy Taylor (season page and league page: Second Division top scorer, 35 goals): one staged man, "Sam Taylor", note on row.
- West Bromwich Albion (First Division champions, 60 points) and Tottenham (Second Division, 70 points): 1919-20 Football League page. Rows from players' own articles: Sid Bowser (career table row 41 apps 10 goals, FA Cup 1/0, total 42/10), Tommy Magee (text: 24 of 42 league games, 7 goals), Fred Morris (text and league page: top scorer, 37 goals; apps not printed), Arthur Grimsdell (honours section lists Second Division 1919-20; text: 14 goals in 1919-20, not written as unclear which competitions). Pennington, Pearson, Dimmock, Bliss, Bentley (redirect): articles print no 1919-20 season row. Champion honours only for the four above.
- Liverpool, Man City, Birmingham, Stoke, Port Vale, QPR, Brentford, Gillingham tables print no honours or captain marks except Hendren.

## Result
Evidence rows per club: new-brompton 26, queens-park-rangers 25, stoke 22, small-heath 20, burslem-port-vale 19, liverpool 17, ardwick 15, brentford 13, huddersfield-town 13, aston-villa 9, west-bromwich-albion 3, tottenham-hotspur 1.
Positions added (84; DF, MF and blank labels not written; wing and inside labels collapsed to forward): new-brompton 26, queens-park-rangers 13, brentford 11, cardiff-city 8, huddersfield-town 7, burslem-port-vale 6, small-heath 5, liverpool 3, ardwick 2, aston-villa 2, stoke 1.
Printed men with no staged exact name are skipped (short/long forms: Samuel Hardy, Alex Mutch, Joe Lane etc.); not matched by guess.

## Not done
No Wikipedia season page for the 40 clubs above; lfchistory not needed (Liverpool table read). Caps: no page printing 1919-20 international line-ups was read. Club-statistics sites for the other clubs not tried. No site was dead.

## Fold (R-797, 2026-12-05)
- `incoming/R-797/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-797.json`: 182 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-797.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
