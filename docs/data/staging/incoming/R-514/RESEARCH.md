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

## 2. New scorers
Pages used (all Wikipedia season pages, new titles found through `Special:PrefixIndex`): `1902-03/1903-04/1904-05 Burslem Port Vale F.C. season` (the "Port Vale F.C. season" titles are redirects), `1903-04 Bradford City A.F.C. season`, `1902-03/1903-04/1904-05 Tottenham Hotspur F.C. season` (FA Cup ties vs League clubs).
Cross-check: where R-512 already had the other side of a match (City, Man United, Small Heath), the Port Vale page prints the same names (6 matches agree, form only differs: none).

## Pages tried that give nothing
- Redirects to the list of seasons: Derby County 1902-03, 1903-04, 1904-05.
- Prose only (no match table, no dates): Blackpool 1902-03 and 1903-04 (scorers in sentences, many "the following week"): not entered, a date and score cannot be tied to a CSV row without inference.
- No FA Cup ties: Southampton 1902-03 (only Southern League).
- Title variants that 404 on the `Sunderland`, `Newcastle`, `Everton`, `Sheffield`, `Notts County`, `Preston` etc. clubs (R-512 list) were not re-probed except `1903–04 Sunderland A.F.C. season`, `1903–04 Newcastle United F.C. season` (404); `Special:PrefixIndex` for 1902–03, 1903–04, 1904–05 lists no page for any of them.

## Next
1. Other free sources for the 404 clubs (Sunderland, Newcastle, Everton, Sheffield clubs, Notts County, Wolves, WBA, Forest, Preston, Burnley, Bury).
