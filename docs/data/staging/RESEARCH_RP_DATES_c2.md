# RP-DATES-c2: dates for results_1965-66_third.csv and _fourth.csv

Output: the two CSVs (same 552 rows, order and columns; only date cells filled; `;date: <url>` appended to the source cell). Same shape as RP-DATES-a/b.

## Result
- Division 3: **128** of 552 dated. Division 4: **89** of 552 dated. 8 rows are on two pages (the two clubs' pages agree).
- Per source (rows): Port Vale season page 46, Hull City 46, QPR 45, Colchester United 45, Mansfield Town 43 (Wikipedia "1965-66 <Club> season" pages, read through the fetch tool, which summarises; the CSV score check is the safeguard).
- Every dated row has the same home and away clubs and the same score as the CSV (the score is checked in home-away order after turning club-first scores round).

## Conflicts (left blank, CSV value kept)
- Colchester United at Southport, 10 May 1966: Colchester page prints Southport 1-0 Colchester; CSV has Southport 0-1 Colchester. Not dated.
- Mansfield Town v Workington (Workington home), 30 Oct 1965: Mansfield page prints Workington 1-0 Mansfield; CSV has Workington 2-0 Mansfield. Not dated.
- Oxford United v Mansfield Town: the Mansfield page lists the same 1-4 away game twice (9 Oct 1965 and 1 Jan 1966), so the date is unclear. Blank.
- Third-division score pages for clubs with postponed games (QPR 31 Aug, 28 Dec, 26 Feb) list the postponed dates without a score; those were skipped, the replayed dates were used.

## Pages with no usable list
404: Millwall, Swindon Town, Reading, Brighton, Bristol Rovers, Watford, Oxford United, Peterborough United, Grimsby Town, Southend United, Oldham Athletic, Walsall, Shrewsbury Town (Div 3); Luton Town, Notts County, Tranmere Rovers, Doncaster Rovers, Torquay United, Wrexham, Darlington, Lincoln City, Aldershot, Chesterfield (Div 4). Bradford City: page exists, no fixture list.
Not tried (time): Exeter, York, Scunthorpe, Bournemouth, Brentford, Workington, Swansea, Gillingham (Div 3); Barnsley, Barrow, Chester, Crewe, Halifax, Hartlepools, Newport, Rochdale, Southport, Stockport, Bradford PA (Div 4). No non-Wikipedia source was tried (11v11 403 and englandfootballonline reset in RP-DATES-a/b).
