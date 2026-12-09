# R-83 research: Hearts 1904-05 to 1913-14 via londonhearts, dedupe, Division Two cross-check, Qualifying Cup (lane, 2026-12-02)

Validated with `python tools/data/staging.py validate --incoming R-83`: 0 errors (warnings only). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org incl. its MediaWiki API, rsssf.org); no bot check or refusal met. A WebSearch result page pointed to RSSSF, which was then read with the fetch tool. sfha.org.uk failed on a certificate error and was dropped.

## Scope actually done: a SAMPLE of the match pages, not every page
The brief asked for every match page 1904-05 to 1913-14 (about 590 pages across the ten season indexes). That was not done. All ten season indexes were read (roughly 55-62 match links each) and 12-18 match pages per season were read: one home or away page per opponent that played Hearts in a league or cup match, plus the Hearts XIs on those pages (about 150 pages). Each squad is therefore a set of men printed on one sampled page (opponents) or on that season's sampled pages (Hearts), never a full-season squad, and no entry is copied from another season. The remaining ~440 pages (repeat fixtures, friendlies, benefit and cup ties) are the gap; a next lane can read them with the same method.

## Counts
- people.json: 875 new men (all full names; 1865 placeholder birth), of which 30 Hearts men carry a Wikipedia birth (confidence unverified; Dick Wombwell country england).
- seasons/1904-05 to 1913-14 squads.json: 10 files, 17/17/21/15/13/15/14/15/14/16 club squads (Hearts 25, 19, 27, 17, 19, 20, 25, 16, 20, 23 men; every other club 9-11 printed men, Motherwell 1905-06 only 1). `ground` is set only where the club's latest earlier staged squad had one (Aberdeen Pittodrie, Airdrieonians Broomfield, Hearts Tynecastle, and any others already staged); no new ground records.
- era/events.json: 20 news-only Scottish Qualifying Cup finals (winners 1895-96 Annbank to 1913-14 Albion Rovers, plus the "1914" final St Bernard's = 1914-15).
- proposed/dedupe.json: 7 rows (6 certain, 1 probable).
- Id reuse: an id was reused only when the same club already had that man in a staged or core squad (nickname forms ignored, single-letter initials and "(...)" dropped); a same-name man at a different club got a new id (-2, -3 ...). About 510 same-name pairs across clubs were produced; they are left for a later probable-dedupe pass.

## Births method
Wikipedia category Heart of Midlothian F.C. players (cmlimit=500 plus cmcontinue), filtered to the staged Hearts surnames, then `prop=extracts` for the candidates. A birth is set only where the page is in the Hearts category and surname, first name or diminutive and birth year fit (a "Billy Welsh" b. 1904 and Bobby Burns b. 1999 were rejected). Hearts men whose page gives no birth (Thomas Allan, Bob Currie, Charles Hallwood, David Lindsay) were left at 1865. No births were looked up for opponents' men (about 780 placeholders at 22 clubs).

## Dedupe pass (proposed/dedupe.json)
Certain (one Wikipedia page shows the same man at both clubs): Harry Rennie (Morton, Hearts, Hibernian, Rangers, Kilmarnock: henry-rennie-1865 and harry-rennie-1865-2 into harry-rennie-1865); Alex Bennett (Celtic and Rangers); Willie Kivlichan (Rangers and Celtic, "William" and "Willie" forms); Dick Harker (Hibernian "Richard Harker" 1907-08 and Hearts "Dick Harker"); John Waugh (Hearts and Raith Rovers). Probable: Finlay Speedie (Rangers 1904-05 and Dumbarton 1913-14; the page names Rangers and Newcastle only). Checked and not merged: Archie Kyle (page names Rangers, Blackburn, Hamilton; Clyde and St Mirren "Archibald Kyle" not shown), Peter Somers, Willie Reid and others whose pages do not show a second staged club. Unsure for a later pass: George Chapman (Hearts 1905-06 and Rangers 1910-11; Wikipedia's b. 1886 Hearts-category page names no other club), Thomas Fairfoull (Third Lanark and Kilmarnock), Andy Cunningham (Kilmarnock and Rangers).

## Scottish Division Two 1911-12 to 1913-14 cross-check (RESEARCH_R_77.md doubt)
The three season pages on Wikipedia (1911-12, 1912-13, 1913-14 Scottish Division Two) were read again with a second fetch and match the staged champion events exactly: 1911-12 Ayr United 22 games 16-3-3 54-24 35 (Abercorn 30; 12 clubs); 1912-13 Ayr United 26 games 13-8-5 45-19 34 (Dunfermline Athletic 33; 14 clubs, Leith Athletic last on 18); 1913-14 Cowdenbeath 22 games 13-5-4 34-17 31 (Albion Rovers 27, Dundee Hibernian and Dunfermline Athletic 26; 12 clubs, Johnstone last on 12). The tables are consistent year to year (Dunfermline and Johnstone enter in 1912-13). No correction to the champion events is needed, so no proposed/staging_corrections.json row. Caveat: the second source is the same Wikipedia site, read through a different call; londonhearts season pages hold only Hearts' own matches and RSSSF was not opened for the Division Two tables, so this is a re-read and a coherence check, not an independent third source.

## Qualifying Cup finals
RSSSF `https://rsssf.org/tabless/scotqualcuphist.html` (winner, score, runner-up per year, no dates or venues). Years are read as the season starting that year (Kilmarnock v Motherwell was on 5 Dec 1896; Wikipedia gives Annbank 1895-96), so events are dated by a season placeholder (1 December) and may be months early; R-77 puts the 1913-14 final (Albion Rovers v Dundee Hibernian) at Tynecastle in 1914. Scores given as colon strings for 1910, 1912, 1913 and 1914 are recorded as printed. The Consolation Cup list on the same page was not staged.

## Gaps
- About 440 of ~590 match pages not read (see Scope).
- Surname-only and initial-only entries skipped, listed in each squad note (for example Jessiman, Guthrie, Carr, Killing, Tombs, Anderson, Brodie, Watson at Hearts; Smith, McNab at Celtic; Galt, Dickie at Rangers; Jardine at Partick; "Rev D Bruce").
- Cowdenbeath 14 Apr 1914 page printed no line-up; Motherwell 1905-06 page printed one name only.
- Clubs with no staged ground got none (Clyde, Raith Rovers, Hamilton Academical, Ayr United, Dumbarton and other clubs lacking a ground in earlier squads).
- The venue names read on the pages (Rugby Park, Easter Road, Fir Park, Ibrox, Dens Park, Hampden, Love Street, Shawfield, Old Logie Green, Meadowside, Celtic Park, 2nd Cathkin Park) were not used to create ground records.

## Next batch ideas
1. The remaining ~440 londonhearts match pages 1904-05 to 1913-14 (repeat fixtures, cup ties, friendlies, the Hearts reserve "B" matches), same method.
2. Births for the ~780 placeholder opponents via the Wikipedia player categories of Rangers, Celtic, Queen's Park, Kilmarnock, Clyde, Dundee, Falkirk, Aberdeen, Partick Thistle, Morton, Motherwell, Raith, St Mirren, Hibernian, Airdrieonians, St Bernard's.
3. A probable-dedupe pass over the ~510 same-name pairs across clubs (`staging.py dedupe --probable` after review), and RSSSF's Division Two pages as a truly independent table check.

## Fold (R-83, 2026-12-02)
- `incoming/R-83/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 848 new, 0 identical, 27 differing, 0 squads unioned
- `proposed/dedupe.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/squads.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/squads.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/squads.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907-08/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/squads.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/squads.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alexander-craig-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-hogg-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-mclean-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dick-wombwell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-law-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-livingstone-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-robertson-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-sinclair-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-anderson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `herbert-craik-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugh-morgan-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-peddie-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-buchan-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-hamilton-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-main-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-reid-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-wilson-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-browning-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-dick-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-fraser-1865-4` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joseph-dodds-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `josiah-gray-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-mcdermott-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-key-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-mccartney-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-reid-1865-3` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `willie-wilson-1865` differs from the top-level record (top-level kept, sources/notes merged)
