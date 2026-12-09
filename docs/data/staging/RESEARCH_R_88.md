# R-88 research: londonhearts 1904-14 second sample, births for 10 Scottish clubs (lane, 2026-12-02)

Validated with `python tools/data/staging.py validate --incoming R-88`: 0 errors (warnings only). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org incl. its MediaWiki API); no bot check or refusal met. Method as R-83 (full names only; single-letter initials and bracketed nicknames dropped; an id is reused only when the same club already has that man in a staged squad, nickname forms Jimmy/James etc. ignored; same-name man at another club gets a new `-N` id) and R-71 (Wikipedia `list=categorymembers` + `prop=extracts`).

## Scope actually done: a second SAMPLE, not every remaining page
The brief asked for every remaining unread londonhearts page 1904-05 to 1913-14 (about 440). Not done: the ten season indexes were re-read and 153 further match pages were read (14-18 per season), chosen from the unread ones: repeat league fixtures, Scottish Cup ties (all rounds, replays), East of Scotland Shield/Cup, Wilson Cup, Rosebery Charity Cup, North-Eastern Cup, Dunedin Cup, one Man City friendly. Skipped on purpose: Hearts "B"/trial matches, most friendlies and benefit matches, the 1912 Norway/Denmark tour, 1913-14 Denmark tour (opponents have no staged club). About 280 pages (mostly friendlies, benefits, early-season cups and the remaining league repeats) are still unread.

## Counts
- `people.json`: 282 new men (all full names, 1865 placeholder birth). Low yield because R-83 already staged most of the regulars; the new ones are mostly opponents' men who appear only in repeat fixtures.
- `seasons/1904-05 ... 1913-14/squads.json`: 10 files, 1603 squad entries, appended to the existing season squads (no ground changes; `ground` copied where the staged squad has one). Clubs: all those with an existing season squad plus st-johnstone, dunfermline-athletic, ayr-united, dumbarton, hamilton-academical, raith-rovers, clyde, st-bernards.
- `proposed/staging_corrections.json` (plain list): 456 rows for 152 men (born, confidence placeholder -> unverified, notes; plus country england for Atherton where applicable). Clubs: Hearts, Hibernian, Celtic, Rangers, Third Lanark, Motherwell, Falkirk, Aberdeen, Kilmarnock, Dundee.
- `proposed/dedupe.json`: 13 rows, all certain: John Anderson (Hearts/Falkirk), Thomas Gilchrist (4 ids: Third Lanark, Hearts, Rangers, Motherwell), Tom Findlay (Hibernian/Motherwell), William Allan (Falkirk/Hibernian), Andrew Donaldson (Celtic/Motherwell), Paddy Travers (Celtic/Aberdeen), Bobby Templeton b.1880 (Celtic/Kilmarnock), Donald Colman (Motherwell/Aberdeen), Alex Barrie (Kilmarnock/Rangers), John Goodwin (Kilmarnock/Rangers), Thomas Henry Atherton (new `-2` id is the staged man; Wikipedia: Partick Thistle then Motherwell).

## Births method
Category pages `Category:<Club>_F.C._players` (Hearts, Hibernian, Celtic, Rangers, Third Lanark A.C., Motherwell, Falkirk, Aberdeen, Kilmarnock, Dundee) read with `list=categorymembers&cmlimit=500&cmcontinue=...` (2-3 pages each), filtered by the fetch tool to the staged placeholder surnames (men in two or more of the 1904-14 season files), then `prop=extracts&exintro&exchars=300` for the candidate titles in batches of 20. A birth is applied only when the page is in the club's category (so the club fits), the first name or diminutive fits and the birth fits the staged years. Year-only births are kept as the year. The search-API route (`generator=search` with `incategory:` and `intitle:`) was tried and dropped: it returned unrelated modern players.
Not applied (kept at 1865): men whose page gives no birth (Hallwood, Bob Currie, Thomas Allan, Hosie, Barr, Rankin, Riley, Swift, J. Johnston, Montgomery, Edgar, Hannah, Alex Stewart GK, Rae, Adam Fleming, Smith (Hibs)), ambiguous pairs (two Robert Campbells, Soldier Wilson vs David Wilson, David Taylor b.1884 [Rangers/Motherwell categories], Hugh Morton page b.1902 is another man, Bobby Simpson title 1888 vs lifespan 1886), and a first-name mismatch (Frank McDiarmid page vs staged Fred McDiarmid; David Steven page vs staged George Steven).
Doubts for review: George Stewart (Hibernian): page title says b.1883 but the text gives 11 Dec 1882 (text used). James Blair (Kilmarnock, b. 8 Aug 1883): club only by category, extract names no club. James Jackson (Rangers, b.1875): club by category only. Willie Wilson (Hearts, b.1894) and James Low (Hearts, b. 9 Mar 1894) were 18-19 in 1912-13, as staged.
Not looked up: the roughly 340 placeholders at these clubs that appear in only one season file (the surname list was cut to men in two or more files to keep the lookup bounded).

## Gaps and unsure pairs
- Same-name men left apart (page does not show both clubs): David Hamilton (Celtic b.1882-01-31 vs Dundee), Herbert Dainty (Dundee vs Ayr United), John Rattray (Falkirk vs Raith Rovers), Daniel Gordon (Falkirk vs St Mirren), William McAulay (Aberdeen/Hibernian/Falkirk), Archie Kyle (Rangers vs Clyde/St Mirren), Tom Sinclair (Rangers b.1880 vs Celtic), John Hunter (Dundee b.1878-04-06 also staged at Hearts as john-hunter-1865-2 per R-59: probable one man).
- Clubs with no staged record (printed XIs not staged): Manchester City (one 1905 friendly), Nithsdale Wanderers, Beith, Bathgate, Boness, Stenhousemuir, Edinburgh University and the other friendly opponents.
- Skipped as not full names: surname-only and initial-only entries (Faulkes, Guthrie, Robertson [4], Hunter [1] etc., "RS McColl", "M Turner", J Neish, J Hollingworth, Bathgate's 1910 XI printed by surname only).

## Next batch ideas
1. The ~280 remaining londonhearts pages 1904-14 (friendlies, benefits, early-season cup ties, remaining league repeats), by the same method.
2. Births for the single-season placeholders at the ten clubs (about 340) and for St Mirren, Port Glasgow, Clyde, Morton, Partick Thistle, Queen's Park, Airdrieonians, Raith Rovers and Hamilton 1904-14 via their categories.
3. Dedupe pass for the same-name pairs above once a second source (club histories, englandstats-style pages) exists.

## Fold (R-88, 2026-12-02)
- `incoming/R-88/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 272 new, 0 identical, 10 differing, 0 squads unioned
- `proposed/dedupe.json`: 12 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 456 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/squads.json`: 1 new, 0 identical, 13 differing, 13 squads unioned
- `seasons/1905-06/squads.json`: 0 new, 0 identical, 12 differing, 12 squads unioned
- `seasons/1906-07/squads.json`: 0 new, 0 identical, 12 differing, 11 squads unioned
- `seasons/1907-08/squads.json`: 4 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1908-09/squads.json`: 5 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1909-10/squads.json`: 4 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1910-11/squads.json`: 5 new, 0 identical, 8 differing, 8 squads unioned
- `seasons/1911-12/squads.json`: 3 new, 0 identical, 9 differing, 9 squads unioned
- `seasons/1912-13/squads.json`: 4 new, 0 identical, 9 differing, 9 squads unioned
- `seasons/1913-14/squads.json`: 4 new, 0 identical, 12 differing, 12 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `bernard-donaghy-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-watson-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-brown-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andrew-wilson-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-anderson-1865-6` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-mcnair-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `martin-moran-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-duff-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `percy-hill-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-webb-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'thomas-henry-atherton-1865', 'thomas-henry-atherton-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `port-glasgow-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1906-07/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1907-08/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1908-09/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `third-lanark` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1909-10/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1910-11/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1911-12/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `partick-thistle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1912-13/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `falkirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `ayr-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `raith-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `greenock-morton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `kilmarnock` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1913-14/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
