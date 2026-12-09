# RP-H03B: second pass on RP-H03 grounds (FUT-05 H-03)

Method: en Wikipedia ground articles via WebFetch, one request per ground, second read asked for the exact sentence or infobox cell holding the number. No Wikidata, no curl. Dead URLs not retried: `Annfield_(stadium)` (404), `Home_Park_(stadium)` (404); RP-H03's Northampton and Hamilton URLs untouched. Pages longer than 100,000 characters were read to 100,000 only by the tool; every number below came back from the first 100,000 characters on both reads. Source for every row: the en article named in the JSON. Status words: verified = both reads give the same number; differs = page prints two numbers (both kept, none set); not re-readable = second read did not return it.

## 1. Verification of RP-H03 numbers (Div 1 + Scottish Div One)

Record attendances: 37 numbers re-read; 36 verified, 1 not re-readable (Stirling Albion / Annfield: 26,400, URL dead on second read). Clyde has no number.
- Verified (both reads same): Anfield 61,905; Elland Road 57,892; Turf Moor 54,775; Old Trafford 76,962; Stamford Bridge 82,905; Hawthorns 64,815 (page inconsistent on round: sixth round infobox vs quarter-final text); Filbert St 47,298; White Hart Lane 75,038; Bramall Lane 68,287; Victoria Ground 51,380; Goodison 78,299; Boleyn 42,322; Bloomfield Rd 38,098; Highbury 73,295; St James' Park 68,386 (year 1930 only); Villa Park 76,588; Hillsborough 72,841; City Ground 49,946; Roker Park 75,118; Craven Cottage 49,335; Pittodrie 45,061; Dens 43,024; Tannadice 28,000; East End Park 27,816; Brockville 23,100; Tynecastle 53,396 (1932); Easter Road 65,860; Rugby Park 35,995 (10 Mar 1962, infobox only); Cappielow 23,500 (1922); Fir Park 35,632 (1951-52); Firhill 54,728 stadium (1928) / 49,838 club (1922); Ibrox 118,567; Muirton 29,972; Love Street 47,438.
- Verified but with a conflict kept: Ewood Park 61,783 (Records) vs 62,522 (body), both on both reads; Celtic Park 83,500, "some sources give 92,000"; Love Street 47,438 plus 47,428 cited for a 1924 visit.
- Capacities (3): Hawthorns "reducing capacity to around 50,000" (1964, Rainbow Stand, 1964 project): verified. Roker Park "The capacity of Roker Park during the World Cup was 40,310" (1966): verified. Bloomfield Road "reduced to 30,000 in the late 1960s when new seating was installed": verified.
- Openings re-read and the same: all those listed in RP-H03.

## 2. Wrong-ground checks (pack bugs)

- **Clyde: pack ground Barrowfield Park is wrong for 1965-66.** Shawfield page: "Originally a football ground, Shawfield was home to Clyde F.C. from 1898 to 1986." and "Clyde continued to play at Shawfield until 1986, when the GRA's redevelopment plans led to Clyde's eviction." Clyde F.C. article: "Clyde's first home ground was Barrowfield Park" (1877-1898) and "In 1898, the club moved across the river to Shawfield Stadium"; the 1960s ground is not named in a 1960s sentence, the tenancy 1898-1986 covers it. Shawfield has no record attendance cell (the page says "even larger attendances had previously been recorded ... against Celtic and Rangers"; 40,000 for the 1937 Benny Lynch fight, not called a record).
- **St Mirren: pack ground "West March" is wrong for 1965-66.** Love Street page: "Until its closure in 2009, it was the home ground of St Mirren F.C." (infobox 1894-2009); "Following ten years playing at Westmarch, St Mirren moved in 1894."; Westmarch Estate, Greenhill Road 1883 to 1894. First Love Street game 8 Sep 1894 (3-0 defeat to Celtic). Opened 1894.
- **Sheffield Wednesday: Hillsborough in 1965, verified.** Hillsborough page: "The ground was known as the Owlerton Stadium until 1914, when it was renamed Hillsborough" (second read, same sentence). Record 72,841 v Man City 17 Feb 1934 FA Cup 5th round; first match 2 Sep 1899; 1961 North Stand 10,008 seats, ground seating 9,000 to 16,000 (not a ground capacity).
- **Arsenal / Highbury: single read only.** Arsenal Stadium page: "The stadium's name was also changed from Highbury to Arsenal Stadium", with 1932 (tool summary of the page; not second-read). Record 73,295 on 9 Mar 1935 v Sunderland (0-0), opened 6 Sep 1913: verified. No 1960s capacity printed (38,419 at closure 2006).

## 3. English Division Two grounds (two reads each)

Dates and matches in the JSON. No page printed a 1960-70 whole-ground capacity except where noted.

| Ground | Record attendance (both reads) | Opened | Status |
|---|---|---|---|
| Maine Road | 84,569, 3 Mar 1934, Man City v Stoke, FA Cup 6th rd | 25 Aug 1923 | verified |
| The Dell | 31,044, 8 Oct 1969, v Man Utd (second read: body only) | Sep 1898 | verified |
| Highfield Road | 51,455, 1967, v Wolves (no date printed) | 1899 | verified |
| Leeds Road | 67,037, 27 Feb 1932, v Arsenal, FA Cup 6th | Sep 1908 | verified |
| Ashton Gate | 43,335, 16 Feb 1935, v Preston | 1887 | verified |
| Molineux | 61,315, 11 Feb 1939, v Liverpool | 1889 (renovated stadium opened 7 Dec 1993) | verified |
| Millmoor | 25,170, 13 Dec 1952, v Sheffield Utd | no date printed | verified |
| Baseball Ground | 41,826, 1969, v Spurs (second read did not return it); capacity 42,000 "highest capacity, 1969-1980" read twice | 1890 | record not re-readable |
| Burnden Park | 69,912, 18 Feb 1933 (match not named) | 11 Sep 1895 | verified |
| St Andrew's | 66,844 or 67,341, 11 Feb 1939, v Everton FA Cup 5th: page prints both, kept | 26 Dec 1906 | differs |
| Selhurst Park | 51,482, 1979, v Burnley | 30 Aug 1924 | verified |
| Fratton Park | 51,385, 26 Feb 1949, v Derby | 15 Aug 1899 | verified |
| Carrow Road | 43,984, 30 Mar 1963, v Leicester FA Cup 6th | 31 Aug 1935 | verified |
| Brunton Park | 27,603, 7 Feb 1970, v Middlesbrough FA Cup 5th | 2 Sep 1909 | verified |
| Portman Road | 38,010, 8 Mar 1975, v Leeds; capacity 31,500 by 1963 (read twice) | 1884 | verified |
| The Valley | 75,031, 12 Feb 1938, v Aston Villa FA Cup 5th | 1919 | verified |
| Deepdale | 42,684 (league record only), 23 Apr 1938, v Arsenal | 1878 | verified |
| Home Park | not found: 404, not retried, not searched elsewhere | | not re-readable |
| Gigg Lane | 35,000, 9 Jan 1960, v Bolton FA Cup 3rd; capacity 35,000 Jan 1960 (read twice) | 12 Sep 1885 | verified |
| Ninian Park | 62,634, 17 Oct 1959, Wales v England | 1 Sep 1910 | verified |
| Ayresome Park | 53,802, 27 Dec 1949, v Newcastle | 1903 | verified |
| Brisbane Road | 34,345, 25 Jan 1964 v West Ham FA Cup 4th (second read: no infobox figure) | c1890s | not re-readable |

Tally Div 2 (22 rows): 18 verified, 1 differs (St Andrew's), 3 not re-readable (Baseball Ground record, Brisbane Road record, Home Park dead).

## Not done
Club history / stadium sites; tails past 100,000 characters; Northampton and Hamilton (RP-H03 dead URLs); Div 3/4 and Scottish Div Two; second read of the Arsenal 1932 name sentence.

## Fold (RP-H03B, 2026-12-08)
- `incoming/RP-H03B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_1965_66_RP-H03B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
