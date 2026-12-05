# R-507 (PACK B, D56): reference data 1902-03, 1903-04, 1904-05

Branch `ws/R-R-507`. Files: `docs/data/results_<s>_first/second.csv`, `league_table_<s>_first/second.csv` (12 files), `facup_1902-03.csv`, `facup_1903-04.csv`, `facup_1904-05.csv`. Method of R-501.

## Sources (fetch tool only)
- Wikipedia "<season> Football League" (`action=raw`): both divisions' final tables and the full home/away grids, read 5-6 home clubs per call (`|match_HOME_AWAY=score`, 306 cells per division). Each division was rebuilt from the grid in code and compared with the printed table (P W D L GF GA Pts per club): all six divisions exact on the first read, no misread cell. Table order is the printed order (ties on points as printed, e.g. 1902-03 Second Division Glossop, Gainsborough, Burton United).
- Wikipedia "<season> FA Cup": first round proper to final with replays (`R1R`.. `R3R`, `SFR`; second replays reuse the code, as in 1893-98), semi-final/replay venues and final venue/attendance where printed. These pages have no quarter-final section (third round = last 8). Qualifying rounds not staged.
- footballsite.co.uk club season pages `Statistics/Seasons/<s>/ClubResults/<s>.<Club>.html` (links taken from the `Div1<s>.htm` / `Div2<s>.htm` index pages): dates only (no crowds on these pages). Pages exist for 8 + 8 clubs (1902-03), 9 + 7 (1903-04), 8 + 9 (1904-05). Each page row was checked in code: weekday against the year (Sep-Dec = first year), and home/away/score against the Wikipedia grid; a row is dated only when it matches, and two pages printing the same match agree (0 date conflicts). Rows rejected: Liverpool 1902-03 "Sat 28 Mar H Wednesday 2-4" (not a fixture; grid says 4-2 on 4 Oct), Liverpool 1903-04 "Mon 13 Feb" (weekday wrong), Aston Villa 1904-05 "Sat 5 Apr A Newcastle" (weekday wrong; the Newcastle page gives Wed 5 Apr). The URL of each page that printed the date is appended as ` date:<url>`.
- stevesfootballstats.uk was not read (budget); crowds are empty in all results files.

## Rows per file and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1902-03_first | 306 | 215 | reproduces all 18 rows |
| results_1902-03_second | 306 | 216 | reproduces all 18 rows |
| results_1903-04_first | 306 | 233 | reproduces all 18 rows |
| results_1903-04_second | 306 | 196 | reproduces all 18 rows |
| results_1904-05_first | 306 | 216 | reproduces all 18 rows |
| results_1904-05_second | 306 | 234 | reproduces all 18 rows |
| league_table_* (6) | 18 each | | notes as printed |
| facup_1902-03 | 37 (16 R1, 5 R1R, 8 R2, 1 R2R, 4 R3, 2 SF, 1 F) | | |
| facup_1903-04 | 39 (16 R1, 4 R1R, 8 R2, 2 R2R, 4 R3, 2 R3R, 2 SF, 1 F) | | |
| facup_1904-05 | 44 (16 R1, 9 R1R, 8 R2, 2 R2R, 4 R3, 1 R3R, 2 SF, 1 SFR, 1 F) | | |

Final attendances 63,102 / 61,374 / 101,117 as printed. Second replays reuse the replay code (1902-03 R1 Notts County v Southampton; 1903-04 R2 Derby v Wolves; 1904-05 R1 Newcastle v Plymouth, Fulham v Reading).

## Ids and notes
- Manchester City = `ardwick`, Manchester United = `newton-heath`, Woolwich Arsenal = `royal-arsenal`, The Wednesday = `sheffield-wednesday`, Glossop = `glossop-north-end`, Chesterfield = `chesterfield-town`, Small Heath = `small-heath`. All ids exist in staging clubs (also `bradford-city`, `burton-united`, `doncaster-rovers`, `stockport-county`, `stockton`, `plymouth-argyle`, `bristol-rovers`, `fulham`, `portsmouth`, `reading`, `southampton`, `millwall-athletic`, `luton-town`, `tottenham-hotspur`). No new slugs.
- Notes column (from the pages): 1902-03 First: champions Wednesday, Grimsby and Bolton relegated. Second: Man City champions and promoted, Small Heath promoted, Doncaster failed re-election (the infobox and status field; the page's results section lists Stockport and Burnley as re-elected). 1903-04 First: Liverpool and West Brom relegated. Second: Preston champions and promoted, Woolwich promoted, Stockport failed re-election, Glossop and Leicester re-elected. 1904-05 First: no relegation printed (1905 expansion); Second: Liverpool champions/promoted, Bolton promoted, Port Vale and Burton re-elected, Doncaster failed re-election.
- Abandoned 1904-05 Everton v Woolwich Arsenal (26 Nov 1904, "Abandoned*" on both club pages): only the completed 22 Apr 1905 match (Woolwich 2-1) is a row, as in the Wikipedia grid.
- 1902-03 FA Cup R1 Notts County v Southampton second replay at St Andrew's (Small Heath's ground, as printed); venue column otherwise empty except semi-finals and the final.
- 1903-04 FA Cup R1 West Brom v Nottingham Forest is dated 10 Feb 1904 (printed date; first replay 13 Feb).

## Gaps
- Undated rows: 91+90 (1902-03), 73+110 (1903-04), 90+72 (1904-05), i.e. matches between clubs with no footballsite page. No crowds anywhere (footballsite prints none; stevesfootballstats not read).
- Grid cells with rivalry links (`[[Merseyside derby|3-1]]`) were read as the score inside the link.

## `--pack-ready` (1902-03, 1903-04, 1904-05)
2 blockers each: clubs not in core (staged only) and no squad record for the clubs listed in the report. Results and tables of both divisions "reproduced"; season.json, history.json and facup csv present.

## Next
1. Fill undated rows and crowds from stevesfootballstats.uk season pages (1902-03..1904-05) and footballsite pages of the remaining clubs once they exist.
2. FA Cup qualifying rounds and crowds of the proper rounds.
3. 1905-06 onward (20-club divisions).

## Fold (R-507, 2026-12-04)
- `incoming/R-507/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
