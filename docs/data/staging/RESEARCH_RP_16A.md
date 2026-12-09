# RP-16a: England 1965-66 cups (Football League Cup, FA Charity Shield 1965, FA Cup rows)

Sources, one request at a time: Wikipedia "1965-66 Football League Cup", RSSSF https://www.rsssf.org/tablese/engleagcuphistfull.html (1965-66 section, read; the page is large, only the first 100,000 characters were needed), Wikipedia "1965 FA Charity Shield", Wikipedia "1965-66 FA Cup" (two reads: the third round with its Date column, then all later rounds; text past character 100,000 not read). Wikidata not used. Page text was read through the fetch tool's summary, so spellings and cell text are as that tool returned them.

Starting state: `seasons/1965-66/season.json` had the `fa-cup-1965-66` edition (participants and notes only) and no League Cup or Charity Shield edition; there were no FA Cup rows at all (no `facup_1965-66.csv`; `facup_*.csv` stops at 1938-39), and `competitions.json` had no League Cup or Charity Shield. The Scottish file `leaguecup_1965-66.csv` is the Scottish League Cup, so the English one is `englishleaguecup_1965-66.csv`.

| Competition | File | Ties | Rows | Gaps |
|---|---|---|---|---|
| Football League Cup 1965-66 | `englishleaguecup_1965-66.csv` | R1 19, R2 32, R3 16, R4 8, R5 4, SF 2 (two legs), F 1 (two legs) = 82 ties | 106 (79 first matches, 21 replays, 4 semi-final legs, 2 final legs) | tie dates blank for first matches of R1, R3, R4, R5; no attendance or venue except the final |
| FA Charity Shield 1965 | `charityshield_1965.csv` | 1 | 1 | none |
| FA Cup 1965-66 (round 3 proper to final) | `facup_1965-66.csv` | R3 32, R4 16, R5 8, R6 4, SF 2, F 1 = 63 ties | 81 (replays: R3 6, R4 6 incl. one second replay, R5 2, R6 4) | rounds 1-2 proper and qualifying not staged; attendances only for SF2 and final |

Row count check for the League Cup: 28 (R1) + 36 (R2) + 20 (R3) + 11 (R4) + 5 (R5) + 4 (semi-final legs) + 2 (final legs) = 106.

## Football League Cup 1965-66
- Format as printed: 83 of the 92 clubs entered; 38 (clubs ranked 55th to 92nd in 1964-65) in round 1, 45 byes into round 2; replays on drawn single matches; two-legged semi-finals and final.
- Wikipedia and RSSSF agree on every score of every tie, replay, semi-final leg and final leg (RSSSF prints the semi-final and final legs as two scores on one line, e.g. West Ham United 2-1 / 1-4 West Bromwich Albion; the home side of each leg follows Wikipedia). No score was changed to fit.
- Dates: Wikipedia prints a date for each second-round tie (21 or 22 September), replay, semi-final leg and final leg only. First matches of rounds 1, 3, 4 and 5 have no date on the page (round main dates 1 Sep, 13 Oct, 3 Nov, 17 Nov are in its calendar table, not tie dates), so the date cells are blank and the source cell says so. RSSSF prints no dates except the final's.
- Final: first leg 9 March 1966, West Ham United 2-1 West Bromwich Albion, 28,341, Boleyn Ground (half-time 0-0, referee D. Smith); second leg 23 March 1966, West Bromwich Albion 4-1 West Ham United, 31,925, The Hawthorns (half-time 0-0, referee J. Mitchell); aggregate West Bromwich Albion 5-3. Semi-finals: West Bromwich Albion 6-3 Peterborough United on aggregate, West Ham United 10-3 Cardiff City on aggregate.
- Round 5 replay West Ham United 1-0 Grimsby Town (15 December 1965) and the West Bromwich Albion v Peterborough second leg (also 15 December) are as printed.
- `after extra time` is recorded in the source cell for Reading 1-0 Port Vale (R1 replay), Millwall 3-1 Middlesbrough (R3 replay) and Burnley 2-1 Stoke City (R4 replay).
- Clubs: all reuse existing ids. Mapped by identity of the continuous club as in the staged 1965-66 editions: Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, Leicester `leicester-fosse`, Birmingham `small-heath`, Leyton Orient `clapton-orient`, Millwall `millwall-athletic`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Southport `southport-central`, Stoke `stoke`, Bournemouth `afc-bournemouth`, Chesterfield `chesterfield-fc`. No new club.
- Competition: new `football-league-cup` record in incoming `competitions.json`, shaped like `scottish-league-cup`. Edition `football-league-cup-1965-66` (83 participants) added to the incoming `seasons/1965-66/season.json`.

## FA Charity Shield 1965
Manchester United 2-2 Liverpool, Old Trafford, 14 August 1965, 48,502; the page prints "shared the Charity Shield". Scorers (not staged, no column): Best 28', Herd 81' for United; Stevenson 38', Yeats 86' for Liverpool; referee Jim Finney. Round label `F`. New competition `fa-charity-shield`; edition `fa-charity-shield-1965`.

## FA Cup 1965-66: comparison with the page
No FA Cup rows were staged, so there were no differing scores to fix; the whole competition from round 3 proper is the "missing ties" list, now added. Round 3 proper: every tie and replay has its own printed date (22 January 1966 except Huddersfield Town v Hartlepools United 24 January and Cardiff City v Port Vale 26 January; replays 24-26 January). Rounds 4-6: dates were taken from the page's summary as 12 February, 5 March, 26 March with the printed exceptions (replays and second replays dated); the Shrewsbury Town 4-3 Carlisle United second replay (21 February) is at Deepdale. Semi-finals 23 April 1966: Everton 1-0 Manchester United (Burnden Park, no attendance printed), Sheffield Wednesday 2-0 Chelsea (Villa Park, 62,000). Final 14 May 1966, Wembley, 100,000: Everton 3-2 Sheffield Wednesday.
- Edition fix: the edition note said the staged participants lack five non-league clubs; Folkestone Town and Corby Town now have new ids (`folkestone-town-1965`, `corby-town-1965` in incoming `clubs.json`, not merged with the staged `folkestone` of 1890-91 on the name alone) and were added to the edition's participants. Altrincham, Bedford Town and Hereford United already had ids.
- The tool reading the page text dropped per-tie venues for replays; only the Deepdale venue and the semi-final/final venues are staged.
- Left: rounds 1 and 2 proper (Sat 13 November and early December 1965; 80 and 40 clubs, about 44 non-League clubs without ids) and the qualifying rounds. A follow-up batch would need a club-id lane for the non-League clubs first.
- Round dates for rounds 4-6 first matches rely on the page summary stating that every tie prints its own date; they were not individually quoted (round 3 was). Re-check on promotion if a date matters.

## Left
- League Cup first-match dates for rounds 1, 3, 4, 5 (no source read prints them; Soccerbase, the page's own source, not read).
- League Cup attendances and venues except the final.
- Charity Shield and FA Cup goalscorers (no column).

## Fold (RP-16a, 2026-12-06)
- `incoming/RP-16a/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
