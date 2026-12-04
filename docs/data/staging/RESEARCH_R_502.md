# R-502 research: Pack B seasons 1898-99 to 1900-01 (D56/D57)

Branch `ws/R-R-502`, 2026-12-04. Staged: `seasons/{1898-99,1899-1900,1900-01}/season.json` and `history.json`, `era/events.json` (1 event).

## Read (Wikipedia pages via the fetch tool; thecityground.com)
- League pages 1898-99, 1899-1900, 1900-01 (final tables, new clubs, re-election labels); FA Cup pages for the three seasons (round dates, the 32 round-1 ties, byes, finals).
- thecityground.com/re_election.php (bottom-three clubs and Pass/Fail by season, replacements, Burton merger note).
- Club pages: Stockport County, Bristol City, Middlesbrough, Doncaster Rovers, Glossop North End, Blackpool; 1898-99 Burslem Port Vale season page; Football League test matches; Football League Second Division; Laws of the Game.

## What is printed
- Tables, new clubs, who failed or passed re-election (City Ground list, season by season), FA Cup rounds and finals.
- AGM day: only 25 May 1900 (Blackpool page). The 1898, 1899 and 1901 meetings carry a year only (`date` "1898"/"1899"/"1901", no month guessed).
- Participants: First and Second Division = the final table of each season as printed (18 each); FA Cup = the 32 round-1 clubs.

## Gaps
- No page read prints a vote count, venue, proposer or meeting day for any 1898-1901 election (Wikipedia League and club pages, the City Ground list). Nothing invented; the history notes say so.
- League opening/closing days are not printed (only single matches). 1898-99 first matches 3 Sep 1898 (Port Vale page), Villa v Liverpool 29 Apr 1899; closing days for 1899-1900 (28 Apr, from the staged event) and 1900-01 (27 Apr placeholder, the cup replay day) are not League dates.
- FA Cup byes: the pages do not name the First Division clubs; the exempt `count` 22 is derived from the printed groups (1898-99 18+3+1; 1899-1900 17+2+3; 1900-01 16+3+3) and the `round` stays a placeholder.

## Conflicts
- 1898-99 FA Cup fifth qualifying round printed "10 December 1899" (typo for 1898).
- 1899-1900 FA Cup semi-final text says 24 April; the calendar date is 24 March 1900.
- 1900-01 FA Cup final crowd 114,815 (match box) vs "over 110,000" (text); the staged core event has 110,820. 1900-01 intermediate-round byes do not reconcile with the page's other bye list.
- Luton Town 1900: League page says failed re-election; the Luton page says a return to the Southern League was arranged (existing staged event).
- 1899-1900 and 1900-01 League pages place a "Re-elected" label ambiguously (Loughborough/Luton; Stockport/Burton Swifts); the City Ground list decides: Loughborough Fail, Luton Fail; Stockport Pass, Burton Swifts Pass.
- Wikipedia 1898 test-match page: "expanded by two teams"; the same fact as the staged events (no conflict, wording only).

## Era events
Existing core/staged events already cover the rule changes of 1898-1901 (league-1898-automatic-promotion, ifab-1898-*, league-1898-eighteen-clubs..., league-1899/1900/1901 AGM events, maximum wage 1901, keeper handling 1901): none repeated. New: `fa-1901-cup-intermediate-round`. The Laws of the Game page lists no 1898-1900 law change beyond those staged.

## Ids
Manchester City `ardwick`, The Wednesday `sheffield-wednesday`, Woolwich Arsenal `royal-arsenal`, Glossop `glossop-north-end`, Chesterfield Town `chesterfield-town` (not `chesterfield-fc`, 1919), Burton United `burton-united`. Cup clubs reused from staging/core (kettering, south-shore, jarrow, heanor-town, new-brompton, millwall-athletic, stalybridge-rovers, queens-park-rangers, chorley, bristol-rovers, portsmouth, reading).

## Next
1. Votes and meeting days of 1898-1901 from a free printed source (e.g. newspaper transcriptions, club histories) if one exists.
2. 1901-02 and later AGMs (Burton United, Bristol City, Doncaster entry).
3. Qualifying-round clubs of the three Cups (only round 1 proper is staged).

## Fold (R-502, 2026-12-04)
- `incoming/R-502/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899-1900/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899-1900/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
