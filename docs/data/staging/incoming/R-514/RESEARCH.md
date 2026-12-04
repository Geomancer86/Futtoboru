# R-514: spot-check of R-512 and scorers 1902-05 for clubs R-512 did not read

Files: `proposed/scorer_fixes_R-514.json` (2 fixes), `proposed/scorers_1902-05_R-514.json` (R-464 row shape, in progress).

## Method and caveat
Same as R-512/R-480: Wikipedia `index.php?title=...&action=raw` through the fetch tool, which runs a small model and rebuilds the text; for the spot-check the model was asked to quote the wikitext lines verbatim. New rows: the model's per-match list, then a script checked each match against the CSV (pair, orientation, page score = CSV score, date within 7 days League / 14 Cup, names per side <= CSV goals; a side with more names than goals is dropped; a side R-512 already has is not repeated). An undated CSV row matched on a unique pair + orientation + score takes the page date and the note "date from the page, the CSV row has no date". Scorer lists still rest on the tool's rebuild.

## 1. Spot-check of R-512 (24 matches: 22 ok, 2 mismatches)
Raw wikitext lines for: Liverpool 02-03 (Notts County 14 Feb 1903, Middlesbrough 1 Nov 1902); Man City 04-05 (Small Heath 31 Dec, Middlesbrough 15 Oct), 03-04 (Stoke 2 Jan 1904), 02-03 (Port Vale 18 Oct 1902); Man United 02-03 (Lincoln 7 Mar), 03-04 (Chesterfield 25 Dec), 04-05 (Burton Utd 17 Dec, Port Vale 31 Dec); Small Heath 02-03 (Lincoln 20 Dec), 03-04 (Derby 1 Sep), 04-05 (Bury 2 Jan); Stoke 02-03 (Sunderland 8 Nov), 03-04 (Everton 12 Dec, Sheffield Utd 19 Sep), 04-05 (Arsenal 11 Mar); Aston Villa 02-03 (Notts County 8 Nov, Forest 10 Jan), 03-04 (Forest 16 Apr, Middlesbrough 21 Nov), 04-05 (Preston 3 Dec, Man City 9 Nov, Everton 22 Oct).
- ok (22): every other match, names and counts as in R-512 (Peddie 3, Allan 3 + 3, Garraty (pen), Arkesden 2 ...).
- mismatch 1: Liverpool v Middlesbrough 1 Nov 1902 (5-0). Page: `Raybould {{goal|2||15||53}}`, `Chadwick {{goal|50}}`, `Cox {{goal|67}}`; Raybould = three goals. R-512 entered Chadwick, Cox only. Fix: add Raybould x3.
- mismatch 2: Everton 3-2 Aston Villa 22 Oct 1904. The Villa page prints Villa's two scorers in `goals1` (Everton's slot); R-512 credited Everton (3 goals). Fix: teamId aston-villa. Other Villa 1904-05 rows with the same slot habit (Sheffield Wednesday 24 Sep) were already credited to Villa.
Also found: no other row from the six pages has a credited side other than the page's own club except the Liverpool 1902-03 page, which prints both sides by design.

## 2. New scorers (431 rows, 214 matches; `proposed/scorers_1902-05_R-514.json`)
Every match is one CSV row (pair, orientation, page score = CSV score; date within 7 days League / 14 Cup; one flipped-orientation case, Port Vale v Doncaster 19 Nov 1904, CSV has it at Doncaster: note on the row). Rows with the note "date from the page, the CSV row has no date" carry the page date. "page lists n of m goals" where the page names fewer than the CSV goals ("unknown" scorers dropped).
| Source | Rows | Matches |
|---|---|---|
| Wikipedia `1902-03 / 1903-04 / 1904-05 Burslem Port Vale F.C. season` (the "Port Vale F.C. season" titles are redirects) | 62 / 64 / 55 | 29 / 25 / 25 |
| Wikipedia `1903-04 Bradford City A.F.C. season` | 42 | 22 |
| Wikipedia `Tottenham Hotspur F.C. season` 1902-03 / 03-04 / 04-05 (FA Cup ties v League clubs, Spurs' side only) | 5 / 4 / 3 | 3 / 3 / 3 |
| lfchistory.net game pages (`/games/4177..4245`, one per Liverpool match; both sides' scorers with minutes), Liverpool 1903-04 and 1904-05 (every league match) | 196 | 62 |
lfchistory.net is a free club-history site that answered the fetch tool (no bot check). Minutes are entered only where the page prints one (135 rows); "min unknown" is null, a "0'" is null. Own goals: teamId = side credited, name as printed (the opponent: Fleming, Prescott, Mullineux, Balmer) or "own goal". Page-new coverage: Port Vale 1902-05 (all three seasons), Bradford City 1903-04, Liverpool 1903-04 and 1904-05 (both sides), plus the opponents on those pages (Everton, Newcastle, Sunderland, Wednesday, Sheffield United, WBA, Wolves, Notts County, Derby, Forest, Bury, Blackburn, Middlesbrough, Burnley, Grimsby, Barnsley, Bristol City, Glossop, Lincoln, Doncaster, Gainsborough, Burton, Chesterfield, Bolton, Leicester, Blackpool, Arsenal, Bradford).
Cross-checks where R-512 already had the same side: 17 matches agree in names (Port Vale page v City/Small Heath/United; lfchistory v City, Villa, Small Heath, United). Differences kept out of the file:
- Stoke 5-2 Liverpool 17 Oct 1903: lfchistory prints Holdcroft, Whitehouse, Holford, Capes + Fleming (o.g.); R-512 (Stoke page) has Holdcroft twice and no Fleming. R-512 row left as is (CSV decides nothing here); not a fix because the Stoke page was not re-read.
- Liverpool 8-1 Port Vale 8 Apr 1905: Wikipedia Vale page (Raybould, Robinson 2, Parkinson 3, Cox) and lfchistory (Robinson 3, Raybould, Parkinson 2, Cox 2) disagree: neither Liverpool side entered; Vale's Croxton entered.
- Newcastle 1-1 Liverpool 19 Mar 1904: lfchistory prints Howie and Goddard without a side label that the fetch tool could read: not entered.
- Liverpool v Wolves 27 Apr 1903 (game 4177) belongs to 1902-03 and is in R-512; skipped.
- Port Vale v Manchester United 9 Jan 1904 (page "2-0", Grassam, Arkesden listed under Vale): more names than Vale goals (0): dropped.

## Pages tried that give nothing
- Redirects to the list of seasons: Derby County 1902-03, 1903-04, 1904-05.
- Prose only (no table, many undated): Blackpool 1902-03 and 1903-04: not entered (tying a sentence to a CSV row needs inference).
- No FA Cup ties: Southampton 1902-03. `nufc-history.co.uk/nufc-1903-04-season.html` has the fixture list but no scorers. `safc.blog/1904/` SSL error. `evertonresults.com`, `neilbrown.newcastlefans.com` dead/404.
- Title variants that 404 (`1903–04 Sunderland A.F.C. season`, `1903–04 Newcastle United F.C. season`); `Special:PrefixIndex` for 1902–03, 1903–04, 1904–05 lists no season page for Everton, Newcastle, Sunderland, Sheffield clubs, Notts County, Preston, Wolves, WBA, Forest, Burnley, Bury, Bristol City, Grimsby, Middlesbrough, Blackburn, Bolton.

## Next
1. lfchistory.net 1902-03 game ids (about 4146-4177) for Liverpool 1902-03: R-512 has Liverpool 1902-03, so only a cross-check.
2. Other single-club history sites that print both sides per match (the lfchistory model): avfchistory.co.uk game pages (Villa 1902-05 already on Wikipedia), club sites for Everton, Newcastle, Sunderland not found by search.
3. Wikipedia pages of clubs outside the League that met League clubs in the FA Cup proper (Reading, Millwall, Portsmouth, Fulham, Plymouth, Bristol Rovers, New Brompton): titles not probed.
