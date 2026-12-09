# R-560 research: Scottish League squads 1905-06..1914-15 (lane, 2026-12-04)

## Result (staged men per club-season, before -> after; unchanged cells show one number)
| Club | 1905-06 | 1906-07 | 1907-08 | 1908-09 | 1909-10 | 1910-11 | 1911-12 | 1912-13 | 1913-14 | 1914-15 |
|---|---|---|---|---|---|---|---|---|---|---|
| heart-of-midlothian | 27->28 | 33->36 | 27->29 | 22 | 29->33 | 30->32 | 18->22 | 22->24 | 26->27 | 14->15 |
| rangers | 20->31 | 15->30 | 14->28 | 16->28 | 11->27 | 14->22 | 11->26 | 11->28 | 14->28 | 11->22 |
| celtic | 14 | 14->18 | 11->14 | 16 | 12 | 15->16 | 16->17 | 12->15 | 12->13 | 12 |
| hibernian | 17 | 20 | 15 | 11->13 | 14->15 | 20 | 17 | 14->16 | 19->21 | 0->11 |
| dundee | 14->24 | 11->25 | 11->24 | 14->23 | 13->33 | 14->32 | 16->25 | 14->29 | 15->29 | 0->24 |
| aberdeen | 12->26 | 14->31 | 12->22 | 13->24 | 11->22 | 11->19 | 16->25 | 11->20 | 15->27 | 0->18 |
| st-mirren | 14->26 | 16->36 | 13->23 | 11->22 | 17->26 | 11->23 | 11->30 | 11->24 | 10->32 | 0->25 |
| third-lanark | 11->18 | 14 | 11->16 | 11->14 | 16->18 | 11->12 | 11->13 | 11->16 | 15 | 0->16 |
| queens-park | 11->14 | 15->20 | 18 | 11->18 | 11->15 | 10->20 | 11->17 | 11->16 | 11->17 | 0->11 |
| clyde | 0 | 11->15 | 16 | 14 | 11->19 | 16 | 11->15 | 14 | 11->16 | 0->11 |
| partick-thistle | 11->14 | 11->16 | 11->16 | 11->17 | 10->16 | 11->16 | 11->17 | 15 | 11->16 | 0->11 |
| kilmarnock | 16 | 17->18 | 11->15 | 12->13 | 11->15 | 11->17 | 15 | 16 | 17 | 0->15 |
| motherwell | 12->15 | 11->13 | 10->14 | 11->16 | 11->16 | 10->14 | 10->15 | 0->11 | 11->14 | 0->11 |
| greenock-morton | 13 | 11->13 | 11->15 | 11->16 | 15 | 11->15 | 14->15 | 0->11 | 14 | 0->11 |
| airdrieonians | 12 | 15 | 17 | 13->16 | 11->14 | 11->14 | 11->15 | 12 | 11->13 | 0->11 |
| falkirk | 11->14 | 14->15 | 13->15 | 0 | 15 | 15->16 | 14 | 14->16 | 17 | 0->11 |
| hamilton-academical | 0 | 11->18 | 11->14 | 11->14 | 11->18 | 11->21 | 0->11 | 11->14 | 11->16 | 0->11 |
| raith-rovers | 0 | 11 | 0 | 0 | 11 | 17 | 13->15 | 14->16 | 16 | 0->11 |
| port-glasgow-athletic | 17 | 11->16 | 9->12 | 11->14 | 11->17 | 0 | 0 | 0 | 0 | 0 |
| ayr-united | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 17 | 0->11 |
| dumbarton | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 16 | 0->11 |

426 new people (all placeholder 1865, club-suffixed ids `first-last-1865-<club>`, nationality Scotland as default, no births); every season's squad additions in `seasons/<s>/squads.json` (the entries list every man a page prints, reused staged men included; fold unions them). `validate --incoming R-560`: 0 errors.

## Sources
- Rangers, Dundee, Aberdeen: Wikipedia season pages 1905-06..1914-15 (appearance tables; initials-only rows such as "JF Lyon", "WD Nicol", "J.J. Simpson" skipped; "Hugh C. Shaw" -> Hugh Shaw, "James R. Hamilton" -> James Hamilton; Dundee "George G. Philip" and "George Philip" = one man). Aberdeen's page prints "Cody Mutch" (link text Sandy Mutch): staged as printed.
- St Mirren: Cairter's Corner season pages (cairterscorner.com/2022/05/01/1905-06/ .. 1909-10, then /2022/05/08/1910-11/ .. 1914-15); "?" forenames and initials skipped; typos "Livngston Rae" (1906-07) and "Wiliam Sharp" (1912-13) not added.
- Celtic, Third Lanark, Clyde, Hamilton Academical, Falkirk, Raith Rovers, Hibernian: Wikipedia Scottish Cup final pages 1906, 1907, 1908, 1910, 1911, 1912, 1913, 1914 (printed XIs; Hearts, Dundee and St Mirren sides not re-added; Celtic "Ginger Owers" nickname skipped; Hamilton "Johnny Hastie" skipped because the page also lists John Hastie for Celtic in the same match).
- londonhearts.com league match pages not yet cited by any staged squad (script check of staged citations), Hearts XI plus opponent XI: 1905-06 (6 pages), 1906-07 (10), 1907-08 (10), 1908-09 (10), 1909-10 (10), 1910-11 (8), 1911-12 (10), 1912-13 (9), 1913-14 (7), 1914-15 (14). Bracket numbers dropped; single-letter middle initials dropped, full middle names kept in the first name.
- Season pages of Celtic and Hibernian print no players (checked 1910-11 Celtic).

## Method
R-531 method: names matched to staged men at the same club (exact first name, else nickname-canonical first name; staged anywhere in that club's squads); two or more fitting candidates -> skipped (Alex Craig and Jock Walker at Rangers, Jock Cameron, James/Jimmy Wilson and William McDonald at St Mirren); a candidate with a real birth is reused only if the age that season is 15-45; otherwise a club-suffixed 1865 man. Candidates staged in another club's squad the same season are not reused unless already in this club's squad that season. No reuse of a real-birth man across clubs (e.g. Rangers' Alec Bennett is a new Rangers man, not the Celtic one): dedupe pairs for the PM. Skipped as ambiguous or odd on the page: "David (No. 2) Lindsay", "Anderson"/"Adamson"/"Robertson"/"Oldman" (surname only), the two "James Wilson" of Motherwell 1911-12, "James Hynd"/"James Hynd Marshall" (Partick 1913-14).

## Gaps / next
1. 1914-15: uncited londonhearts pages left unread (Dundee, Ayr United x2, Raith 191412261, Falkirk/Hamilton 1915, Rangers 191502201, Motherwell 191502131, Hibernian 191502271, Dumbarton 191503061, Airdrie 191503131, Partick 191503201, Clyde 191503271, Aberdeen 191504031, Morton 191504101, St Mirren 191504171) and 1905-06..1913-14 pages of Dundee/Aberdeen/St Mirren/Rangers/Celtic League games (those clubs have other sources).
2. Port Glasgow Athletic 1910-11..1914-15, Raith Rovers 1905-08, Falkirk 1908-09: not in the Division One pages the index lists or no uncited page.
3. Hibernian, Celtic, Kilmarnock, Motherwell, Clyde, Morton, Airdrie, Partick, Queen's Park, Third Lanark have no free season-page source: next lane could read player articles with infobox spans (Wikidata P54 spans) for their regulars.
4. No births written (R-557 owns birth corrections). Hearts 1905-14 pages of the same-numbered Lindsay (David (No. 2)) left out.

## Fold (R-560, 2026-12-04)
- `incoming/R-560/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 426 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/squads.json`: 0 new, 0 identical, 11 differing, 10 squads unioned
- `seasons/1906-07/squads.json`: 0 new, 0 identical, 15 differing, 15 squads unioned
- `seasons/1907-08/squads.json`: 0 new, 0 identical, 14 differing, 14 squads unioned
- `seasons/1908-09/squads.json`: 0 new, 0 identical, 15 differing, 14 squads unioned
- `seasons/1909-10/squads.json`: 0 new, 0 identical, 15 differing, 15 squads unioned
- `seasons/1910-11/squads.json`: 0 new, 0 identical, 15 differing, 15 squads unioned
- `seasons/1911-12/squads.json`: 1 new, 0 identical, 15 differing, 14 squads unioned
- `seasons/1912-13/squads.json`: 2 new, 0 identical, 12 differing, 12 squads unioned
- `seasons/1913-14/squads.json`: 0 new, 0 identical, 14 differing, 14 squads unioned
- `seasons/1914-15/squads.json`: 17 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1905-06/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `hamilton-academical` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1914-15/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
