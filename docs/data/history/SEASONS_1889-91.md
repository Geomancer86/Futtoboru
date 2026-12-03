# Seasons 1889-90 and 1890-91: the League, its elections, reference data (RS-90)

Lane b3/RS-90, 2026-12-03. Staging only (D42); reference files are never read by play (D17). Companion staging text:
`docs/data/staging/RESEARCH_1889-90.md`, `RESEARCH_1890-91.md`, `incoming/ALL-00/RESEARCH.md` (the Alliance).

## What this lane added
| File | Content |
|---|---|
| `docs/data/results_1890-91.csv` | all 132 League matches with dates (stevesfootballstats.uk); every club's P/Pts/GF/GA reproduces the Wikipedia table (Sunderland +2 before the deduction) |
| `docs/data/league_table_1889-91.csv` | final League tables of both seasons (Wikipedia), notes for election outcomes |
| `docs/data/facup_1890-91.csv` | FA Cup 1890-91 from the first round proper to the final (Wikipedia); no qualifying rounds |
| `incoming/RS-90/proposed/league_1889-91_reference.json` | members and how they got there, 1889/1890 meetings, the 1891 ballot with votes |
| `incoming/RS-90/era/events.json` | 2 events: Sunderland's two-point deduction; the 1891 ballot votes |
| `incoming/RS-90/seasons/1890-91/squads.json` | Preston +2 men (inferred from career spans) |
`results_1889-90.csv` (132 matches) and `facup_1889-90.csv` already existed and also reconcile with the 1889-90 table.

## Members and elections
- **1889-90**: the same twelve founders. Bottom four of 1888-89 (Stoke 12, Notts County 12, Derby 16, Burnley 17 points) were
  re-elected in summer 1889. No vote counts or applicants are printed in any source reached.
- **1890 meeting** (summer 1890): no vote was taken. Burnley (11th) and Notts County (10th) re-elected, Sunderland elected for
  Stoke (12th, 10 points, 27 goals for). Rejected Alliance applicants named on Wikipedia: Bootle, Darwen, Grimsby Town, Newton
  Heath, Sunderland Albion. Stoke went to the Alliance and won it in 1890-91.
- **1890-91**: Everton champions (29), Preston 27, Notts County 26; Sunderland 7th on 23 after a two-point deduction for an
  unregistered player. Bottom four (Villa, Accrington, Derby, WBA) sought re-election.
- **Summer 1891 ballot** (needed for RS-91, found here): Accrington 8, Aston Villa 8, Darwen 7, Stoke 7, Derby 6, WBA 6,
  Ardwick 4, Nottingham Forest 1, Sunderland Albion 1, Newton Heath 0. All four re-elected, Darwen and Stoke elected (14).

## Calibration notes (reference only)
- 1889-90: 611 goals in 132 matches (4.63 a match), mean attendance 5,466, biggest win Preston 10-0 Stoke (14 Sep 1889).
- 1890-91: 554 goals in 132 matches (4.20 a match; summed from the CSV), 9-0 Derby v Wolves (10 Jan 1891), 8-5 Derby v
  Blackburn (6 Sep 1890). Top scorer Jack Southworth 26 (Wikipedia). 1889-90 top scorer Jimmy Ross 24.
- **Frost 1890-91**: the Nov 1890 to Jan 1891 frost is already in staging events (`press-1890-great-frost-begins`,
  `...-ends`). From the results CSV, derived (not a sourced list of postponements): of 22 matchdays, Saturdays 13 and 20 Dec
  (4 of 6 played), 10 Jan (4), 24 Jan (3) and the whole of Feb are thin; 18 matches were played on non-Saturday dates
  (Mondays to Thursdays, e.g. 15, 26, 27, 29 Dec; 1 Jan; 5, 10 Feb), some of them rearranged fixtures; the last match is 18 Apr 1891. Use as a distribution, not as
  per-match postponement facts.

## Squads: where we are (staging, League clubs)
Men per club (staged `seasons/<s>/squads.json`; sourced = Wikipedia season/player page, unverified birth or better):
1889-90: Preston 12, Everton 20, WBA 20, Burnley 21, Notts 17, Stoke 25, Villa 18, Wolves 13, Blackburn 15, Bolton 11,
Accrington 18, Derby 6. 1890-91: Everton 16, Sunderland 11, Burnley 11, WBA 11, Villa 14, Stoke 11 (Alliance), Blackburn 13,
Bolton 12, Wolves 12, Notts 15, Accrington 10, Preston 9 (after this lane), Derby 6.
Every staged man has a source; "verified" is rare, most are `unverified`, a few `placeholder` birth years (1865).

## RS-90b squad pass (2026-12-03)
Reached from the research environment: Wikipedia only (player pages, club "List of ... players"), national-football-teams.com
(Derby 1889-90: 3 men with birth dates), avdb.co.uk (Villa match profiles, no line-ups). Blocked or down: englandfootballonline
(connection reset), 11v11 and fbref (403), worldfootball (402), wolvescompletehistory.co.uk (connection refused; its match
pages print both teams' line-ups, so it is the best next source for every club). Result: the earlier lanes had already staged
every 100-plus-appearance man on the Wikipedia club lists (Blackburn, Bolton, Wolves checked: nothing new). Added in
`incoming/RS-90b`: Derby 1889-90 +4 (Bakewell, Williamson, Ferguson, Morley; 6 to 10), Derby 1890-91 +1 (Ferguson; 6 to 7),
all `unverified` (club years on player pages, season inferred), no new people. The 14-man target is still missed by every club
below; the lists in "Squads: where we are" stand, with Derby now 10 and 7.
Shortfall vs 14 (staged men, both squad files): 1889-90 Derby 10, Bolton 11, Preston 12, Wolves 13; 1890-91 Derby 7, Preston 9,
Accrington 10, Sunderland 11, Burnley 11, WBA 11, Stoke 11, Bolton 12, Wolves 12, Blackburn 13. Next step: wolvescompletehistory
line-ups per match (Wolves plus all opponents) and a club-history book, each man needing a birth year before he can get an id.

## Gaps (RS-90b)
- Wikipedia has no 1889-90 or 1890-91 season page (404) for Preston, Bolton, Blackburn, Notts County 1890-91, Wolves, Derby,
  Accrington. Squads for these need englandfootballonline / a club history book; they stay thin (Derby 6).
- No vote counts for 1889 or 1890 (Wikipedia says none taken in 1890). Athletic News, Field Sports and the Football League
  minute book are the places to look; meeting days and venues (1889, 1890, 1891) are unsourced.
- The 1891 ballot counts are one source (Wikipedia 1890-91 League page); the page's year labels and the ALL-00 note
  ("seven applicants in 1890") disagree with the five named here: check.
- FA Cup 1890-91 qualifying rounds, attendances and venues; FA Cup 1889-90 is in `facup_1889-90.csv`.
- Attendances for 1890-91 League matches (none), Sunderland deduction date, 1890-91 top scorers per club.
- Goal nets, 1890 and 1891 law changes: already in core era events (`press-1889-brodie-goal-nets`,
  `ifab-1890-no-goal-from-goal-kick`, `press-1891-first-goal-nets`, `ifab-1891-*`); nothing new found for 1889-91.

## Sources
- S1 https://en.wikipedia.org/wiki/1889%E2%80%9390_Football_League and 1890%E2%80%9391 (tables, elections, ballot)
- S2 https://stevesfootballstats.uk/football_league_1890-91.html (dated results)
- S3 https://en.wikipedia.org/wiki/1890%E2%80%9391_FA_Cup and 1888%E2%80%9389_Football_League (re-election 1889)
- S4 https://en.wikipedia.org/wiki/List_of_Preston_North_End_F.C._players (career spans)
- Not reached: rsssf (404 on the guessed URL), englandfootballonline, enfa, 11v11, the1888letter (no AGM coverage).
