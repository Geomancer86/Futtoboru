# RP-02: 1965-66 First Division squads, 14 clubs without a squad

Source: StatsCrew (statscrew.com/worldfootball), the 1965-66 First Division page `l-ENGPRE/y-1965` for the club links, then per club one `stats/t-<code>/y-1965` page (League apps and goals, one-letter line G/D/M/F where printed) and one `roster/t-<code>/y-1965` page (full birth date and birthplace). It fetched without a bot check. The Wikipedia season pages of all 14 clubs are still 404 (Leeds tried under both `F.C.` and `A.F.C.`, Tottenham `F.C.`); national-football-teams.com is behind an Anubis bot check (dead); sheridan-dictates.com (Leeds) has match line-ups only, no totals.

## Clubs done (14 of 14 First Division clubs without a squad)
Men / evidence rows / positions written / new births (new men, birth printed on the roster page) / reused ids.
- leeds-united 22 / 22 / 10 / 1 / 21
- burnley 20 / 20 / 11 / 8 / 12
- chelsea 22 / 22 / 11 / 6 / 16
- west-bromwich-albion 21 / 21 / 16 / 8 / 13
- leicester-fosse 22 / 22 / 5 / 8 / 14
- tottenham-hotspur 24 / 24 / 11 / 9 / 15
- sheffield-united 22 / 22 / 12 / 17 / 5
- blackpool 22 / 22 / 10 / 14 / 8
- newcastle-united 22 / 22 / 11 / 10 / 11
- sheffield-wednesday 22 (11 existing cup-final men kept, extended) / 22 / 14 / 11 / 11
- nottingham-forest 24 / 24 / 14 / 17 / 7
- sunderland 21 / 21 / 8 / 10 / 11
- fulham 23 / 23 / 13 / 14 / 9
- blackburn-rovers 23 / 23 / 11 / 17 / 6

Every man listed has at least one League appearance on the stats page; roster-only men (no apps, e.g. Charlie Cooke and Allan Harris at Chelsea, who joined later) are not in a squad. Liverpool (15 men) and the other 7 R-809 clubs were not touched. Country is the birthplace country, except Tony Macedo (born Gibraltar, which is not a known country in the validator): `england`, the nation of his club.

## How people were matched
- Reused staged id only for exact name AND the same full birth date.
- Same surname AND same full birth date with a different first-name form (nicknames), reused: Michael/Mike O'Grady, Willie Irvine (same), Sam/Sammy Todd, Michael/Mike Stringfellow, David/Dave Gibson, Billy/Bill Brown, Edward James = Glyn James (Blackpool), Bryan/Pop Robson, David/Dave Hilley, David/Dave Hollins, Dave/David Craig, Johnny/John Fantham.
- Alex Elder: staged `alex-elder-1941` has 1941-04-25, StatsCrew 1941-04-24 (same name, year, Lisburn man at Burnley): reused, the one-day difference is for a correction if a better source decides.
- No placeholder (1865) person was merged: `don-weston-1865` (not tied) stays apart from the new `don-weston-1936`; run `placeholder_born_dupes.py` at fold if a certain pair shows. `trevor-hockey-small-heath-1865` is a different era; new `trevor-hockey-1943`.
- No two men sharing a name at one club.
- Births: all printed on the StatsCrew roster page for the man (a database page, not his own article). None guessed. Where the page prints no birthplace the note says so. `country` is the birthplace country (nationality not read).

## Gaps and cautions
- `cupApps` is null on every row: StatsCrew prints League figures only (FA Cup and League Cup not given). Whether its League apps include substitute appearances is not stated.
- StatsCrew data looks erratic in places: Terry Venables is listed with 1 League app at Tottenham for 1965-66 although he left Chelsea only in 1966: not staged for Tottenham (his Chelsea row kept). Names as printed: "Georges Heyes" (Leicester goalkeeper, id `georges-heyes-1937`), "Kenneth Foggo", "Thomas Sweenie", "Michael Stringfellow" are the page's forms. Check the figures against a club page where one exists.
- Positions: only the one-letter G/D/M/F lines the page prints (mapped to goalkeeper/defender/midfielder/forward, confidence low). Men printed with two letters (D, M / M, F / F, M) or none are not written (about half the men).
- Jim McCalliog (Chelsea 4 + Sheffield Wednesday 27) and Keith Kettleborough (Sheffield United 24 + Newcastle 18) have a row at two clubs because the pages list him at both (one id each).

## Next
1. Club pages / club history sites (swfc, burnleyfootballclub history, Toon1892-type) for FA Cup + League Cup apps and positions, and to check the StatsCrew figures.
2. Second Division 1965-66 (22 clubs) from StatsCrew `l-ENGCHA/y-1965`, same method (2 fetches per club).
3. Evidence for the 8 R-809 clubs with no apps (West Ham, Arsenal, Villa lists) from StatsCrew stats pages, and birth dates for their 1865 placeholders from the roster pages.

## Fold (RP-02, 2026-12-06)
- `incoming/RP-02/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 150 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/evidence_RP-02.json`: 310 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-02.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 13 new, 18 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1965-66/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
