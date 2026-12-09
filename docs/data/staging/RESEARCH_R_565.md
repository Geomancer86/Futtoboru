# R-565 research: Pack D reference data and season files, 1921-22 and 1922-23

Branch `ws/R-R-565`, 2026-12-04. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv`, `league_table_<s>_<div>.csv`, `facup_<s>.csv` (s = 1921-22, 1922-23); here `seasons/<s>/season.json` + `history.json`, `competitions.json` (football-league-third-north, football-league-third-south), `era/events.json` (1 event). Third Division naming: 1920-21 is one `_third` file (R-564); from 1921 `_third_north` and `_third_south`. Test: `tools/data/test_r565_pack_d.py`.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): one page holds all four divisions, final tables (`win_/draw_/loss_/gf_/ga_` parameters) and the four `match_HOME_AWAY` grids. The fetch tool returns a model summary, so each grid was read 6-8 home clubs per call, rebuilt in code and compared with the printed table (P W D L GF GA Pts). Every first-read mismatch was re-read raw by cell (and by "all lines containing the club code") and the printed cell used: 1921-22 First BUR v NEW 2-0 (first read 2-1 on the wrong row); 1921-22 Third South WAT v REA 2-2 (first read 2-1); 1922-23 First WBA v CHE 0-0 (first read 2-2); 1922-23 Second DER v HUL 0-2 and WHU v STP 0-1 (first read mixed up with the reverse fixture); 1921-22 Third North BRW v WAL 3-0 and CHF v WAL 1-0 / TRA 3-0 (transcription slips).
- Wikipedia "<s> FA Cup" (`action=raw`): calendar, rounds 1-4 proper with replays and further replays (R1R..R4R; second and third replays reuse the replay code), semi-finals with venues, final (Stamford Bridge 53,000; Wembley 126,047). Progression checked in code: 32/16/8/4/2/1 ties, each round's clubs = winners of the previous round, winners Huddersfield Town and Bolton Wanderers; the 1921-22 route also matches the staged era event `fa-1922-cup-final-huddersfield-preston`. "Millwall Athletic" (1921-22 R4 row) is `millwall-athletic`.
- Dick, Kerr Ladies page (en.wikipedia): FA ban of 5 December 1921, wording quoted in the event.
- No free source read prints League match dates for these seasons (the dead list applies): all league results are undated, `date` empty. Crowds only for the finals. FA Cup qualifying rounds not staged.

## Rows and checks
| File | Rows | Table check |
|---|---|---|
| results_1921-22_first / second | 462 / 462 | reproduce all 22 rows |
| results_1921-22_third_north | 380 | reproduces 18 of 20 rows (conflict below) |
| results_1921-22_third_south | 462 | reproduces all 22 rows |
| results_1922-23_first / second / third_north | 462 / 462 / 380 | reproduce all rows |
| results_1922-23_third_south | 462 | reproduces 20 of 22 rows (conflict below) |
| league_table_* (8) | 22/22/20/22 | P = 2 x (n-1), points 2W+D, order = points then goal average, total GF = total GA |
| facup_1921-22 | 88 (44 R1 incl. 12 replays, 22 R2, 12 R3, 7 R4, 2 SF, F) | progression exact, Huddersfield Town |
| facup_1922-23 | 88 (48 R1, 21 R2, 10 R3, 6 R4, 2 SF, F) | progression exact, Bolton Wanderers |

Page-internal conflicts, kept as printed (both cells read raw twice, the table not adjusted to fit the grid): 1921-22 Third North Chesterfield v Crewe cells (CRE v CHF 1-3 prints one more Chesterfield goal and Crewe goal against than the table rows gf_CHF 48 / ga_CRE 56); 1922-23 Third South Millwall and Queens Park Rangers (MIL v QPR 2-3 and QPR v MIL 2-3: grid gives Millwall GF 47 GA 43 and QPR 57/51 against the printed 45/40 and 54/49 and one draw less each). Tables are the printed ones; the test lists these four clubs.

## Ids
Manchester City `ardwick`, Manchester United `newton-heath`, Birmingham `small-heath`, Woolwich Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Gillingham `new-brompton`, Millwall `millwall-athletic`, Port Vale `burslem-port-vale`, Southport `southport-central` (renamed 1921 in its nameHistory), Chesterfield `chesterfield-fc`, Leicester City `leicester-fosse`, Corinthian `corinthians`. No new club records needed (all ids exist).

## History and events
- history.json: four tables + FA Cup final per season; 1921-22 also the 1921 Third Division North formation (year only, no day printed) and the 1922 promotion/relegation/re-election markers; 1922-23 the 1923 markers (Stalybridge Celtic marked resigned). Re-election votes, days and venues are not printed in the pages read.
- Already staged (not repeated): `league-1921-third-division-north-formed`, champions of both seasons, Cup finals, `league-1923-stalybridge-celtic-resign`, Aberdare election, Wembley opening, Home Championship matches.
- New event: `fa-1921-ban-women-football-members-grounds` (5 Dec 1921, day printed).

## Gaps
- All league match dates (no free dated page found); crowds; qualifying rounds. League opening and closing days are placeholders in the calendar.
- `staging.py validate --incoming R-565`: the only error is the `core/pack.json` seasons contiguity check (1915-21 are R-563/R-564's lane).

## Next
1. League dates from club season pages that print them (club by club).
2. Pack D 1923-24 and 1924-25: same method (3N 22 clubs from 1923-24).
3. Re-elections of 1922 and 1923 (meeting results) from the League history pages.

