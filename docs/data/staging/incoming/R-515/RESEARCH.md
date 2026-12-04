# R-515: spot-check of R-511 and scorers 1898-99 for clubs R-511 did not probe

Files: `proposed/scorer_fixes_R-515.json` (7 sides: match key, old, new, source, note), `proposed/scorers_1898-1902_R-515.json` (182 rows, 57 matches, R-464 row shape).

## Method
Wikipedia season pages, `index.php?title=<page>&action=raw`, read through the fetch tool (a small model rebuilds the text; template parameters were asked for verbatim). A side is entered only when page score = CSV score, date within 7 days (League) / 14 (Cup), names do not exceed the CSV goals; sides already in `scorers_1898-1902.json` are not repeated. Undated CSV rows with a unique pair+score keep the page date with the note "date from the page, the CSV row has no date". Names as printed, personId null, minute only from a `{{goal|N}}` slot (Wikipedia footballbox `{{goal|minute|type|minute2|type2}}`; `{{goal|N||M}}` = two goals at N and M; `{{goal}}{{goal}}` = two goals, no minute; "?" = unknown minute) or the Villa page's `38’` mark; counts `(2)`/`2` are expanded, never made minutes.

## 1. Spot-check of R-511: 20 matches, 15 ok, 5 mismatch (and 3 more found in the same pages)
| # | Match | Page | Result |
|---|---|---|---|
| 1 | Sheffield Wednesday v Newcastle 15 Apr 1899 (Hutton) | Newcastle 1898-99 | ok: `goals1 = Hutton {{goal|5}}` = one goal, minute 5 (the page never writes a legend, the `{{goal}}` parameter is the minute slot); Newcastle `{{goal| }}` x3 = null, as R-511 |
| 2-5 | WBA v Liverpool 26 Dec 1898 (Morgan 28); Stoke v Liverpool 8 Oct 1898 (Murphy 20, Turner 21; Cox 6); Liverpool v Everton 21 Jan 1899 (Walker 12, Robertson 90); Liverpool v Sheff Wed 3 Sep 1898 (Robertson x2, Morgan, Goldie) | Liverpool 1898-99 | ok |
| 6-8 | Villa v Burnley 25 Nov 1899 (Wheldon 38'); Blackburn v Villa 20 Jan 1900 (Garraty 55', Smith 75', Athersmith, "(2-0)" scores ignored); Villa v Notts County 17 Feb 1900 (Garraty 1', Athersmith 2', Cowan "(3-1)", Devey "(4-2)", Garraty 50') | Villa 1899-1900 | ok (the parentheses are running scores, minute null) |
| 9-10 | Stoke v Burnley 10 Sep 1898 (Farrell, Mellor, Schofield, Kennedy); Wolves v Stoke 1 Apr 1899 | Stoke 1898-99 | ok |
| 11-12 | Newton Heath v Man City 10 Sep 1898 (Boyd, Cassidy (2, 1 pen.)); Burnley v Newcastle 8 Oct 1898 (Toman (2)) | Newton Heath / Burnley 1898-99 | ok |
| 13-15 | Middlesbrough v Port Vale 6 Oct 1900 (Wardrope {{goal}} {{goal}}); Small Heath v Lincoln 2 Oct 1899 (Wigmore 2, McRoberts 3); Man City v Villa 27 Apr 1901 (Scotson (2)) | Vale 1900-01, Small Heath 1899-1900, Man City 1900-01 | ok |
| 16 | Liverpool v Everton 14 Sep 1901 (2-2) | Liverpool 1901-02 | MISMATCH: the page prints `White {{goal| 2}}`, `Raybould {{goal| 48}}` (minutes 2 and 48, the same slot as every other line of the page); R-511 read "White 2" as a count and dropped Liverpool's side. Added to the new file (White 2, Raybould 48). |
| 17-19 | WBA v Liverpool 16 Sep 1899 (Garfield); Liverpool v Glossop 23 Dec 1899 (Hunter); Liverpool v Blackburn 3 Feb 1900 (Cox) | Liverpool 1899-1900 | MISMATCH: the page prints repeated empty markers (`Garfield {{goal}}{{goal}}`, `Hunter {{goal}}{{goal}}{{goal}}`, `Cox {{goal}}{{goal}}`); R-511 made the counts the minutes 2, 3, 2. Fixed: two/three/two goals, minute null. |
| 20 | Liverpool v Wolves 9 Nov 1901 (4-1) | Liverpool 1901-02 | MISMATCH: `McGuigan {{goal|?||81}}` = two goals (first minute unknown, second 81); R-511 kept one. Fixed. |

Further matches read on the same pages (about 45: all multi-goal lines of Liverpool 1898-99, 1899-1900, 1900-01, 1901-02 and the Villa/Stoke/Burnley/Newton Heath samples): all ok except two more of the same kind from the 1901-02 Liverpool page: Everton v Liverpool 11 Jan 1902 (`Settle {{goal| 88||88}}` = two goals, both printed 88; R-511 one), Liverpool v Man City 1 Mar 1902 (`Raybould {{goal| ?||?||?}}` = three goals), Liverpool v Grimsby 21 Apr 1902 (`Raybould {{goal| ?||?|pen.}}` = two goals) - R-511 kept one goal each; CSV scores 4-0, 4-0 and 2-2 agree with the page. Total fixes: 7 sides (`proposed/scorer_fixes_R-515.json`).
Rate: 15 of 20 ok in the listed 20 (5 mismatch, all one kind: multi-goal template forms or counts read wrongly); about 65 matches read in all, 8 mismatches (about 88% ok). No other page (Villa, Stoke, Burnley, Newton Heath, Port Vale, Small Heath, Man City, Newcastle) showed a difference. The Liverpool 1900-01 page (all 12 multi-goal lines) and Liverpool 1898-99 (all 18 multi-goal lines) match R-511 exactly. The "Hutton 5" case is a minute: R-511's reading stands.
Not settled: Villa v Liverpool 29 Apr 1899 and 18 Nov 1899 (two pages differ; first page stays), Liverpool v Bolton 1 Apr 1899 (page prints Morgan on both sides).

## 2. New scorers
Pages not probed by R-511 that exist with scorer cells: Small Heath 1898-99 (`1898–99 Small Heath F.C. season`, Second Division, 25 of 34 league matches name scorers) and Manchester City 1898-99 (`1898–99 Manchester City F.C. season`, 33 matches). Both print the club's own scorers only, `F–A` from the club's side; numbers after names are goal counts (the sums reproduce the scores: Abbott 5 + Gardner 2 + McRoberts = 8, Meredith (3) + Gillespie (3) + Whitehead = 7). Rows: Small Heath 84 league + 6 cup, Man City 88 league + 2 cup, plus the 2 Liverpool rows of section 1 = 182 rows in 57 matches (54 League, 3 Cup R1/R2/R2R); 19 rows carry the undated-CSV note. No own-goal row came through (the Small Heath v Druids tie with "Hughes og" is a qualifying round, not in the CSV).
Skipped: matches with no scorer cell (the club lost without scoring), 3 Small Heath cup ties against Chirk, Druids and Port Vale (qualifying rounds, not in facup_1898-99.csv); sides already in R-511 (Small Heath v Port Vale 10 Sep 1898; Man City v Vale 3 Dec 1898 and 1 Apr 1899).
Dates: the CSV rows without a date (e.g. Small Heath v Lincoln 5 Sep 1898, Barnsley 17 Sep, Blackpool 26 Dec) take the page date with the note.

## 3. Dead ends (this run; `action=raw`)
- 404 (nothing inferred): 1898-99 Sunderland, Glossop, Sheffield United, Bolton, Leicester Fosse, Lincoln, Barnsley, Grimsby, Luton, Walsall, The Wednesday / Sheffield Wednesday, West Bromwich Albion; 1901-02 Sunderland, Sheffield Wednesday, Glossop, Middlesbrough, Grimsby, Bury, Bristol City, Leicester Fosse, Wolves, Notts County; 1898-99 Everton.
- Redirect only: Derby County 1898-99 and 1901-02.
- Exists, no scorers: Woolwich Arsenal 1898-99 and 1901-02 (Scorers column blank in every row).
- Exists, scorers in prose only: Blackpool 1898-99 and 1901-02 (season review sentences such as "Bob Birkett ... both Blackpool strikes" with no match table); not entered (reading a goal tally from a sentence needs the match matched by the text alone). Could be a next batch with a careful reading.
- Not tried: Everton/Preston/Forest/Wolves/Blackburn/Bury/Burton and Doncaster/Stockport 1901-02 variants beyond the above.

## Next
1. Blackpool 1898-99 / 1901-02 prose reading (24 matches name scorers), matched to the CSV on the opponent named in the text and the score, only where one scorer line decides a side.
2. PM: fold the fixes into `scorers_1898-1902.json` (old rows -> new rows by match key and team); new file rows can be folded now.
