# RP-DATES-a: dates for England 1965-66 (Division 1 and League Cup)

Files: `results_1965-66_first.csv` (462 rows, same order and columns as docs/data) and `englishleaguecup_1965-66.csv` (106 rows). Only the `date` cell was filled; where filled, `;date: en.wikipedia.org 1965-66 <club>[+<club>] season page(s)` was appended to the source cell. No other column changed. Wikidata not used.

## Result
- Division 1: 279 of 462 rows dated, 183 blank. 54 of the 279 are double-checked (two club pages print the same date for the fixture, same home/away, same score).
- League Cup (47 undated first matches of rounds 1, 3, 4, 5): 5 dated, 42 blank. Dated: R3 Manchester City v Coventry City 1965-10-13, R3 Sunderland v Aston Villa 1965-10-13, R4 Fulham v Aston Villa 1965-11-03, R4 Stoke City v Burnley 1965-11-03, R5 West Bromwich Albion v Aston Villa 1965-11-17. All single-page (Manchester City page for Coventry, Stoke page for Burnley, Aston Villa page for the other three). Rows already dated in the input were left as they were.

## Method
Each club page was read through the fetch tool's summary into a per-club list (date, opponent, H/A, score). A date went in only when the page's home/away order and score matched the CSV row; dated fixtures with a mismatching score were ignored. No date was inferred from a round, weekday or other leg.

## Pages used (en.wikipedia.org "1965-66 <club> season")
Arsenal, Aston Villa, Chelsea, Everton, Liverpool, Manchester United, Northampton Town, Stoke City (Div 1); Manchester City (League Cup only).
- Northampton Town: the fetch summary printed the years as 2021/2022 (a summary slip); day and month were taken as printed and the years set to 1965/1966. Its rows are checked against score and, for most fixtures, a second page.

## Conflicts
None between two dated pages (no fixture got two different dates).
Score disagreements between a page and the CSV (page line ignored, the other page's line used where it matched):
- Arsenal v Stoke City 1965-08-21: Arsenal page says 3-1, CSV and Stoke page say 2-1. Date agrees on both pages, so dated and counted double-checked.
- Everton v Aston Villa: Everton page's 11 Dec line (H 2-3) disagrees with the CSV (Villa home 3-2 on 11 Dec, from the Villa page); that Everton line was ignored.
- Sunderland v Manchester United: Manchester United's page 8 Jan line "A 1-1" disagrees with the CSV 2-3; ignored.
Questionable, left blank: R3 Chesterfield v Stoke City 2-2, the Stoke page summary read 1965-10-03, a Sunday (no English league match then), so likely a misread; blank.

## Clubs whose pages had no dates or did not exist
No Wikipedia page (HTTP 404): Blackburn Rovers, Burnley, Fulham, Leeds United, Leicester City, Newcastle United, Nottingham Forest, Sheffield United, Sheffield Wednesday, Sunderland, Tottenham Hotspur, West Bromwich Albion; also Coventry City, Ipswich Town, Peterborough United (League Cup). Page exists but prints no fixture list: Blackpool, West Ham United. 11v11.com returned 403 and englandfootballonline.com a connection reset, so both count as dead; StatsCrew not tried. Cup rows of lower-division clubs have no season pages found, so most R1, R3, R4, R5 first matches stay blank.

The 183 blank Div 1 rows are the fixtures between two clubs both without a usable page (plus fixtures where the dated page disagreed with the CSV).


## PM at fold (2026-12-06)
Dates resting on the Northampton Town page alone were blanked: that page came back with years printed as 2021/2022, so its day/month reading is not trusted unless a second club page prints the same date. Northampton dates confirmed by another club page are kept.
