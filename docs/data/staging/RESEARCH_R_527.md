# R-527 Scottish Cup 1898-99 to 1904-05, all rounds

Files: `docs/data/scottishcup_1898-99.csv` .. `scottishcup_1904-05.csv` (columns and round codes of R-475/R-489; codes `R1`, `R2`, `QF`, `SF`, `F`; replays `r`, `r2`, `r3`; final replays `Fr`, `Fr2`).

## Rows
| Season | Rows | Dated | Rounds (ties incl. replays) |
|---|---|---|---|
| 1898-99 | 37 | 12 | R1 18, R2 11, QF 5, SF 2, F 1 |
| 1899-1900 | 36 | 20 | R1 18, R2 10, QF 4, SF 3, F 1 |
| 1900-01 | 41 | 16 | R1 18, R2 12, QF 7 (three replays), SF 3, F 1 |
| 1901-02 | 36 | 19 | R1 20, R2 8, QF 5, SF 2, F 1 |
| 1902-03 | 43 | 22 | R1 20 (to a third replay), R2 11, QF 6, SF 3, F 3 (final, replay, second replay); one walkover |
| 1903-04 | 41 | 13 | R1 23 (three second replays), R2 9, QF 6, SF 2, F 1; two walkovers |
| 1904-05 | 37 | 14 | R1 19, R2 9, QF 5, SF 2, F 2 (final, replay) |

No Scottish Cup preliminary rounds are printed on any of the seven Wikipedia pages: no P rows.

## Sources
Wikipedia raw wikitext through the fetch tool (`action=raw`; the tool returns a model-made table conversion): `1898-99` .. `1904-05 Scottish Cup`. Dates only from the season pages of Celtic, Rangers, Heart of Midlothian, Hibernian and Dundee (same fetch method; every such cell carries ` date:<season page>` in the source column), plus the dates the main page prints itself (finals, 1901-02 and 1904-05 semi-finals, 1902-03 final replays). Some club pages print no year: January-April of the season = the second year. A cell is filled only where round, teams and score of the club-page row equal the CSV row. No second source for scores (RSSSF / stevesfootballstats not tried).
Rows with no tie date say "tie's own date is not printed" (the page's round first-match date is not used). The club pages often disagree with the main page's round dates (1899-1900 QFs on 10, 17 and 24 Feb; 1902-03 R1 on 10 Jan on the club pages against 24 Jan on the main page), so a round date would be wrong for many ties.

## Checks in code (scratch, not committed)
- Every season: winners of each round (last game of a tie; walkover winner from the note) = the clubs of the next round; R1 32 clubs to 16, R2 16 to 8, QF 8 to 4, SF 4 to 2, F 2 to 1.
- Finals vs staged final events (`press-1899..1905-scottish-cup-final-*`): date, score and ground agree for 1899 (22 Apr, 25,000), 1901 (6 Apr, Ibrox; the page prints no attendance, the event says 15,000), 1902 (26 Apr, 16,000, Celtic Park), 1903 (11/18/25 Apr; the event is dated at the second replay), 1904 (16 Apr, 64,472), 1905 (8 Apr, 54,000; replay 15 Apr). The 1900 final differs (item 1). Winners: Celtic 1899, Celtic 1900, Hearts 1901, Hibernian 1902, Rangers 1903, Celtic 1904, Third Lanark 1905.

## Conflicts and oddities (kept as printed)
1. 1899-1900 final date: the main page prints 14 May 1900 (the staged event `press-1900-scottish-cup-final-celtic-queens-park` is dated 14 May with year certainty only and says it looks like a slip); the Celtic season page prints 14 April 1900. The CSV carries 1900-04-14. The staged event date is probably wrong (PM: correct to 14 April, `dateCertainty` day, if wanted).
2. 1899-1900 QF Celtic 4-0 Kilmarnock: the Celtic page prints "17 February 1901" (typo; 1900 used, the same day as the Rangers-Partick Thistle QF on the Rangers page).
3. Club pages give different dates for ties of one round (1899-1900 QFs 10, 17, 24 Feb; 1900-01 R2 on 9 and 16 Feb, Hibernian-Royal Albert 16 Feb with the replay 23 Feb); kept per tie as printed.
4. 1898-99 SF St Mirren 1-2 Rangers: Rangers page 15 Apr 1899 (the other SF, Celtic, 11 Mar; the main page's SF date 11 Mar); kept as printed. 1898-99 QF replay Celtic 2-1 Queen's Park (25 Feb) is labelled "Third round" on the Celtic page; the first QF game (Queen's Park 2-4 Celtic) is marked "Game Abandoned" on the main page and stays undated.
5. 1901-02 R1 Hearts 0-0 Cowdenbeath: the Hearts page prints Cowdenbeath as the home side and the replay at Tynecastle; the main page lists Hearts home first and Cowdenbeath home in the replay. The CSV follows the main page. Rangers' R2 opponent is printed "Caledonian" on the Rangers page (= Inverness Caledonian, same round and score).
6. 1902-03 R1 Clyde 1-2 Hearts: the Hearts page prints "Clyde 3-2 Hearts"; the score disagrees, so the 10 Jan date is NOT filled. Dundee's walkover over Barholm Rovers (24 Jan on the Dundee page) is undated (no match). The main page's R1 first-match date 24 Jan disagrees with Rangers, Hibernian and Hearts (10 Jan).
7. 1902-03 "Game Abandoned" marks on the page: R1 second replay Celtic 1-0 St Mirren, R2 Stenhousemuir 0-1 Douglas Wanderers, R2 replay Third Lanark 2-0 Hamilton Academical; all replayed. 1900-01 R2 Celtic 2-1 Kilmarnock (void, referee not present) and Morton 1-1 St Bernard's (abandoned) likewise; 1904-05 R2 Aberdeen 1-1 Bathgate.
8. 1903-04: the page prints the first-round second replays (Abercorn-Maxwelltown 2-1, Kilmarnock-Nithsdale 2-1, St Bernard's-West Calder 2-0) under "Second round replays (first set)" and the Albion Rovers-Kilmarnock replay under "(second set)"; the winners are the second-round clubs, so the first three are coded `R1r2`, the last `R2r`. The walkovers (Celtic v Stanley, Third Lanark v Newton Stewart) print only "Walkover": the winner is the side that plays the next round, the scratched side is not named.
9. 1904-05 SF Celtic 0-2 Rangers: abandoned at 80 minutes for a crowd disturbance, result stood (page note).
10. 1901-02 semi-finals print a date (22 Mar 1902) and attendance (35,000, 12,000), no ground; 1904-05 semi-finals print ground and attendance too.

## Club ids
Reused from staging by name and era (R-475/R-489 method): `aberdeen` (the 1903 merged club, rows 1903-04 and 1904-05), `orion` (Aberdeen Orion, merged into Aberdeen in 1903; same slug as the earlier Orion rows, not proved), `ayr` (Ayr FC) and `ayr-parkhouse` kept apart, `stranraer-fc`, `nithsdale-wanderers` (table-only Sanquhar record), `west-calder`, `third-lanark` (3rd Lanark RV), `greenock-morton`, `6th-galloway-rv`, `kilwinning-eglinton`, `inverness-caledonian`.
Slugs with no staged record (11, none created): `auchterarder-thistle`, `crieff-morrisonians`, `douglas-wanderers`, `forres-mechanics`, `hearts-of-beath`, `kirkcaldy-united` (not the staged `kirkcaldy` of 1892-93), `maxwelltown-volunteers`, `west-calder-swifts` (1903-04 "West Calder Swifts"; staged `west-calder` used for the 1898-99 "West Calder"), `wishaw` (1899-1900 "Wishaw", maybe Wishaw Thistle, not proved), `stanley` (1901-02 and 1903-04 walkover; no place printed), `dumfries-fc` (1904-05 "Dumfries", Eastfield Park; staged `dumfries` is the 1889-91 club, not proved the same).

## Next
- Club records for the 11 slugs.
- A second source for scores (RSSSF) and tie dates for the undated rows (Kilmarnock, St Mirren, Third Lanark, Queen's Park, Partick Thistle season pages).
- Correct the date of the 1900 final event (item 1).

## Fold (R-527, 2026-12-04)
- `incoming/R-527/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
