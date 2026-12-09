# R-82 research: seasons 1903-04 and 1904-05 structure (lane, 2026-12-01)

`python tools/data/staging.py validate --incoming R-82`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only. One slip to note: early on I probed a batch of Wikipedia season-page URLs with `curl` for status codes (HEAD-style existence checks, no content used, many 429s); nothing from it was used, and every page read afterwards came through the fetch tool. national-football-teams.com not used; no bot check met. No squad copied from another season.

## Counts
- people.json 282 new (1865 placeholders, nationality from flags, else England), 228 reuses of existing ids.
- seasons/1903-04/squads.json 27 entries, seasons/1904-05/squads.json 29 entries (all English clubs; `ground` on each except Bristol City 1903-04 ground set to St John's Lane and 1904-05 to Ashton Gate).
  - From Wikipedia season pages with appearance tables (full lists): 1903-04 Aston Villa 24, Manchester City 26 (as `ardwick`), Small Heath 23, Liverpool 24, Port Vale 20, Manchester United 28 (as `newton-heath`), Bradford City 20; 1904-05 Aston Villa 24, Manchester City 22, Small Heath 19, Liverpool 20, Port Vale 26, Manchester United 25, Blackpool 21, Hull City 20 (first season, friendlies and Cup only), Newcastle United 11 (the 1905 Cup final XI only). Bolton 1903-04 (1904 final XI + Jocky Wright) 12.
  - Partial squads from the "List of X players" pages (100+ apps, span-based, first 100,000 characters only): Everton, Sunderland, Sheffield United, Sheffield Wednesday, Blackburn, Bolton, Preston, Arsenal, Notts County, Forest, Wolves, Middlesbrough, West Bromwich, Stoke, Bury, Burnley, Bristol City, Grimsby, Lincoln, Leicester Fosse. Rule: 1903-04 needs first year <= 1903 and last >= 1904; 1904-05 needs first <= 1904 and last >= 1905. A span is not an appearance record.
- era/events.json 8 new: Preston Second Division champions 1904; the 1904 promotion/relegation/re-election (Stockport out, Doncaster back, Liverpool and West Bromwich down, Preston and Arsenal up); Woolwich Arsenal promoted 1904; Newcastle United champions 1905 (full table; no relegation); Liverpool Second Division champions 1905 with Bolton promoted (full table); the 29 May 1905 meeting (expansion to 20 clubs per division, Chelsea, Clapton Orient, Hull City, Leeds City in, Stockport back, Burton re-elected, Doncaster out, Bury and Notts County stay up); Hull City founded (28 June 1904); FA Cup final 1905 Aston Villa 2-0 Newcastle with both XIs and the route.
- proposed/staging_corrections.json 9: the 1904 FA Cup final event gets both XIs and the route; the Wednesday 1904 champion event gets the full First Division table; the Clapton Orient election event moved to 29 May 1905 (day) with a note; notes for `doncaster-rovers`, `stockport-county`, `bradford-city`.
- clubs.json 1 (hull-city); grounds.json 6 (the-boulevard-hull, the-circle-hull, anlaby-road-hull, bloomfield-road, blundell-park, ashton-gate); places.json 1 (kingston-upon-hull).

## Verified against sources
- 1903-04 Football League (Wikipedia): Wednesday 47, Manchester City 44, Everton 43; Liverpool and West Bromwich Albion relegated; Second Division Preston 50, Woolwich Arsenal 49 (91-22), Manchester United 48; Bradford City 10th; Stockport failed re-election, Glossop and Leicester Fosse re-elected (the page's label placing is ambiguous; staged as Stockport 16th failing, the other two re-elected).
- 1904-05: Newcastle 48, Everton 47, Manchester City 46; Second Division Liverpool 58, Bolton 56, Manchester United 53; Burton United re-elected, Doncaster failed re-election.
- 1905 expansion: the 1905-06 page shows 20 clubs in each division, Bury and Notts County in the First Division (not relegated), Chelsea, Hull City, Leeds City, Stockport County and Clapton Orient as new clubs in the Second Division, only Nottingham Forest and Wolves relegated at its end. "Bury and Notts County reprieved" is therefore correct in effect (no relegation in 1905 because the First Division grew to 20); the pages give no decision text or reason, no votes beyond the already staged Clapton Orient candidates list. The 29 May 1905 date comes from the Chelsea history page (the meeting that endorsed Chelsea's candidacy), applied to the whole meeting.
- Doncaster were "elected back" in 1904; no page names Stockport as the replaced club (inferred from 18 clubs).

## Gaps
- No season pages (404) for Everton, Sunderland, Sheffield United, Wednesday, Newcastle 1903-04, Arsenal, Bristol City and others; those clubs have only partial span-based squads (Wednesday and Arsenal, Everton lists cut off after D/T/Oxley...). No squad at all for Derby County (page has no table), Chesterfield, Barnsley, Gainsborough Trinity, Glossop, Burton United, Doncaster, Stockport, Blackpool 1903-04, Chelsea, Clapton Orient, Leeds City, Bury 1903-04 beyond list men, Newcastle 1903-04 (already staged), Preston and Burnley full squads.
- Positions, births and captains for the new men; nationality defaults to England where no flag (Bradford City, Hull City partly, Newcastle XI, Cooch, Burnley list): Scots probably mislabelled, e.g. Peter O'Rourke, the Newcastle XI.
- Bolton 1904 final XI nationalities; vote counts for 1904 and 1905 beyond Clapton Orient's candidate list; Bristol City's list is span-based while the Ashton Gate move is "end of 1903-04".

## Unsure id pairs (new id created; a dedupe pass may merge)
- Mart Watkins is placed at Villa (season page, 1903-04, 1904-05) and at Stoke (list span 1900-08): one of the pages may be wrong; ids mart-watkins-1865-2 (Stoke).
- George Livingstone at Manchester City (new id) is the Hearts/Celtic/Rangers man george-livingstone-1865 of R-59; Jack Hughes, Maurice Parry, Ned Doig etc. reuse by club.
- Wattie White (1904 final XI) taken as the list page's Walter White at Bolton (new id walter-white-1865; walter-white-1866 exists with no notes).
- Dick Wombwell is in Bristol City's 1902-05 span and in Manchester United's 1904-05 table; Edgar Chadwick at Blackpool (page without flags) is probably edgar-chadwick-1869; Joe Leiper at Hull is probably joe-leiper-1873; Ambrose Langley at Hull may be ambrose-langley-1870; Harry Moger, Harry Cotton etc. reuse by club only; John Hogg at Middlesbrough may be Hearts' john-hogg-1865.
- Reused by plain identity (dated ids with cap notes at the same club): herbert-burgess-1883, george-latham-1881, ned-doig-1866 (Liverpool and Sunderland), bert-gosnell-1880, andrew-mccombie-1876 (Sunderland, Newcastle), jimmy-settle-1875, tom-booth-1874, harold-hardman-1882, alf-common-1880, peter-mcbride-1877, percy-humphreys-1880, tim-williamson-1884, grenville-morris-1877.

## Next batches
1. 1905-06 and 1906-07 structure: Liverpool champions 1906, Bristol City and Manchester United up, Chelsea's first season, Leeds City and Hull City first League seasons, the 1906 Cup final (Everton 1-0 Newcastle), squads for the new clubs (Chelsea, Leeds City, Hull City, Clapton Orient) and their grounds.
2. Squads for Everton, Sunderland, Sheffield United, Wednesday, Arsenal, Derby from the remaining parts of the list pages (offset 100000) and from Football Alliance / cup final pages; births via Wikipedia categories.
3. 1903-05 Second Division clubs with no squad (Barnsley, Chesterfield, Gainsborough, Glossop, Burton United, Doncaster, Stockport): club pages for grounds (Edgeley Park, Oakwell, Saltergate, North Road) and squads.

## Fold (R-82, 2026-12-02)
- `incoming/R-82/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 278 new, 0 identical, 4 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/squads.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `harry-hampton-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-lawrence-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-bradshaw-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugh-moffat-1865` differs from the top-level record (top-level kept, sources/notes merged)
