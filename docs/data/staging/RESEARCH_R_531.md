# R-531 research: Scottish League squads 1898-99..1904-05 (lane, 2026-12-04)

## Result (staged men per club-season, before -> after; unchanged cells show one number)
| Club | 1898-99 | 1899-1900 | 1900-01 | 1901-02 | 1902-03 | 1903-04 | 1904-05 |
|---|---|---|---|---|---|---|---|
| airdrieonians | - | - | - | - | - | 13 | 16 |
| celtic | 18 -> 21 | 22 -> 24 | 19 -> 20 | 23 -> 25 | 22 | 15 -> 16 | 13 -> 14 |
| clyde | 14 | 15 | - | - | - | - | - |
| dundee | 26 -> 48 | 16 -> 25 | 18 -> 26 | 20 -> 29 | 20 -> 25 | 20 -> 27 | 15 -> 24 |
| greenock-morton | - | - | 14 | 16 | 15 | 15 | 12 |
| heart-of-midlothian | 33 | 38 | 38 | 27 | 33 | 34 | 30 |
| hibernian | 26 | 17 | 15 | 18 -> 19 | 18 | 25 | 13 |
| kilmarnock | - | 14 | 15 | 13 | 13 | 14 | 15 |
| motherwell | - | - | - | - | - | 17 | 16 |
| partick-thistle | 16 | - | 15 | - | 17 | 18 | 11 -> 14 |
| port-glasgow-athletic | - | - | - | - | 14 | 13 | 13 |
| queens-park | - | - | 25 | 17 | 21 | 20 | 15 |
| rangers | 21 -> 23 | 28 -> 30 | 16 -> 20 | 18 -> 27 | 21 -> 28 | 21 -> 28 | 13 -> 27 |
| st-bernards | 23 | 22 | - | - | - | - | - |
| st-mirren | 13 -> 20 | 15 -> 24 | 12 -> 26 | 12 -> 15 | 15 -> 17 | 15 -> 23 | 14 -> 26 |
| third-lanark | 14 | 19 | 17 | 18 | 19 | 17 | 14 -> 15 |

84 new people (all placeholder 1865, club-suffixed ids, nationality Scotland as the default, no births), 7 seasons of squad additions; counts include reused staged men. `validate --incoming R-531`: 0 errors; no reused man outside an age of 14-45.

## Sources
- Rangers and Dundee: Wikipedia season pages 1898-99..1904-05 (appearance / "Player statistics" tables; rows with initials only such as "RC Hamilton", "RS McColl" skipped; the fetch tool rebuilds tables). Dundee 1898-99 page lists 35 men (26 staged before, from londonhearts).
- St Mirren: Cairter's Corner season pages (cairterscorner.com/2022/04/26/1898-99/, .../26/1899-00/, .../27/1900-01/, .../29/1901-02/, .../05/01/1902-03/ to 1904-05); "?" forenames, surname-only and initial-only rows (Hawthorne, T Wilson, A Wilson, D Wilson, J Dunlop, Galbraith) skipped. The page prints "Livingston Rae", londonhearts "Livingstone Rae": taken as one man (same club, 1901-05), staged with the londonhearts spelling. Cairter's "David Wylie" (1904-05) not added: londonhearts prints "David Wyllie" at St Mirren the same season (a spelling pair, one man staged).
- Hearts' 1904-05 League match pages not yet cited by a squad (15 londonhearts pages, 3 Sep 1904 to 11 Mar 1905): both XIs (opponent men for 12 clubs). The 1898-99..1903-04 londonhearts pages were already all cited by staged squads (checked by script against the Hearts rows of scottish_results).
- Celtic, Hibernian, Queen's Park, Third Lanark, Rangers: Wikipedia Scottish Cup final pages 1899-1905 (printed starting XIs; Hearts sides not re-added).

## Method
Names matched to staged men by exact first name + surname first, then a nickname-canonical first name + surname, at the same club only (any season). Two or more candidates, or a candidate staged at another club that season, skipped (e.g. Alex Craig, Hugh Morton, Sandy MacFarlane at Dundee 1904-05, Billy Thomson, James Robertson, George Young at Rangers 1901-02, John Campbell at Rangers, Jimmy Millar at Rangers 1898-1900, John Divers and Davie Russell at Celtic, James Wilson at St Mirren). Middle initials dropped ("David C Walker" becomes David Walker); full middle names kept in the first name (Edward Mackenzie Tarbat). Bracket numbers on londonhearts ("John Anderson [1]") dropped. "David (Soldier) Wilson" (Hearts) and "John 'Sailor' Hunter" not added (nickname inside the name). The Leith Athletic XI of the 10 Sep 1904 East of Scotland Shield page was read but Leith Athletic men are not added in this batch.

## Gaps / next
1. No free page with squad names found for Hibernian, Third Lanark, Kilmarnock, Partick Thistle, Greenock Morton, Port Glasgow Athletic, Queen's Park, Motherwell, Airdrieonians, Clyde: Wikipedia season pages 404 (Third Lanark, Kilmarnock, Queen's Park, Motherwell, Partick, Morton tried), Celtic and Hibernian season pages print no players, FitbaStats prints initials only. Their staged men come only from londonhearts opponent XIs.
2. Placeholder lifts: none (no page read prints a birth year; Wikidata P54 for Scottish men of this era is thin, see R-521).
3. Next: player articles with infobox spans for Celtic, Hibernian, Third Lanark and Kilmarnock regulars; Cairter's Corner covers St Mirren only.

## Fold (R-531, 2026-12-04)
- `incoming/R-531/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 84 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1899-1900/squads.json`: 0 new, 0 identical, 5 differing, 4 squads unioned
- `seasons/1900-01/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1901-02/squads.json`: 0 new, 0 identical, 5 differing, 5 squads unioned
- `seasons/1902-03/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1903-04/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1904-05/squads.json`: 0 new, 0 identical, 14 differing, 6 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1898-99/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1900-01/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1901-02/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1902-03/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
