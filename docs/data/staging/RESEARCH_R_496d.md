<!-- develop-side run of R-496 by the D60 PM session, 2026-12-04, folded directly into develop; kept for reference at the research reconcile. Not the research R-496. -->
# R-496 (PACK A): English Football League 1893-94..1897-98 audit and gap fill

## Audit (docs/data/results_*.csv + proposed/scorers_1893-98*.json, before this batch)
| Season / division | rows | undated | no crowd | scoring matches | with scorer rows |
|---|---|---|---|---|---|
| 1893-94 first | 240 | 2 | 22 | 236 | 106 |
| 1893-94 second | 210 | 1 | 210 | 204 | 129 |
| 1894-95 first | 240 | 7 | 28 | 233 | 96 |
| 1894-95 second | 240 | 20 | 240 | 238 | 92 |
| 1895-96 first | 240 | 11 | 31 | 232 | 92 |
| 1895-96 second | 240 | 30 | 240 | 236 | 96 |
| 1896-97 first | 240 | 1 | 1 | 221 | 89 |
| 1896-97 second | 240 | 12 | 240 | 237 | 113 |
| 1897-98 first | 240 | 56 | 221 | 227 | 70 |
| 1897-98 second | 240 | 5 | 240 | 232 | 93 |

Every row has teams and score; dates are near complete. Biggest gaps: scorers (about 40% of scoring matches), Second Division crowds (none), 1897-98 First Division dates (56) and crowds (221).

## Sources tried
- stevesfootballstats.uk: 1897-98 page does not exist (redirects to a 404); the 1895-96 and 1896-97 pages are truncated by the fetch tool (1895-96 after 3 Apr 1896) and every empty row of 1895-96 lies outside what they print; nothing new. Not a source for 1897-98.
- englandfootballonline.com: connection reset twice (not retried).
- Wikipedia club season pages: ceiling already recorded in R-472/R-480/R-488 (no pages for Sunderland, Bolton, Blackburn, Preston, etc.), not retried.
- Everton Chronicles (bluecorrespondent.co.uk) 1897-98 monthly pages: Everton's 22 League matches had no scorer rows; read Sep 1897 to Jan 1898 (Feb to Apr 1898 not read).

## Staged (proposed/scorers_1893-98_R-496.json, 10 rows, 6 matches)
Only matches where the page names a scorer for every goal and the score matches the staged CSV row: Everton v Bolton 4 Sep 1897, Everton v Blackburn 2 Oct, Bury v Everton 23 Oct, Everton v Notts County 11 Dec, Blackburn v Everton 1 Jan 1898, Everton v Sheffield Wednesday 8 Jan. Dates are the CSV dates. Approximate minutes ("about twelve") are not entered.

## Left out
- Wolves 2-3 Everton, Derby 5-1 Everton, Everton 6-1 WBA, West Brom 2-2 Everton, Preston 1-1 Everton (Stevenson goal: own goal or Preston goal unclear), Notts County 3-2 Everton (the two papers conflict): reports conflict, ambiguous or leave goals unnamed. Sheffield United 1-4 Everton (30 Oct) not in the page text read.
- Note: the fetch tool summarises pages, so names were taken from its quoted sentences; spot-check before relying on them.

## Next
1. Everton 1897-98 Feb to Apr 1898 (9 matches) and Dec/Jan remainder from Everton Chronicles.
2. A dated fixture source for 1897-98 First Division (56 undated, 221 no crowd); none free found.
3. Second Division crowds: no free match-by-match source found.

## Fold (R-496, 2026-12-04)
- `incoming/R-496/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/scorers_1893-98_R-496.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
  - proposed/scorers_1893-98_R-496.json: an incoming record has no id (appended unchanged)
