# R-511: scorers 1898-99..1901-02 (Football League, both divisions, and FA Cup proper rounds)

File: `proposed/scorers_1898-1902.json`, 1,725 rows (one per goal) in 744 matches, R-464 row shape (personId always null, names as printed; `minute` only where the page prints a minute; counts never turned into minutes).

## Method and caveats
Source: Wikipedia club season pages, `index.php?title=<page>&action=raw`, read through the fetch tool (which runs a small model and returns a rebuilt table, not raw text; home/away and scorer columns are therefore unreliable and were re-checked only through the CSV). A line is entered only when the two clubs, each side's goals (the page score read per team) and the date (within 7 days League, 14 days Cup proper rounds) match one row of `results_<season>_first/second.csv` or `facup_<season>.csv`; the CSV decides orientation, date and round. A side whose names exceed its CSV goals is dropped (side only, as in R-480; the other side of the match is kept). A side with fewer names than goals keeps them with note "page lists n of m goals". "unknown" entries are not rows. Own goals: teamId = side credited, name as printed ("own goal" if none). Page counts `(2)` / `x2` are expanded to rows; a bare number after a name (Liverpool pages) is a minute. When two pages list the same side of one match the first page read stays (files in alphabetical order of club) and the difference is below.
Undated CSV rows (72 of 306 in 1898-99 first, 90 in 1901-02 first, 110 in 1901-02 second): matched on pair + score when exactly one undated row fits; the row carries the page date and note "date from the page, the CSV row has no date" (311 rows).

## Matches with scorer rows per season
| Season | League | FA Cup proper rounds | Rows |
|---|---|---|---|
| 1898-99 | 172 | 17 | 452 (410 + 42) |
| 1899-1900 | 212 | 5 | 535 (525 + 10) |
| 1900-01 | 167 | 9 | 393 (378 + 15) |
| 1901-02 | 156 | 6 | 345 (329 + 16) |
Total 1,725 rows, 744 matches (League 707, Cup 37).

## Matches per club-season page (pages that exist and were read)
- 1898-99: Aston Villa 25, Burnley 29, Burslem Port Vale 26, Liverpool 35, Newcastle 23, Newton Heath 29, Stoke 31 (Woolwich Arsenal page exists, no scorers named).
- 1899-1900: Aston Villa 29, Burnley 21, Port Vale 25, Liverpool 34, Man City 24, Newcastle 25, Newton Heath 26, Small Heath 24, Stoke 19 (Derby County page exists, no scorers).
- 1900-01: Aston Villa 23, Liverpool 32, Man City 25, Newton Heath 24, Port Vale 28, Small Heath 26, Stoke 23 (Everton page exists, no scorers).
- 1901-02: Aston Villa 21, Port Vale 25, Liverpool 35, Man City 20, Newton Heath 16, Small Heath 21, Stoke 29.
(Matches are counted per page; a match on two pages counts for both; the per-season totals above count each match once.)

## Pages that 404 on `action=raw` (nothing inferred)
- 1898-99: Everton (404).
- 1899-1900: Everton, West Bromwich Albion, Sheffield United, Sunderland, Blackburn, Preston, Bolton, Bury, Nottingham Forest, Wolves, Sheffield Wednesday, Glossop North End, Middlesbrough, Notts County.
- 1900-01: Newcastle, Notts County, Burnley, Woolwich Arsenal.
- 1901-02: Newcastle, Burnley, Woolwich Arsenal (the fetch gave no answer once; not retried), Everton, Sheffield United.
Not probed (no time): the other First and Second Division clubs for the seasons not listed (Bury, Forest, Wolves, Derby, Blackburn, Bolton, Preston, Sunderland, Sheffield clubs, WBA, Notts County in 1898-99/1901-02; Lincoln, Leicester, Barnsley, Grimsby, Blackpool, Glossop, Middlesbrough, Luton, Walsall, Gainsborough, Burton, Chesterfield, Bristol City, Doncaster, Stockport in the seasons not listed). 1899-1900 probes (404) suggest most have no page. A next batch could probe the others for 1898-99 and 1901-02.

## Conflicts and oddities
- Matches not entered (page score or pair does not match the CSV): Villa v Sheffield Wednesday 26 Nov 1898 (Villa page), Newcastle v Bolton 19 Nov 1898, Newcastle v Glossop 1 Jan 1900, Newcastle FA Cup 17 Feb 1900 at Southampton, Liverpool v Sheffield United FA Cup semi second replay 27 Mar 1899, Vale v Lincoln 21 Apr 1900, Bolton v Liverpool 1901 (page date), Newton Heath 1901-02 away at Leicester, Preston, Barnsley.
- Sides dropped as exceeding goals: Liverpool v Everton 14 Sep 1901 (the page prints "White 2", likely a minute; not guessed); Newcastle page 15 Apr 1899 Sheffield Wednesday side "Hutton 5" (one goal, read as minute 5).
- Page v page differences on the same side (first page stays): Villa v Liverpool 29 Apr 1899 (Villa page Garraty, Liverpool page Wheldon 2) and 18 Nov 1899 (Liverpool page "Storer (o.g.)" for Villa, Villa page Garraty); Man City v Liverpool 8 Dec 1900 and 2 Nov 1901 (name forms only: Smith / B. Smith, Williams / F. Williams); Small Heath v Port Vale 29 Dec 1900 (Vale page lists one McRoberts, Small Heath page two).
- Man City v Stoke 19 Apr 1902: the fetch put Stoke's scorers (Holford, Hillman (o.g.)) in the home column; entered under Stoke from the Stoke page, Man City from the Man City page.
- Newcastle 1898-99 page: the fetch printed "2018-09-03" for the first match (dropped, not guessed).
- Liverpool Bolton 1 Apr 1899 lists Morgan for both sides (page as printed; unresolved).
- Villa 1899-1900 page prints "Own Goal" with no name: entered as "own goal" credited to Villa.
- Minute notation: Newcastle 1898-99 prints "Peddie (90)", "Spiksley (30)": read as minutes (values over 6).

## Next
1. Probe the other clubs' pages for 1898-99 and 1901-02 and the Second Division clubs (Glossop, Barnsley, Leicester, Lincoln, Blackpool...) with another free source where Wikipedia has no page (not englandfootballonline etc.; bot checks).
2. PM: rows can be folded now; names stay as printed (personId null).
