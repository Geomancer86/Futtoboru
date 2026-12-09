# R-562 (PACK C): FA Cup qualifying 1905-15 and county cup finals 1905-15

Branch `ws/R-R-562`, 2026-12-04. Fetch tool only (en Wikipedia raw wikitext); no dead site touched.

## 1. FA Cup qualifying rounds 1905-06..1914-15: 0 rows (source ceiling)
Wikipedia "<season> FA Cup qualifying rounds" is a `#REDIRECT` to the main season page for 1905-06, 1906-07, 1907-08, 1908-09, 1909-10 and 1910-11, and 404 for 1911-12, 1912-13, 1913-14 and 1914-15 (the page exists only for 1900-01 to 1902-03, as R-522 found). The 1905-06 main page prints the qualifying rounds as prose with a calendar table and no per-tie results (only "the 24 teams progressing to the first round"). No other free page with per-tie qualifying results was found, so the ten `facup_<s>.csv` files are unchanged and no progression check could be run (the first-round-proper rows already in the CSVs are untouched).

## 2. County cup finals 1905-15: 105 press events (`era/events.json`)
Id `press-<year>-r562-<cup>-final` (year = the season's second year; Northumberland the printed single year), `newsOnly`, `unverified`, method of R-518 (which staged 1898-99..1904-05; no id repeats). Sources: each cup's Wikipedia article.
- Lancashire Senior Cup 10 (venue and crowd as printed; 1910-11 four matches), Birmingham Senior Cup 10, Staffordshire Senior Cup 10, Sheffield Challenge Cup (Sheffield & Hallamshire Senior Cup, staged under the parent clubs) 10 (1909-10 awarded, no score), London Challenge Cup 7 (page starts 1908-09), Cheshire Senior Cup 10, Liverpool Senior Cup 10 (1909-10 and 1911-12 shared), Manchester Senior Cup 10, Nottinghamshire Senior Cup 9 (1914-19 "no competition"; 1907-08 and 1908-09 no score printed), Durham Challenge Cup 9 (winners only; page has no 1914-15), Northumberland Senior Cup 10 (printed years 1906-1915, winners only; 1912 two clubs printed together).
- `dateCertainty: day`: only Manchester Senior Cup, 10 dates as printed (30 Apr 1906, 29 Apr 1907, 30 Apr 1908, 29 Apr 1909 after a printed postponement of 26 Apr, 20 Apr 1910, 14 Dec 1910, 17 Sep 1912 for the 1911-12 second replay, 21 Apr 1913, 21 Apr 1914, 1 May 1915). Printed weekdays all match the dates (checked in code; the page's "Weednesday" typo noted). All other events are `year` certainty with 1 January of the final's year as a marker, as in R-518. Lancashire 1911-12 and 1913-14 cite newspapers of 13 Dec 1911 and 10 Dec 1913: not match dates, not used.
- Club ids reused from core/staging; Manchester United -> `newton-heath`, Manchester City -> `ardwick`, Birmingham -> `small-heath`, Arsenal -> `royal-arsenal`, Rochdale -> `rochdale-afc-1896`, Millwall -> `millwall-athletic`, reserve sides under the parent club (R-518 rule). Clubs left without a pairing: South Liverpool (Old) uses `south-liverpool-1890s` (the page's own name).

## 3. Clubs: 12 placeholder records (`clubs.json`)
Name as printed, source = the cup page: willenhall-pickwick, south-kirkby-colliery, mexborough-town (not `mexborough`), altrincham, lostock-gralam, sandbach-ramblers, north-shields-athletic, newburn, blyth-spartans (not placeholder `blyth`), notts-magdala, stanton-hill-victoria, eastwood-rangers (not `eastwood-town`). The event notes carry the ids as `Name [id]`; no event `scope` links them.

## Gaps and next
- Durham and Northumberland: no runner-up, score or date on the pages. Wikipedia lists carry no dates except the Manchester cup; dated finals need press or club season pages (Lancashire, Birmingham, Staffordshire, Sheffield, London).
- Not staged (no page read): Essex, Kent, Surrey, Middlesex, Berks and Bucks, Southern and Midland county cups, Wharncliffe Charity Cup 1905-15, Scottish/Irish regional cups.
- Qualifying 1903-15: only reachable if a free source prints per-tie rounds (not Wikipedia).

## Fold (R-562, 2026-12-04)
- `incoming/R-562/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 105 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
