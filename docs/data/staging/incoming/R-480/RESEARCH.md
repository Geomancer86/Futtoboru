# R-480: scorers 1893-98, spot-check of R-472 and the clubs it did not reach

Files: `proposed/scorer_fixes_R-480.json` (empty: no fix needed), `proposed/scorers_1893-98_R-480.json` (250 rows, 87 matches, R-464 row shape).

## Method and caveat
Source: Wikipedia season pages, `index.php?title=<page>&action=raw`, read through the fetch tool. Same limit as R-467/R-472: the tool runs a small model over the page and returns a rebuilt table, not raw text. Where home/away looked wrong the page was re-read asking for the template parameters (`goals1` = home side, `goals2` = away side); the CSV decides orientation and score. A match is entered only when page score = CSV score (same orientation), date within 7 days (League) / 14 (Cup, proper rounds only), a side is entered only when its names do not exceed its CSV goals, `{{goal}}` markers = goals, multi-minute templates counted by their slots (Allan 4, Becton 3), minutes only from single `{{goal|N}}` templates, "unknown" dropped, own goals as in R-472 (teamId = side credited, name as printed, "own goal" if none). A side that R-472 already has is not repeated.

## 1. Spot-check of R-472 (20 matches ok, 0 mismatches of substance)
Five matches each from the Everton 1896-97, Stoke 1897-98 and Aston Villa 1895-96 pages (raw page vs R-472 rows, scorers and counts), five from the other side's list on the Bury / Port Vale pages (independent page, so a real cross-check):

| # | Match | R-472 page | Result |
|---|---|---|---|
| 1-5 | Everton 1896-97: 28 Nov 1896 v Burnley 6-0; 10 Oct v Burnley 1-2 (Stewart); 19 Dec v Stoke 4-2; 16 Jan 1897 WBA v Everton 1-4; 16 Apr v Derby 5-2 | Everton | ok (Cameron 3 etc, counts as printed) |
| 6-10 | Stoke 1897-98: 2 Sep 1897 v Notts County 2-0 (Maxwell 2); 6 Nov Derby v Stoke 4-1 (T Hill); 11 Dec v Sheffield United 2-1; 17 Jan 1898 Everton v Stoke 1-1; 2 Apr Villa v Stoke 1-1 (Molyneux) | Stoke | ok |
| 11-15 | Aston Villa 1895-96: 2 Sep 1895 v WBA 1-0; 30 Sep v Everton 4-3; 2 Nov v Burnley 5-1 ("Unknown" dropped); 28 Dec v Bury 2-0 (1 of 2 named); 8 Feb 1896 Derby v Villa 2-2 | Villa | ok |
| 16 | 26 Oct 1893 Notts County 6-1 Port Vale (Logan 3, Daft, Kerr, Watson) | Notts County | ok (Vale page) |
| 17 | 25 Dec 1893 Woolwich Arsenal 4-1 Port Vale (Henderson, Shaw, Booth, Crawford; Wood) | Arsenal | ok |
| 18 | 21 Oct 1895 Port Vale 5-4 Liverpool (Becton 3, Bradshaw; five Vale names) | Liverpool | ok ("J. Mason" here, "Mason" in R-472: form only) |
| 19 | 1 Jan 1895 Newton Heath 3-0 Port Vale (Millar 2, Rothwell) | Newton Heath | ok |
| 20 | 24 Mar 1894 Small Heath 6-0 Port Vale (Hands, Walton 2, Mobley 2, Wheldon) | Small Heath | ok |

Further cross-checks that also agree: about 25 more side lists (Newcastle 1893-94/94-95/95-96, Liverpool 1893-94/95-96, Notts County, Arsenal, Newton Heath 1894-95/95-96 on the Bury and Port Vale pages). The only differences are name forms where two pages print a man differently: R-472 "Smith" (Newcastle page) vs "James Smith" (Vale page) 6 Oct 1894, "Mason" vs "J. Mason" 1895-96. Each R-472 row keeps the form of its own source page, so no fix row is written. Rate: 20 of 20 ok (about 50 side lists compared, 0 count or name differences).

## 2. New clubs
Pages that exist and were read: Bury 1894-95 (title `1894–95 Bury F.C. season`), Burslem Port Vale 1893-94, 1894-95, 1895-96 (full titles `1893–94 Burslem Port Vale F.C. season`; R-472 only saw the redirect `Port Vale F.C.`). Port Vale 1896-97/1897-98 are Midland League seasons (not in the CSVs). Rows: Bury 82, Port Vale 121, plus the opponents on those pages not yet in R-472 (Ardwick 23, Arsenal, Grimsby, Rotherham, Notts County, Leicester Fosse, Crewe, Lincoln, Burton Wanderers, Walsall, Bolton): 250 rows, 87 matches (1893-94 66 rows, 1894-95 149, 1895-96 35; 6 Cup rows from Bury v Leicester Fosse 4-1 and Bolton v Bury 1-0, 2 Feb and 16 Feb 1895). All CSV rows matched were dated, so no "date from the page" note was needed. 10 rows carry "page lists n of m goals".
- Port Vale 1894-95 page, 10 Nov 1894 Bury v Vale 4-0: the page puts Bury's four scorers in Vale's column (page error); dropped from that page, the Bury page lists them correctly (Henderson, Plant, Lee, Wyllie) and they are entered from there. Bury v Vale 15 Sep 1894: both pages agree.
- Bury 1894-95 also lists a Test match v Liverpool (not entered, outside the competitions) and a Port Vale 1895-96 Birmingham/Staffordshire Cup row (not entered).

## 3. Dead ends (404 on `action=raw`, tried this run)
Sunderland: `1893–94`, `1894–95`, `1895–96`, `1896–97`, `1897–98 Sunderland A.F.C. season` all 404 (only `1890–91` and `1892–93` exist; the list page links only "1893–94 in English football" etc.). Bury 1895-96, 1896-97, 1897-98; Burnley 1893-94, 1894-95, 1895-96, 1897-98; West Brom 1896-97, 1897-98; Everton 1897-98; Wolves 1893-94, 1894-95, 1895-96, 1897-98; Bolton 1893-94, 1894-95, 1897-98; Blackburn 1893-94, 1894-95, 1896-97, 1897-98; Forest 1894-95, 1896-97, 1897-98; Sheffield United 1893-94, 1894-95, 1895-96, 1897-98; Sheffield Wednesday 1894-95, 1897-98; Preston 1894-95, 1897-98; Derby County 1894-95 and 1897-98 (redirect to `List of Derby County F.C. seasons`). So these clubs have no season page on Wikipedia for those years; nothing was inferred.

## Next
1. Everton 1897-98 and the Sunderland / Burnley / Wolves / Bolton / Blackburn / Forest / Sheffield / Preston / Derby seasons need another free source (not Wikipedia, none of the dead sites); candidates not yet tried: englandfootballonline.com (check its bot rules first), club history sites.
2. PM: Port Vale rows can be folded now; names stay as printed (personId null).
