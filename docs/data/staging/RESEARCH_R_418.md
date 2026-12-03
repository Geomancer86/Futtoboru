# R-418 research: 1888-93 game-economy facts (D57)

Files (`proposed/`): `era_money_R-418.json` (1 event row: the GBP 10 signing-on cap; 17 evidence facts: 9 wage quotes, 6 club-account rows, 2 match gate sums),
`gates_R-418.json` (112 League crowds the CSVs lack or print differently, 27 FA Cup crowds, per-club season averages 1888-93, highest crowds),
`staging_corrections.json` (6 staged-ground note rows, `applied: false`; `old` = the current staged `notes`, checked by script against grounds.json),
`core_corrections.json` (3 core rent rows, core is read-only). Free pages and archive.org full-text snippets only.

## Found
| Item | Fact | Source | Conf. |
|---|---|---|---|
| Signing-on cap | GBP 10 as "bonus or signing-on fee"; "set in December 1891" (Inglis); "from 1892" (Mason); "In 1891" (Vamplew, Russell); payable only when a man joined a new club (Mason); "about a month's wages for the average player" in 1891 (Inglis); Newton Heath's Mr Albut said the rule was barely a year old; Scottish League refused it; "soon GBP 50 to GBP 75 was the going" rate (Birley) | archive.org FTS snippets of Inglis, Mason, Vamplew, Birley, Russell | unverified (snippets; rule text not seen) |
| Everton accounts, 5 seasons 1888-93 | gate GBP 4,328 (88-89), 5,188 (89-90), 6,263 (90-91), 5,747 (91-92), 8,815 (ten months 92-93); wages 1,144 / 2,059 / 2,548 / 4,038 / 3,539 (wages and bonuses); visiting clubs paid 967 / 900 / 794 / - / 1,595; rent 150 / 250 / 250 / 125 owed; away receipts 440 / 846 / 502 / 1,100 | Blue Correspondent June 1889, June 1890, May 1891, May 1892, June 1893 (Liverpool Daily Post, Liverpool Mercury, Athletic News) | unverified (press, several transcription faults noted per row) |
| Crowds | 105 new League crowds 1889-91 (CSV had none for 1890-91), 5 pairs where two season pages disagree, 2 that conflict with the CSV; 27 FA Cup crowds; League season averages per club 1888-93 | Wikipedia club-season and League-season tables | unverified (modern compilation of press figures) |
| Pay quotes | Nick Ross GBP 10 a month at Everton 1888 ("believed"); top players GBP 1.25 a week (Metcalf blog) or GBP 1 10s-2 a week (Huggins snippet) | see rows | unverified |
| Rents | Ewood GBP 60 ten-year lease 1890; Turf Moor GBP 77 and tickets 4d to 6d in 1889; Anfield 150/250 in Everton's accounts | Wikipedia; Blue Correspondent | unverified |

## Conflicts printed (not resolved)
- Everton v Burnley 14 Sep 1889: 11,000 (Everton page) v 12,000 (Burnley page and the CSV). Burnley v Everton 8 Feb 1890: 6,000 v 6,500.
- Burnley 1890-91 page against Everton/Sunderland pages: Everton v Burnley 27 Dec 1890 8,000 v 12,000; Sunderland v Burnley 13 Sep 6,500 v 5,000; Burnley v Sunderland 27 Sep 10,000 v 8,000.
- Burnley 1890-91 page has Wolves (H) 25 Oct and (A) 1 Nov, the CSV the reverse (Wolves home 25 Oct); also dates 25 Jan v 24 Jan (Derby) and 2 Feb v 5 Feb (Preston): those four are in `excludedForDateConflict`, not proposed.
- 1889 FA Cup final: 25,000 (Preston page) v 22,000 (List of FA Cup finals). WBA v Derby 29 Nov 1890 "405" on the WBA page (looks like a typo; kept as printed, flag).
- Sunderland average 1890-91: 6,091 (Newcastle Road page) v 5,950 (League season page). Everton 1888-89 average 7,545 (Wikipedia) v 7,260 (Fuchs blog).
- Sunderland page has the 1891 semi-final dated 14 Feb 1891 (same date as a Forest tie): the semi was later; not proposed.
- Everton 1889-90 subscriptions GBP 272 v 772; 1890-91 printed expenditure total GBP 5 0s 3d off receipts.

## Not found (where looked)
- Players' weekly wages for named men 1888-93 beyond Ross: archive.org FTS on Preston/Everton/wages phrases (only Metcalf, Huggins, Mason fragments without club or year), Wikipedia Nick Ross page via search (hedged), the1888letter wages page (1893 "GBP 140 a year" claim, unsourced, after the window), National Football Museum page (403).
- Signing-on sums for named clubs/men 1888-93: only the later generic "GBP 50-75" (Birley) and Blackburn's Southworth GBP 10 + GBP 3 a week (a search summary only, undated, not fetched: not staged).
- Rule wording: the League minute text is borrow-only (Inglis, Mason); snippets give the sense, not the clause.
- Admission prices per club: only Turf Moor 4d to 6d (1889). Blue Correspondent Sep 1888 and Sep 1890 pages (first 100,000 characters) print no prices. Capacities: nothing new beyond the staged values (Goodison stands 4,000+4,000+3,000, Forest stand 1,000, Anfield "capable of holding around 20,000" Wikipedia).
- Dead or refused: european-football-statistics.co.uk (403), englishfootballleaguetables.co.uk (403), nationalfootballmuseum.com (403), playupliverpool.com (429, Retry-After 3600: not retried). Bootle/Burnley/Derby/Notts/Stoke/Aston Villa/Wolves/Blackburn/Bolton/Accrington balance sheets: none printed in the pages read.
- Season pages with no attendance column: Preston 1889-90 (one figure), Aston Villa 1889-90 and 1890-91; no page for several others (404).

## Next
1. Metcalf's blog and the Blue Correspondent pages past character 100,000 for September/October 1888 (prices and gates), months Dec 1888-Jan 1889.
2. Club accounts for other clubs in local-history sites (Burnley, Stoke, Preston, Derby annual meetings in Wikipedia-cited papers).
3. Retry playupliverpool balance-sheet pages (Everton 1891-92 table) after the rate-limit window.

## Fold (R-418, 2026-12-03)
- `incoming/R-418/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/era_money_R-418.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/gates_R-418.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
