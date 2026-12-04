# R-467: scorers 1888-93, spot-check of R-464 and extension

Files: `proposed/scorer_fixes_R-467.json` (44 matches, Everton name form), `proposed/scorers_1888-93_R-467.json` (new rows in the R-464 row shape).

## Method and a caveat
Source: Wikipedia API `action=parse&prop=wikitext` of the season page, read through the fetch tool. The fetch tool does not return raw text: it runs a small model over the page and refuses to quote more than a short phrase, so what came back is a table the model rebuilt from the wikitext cells (links and `{{goal}}` templates resolved), not the raw source. Same limit as R-464 (which used the rendered page); the gain is that the table rows come from the source cells, with the scorers cell as written (own goals, "Unknown", bold names, odd punctuation survived). Home/away labels and score order in those tables are not reliable (the tool mixed club-first and home-first scores); the CSV decides.

## 1. Spot-check of R-464 (20 matches, 17 ok, 3 name-form mismatches)
Compared by scorer and count, all matches of each page club-season were read too (about 240 League matches over 12 club-seasons: Everton 1888-89, 1890-91, 1892-93; Aston Villa 1888-89, 1892-93; Preston 1888-89; Blackburn 1888-89; Burnley 1889-90; West Brom 1890-91; Stoke 1891-92; Newton Heath 1892-93; Sunderland 1892-93). Every scorer, count, own goal and "Unknown" matched in all of them; the only differences are the name form below.

| # | Match (CSV date, home v away) | R-464 | Result |
|---|---|---|---|
| 1 | 1888-10-27 Everton v Derby 6-2 | Everton page | ok |
| 2 | 1888-11-24 Everton v Burnley 3-2 | Everton page | ok |
| 3 | 1888-09-29 Aston Villa v Notts County 9-1 | Villa page | ok |
| 4 | 1889-01-12 Aston Villa v Bolton 6-2 | Villa page | ok |
| 5 | 1888-10-06 Preston v Stoke 7-0 | Preston page | ok |
| 6 | 1888-11-03 Notts County v Preston 0-7 | Preston page | ok |
| 7 | 1888-11-17 Blackburn v Aston Villa 5-1 | Blackburn page | ok |
| 8 | 1889-01-19 Accrington v Blackburn 0-2, McLellan o.g. | Blackburn page | ok (row text "McLellan (o.g.)", ownGoal true) |
| 9 | 1890-03-01 Burnley v Bolton 7-0 | Burnley page | ok |
| 10 | 1889-10-05 Burnley v Aston Villa 2-6, "scrimmage" | Burnley page | ok |
| 11 | 1890-11-29 West Brom v Derby 3-4 | West Brom page | ok |
| 12 | 1891-03-14 Bolton v West Brom 7-1, Gardiner o.g. | West Brom page | ok |
| 13 | 1890-10-04 Everton v Derby 7-0 | Everton page | MISMATCH (form): page prints Fred Geary (2), Alf Milward (2), David Kirkwood, Alexander Brady, Edgar Chadwick; R-464 has surnames only |
| 14 | 1890-12-13 Derby v Everton 2-6 | Everton page | MISMATCH (form): page "Thomas Wylie (4), Fred Geary, Alexander Brady"; R-464 surnames |
| 15 | 1891-12-05 Stoke v Darwen 5-1 | Stoke page | ok |
| 16 | 1891-10-03 Darwen v Stoke 9-3 | Stoke page | ok |
| 17 | 1892-10-15 Newton Heath v Wolves 10-1 | Newton Heath page | ok |
| 18 | 1892-10-29 Aston Villa v Derby 6-1 | Villa page | ok ("Unknown" dropped, 5 of 6 names, as the rule says) |
| 19 | 1892-10-22 Sunderland v West Brom 8-1 | Sunderland page | ok |
| 20 | 1892-11-05 Derby v Everton 1-6 | Everton page | MISMATCH (form): page "Alex Latta (3), Fred Geary (3)"; R-464 surnames |

Cross-check from a second page: the Wolves 1888-89 page also lists the opponents' scorers; 13 of 14 matches already in R-464 agree name for name (the 14th, Bolton 29 Dec 1888, lists "unknown (o.g.)" which R-464 kept as a bare "own goal" row).

Finding: R-464 shortened Everton 1890-91 and 1892-93 to surnames, although the pages print full names (R-464's "names as printed" rule). Fix file: 44 matches (19 League matches of 1890-91 and 25 of 1892-93), old list, new list, source; goal counts and order unchanged. Left as printed: Everton 12 Jan 1893 "Alex Stewart" (already full), the Brandon own goal (page: "Harry Brandon own goal"; R-464 "Brandon (o.g.)"), FA Cup rows (the page tables read were League only). Also cosmetic: R-464 rows keep the suffix "(o.g.)" in `nameAsPrinted` (16 rows) with ownGoal true; harmless.

## 2. Extension (new rows, 394 rows in 140 matches after the dedupe against R-464)
Matched to the reference CSVs on date (within 7 days, the CSV date is used), the two clubs and the score (page score read in either order, it must equal the CSV score); a list longer than the club's CSV goals drops the side; fewer names than goals keeps them with `note`; "Unknown" is dropped. Pages with both sides' lists (Wolves 1888-89, Burslem Port Vale 1892-93, Sheffield United 1892-93) give rows for both teams; a team already in R-464 or already added from another page is not added again (14 matches checked, see above).
- Wolves 1888-89 (R-464 dropped it as garbled; the source table lists Wolves and opponent scorers separately, so it reads cleanly).
- Accrington 1888-89, Derby County 1888-89, Stoke 1888-89 and 1889-90 (Stoke 1890-91 is the Football Alliance, not entered).
- Second Division 1892-93: Small Heath (22 matches), Lincoln City (22), Burslem Port Vale (22 incl. Sheffield United 0-10 and 4-0 with full multiplicity), Sheffield United (exact-only: the page's `{{goal}}` templates undercount multi-goal entries so any list shorter than the score was skipped).
- Not entered: Liverpool 1892-93 (the page covers the Lancashire League and the FA Cup qualifying rounds only; Liverpool joined the Football League in 1893-94, there are no League matches to enter); Newcastle United 1892-93 (Northern League season); Northwich 1892-93 (page lists no scorers); Notts County 1889-90 (no scorers on the page); Small Heath 1890-92 (Football Alliance).
- Missing pages (API `missing`): Darwen (all seasons), Accrington 1889-93, Wolves 1889-93, Derby 1889-93 (redirect to one page), Sheffield Wednesday, Forest, Burton Swifts, Crewe, Walsall, Grimsby, Ardwick, Manchester City, Rotherham Town, Blackburn 1890-92, Bolton and Wednesday 1889-90, Newton Heath 1891-92. Bootle 1892-93 is a redirect.

## Gaps and next
1. Skipped sides (Sheffield United's multi-goal entries) can be completed from the Vale/Walsall pages if they exist.
2. Everton FA Cup rows of 1890-91/1892-93 still carry surnames (not covered by the fix file).
3. Football Alliance 1889-92 scorers (Stoke 1890-91, Small Heath 1890-92 pages exist) need `football-alliance` as a competition value in the row shape.
