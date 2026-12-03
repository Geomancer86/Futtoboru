# The Football League in 1892: two divisions, the Alliance absorbed, test matches (ALL-1892)

Reference for `docs/design/LEAGUE_1892.md`. Outcomes here (votes, who was elected, test-match results) are **reference
only (D17)**: History screens, the paper's "in the record" lines, calibration. The game's own votes decide its world.
Staged: `docs/data/staging/incoming/ALL-1892/` (4 era events, `proposed/league_1892_reference.json`). Researched 2026-12-02.

**Short answer to the producer.** There was **no merger vote between two leagues**: the League decided (March, confirmed
at its May 1892 annual meeting) to grow to **two divisions**, and its member clubs **voted** every newcomer in by ballot,
as at every annual meeting since 1888. The Alliance did not vote itself out; its clubs applied one by one, were elected,
and it ceased. So "clubs were given the vote" is exactly what happened, and the game can model it with its own votes.

## Sources
[FL91] https://en.wikipedia.org/wiki/1891%E2%80%9392_Football_League (vote table, from [FS]) ·
[FS] https://web.archive.org/web/20130928181352/http://www.footballsite.co.uk/Statistics/NonLeagueTables/FA1891-92.htm (cited, not opened) ·
[FL92] https://en.wikipedia.org/wiki/1892%E2%80%9393_Football_League · [FA] https://en.wikipedia.org/wiki/Football_Alliance
(cites Sheffield Independent 14 May 1892 p. 7 "The Football League", not read) · [D2] https://en.wikipedia.org/wiki/Football_League_Second_Division ·
[TM] https://en.wikipedia.org/wiki/Football_League_test_matches · [L88a] https://the1888letter.com/the-football-alliance-teams-who-didnt-make-the-league/
(quotes Dave Twydell) · [L88b] https://the1888letter.com/test-matches-the-first-football-league-play-offs/ ·
[PUL] https://playupliverpool.com/1892/05/13/the-football-league-the-annual-meeting-of-1892 (transcribes *Field Sports*, 23 May 1892) ·
[NLM] https://www.nonleaguematters.co.uk/forums/threads/election-to-the-football-league-history.18365/ (list from the Southport
Central site, which refused the fetch) · [SFS] https://www.stevesfootballstats.uk/football_league_history.html ·
[PV] https://en.wikipedia.org/wiki/1892%E2%80%9393_Burslem_Port_Vale_F.C._season · [SU] https://en.wikipedia.org/wiki/History_of_Sheffield_United_F.C. ·
[A91] https://en.wikipedia.org/wiki/1891%E2%80%9392_Football_Alliance. Refused or 403: historicalkits, englishfootballleaguetables, southportcentral.

## Facts
| # | Fact | Confidence | Source |
|---|---|---|---|
| 1 | **23 Mar 1892**, League meeting in **Birmingham**: "it was resolved that the Alliance would form the new Second Division for the next season". Proposer and vote not found. | unverified (one secondary quoting Twydell) | [L88a] |
| 2 | **Annual meeting, May 1892**: First Division (the old League) to **16**, a **Second Division of 12**. Day inferred **Fri 13 May 1892** (report in the Sheffield Independent of Sat 14 May; [PUL] filed under 13 May); place not found. | unverified (day inferred) | [SFS], [FA], [PUL] |
| 3 | 1891-92 bottom four: Accrington (11th), **WBA** (12th), Stoke (13th), Darwen (14th). WBA **excused re-election as FA Cup holders**, so 3 retired. Places at the vote: 3 retiring + 2 new = **5**. | unverified | [FL91] |
| 4 | First Division ballot: **The Wednesday 10, Nottingham Forest 9, Accrington 7, Stoke 6, Newton Heath 6** (all elected); Sheffield United 5, Darwen 4, Burton Swifts 1, Newcastle East End 1, Middlesbrough + Ironopolis 1 (combined), Liverpool Caledonians 0 (not elected). | unverified | [FL91] from [FS]; [NLM]; [SU] (United "polled only 5 votes") |
| 5 | The sum is 50: fits ten voting papers naming five each (14 members − 3 retiring − 1 = 10; whether WBA voted is unknown). | inference, not sourced | from #3, #4 |
| 6 | **The application form** asked an applicant to stay a candidate for the Second Division if it failed for the First. Liverpool (founded 1892) struck the clause out, applied for the First only, and were "out of it altogether"; they joined the Lancashire League. | unverified (contemporary press, transcribed) | [PUL]; [NLM] says "did not comply with regulations" |
| 7 | **Second Division 1892-93 (12)**: Darwen (failed re-election: the first club sent down), and eight Alliance clubs: Small Heath, Burton Swifts, Crewe Alexandra, Ardwick, Bootle, Lincoln City, Grimsby Town, Walsall Town Swifts; plus Sheffield United, Burslem Port Vale (3rd in the Midland League), Northwich Victoria (The Combination). Elected; **no vote figures found**. | unverified | [D2], [FL92], [NLM], [PV], [A91] |
| 8 | Sheffield United took the place left by **Birmingham St George's**, the only Alliance club that did not apply (insolvent, disbanded). | unverified | [FA], [SU] |
| 9 | Middlesbrough and Middlesbrough Ironopolis did not apply for the Second Division. | unverified (forum list) | [NLM] |
| 10 | **The Alliance ended** in 1892: its three strongest clubs (Forest champions, Newton Heath 2nd, Wednesday 4th) to the First, eight to the Second, St George's folded. No Alliance meeting to dissolve itself found. Sunderland Albion had left in 1891 (Northern League) and wound up in May 1892. | unverified | [FA], [A91], ALL-00 |
| 11 | **Test matches**, first played **22 Apr 1893**: bottom three of the First v top three of the Second, one-off on neutral grounds (replay if drawn). Winners "considered for election" to the First, losers "invited" to the Second. Who proposed them and when: **not found** (the 1892 decision is implied by the League's `promotion` rule, core event `league-1892-second-division`). | unverified | [TM], [L88b], [FL92] |
| 12 | 1893 results: Small Heath 1-1 Newton Heath (Victoria Ground, 4,000), replay 27 Apr Newton Heath 5-2 (Olive Grove, 6,000); Darwen 3-2 Notts County (Hyde Road, 5,000); Sheffield United 1-0 Accrington (Nottingham, 6,000). Darwen and Sheffield United went up; Notts County down; Newton Heath stayed; Accrington resigned rather than drop; Bootle also resigned in 1893. | unverified | [FL92], [TM] |
| 13 | The system ran 1893-95 as three ties, 1896-98 as a four-club mini league, and was dropped after 1898 (Stoke-Burnley draw) for automatic promotion and relegation. | unverified | [TM], [SFS] |

## Conflicts
- **Stoke's votes:** 6 ([FL91] from [FS]) vs 7 ([NLM]). Elected either way; 6 kept in the reference file.
- **Meeting day:** 23 March (Birmingham, decision in principle) vs the May annual meeting (elections). Not a conflict: two
  meetings. The existing staged events (`league-1892-alliance-clubs-elected`, `league-1892-darwen-demoted`,
  `press-1892-alliance-disbanded`) carry `1892-05-01` month dates; 13 May is the better guess (inferred).
- **Sheffield United's 1891-92 league:** Midland League ([NLM] list, [PV]) vs Northern League ([NLM] correction post).
- **Liverpool's refusal:** a struck-out clause ([PUL], contemporary) vs "did not comply with regulations" ([NLM]). Same thing.
- **Venue of Sheffield United v Accrington:** Castle Ground ([FL92]) vs Trent Bridge ([TM]); both Nottingham.
- **What a test-match win gave:** election "considered" ([TM]) vs "invited" ([L88b]); in 1893-95 every winner went up.

## Gaps
RS-92 (2026-12-03) re-searched and **did not find**: the May meeting's day and place (the Sheffield Independent of 14 May and Athletic
News of 16 May 1892 are not online; playupliverpool's transcription gives neither; englandfootballonline blocked); proposer and
seconder of the two-division motion (23 Mar 1892, Birmingham) and of the test matches (Wikipedia only says it "was decided");
Second Division ballot figures and the full applicant list; who voted on the Second Division; how many Second Division clubs
sought re-election in 1893; whether the Cup-holder exemption was a standing rule. **New:** Small Heath applied for the First
Division and failed (not on the printed ballot), Sheffield United's page dates their election "April 1892", the 1893 meeting
rejected 18 and 20 club motions seconded by Small Heath, and the Accrington test match was at Trent Bridge (5,000, Drummond 55')
per its article. Season data, test matches and conflicts: `SEASON_1892-93.md`; Stoke's 6 votes (three tables) vs 7 (one forum) unchanged.
