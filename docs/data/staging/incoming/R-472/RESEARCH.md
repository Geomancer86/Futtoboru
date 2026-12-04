# R-472: goalscorers 1893-94..1897-98 (Football League, both divisions, and FA Cup proper rounds)

File: `proposed/scorers_1893-98.json`, 2,885 rows (one per goal) in 957 matches, R-464 row shape (season, competition `football-league` / `fa-cup`, round, date, homeId, awayId, teamId = side credited, personId always null, nameAsPrinted, minute, ownGoal, source = the club season page, note). `minute` is filled (322 rows) only where the page prints a minute (Liverpool pages, a few Villa/Blackpool Cup rows); counts are never turned into minutes.

## Method (same caveats as R-467)
Source: Wikipedia `action=parse&prop=wikitext` of each club season page through the fetch tool. The tool returns a model-rebuilt table, not raw text; home/away and score order in it are unreliable, so the reference CSV decides orientation. A match is kept only when the two clubs, the score (read in either order) and the date match one CSV row (date within 7 days League / 14 days Cup; the CSV date is used). A listed side with more names than the CSV goals of that side is dropped (none triggered); fewer names keeps them with `note` ("page lists n of m goals"). "Unknown" / "others" entries are not rows. Own goals: teamId is the side credited, the man named is the opponent; "own goal" with no name is kept as "own goal". Names as printed (surname only, initials "W Maxwell", "T Hill", misprints "Edgard Chadwick", "Ales Latta" kept). Where a page prints both sides (Liverpool, Newcastle, Arsenal 1893-94, Blackpool 1896-97, Villa/Everton Cup final 1897 ...) the opponent's list is a row too, when the CSV score agrees; the first page read wins when two pages list the same side (conflicts below).
Number forms were checked page by page (the tool was asked): counts in `(n)`/`{n}`/`Name n` (Everton, Villa, Stoke, Newcastle, Newton Heath, Small Heath, Man City, Notts County, Blackpool) versus minutes (Liverpool pages, Liverpool 1893-94 "Stott 10, 15, 70"; Arsenal 1893-94 "Shaw 8" minute vs "Henderson (3)" count).
**Undated CSV rows:** from 1893-94 many League rows have no date (135 of 240 in 1895-96 and 1896-97 first division, up to 158 in the second). Such a row is matched on the two clubs and the score alone when exactly one undated row has that pair and score; the row then carries the page date and `note` "date from the page, the CSV row has no date" (219 rows). When two undated rows share pair and score (e.g. Manchester City v Grimsby 1-3 and 3-1, 1896-97) the match is skipped.

## Matches covered (matches with at least one scorer row)
| Season | League | FA Cup proper rounds | Rows |
|---|---|---|---|
| 1893-94 | 217 | 17 | 784 |
| 1894-95 | 147 | 10 | 489 |
| 1895-96 | 168 | 11 | 539 |
| 1896-97 | 202 | 13 | 622 |
| 1897-98 | 163 | 9 | 451 |

Club-season pages used (matches with scorers each): 
- 1893-94: Aston Villa 26, Everton 28, Liverpool 30, Newcastle 25, Newton Heath 21, Notts County 24, Small Heath 26, Stoke 26, West Brom 27, Woolwich Arsenal 24.
- 1894-95: Villa 3 (page almost empty), Everton 31, Liverpool 31, Newcastle 27, Newton Heath 28, Small Heath 25, Stoke 20.
- 1895-96: Villa 27, Everton 30, Liverpool 31, Newcastle 25, Newton Heath 25, Small Heath 23, Stoke 27.
- 1896-97: Villa 27, Blackpool 29, Everton 24, Liverpool 30, Manchester City 23, Newcastle 27, Newton Heath 24, Small Heath 27, Stoke 23.
- 1897-98: Villa 24, Liverpool 32, Manchester City 24, Newcastle 26, Newton Heath 26, Small Heath 25, Stoke 21.
(Counts include matches reached through an opponent's list; every match is one CSV row.) Second Division matches are covered through Liverpool/Newcastle/Newton Heath/Small Heath/Arsenal/Notts County/Man City/Blackpool pages; Division One through Everton, Villa, Stoke, West Brom, Liverpool 1894-95/1897-98 and the rest.

## Pages that 404 or give no scorers
- 404 ("page doesn't exist"): Sunderland (title `Sunderland A.F.C.` and `Sunderland F.C.`, 1893-94 and 1895-96 tried), Bury 1893-94, Burnley 1893-94, Manchester City/`Ardwick` 1893-94, West Brom 1894-95 and 1895-96 (1896-97 and 1897-98 not tried), Everton 1897-98 (fetch returned nothing usable), Sheffield Wednesday, Preston, Derby (redirect to a list page) 1893-94, Woolwich Arsenal 1894-95 and 1895-96 (only template calls, no scorers), Notts County 1894-95, Burnley 1896-97.
- Not tried for lack of time: Port Vale (1893-94 only a redirect to `Burslem Port Vale F.C.`; not read), Bury, Burnley and Sunderland later seasons, Wolves, Bolton, Blackburn, Forest, Sheffield clubs, Leicester Fosse, Lincoln, Grimsby, Walsall, Darwen, Burton, Gainsborough, Loughborough, Luton, Rotherham, Crewe, Northwich, Ironopolis, FA Cup clubs outside the League. Their matches are covered only when a page read lists the opponent's scorers.
- Blackpool 1897-98 page has no match dates ("MISSING") and uses loose entries ("Jack Parkinson and Jimmy Martin (named as the combined pair)"): not entered.
- Aston Villa 1894-95: the page lists scorers for 4 matches only; the 1 Sep 1894 Small Heath match lists three names for 2 goals (dropped by the rule).
- Villa 1896-97 Bolton 22 Mar 1897 6-2 lists "others": not entered.
- Newcastle 1896-97 page prints "9 January 1987" for the Leicester Fosse 0-5 defeat (no Newcastle scorers; nothing entered).

## Conflicts and oddities
- Page score or date not matching the CSV (match dropped, CSV decides): Everton v Newton Heath 6 Jan 1894 2-0 and v Preston 13 Jan 1894 4-2; Villa v Sheffield Wednesday 6 Jan 1894 2-2; Newcastle v Ardwick 23 Oct 1893 3-2; WBA v Blackburn 6 Jan 1894; Stoke v Bolton 13 Jan 1894; Newton Heath v Sheffield Wednesday 13 Jan 1894 and v Blackburn 12 Mar 1894; Newton Heath v Burnley 21 Apr 1897 and v Sunderland 24 Apr 1897; Everton v Nottingham Forest 12 Sep 1896; Newcastle v Luton 12 Mar 1898 and v Middlesbrough 11 Dec 1897; Small Heath v Burslem Port Vale 3 Oct 1897; Blackpool v Darwen 15 Dec 1896 and v Newton Heath 15/20 Jan 1897 (Cup Round 1 dates absent from the CSV for those pairs). The page/CSV disagreement is not investigated further.
- Page v page disagreements on the same side (the first page read stays, the other is not entered): Small Heath v Liverpool 14 Oct 1893 (Small Heath page Wheldon, Jenkyns, Hands; Liverpool page lists Hands, Wheldon (Jenkyns "sent off")); Everton v Liverpool 13 Oct 1894 and 17 Nov 1894, Everton v Liverpool 3 Oct 1896, Villa v Liverpool 25 Dec 1896 and 30 Oct 1897, Stoke v Liverpool 6 Feb 1897 and 4 Sep 1897, Man City v Blackpool 7 Nov 1896, Newton Heath v Liverpool 16 Feb 1898: only the name form differs (full name v surname), the Liverpool page prints surnames and minutes.
- Pages that spell clubs differently ("Newtown Heath", "Wednesday", "Stoke City", "Crewe Alexanda") were read as the CSV ids. Everton 1893-94 prints "Ales Latta", Everton 1895-96 "Edgard Chadwick", "Tom Mcinnes".
- Minutes: Liverpool pages print minutes for some goals and "?" for others (kept as no minute). Own goals: Liverpool 1896-97 `Methven 25 (o.g.)`, `Gow 85 (o.g.)`, 1897-98 `Cleghorn` (Sunderland 27 Dec 1897) and `Ball` (Blackburn 8 Jan 1898) are as the page marks them.
- Man City/Ardwick: CSV id `ardwick` all five seasons (page `Manchester City F.C. season`).
- The 1893-94 Everton v Wolves 4 Dec 1893 and other matches with "none listed" carry no rows.
