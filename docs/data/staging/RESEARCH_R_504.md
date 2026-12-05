# R-504 research: Pack B seasons 1901-02 to 1904-05 (D56/D57)

Branch `ws/R-R-504`, 2026-12-04. Staged: `seasons/{1901-02,1902-03,1903-04,1904-05}/season.json` and `history.json`, `era/events.json` (3 events). Method and shape copied from R-502 (`seasons/1900-01`).

## Read (fetch tool)
- Wikipedia League pages and FA Cup pages for the four seasons (final tables, labels, round dates, the 32 round-1 ties, byes, finals).
- thecityground.com/re_election.php (bottom three, election count, Pass/Fail, replacement, 1904-05 expansion note).
- Wikipedia: Laws of the Game, Penalty area, Association Footballers' Union, The Football Association (FA and League decisions 1901-05).
- Not re-read in this lane: Chelsea, Hull City and Leeds City pages (1905 elections come from the staged event league-1905-annual-meeting-expansion-twenty-clubs and its sources). RSSSF not used (no extra facts needed).

## What is printed
- Both final tables of each season (points as printed; goals not staged), champions, promotion/relegation, re-election labels, FA Cup dates, finals (score, venue, crowd, referee, scorers), exempt groups.
- AGM: only 29 May 1905 has a printed day (via the staged event / Chelsea page). 1902, 1903 and 1904 meetings are year-only (`date` "1902", "1903", "1904").
- Participants: First and Second Division = final table of each season (18 each); FA Cup = the 32 round-1 clubs in tie order.
- 1905 expansion: City Ground prints "Division 2 expanded from 18 to 20 clubs" (Chelsea, Clapton Orient, Stockport County admitted in Doncaster's place); the staged event adds that the First Division also had 20 and names Hull City and Leeds City.

## Gaps
- No vote count, venue, proposer or meeting day for any 1902-05 election on any page read.
- League opening/closing days are not printed for any season (only single match dates); calendar closes are placeholders.
- FA Cup: pages do not name the 17 exempt First Division clubs (1901-02, 1902-03, 1903-04); the exempt `count` 22 is derived from the printed groups, `round` stays a placeholder. The date the first round proper was drawn is not found. Qualifying clubs beyond round 1 are not staged.
- 1905 FA joins FIFA: one uncited sentence (confidence unverified, uncited). FA decisions 1901-05 with a printed day: none found.

## Conflicts
- 1902 penalty area: Laws of the Game page says 1902 (modern goal and penalty area, penalty spot introduced); Penalty area page says "reduced to their current dimensions in 1901". Staged as year-only 1902 with both readings in the notes.
- 1901-02 re-election: Wikipedia labels only Stockport County and Gainsborough Trinity Re-elected; the City Ground list also has Chesterfield Town (16th) Pass. City Ground used.
- 1903-04: Wikipedia lists Glossop under "Failed re-election and demoted" without saying they were demoted; City Ground says Pass, and Glossop played 1904-05 in the Second Division (their 1904-05 table row confirms). Stockport County Fail.
- 1903-04 FA Cup page lists a Tottenham v Aston Villa tie "abandoned and ordered replayed" in the second round; date 25 February as listed.
- 1902-03 FA Cup: the fetch summary guessed Middlesbrough was the one First Division club without a bye (inference, not printed); not used.
- 1904-05 table: Wikipedia page marks no First Division relegation; the 1905 meeting (staged event) says nobody was relegated.

## Ids
Manchester City `ardwick`, The Wednesday `sheffield-wednesday`, Woolwich Arsenal `royal-arsenal`, Manchester United (renamed 1902) `newton-heath`, Glossop `glossop-north-end`, Chesterfield Town `chesterfield-town`. Others reused from staging/core (walsall, oxford-city, northampton-town, stockton, luton-town, fulham, plymouth-argyle, bradford-city, ...).

## Era events
Already staged/core (not repeated): league-1901-maximum-wage, ifab-1901-keeper-handling-any, ifab-1903-direct-free-kicks, fa-1904-knees-uncovered, league-1905-twenty-clubs, league-190x-promotion-relegation-reelection, league-1903/1905 AGM events, press-1904-fifa-founded, press-1904-fa-cup-final-manchester-city-bolton. New (news only): `ifab-1902-penalty-area-modern`, `fa-1904-maximum-wage-removed`, `fa-1905-joins-fifa`.

## Next
1. Votes and meeting days of 1902-05 from a free printed source (newspaper transcriptions, club histories).
2. Goal records (GF/GA, goal average tie-breaks) of the 1901-05 tables for the tie order.
3. Qualifying-round clubs and intermediate-round ties of the four Cups.

## Fold (R-504, 2026-12-04)
- `incoming/R-504/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1901-02/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1901-02/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1902-03/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1902-03/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
