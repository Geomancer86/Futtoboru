# R-417 (PACK A, D56/D57): dates for 1893-98 results, Scottish and Irish league tables, tours 1893-98

Branch `ws/R-R-417`. Sources: English Wikipedia season pages (fetch tool), RSSSF "British and Irish Clubs - Overseas Tours 1890-1939" (rsssf.org, fetched), Wikipedia Netherlands and Germany unofficial-match lists.

## 1. Dates (docs/data, outside incoming)
A date was set only where a club season page printed the match AND its score equalled the CSV row (home/away read from the page's orientation, checked in code); two pages sharing a match must agree, otherwise the row stays undated. No score was changed (checked: columns 2-6 identical to HEAD for all six files). Source column carries `; date <page(s)>`. Rows are date-ordered, undated rows after.
- 1893-94 second: 153 of 210 (Liverpool, Woolwich Arsenal, Newcastle, Small Heath, Port Vale, Ardwick, Notts County pages). Ardwick v Newcastle left undated: Newcastle page 23 Oct 1893, Ardwick page 21 Oct 1893.
- 1894-95 second: 130 of 240 (Newton Heath, Newcastle, Port Vale, Bury, Manchester City pages; Arsenal page prints no fixtures).
- 1895-96 first: 105 of 240 (Aston Villa, Everton, Stoke, Small Heath pages). Not dated: Everton v Preston 25 Jan 1896 (page 1-1, CSV 3-2) and Small Heath v Bury 12 Oct 1895 (page 5-4, CSV 1-0); Everton v Small Heath left undated (Everton page 3 Feb 1896, Small Heath page lists "A Everton" on both 7 Dec 1895 and 3 Feb 1896).
- 1896-97 first: 105 of 240 (Liverpool, Aston Villa, Everton, Stoke pages). Score mismatches skipped: Everton at Forest 12 Sep 1896 (page 1-0, CSV 3-0), Everton v Sheffield United 1 Jan 1897 (2-1 v CSV 1-2), Everton at Preston 6 Feb 1897 (3-4 v CSV 4-1).
- 1897-98 first: 84 of 240 (Liverpool, Aston Villa, Stoke pages; Everton page 404).
- 1897-98 second: 128 of 240 (Newton Heath, Woolwich Arsenal, Newcastle, Small Heath, Manchester City pages; Blackpool page prints only partial dates, not used; Burnley and Leicester pages 404). Skipped on score: Arsenal v Darwen 8 Apr 1898 (6-0 v CSV 3-1), Newcastle v Luton 12 Mar 1898 (5-1 v CSV 4-1).
Total 705 dates. Pages that do not exist (404): Sunderland, Wolves, Bolton, Sheffield United, Blackburn, Burnley, Preston, WBA, Sheffield Wednesday, Forest and Bury 1895-96; Derby 1895-96 has no fixture list; Grimsby, Lincoln, Walsall, Burton Swifts, Darwen 1893-95. `--pack-ready 1895-96` still shows its earlier Second Division table blocker (Arsenal GF 58 v 59), not touched by this lane (scores unchanged).

## 2. Scottish and Irish leagues 1893-94 .. 1897-98 (era/events.json, 10 events)
Champions, cup finals, promotions, relegations and the Irish play-offs were already staged (R-83, R-273 and others; checked by id); this batch adds the full tables:
- `press-189x-scottish-league-tables-18xx-yy` (5): both divisions, every row checked in code (P = W+D+L, Pts = 2W+D, wins = losses, goals for = goals against per division). The only mismatches are the printed adjustments, said in each note: Port Glasgow Athletic 7 points docked 1893-94, Dundee Wanderers +2 awarded 1894-95, Linthouse 4 docked 1896-97 (the page's overview also names Port Glasgow Athletic that year, but its row shows no deduction: stated).
- `press-189x-irish-league-table-18xx-yy` (5): same checks, all pass; dated like the earlier champions event of the season.
- Scottish and Irish Cup finals: nothing missing (all six Scottish and six Irish finals already staged with scores).

## 3. Tours and unofficial matches 1893-98 (18 events)
RSSSF tour tables for Marylebone/Belsice (Paris 1893-94), Harwich & Parkeston, Clapton (Antwerp 1893), Cambridge University, Regent Street Polytechnic, Old Westminsters, Maidstone, Saxmundham, English Wanderers (Netherlands 1896-98), English Ramblers and Horsmonden School (Paris), Tunbridge Wells, Olympian, Plumstead, Enfield, Cambridge Reading Party, 1898 Easter tours of Belgium, Queen's Park in Copenhagen (30 May and 1 June 1898: 7-0, 3-0 v Dansk Boldspil Union), the Corinthians 1897 South Africa match list (23 matches, dates as printed, two out of order), Royal Navy ships v River Plate clubs 1893-97, a Germany XI in Paris (December 1898), Felixstowe in the Netherlands 1894 (Wikipedia). Dutch details (scorers, referees, venues) from the Wikipedia unofficial list. Results are home side first as RSSSF prints them.
Not reached: RSSSF text after offset 500000 (tail of page, 1899+); Scottish clubs touring Ireland/England friendlies; Corinthians tours before 1897 (none printed on the Wikipedia pages read: Corinthian F.C. lists tour destinations without years).

## Next
1. Club season pages still missing for dates: Sunderland, Wolves, Bolton, Blackburn, Burnley, Preston, WBA, Sheffield clubs 1895-98 (404 on Wikipedia; need another free source).
2. Reconcile Marylebone vs Belsice 1894 lines and the Corinthians tour lines dated 14 and 16 July 1897.
3. Scottish Referee / Glasgow Herald reports for the 1898 Queen's Park Denmark tour.

## Fold (R-417, 2026-12-03)
- `incoming/R-417/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
