# Real results 1889-90 (RS-89, BOOK3PRO, 2026-12-02)

Reference data only (D17): engine calibration and history, never read by game code to decide or schedule a match the
player plays. Club ids are core/staging slugs; a cup club not in core or staging carries a proposed slug (listed in
`RESEARCH_1889-90.md`).

- `results_1889-90.csv`: the 132 League matches, same shape as `results_1888-89.csv`. Source keys: `SFS` =
  https://www.stevesfootballstats.uk/football_league_1889-90.html (131 dated rows), `WP-BUR` = Wikipedia
  "1889-90 Burnley F.C. season" (the missing 132nd match, Burnley 1-2 Blackburn Rovers, 22 Feb 1890, and 16 Burnley
  attendances). Every score was cross-checked against the results matrix of Wikipedia "1889-90 Football League"
  (131 of 131 equal). The recomputed table equals the published one for all 12 clubs (P W D L F A Pts): Preston 71-30 33,
  Everton 65-40 31, Blackburn 78-41 27, Wolves 51-38 25, West Brom 47-50 25, Accrington 53-56 24, Derby 43-55 21,
  Villa 43-51 19, Bolton 54-65 19, Notts County 43-51 17, Burnley 36-65 13, Stoke 27-69 10. Attendances: only
  Burnley's matches (16); the rest are a gap. (`check_results_1888-89.py` compares to the 1888-89 table, so it reports
  a mismatch on this file by design.)
- `facup_1889-90.csv`: the FA Cup 1889-90 in the `facup_1888-89.csv` shape. Rounds `Q1`-`Q4` (+`r` replays) are the
  qualifying rounds, `R1`-`F` the proper rounds. Source `WP-FAC` = Wikipedia "1889-90 FA Cup", `WP-FAC-Q` = "1889-90 FA
  Cup qualifying rounds". Walkovers and byes have no goals. Voided ties (Accrington v West Brom R1 first match, The
  Wednesday v Notts County R3 and its replay, Wolves v Stoke R3) are kept with a note. Semi-final venues and all
  attendances are not sourced. Final: Blackburn Rovers 6-1 The Wednesday, 29 Mar 1890, Kennington Oval.

## FA Cup entry and exemptions (WP "1889-90 FA Cup")
First round proper = 32 clubs: 12 League clubs + 10 other clubs exempt to the proper rounds + 10 qualifiers.
- Exempt League clubs (12): Preston North End, Everton, Blackburn Rovers, Wolverhampton Wanderers, West Bromwich Albion,
  Accrington, Derby County, Aston Villa, Bolton Wanderers, Notts County, Burnley, Stoke.
- Other exempt clubs ("byes", 10): Newton Heath, Old Westminsters, Sunderland, The Wednesday, Sunderland Albion, Bootle,
  Old Carthusians, Nottingham Forest, Grimsby Town, Birmingham St George's.
- Qualifiers (10): Swifts, Distillery, South Shore, Derby Midland, Lincoln City, Chester, Newcastle West End, Small
  Heath, Clapton, Sheffield United.
- Entry list: the page gives no entrant total. The 4 qualifying rounds name 114 distinct clubs, 22 more start at the
  proper rounds: 136 clubs seen. Scratched clubs are not recorded (gap). Walsall Town Swifts, Darwen, Crewe Alexandra
  and Long Eaton Rangers (Alliance) entered the qualifying rounds, i.e. were not exempt.
- Sunderland Albion beat Bootle on the field 3-1 in round 1 but were disqualified (ineligible Sawers and McKechnie);
  Bootle went on to the quarter-final (0-7 v Blackburn).

## League annual meetings
Reference only. Dates are not found in any source yet (gap).
- **1889 (after 1888-89, for 1889-90)**, vote as listed by https://www.stevesfootballstats.uk/division_one_1888-1889.html
  ("Re-election"): Stoke 10 (the page prints "10 teams", read as votes), Burnley 9, Derby County 8, Notts County 7: all
  four re-elected. Not elected: Mitchell (Birmingham) St George's 5, The Wednesday 4, Bootle 2, Sunderland 2, Newton
  Heath 1, Grimsby Town 0, South Shore 0, Sunderland Albion 0, Walsall Town Swifts 0. Wikipedia "1888-89 Football
  League" agrees that the four bottom clubs were re-elected. Unverified against a primary source (press report of the
  meeting); the 1889-90 Football League page's "no vote taken" refers to the 1890 meeting, not this one.
- **1890 (after 1889-90, for 1890-91)**: "no vote was taken"; Burnley and Notts County re-elected; Sunderland elected in
  place of Stoke (Stoke to the Football Alliance); applications of Bootle, Darwen, Grimsby Town, Newton Heath and
  Sunderland Albion rejected (Wikipedia "1889-90 Football League", englishfootballstats 1889/90 as cited there). The page
  does not explain why only Burnley and Notts County (not Bolton, 9th) are named among the bottom four.
