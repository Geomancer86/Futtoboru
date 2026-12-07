# RP-DATES-b: dates for results_1965-66_second.csv (England Division 2 1965-66)

Output: `results_1965-66_second.csv` (same 462 rows, order and columns; only date cells filled; `;date: <url(s)>` appended to the source cell).

## Result
- Rows dated: **189** of 462. Blank: **273**.
- Double-checked (two club pages print the same date and the score agrees with the CSV): **20**. The other 169 rest on one page.
- Conflicts (two pages, different dates): **0**.
- Every dated row had the same home and away clubs and the same score as the CSV. Every page row matched a CSV fixture (0 unmatched).

## Pages used (Wikipedia season pages that printed a fixture list)
- 1965-66 Birmingham City F.C. season (42 rows)
- 1965-66 Cardiff City F.C. season (42, first 100000 chars read, list complete)
- 1965-66 Manchester City F.C. season (42 league rows, plus an abandoned 8 Sep Norwich game that is not in the CSV and was ignored)
- 1965-66 Huddersfield Town A.F.C. season (42)
- 1965-66 Carlisle United F.C. season (42; day and month printed, no year; year 1965 for Aug-Dec and 1966 for Jan-May is the season's, not a guess about the fixture)

All five were read through the fetch tool, which summarises the page, so a model copied the tables. The CSV score check is the safeguard: a date is used only where the score agrees.

## Pages with no usable list (dead or 404)
404 for the season page: Wolverhampton Wanderers, Coventry City, Southampton, Ipswich Town, Norwich City, Leyton Orient, Bolton Wanderers, Bristol City, Crystal Palace, Preston North End, Middlesbrough, Portsmouth, Charlton Athletic, Plymouth Argyle, Rotherham United, Bury.
Derby County: the URL gave the club page (season totals only). StatsCrew printed no match data.

## Clubs with no page of their own
Their dated rows come only from the five clubs above (each has 9 or 10 rows, the games against those five): Bolton, Bristol City, Bury, Charlton, Leyton Orient (clapton-orient), Coventry, Crystal Palace, Derby, Ipswich, Norwich, Plymouth, Portsmouth, Preston, Rotherham, Southampton, Wolves (10 each) and Middlesbrough (9). Date counts per club: Manchester City (ardwick) 42, Cardiff 42, Carlisle 42, Huddersfield 42, Birmingham (small-heath) 41.

## Disagreements and notes
- Birmingham v Middlesbrough, 25 Aug 1965: the Birmingham page prints 2-2, the CSV has 1-1, so the row stays blank. The Birmingham page also lists Middlesbrough away on 31 Aug 1965 as 1-1, which is the CSV's other fixture (home Middlesbrough). The CSV home or away direction for this pairing may be worth a check by the dev loop (the other pages say nothing on it).
- Cardiff City v Birmingham City, 2 Apr 1966: the fetch summary of the Birmingham page gave 3-1 in home-away order, which does not fit the CSV 1-3. The Cardiff page prints Cardiff 1-3 Birmingham (agrees with the CSV), and both pages print 2 April 1966. Dated, counted as double-checked, but this is the one case where a page summary needed an orientation fix.
- Score orientation: the Manchester City and Carlisle pages list scores club-first. They were turned to home-away and then checked against the CSV (all agreed, 0 conflicts left).
- Not used: any page that printed an obviously wrong year (none seen).

## Candidate dates for D1 and League Cup rows (not edited here)
`results_1965-66_first.csv` has no Division 2 club fixtures, so no D1 candidates come from these pages.
League Cup (`englishleaguecup_1965-66.csv`, rows with dates blank). Two club pages and the Wikipedia League Cup page agree on these:
- R2 Bury v Huddersfield Town: 21 Sep 1965 (Huddersfield page; League Cup page also 21 Sep).
- R2 Charlton Athletic v Carlisle United: 21 Sep 1965 (Carlisle page, year not printed; League Cup page 21 Sep 1965).
- R3 Huddersfield Town v Preston North End: 13 Oct 1965 (Huddersfield page; League Cup page 13 Oct 1965).
Score orientation differs between the pages (the club pages print the club's goals first), so check the score against the CSV before using these.
The Wikipedia 1965-66 Football League Cup page itself printed a date per tie from R2 on (R2 21 or 22 Sep, R2 replays 29 Sep, R3 replays 18 and 20 Oct, R4 replays 8-10 Nov, SF 1 Dec / 15 Dec / 20 Dec / 2 Feb, Final 9 Mar and 23 Mar), and "13 Oct, 3 Nov, 17 Nov" only as round headers for R3-R5 (single-leg ties). Because the fetch summary may not reflect the true table, it is a lead, not a source of record.
FA Cup (not asked, noted only): Carlisle United v Crystal Palace R3 22 Jan, Shrewsbury v Carlisle R4 12 Feb, replay 15 Feb, second replay 21 Feb (Deepdale, 3-4); Huddersfield v Hartlepools 24 Jan 1966, Plymouth v Huddersfield 12 Feb 1966, Huddersfield v Sheffield Wednesday 5 Mar 1966.
