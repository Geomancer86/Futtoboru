# R-464: goalscorers 1888-89..1892-93 (League and FA Cup proper rounds)

File: `proposed/scorers_1888-93.json`, 1,739 rows (one per goal; 22 own goals) in 567 matches. Each row: season, competition (`football-league` / `fa-cup`), round (cup only, CSV round code), date, homeId, awayId (as in `docs/data/results_*.csv` / `facup_*.csv`), teamId (the side credited with the goal), personId (always null, see below), nameAsPrinted, minute (always null: no page prints minutes), ownGoal, source (the season page URL), note (only where the page lists fewer names than goals).
Core gamedata has no scorers file (grep `scorer` hits only squads/people/fans/history text).

## Method
Source: Wikipedia club season pages, fetched with the fetch tool (its page summary was asked for a fixed one-line-per-match format, so every row is a transcription of that output, not of the raw HTML). A page's match is kept only when the page score, read from the page club's side, equals the reference CSV score for the same two clubs (date exact, or one unique candidate with the same score within 7 days League / 14 days Cup, see Date conflicts). Home/away as printed by the summary was NOT trusted (it contradicted the CSV several times); the CSV decides. A match whose list names more men than the team's goals was dropped; fewer: the listed men are kept with a `note` ("page lists n of m goals"). "Unknown" entries and the Burnley "scrimmage" entries are not scorers: Unknown is dropped (counts as unlisted), "scrimmage" is kept as printed with a note. Names are as printed (surname only or full name, misprints such as "Alf Miward", "Edgard Chadwick" kept). personId is null everywhere: no row was matched to a staged man by surname.
Own goals: the page prints "Name OG" / "(o.g.)" / bare "OG"; teamId is the side that scored, the man named is an opponent. Everton Derby 15 Mar 1890: two own goals by Ferguson and Williamson.
Not used: Everton Chronicles and other sites (no time; Wikipedia pages already cover Everton fully).

## Pages read (club-seasons with scorers used)
- 1888-89: Everton, Aston Villa, Preston, Blackburn, Burnley, Bolton, West Brom, Notts County.
- 1889-90: Everton, Burnley, West Brom, Preston (Stoke 14 Sep 1889 only: the page lists no other scorers).
- 1890-91: Everton, Aston Villa, Sunderland, West Brom, Burnley.
- 1891-92: Everton, Aston Villa, Sunderland, West Brom, Burnley, Stoke.
- 1892-93: Everton, Aston Villa, Sunderland, West Brom, Stoke, Newton Heath.
Matches covered (matches with at least one scored row): League 1888-89 113, 1889-90 52, 1890-91 76, 1891-92 112, 1892-93 135; FA Cup proper rounds 17, 4, 9, 15, 8.

## Pages with no scorers or no page
- 404: 1889-90 Blackburn Rovers, Bolton Wanderers; 1890-91 Preston, Blackburn, Bolton, Wolves, Notts County, Accrington; 1892-93 Burnley, Preston, Nottingham Forest, Sheffield Wednesday; 1891-92 Preston.
- Derby County has one all-seasons page (no match rows). Liverpool 1892-93 page is the Lancashire League only (the page read was cut off before the Football League matches: not read to the end).
- Pages that list no scorers: Aston Villa 1889-90 (all match rows empty), Aston Villa 1891-92 FA Cup, Preston 1889-90 (except one match), Everton 1888-89 FA Cup (none played), Bolton 1888-89 FA Cup (qualifying only).
- Not used (garbled): Wolves 1888-89 page: the fetch summary mixed the opponents' scorers into Wolves' lines (e.g. Preston's names against Preston), so it was dropped. Everton 1890-91 and others were fine.
- The Sunderland 1891-92 page was read only to character 100,000 of 103,738 (the tail is the end of the page, past the Cup rows).
- Not tried: Derby, Accrington, Darwen, Sheffield United, Small Heath, Ardwick, Walsall, Lincoln, Grimsby, Crewe, Northwich, Burton Swifts, Port Vale, Bootle, Second Division pages (1892-93 second division matches carry no rows).

## Conflicts and oddities
- Date conflicts (page date differs from the CSV; CSV date used, score and teams agree): Blackburn v Wolves FA Cup SF page 19 Mar 1889 / CSV 16 Mar 1889; Everton v West Brom page 23 Mar 1890 / CSV 22 Mar; Everton v Stoke FA Cup page 3 Feb 1890 / CSV 1 Feb; Burnley v Derby page 25 Jan 1891 / CSV 24 Jan; Burnley v Preston page 2 Feb 1891 / CSV 5 Feb; Sunderland v Notts County FA Cup SF page 14 Feb 1891 / CSV 28 Feb; Everton v Notts County page 23 Apr 1892 / CSV 16 Apr; Everton v Accrington page 24 Oct 1892 / CSV 22 Oct; Everton v Preston FA Cup SF page 14 Mar 1893 / CSV 4 Mar.
- Aston Villa page 12 Sep 1892 lists "Lewis Campbell" for a 0-1 defeat at Stoke (no Villa goal, not marked as an own goal): not entered.
- Sunderland 1890-91 page lists Hughie Wilson as scorer of the 0-2 SF replay (the page score gives Sunderland 0): not entered. Sunderland 1890-91 Notts County 13 Dec 1890 abandoned match not in the CSV.
- Burnley 1890-91 page prints "scrimmage" for one goal of two matches (Derby 24 Jan 1891 4-2, Notts County 15 Mar 1890 3-0 in 1889-90, and Aston Villa 5 Oct 1889).
- Aston Villa 1890-91 page: many lists differ from the score (kept only the rows with listed names <= goals).
- Villa FA Cup 1890-91 13-1 Casuals: no scorers listed.

## Next
1. Everton Chronicles and Wikipedia pages for Preston/Blackburn/Bolton/Derby/Notts/Wolves 1889-93 do not exist; look for the same clubs on the club history sites (e.g. Blackburn "Rovers Archive", Villa "Villa Chronicles") once a free one is found.
2. Link scorers to staged men (personId) only for names printed in full whose man is staged at that club that season (Everton, Villa, Sunderland full names mostly are).
3. Second Division 1892-93 (Small Heath, Ardwick, Bootle) and the Football Alliance season pages.
