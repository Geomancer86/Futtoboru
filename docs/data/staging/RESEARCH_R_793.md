# R-793 research: 1905-06 evidence rows (D61 G2) and positions

Branch `ws/R-R-793`, 2026-12-05. Output: `proposed/evidence_R-793.json` (203 rows, R-790 shape), `proposed/positions_R-793.json` (0 rows).

## Method
- Staged 1905-06 squad men listed by script (core + staging people, certain dedupe drops removed): 54 clubs, about 1000 men; none had a 1905-06 evidence row before.
- Wikipedia raw wikitext (`action=raw`) through the fetch tool, one page at a time; the tool summarises, so the numbers are the page's table as relayed. Season pages with a squad table: Liverpool, Manchester United, Stoke, Burslem Port Vale, Birmingham (small-heath), Chelsea, Manchester City (ardwick). Blackpool prints four lists (League apps, cup apps, League goals, cup goals): a man missing from a list gets null, not 0. Hull City prints a squad list without statistics (only the captain mark used). Aston Villa prints one total only (skipped), Bradford City none. 404: Everton, Newcastle, Preston, Sheffield Wednesday, Bristol City (plus those of R-754: Arsenal, Sheffield United, Sunderland).
- Match: exact printed name to the staged name (or the staged id's name slug, e.g. Lot Jones = William Jones, Jimmy Windridge, Jock Rutherford, Jack Sharp, Sandy Young: noted per row). Names two staged men share at one club skipped (Harry Makepeace at Everton, Jimmy Lawrence at Newcastle).
- 1906 FA Cup final line-ups: Everton cup-winner (10 of 11, Jack Taylor captain), Newcastle cup-finalist (10 of 11, Colin Veitch captain). The page prints no positions. Unmatched: Harry Makepeace (two staged ids, same man, shared name) and Jimmy Lawrence (two staged men).
- Liverpool men: honours champion 1906 Football League (all 20 matched men have printed League apps).
- Captain marks: Tom Jones (Hull list), Taylor and Veitch (final). Charlie Roberts (Manchester United table (c)) not written: printed Charlie, staged Charles.

## Result
Rows per club: liverpool 20, newton-heath 22, stoke 21, burslem-port-vale 27, small-heath 23, chelsea 27, ardwick 23, blackpool 19, everton 10, newcastle-united 10, hull-city 1.

Page names not matched (short or long form differs, skipped): Jimmy Bradley (staged James), Alex Bell (Alexander), Tommy Arkesden (Thomas), Leigh Richmond Roose (Leigh Roose), Bill Foulke (William), Geordie Livingstone (George), McMahon (surname only).
Blackpool men with initials only (J. Gow, E. Francis, ...) written where the staged id has the same printed form; Bob Birket (league list) vs Bob Birkett (cup and goals lists) of the same page taken as one man.
Two staged men at Port Vale and Stoke named Harry Croxton (ids harry-croxton-1865-2 and harry-croxton-1865, same birth 1880-02) and Adrian Capes (one id in both squads) get one row per club.

## Positions: 0 added
Every man printed with GK/FB/HB/FW on the season pages already has a row from R-754 (those pages were its route 1); DF, MF and blank labels are not written. Final line-ups print no positions. No source with new positions found.

## Not done
Caps: no free page printing 1906 international line-ups was read (englandfootballonline dead; Wikipedia pages print none). Bristol City (Second Division champions) 404. Southern League season pages not read. No site was dead beyond those named.

## Fold (R-793, 2026-12-05)
- `incoming/R-793/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-793.json`: 203 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-793.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
